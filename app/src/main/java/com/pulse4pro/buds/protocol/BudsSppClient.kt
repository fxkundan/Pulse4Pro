package com.pulse4pro.buds.protocol

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.pulse4pro.buds.model.PairedBudsDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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

/**
 * Manages the Classic Bluetooth RFCOMM/SPP socket to the Galaxy Buds4 Pro GEARMANAGER service.
 */
class BudsSppClient(private val context: Context) {

    sealed class ConnectionEvent {
        data class Connected(val name: String, val address: String) : ConnectionEvent()
        data class Disconnected(val reason: String?) : ConnectionEvent()
        data class FrameReceived(val frame: BudsProtocol.SppFrame) : ConnectionEvent()
        data class FrameSent(val msgId: Int, val rawBytes: ByteArray) : ConnectionEvent()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val parser = BudsProtocol.FrameParser()

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var readJob: Job? = null

    private val _events = MutableSharedFlow<ConnectionEvent>(extraBufferCapacity = 64)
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
        return runCatching {
            adapter.bondedDevices.orEmpty().map { device ->
                val name = device.name ?: "Bluetooth Device"
                val lower = name.lowercase()
                val isBuds4 = lower.contains("buds4") ||
                    lower.contains("buds 4") ||
                    lower.contains("sm-r640") ||
                    lower.contains("galaxy buds")
                PairedBudsDevice(
                    name = name,
                    address = device.address,
                    isLikelyBuds4Pro = isBuds4
                )
            }.sortedByDescending { it.isLikelyBuds4Pro }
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

        try {
            adapter.cancelDiscovery()
            val rfcommSocket = device.createRfcommSocketToServiceRecord(BudsProtocol.GEAR_MANAGER_UUID)
            rfcommSocket.connect()

            socket = rfcommSocket
            outputStream = rfcommSocket.outputStream
            parser.reset()
            _isConnected.value = true

            val name = device.name ?: "Galaxy Buds4 Pro"
            _events.emit(ConnectionEvent.Connected(name, device.address))
            startReadLoop(rfcommSocket.inputStream)
            Result.success(Unit)
        } catch (e: Exception) {
            disconnectInternal(emitEvent = false)
            Result.failure(e)
        }
    }

    suspend fun send(rawFrame: ByteArray, msgId: Int): Boolean = withContext(Dispatchers.IO) {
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
                    val frames = parser.feed(readBuf, bytesRead)
                    for (frame in frames) {
                        _events.emit(ConnectionEvent.FrameReceived(frame))
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    disconnectInternal(emitEvent = true, reason = e.message)
                }
            }
        }
    }

    private suspend fun disconnectInternal(emitEvent: Boolean, reason: String? = null) {
        readJob?.cancel()
        readJob = null
        val wasConnected = _isConnected.value
        _isConnected.value = false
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
