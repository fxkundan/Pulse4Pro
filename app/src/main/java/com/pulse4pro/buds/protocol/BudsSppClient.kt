package com.pulse4pro.buds.protocol

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.pulse4pro.buds.model.PairedBudsDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Multi-strategy Classic Bluetooth RFCOMM/SPP client for Galaxy Buds4 Pro.
 *
 * Connection order (resolves common One UI / Android 12-16 `read ret: -1` failures):
 *   1. Secure RFCOMM -> GEAR_MANAGER_UUID (2e73a4ad-...)
 *   2. Insecure RFCOMM -> GEAR_MANAGER_UUID
 *   3. Any advertised non-standard SPP-like UUIDs from SDP (device.uuids)
 *   4. Standard SPP UUID (00001101-...) secure & insecure
 *   5. Reflection RFCOMM channel probe (channels 1, 2, 3, 15, 27)
 *   6. Auto-Switch / SMEP channel (f8620674-...) read-only fallback
 *   7. If the Buds are still connected for A2DP audio (e.g. Samsung's Wearable/Buds service
 *      holds the exclusive settings socket), report AudioConnected so live 9-Band DSP EQ works!
 */
class BudsSppClient(private val context: Context) {

    sealed class ConnectionEvent {
        data class Connected(
            val name: String,
            val address: String,
            val strategy: String,
            val isSmepOnly: Boolean = false
        ) : ConnectionEvent()

        data class AudioOnlyConnected(
            val name: String,
            val address: String,
            val batteryPercent: Int?,
            val reason: String
        ) : ConnectionEvent()

        data class Diagnostic(val tag: String, val message: String, val detail: String = "") : ConnectionEvent()
        data class Disconnected(val reason: String?) : ConnectionEvent()
        data class FrameReceived(val frame: BudsProtocol.SppFrame) : ConnectionEvent()
        data class FrameSent(val msgId: Int, val rawBytes: ByteArray) : ConnectionEvent()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val parser = BudsProtocol.FrameParser()

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var readJob: Job? = null
    private var currentIsSmep = false

    private val _events = MutableSharedFlow<ConnectionEvent>(extraBufferCapacity = 96)
    val events: SharedFlow<ConnectionEvent> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun listPairedDevices(): List<PairedBudsDevice> {
        if (!hasConnectPermission()) return emptyList()
        val adapter = bluetoothAdapter() ?: return emptyList()
        val connectedA2dp = getConnectedA2dpAddresses()
        return runCatching {
            adapter.bondedDevices.orEmpty().map { device ->
                val name = device.name ?: "Bluetooth Device"
                val lower = name.lowercase()
                val isBuds4 = lower.contains("buds4") ||
                    lower.contains("buds 4") ||
                    lower.contains("sm-r640") ||
                    lower.contains("galaxy buds") ||
                    lower.contains("buds")
                val isConn = isDeviceConnected(device) || connectedA2dp.contains(device.address)
                val bat = readAndroidBatteryLevel(device)
                PairedBudsDevice(
                    name = name,
                    address = device.address,
                    isLikelyBuds4Pro = isBuds4,
                    isConnected = isConn,
                    batteryPercent = bat
                )
            }.sortedWith(
                compareByDescending<PairedBudsDevice> { it.isLikelyBuds4Pro }
                    .thenByDescending { it.isConnected }
            )
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    suspend fun connect(address: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasConnectPermission()) {
            return@withContext Result.failure(SecurityException("Bluetooth Connect permission required"))
        }
        val adapter = bluetoothAdapter()
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth adapter unavailable"))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth is turned off"))
        }

        disconnectInternal(emitEvent = false)

        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(address)
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }

        val name = device.name ?: "Galaxy Buds4 Pro"
        val isAudioConnected = isDeviceConnected(device) || getConnectedA2dpAddresses().contains(address)
        val androidBattery = readAndroidBatteryLevel(device)

        try {
            adapter.cancelDiscovery()
            delay(180)
        } catch (_: Exception) {
        }

        // Refresh SDP UUID cache and log discovered UUIDs for diagnostics
        val advertisedUuids = runCatching {
            device.uuids?.map { it.uuid }.orEmpty()
        }.getOrDefault(emptyList())

        _events.emit(
            ConnectionEvent.Diagnostic(
                tag = "SDP",
                message = "Found ${advertisedUuids.size} UUID(s) on $name",
                detail = advertisedUuids.joinToString(", ") { it.toString().take(8) }
            )
        )

        if (advertisedUuids.isEmpty()) {
            runCatching { device.fetchUuidsWithSdp() }
        }

        val attempts = mutableListOf<Pair<String, () -> BluetoothSocket?>>()

        // 1. Primary Galaxy Buds GEAR_MANAGER settings channel (secure & insecure)
        attempts.add("GEAR_MANAGER (secure)" to {
            device.createRfcommSocketToServiceRecord(BudsProtocol.GEAR_MANAGER_UUID)
        })
        attempts.add("GEAR_MANAGER (insecure)" to {
            device.createInsecureRfcommSocketToServiceRecord(BudsProtocol.GEAR_MANAGER_UUID)
        })

        // 2. Any extra custom UUIDs advertised by Buds that aren't standard audio profiles
        val ignoredPrefixes = setOf("0000110a", "0000110b", "0000110c", "0000110e", "0000111e", "00001200", "00001800", "00001801")
        advertisedUuids
            .filter { u ->
                u != BudsProtocol.GEAR_MANAGER_UUID &&
                    u != BudsProtocol.AUTO_SWITCH_UUID &&
                    u != BudsProtocol.STANDARD_SPP_UUID &&
                    ignoredPrefixes.none { u.toString().startsWith(it, ignoreCase = true) }
            }
            .take(3)
            .forEach { customUuid ->
                attempts.add("SDP ${customUuid.toString().take(8)} (insecure)" to {
                    device.createInsecureRfcommSocketToServiceRecord(customUuid)
                })
            }

        // 3. Standard SPP UUID fallback
        attempts.add("SPP 00001101 (insecure)" to {
            device.createInsecureRfcommSocketToServiceRecord(BudsProtocol.STANDARD_SPP_UUID)
        })

        // 4. Reflection RFCOMM channel probe for Buds common channels
        listOf(1, 2, 15, 27).forEach { ch ->
            attempts.add("RFCOMM ch $ch" to { createReflectionSocket(device, ch) })
        }

        // 5. Auto-Switch / SMEP channel fallback (works even if Samsung holds settings channel)
        val smepLabel = "AUTO_SWITCH SMEP"
        attempts.add(smepLabel to {
            device.createInsecureRfcommSocketToServiceRecord(BudsProtocol.AUTO_SWITCH_UUID)
        })

        var lastError: String? = null
        for ((label, factory) in attempts) {
            var candidate: BluetoothSocket? = null
            try {
                _events.emit(ConnectionEvent.Diagnostic("TRY", label, address))
                candidate = factory() ?: continue
                candidate.connect()

                val isSmep = label == smepLabel
                socket = candidate
                outputStream = candidate.outputStream
                currentIsSmep = isSmep
                parser.reset()
                _isConnected.value = true

                _events.emit(
                    ConnectionEvent.Connected(
                        name = name,
                        address = address,
                        strategy = label,
                        isSmepOnly = isSmep
                    )
                )

                // Send Wearable handshake so Buds push EXTENDED_STATUS_UPDATED immediately
                if (isSmep) {
                    runCatching {
                        val q = BudsProtocol.buildSmepQueryValues()
                        outputStream?.write(q)
                        outputStream?.flush()
                    }
                } else {
                    val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
                    val handshake = BudsProtocol.buildManagerInfo(isSamsung, Build.VERSION.SDK_INT)
                    send(handshake, BudsProtocol.MSG_MANAGER_INFO)
                }

                startReadLoop(candidate.inputStream)
                return@withContext Result.success(Unit)
            } catch (e: Exception) {
                lastError = e.message ?: "RFCOMM error"
                runCatching { candidate?.close() }
                _events.emit(ConnectionEvent.Diagnostic("FAIL", label, lastError))
            }
        }

        // If every RFCOMM socket was rejected (very common on Samsung One UI where Galaxy Buds Manager /
        // Wearable holds the exclusive settings channel), still attach cleanly in A2DP + DSP mode!
        if (isAudioConnected) {
            val reason = "Samsung Buds app holds the exclusive SPP socket ($lastError)"
            _events.emit(
                ConnectionEvent.AudioOnlyConnected(
                    name = name,
                    address = address,
                    batteryPercent = androidBattery,
                    reason = reason
                )
            )
            return@withContext Result.success(Unit)
        }

        Result.failure(IOException(lastError ?: "Could not open SPP channel"))
    }

    suspend fun send(rawFrame: ByteArray, msgId: Int): Boolean = withContext(Dispatchers.IO) {
        if (currentIsSmep) return@withContext false
        val out = outputStream ?: return@withContext false
        return@withContext try {
            synchronized(this@BudsSppClient) {
                out.write(rawFrame)
                out.flush()
            }
            _events.emit(ConnectionEvent.FrameSent(msgId, rawFrame))
            true
        } catch (e: IOException) {
            disconnectInternal(emitEvent = true, reason = e.message)
            false
        }
    }

    fun disconnect() {
        scope.launch {
            disconnectInternal(emitEvent = true, reason = "Disconnected by user")
        }
    }

    private fun startReadLoop(input: InputStream) {
        readJob?.cancel()
        readJob = scope.launch {
            val readBuf = ByteArray(1024)
            try {
                while (isActive) {
                    val bytesRead = input.read(readBuf)
                    if (bytesRead <= 0) {
                        disconnectInternal(emitEvent = true, reason = "Stream closed")
                        break
                    }
                    if (currentIsSmep) {
                        val hex = BudsProtocol.toHex(readBuf.copyOfRange(0, minOf(bytesRead, 32)))
                        _events.emit(ConnectionEvent.Diagnostic("SMEP", "RX $bytesRead bytes", hex))
                    } else {
                        val frames = parser.feed(readBuf, bytesRead)
                        for (frame in frames) {
                            _events.emit(ConnectionEvent.FrameReceived(frame))
                        }
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    disconnectInternal(emitEvent = true, reason = e.message)
                }
            }
        }
    }

    private fun createReflectionSocket(device: BluetoothDevice, channel: Int): BluetoothSocket? =
        runCatching {
            val method = device.javaClass.getMethod("createInsecureRfcommSocket", Int::class.javaPrimitiveType)
            method.invoke(device, channel) as? BluetoothSocket
        }.getOrElse {
            runCatching {
                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                method.invoke(device, channel) as? BluetoothSocket
            }.getOrNull()
        }

    private fun isDeviceConnected(device: BluetoothDevice): Boolean = runCatching {
        val m = device.javaClass.getMethod("isConnected")
        m.invoke(device) as? Boolean ?: false
    }.getOrDefault(false)

    private fun readAndroidBatteryLevel(device: BluetoothDevice): Int? = runCatching {
        val m = device.javaClass.getMethod("getBatteryLevel")
        val value = m.invoke(device) as? Int ?: -1
        if (value in 0..100) value else null
    }.getOrNull()

    @SuppressLint("MissingPermission")
    private fun getConnectedA2dpAddresses(): Set<String> = runCatching {
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        mgr?.getConnectedDevices(BluetoothProfile.A2DP)?.map { it.address }?.toSet().orEmpty() +
            mgr?.getConnectedDevices(BluetoothProfile.HEADSET)?.map { it.address }?.toSet().orEmpty()
    }.getOrDefault(emptySet())

    private suspend fun disconnectInternal(emitEvent: Boolean, reason: String? = null) {
        readJob?.cancel()
        readJob = null
        val wasConnected = _isConnected.value
        _isConnected.value = false
        currentIsSmep = false
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
        outputStream = null
        parser.reset()
        if (emitEvent && wasConnected) {
            _events.emit(ConnectionEvent.Disconnected(reason))
        }
    }

    private fun bluetoothAdapter(): BluetoothAdapter? {
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return mgr?.adapter
    }
}
