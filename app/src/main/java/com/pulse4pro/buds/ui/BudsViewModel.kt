package com.pulse4pro.buds.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulse4pro.buds.Pulse4ProApp
import com.pulse4pro.buds.audio.EqMath
import com.pulse4pro.buds.audio.TestTonePlayer
import com.pulse4pro.buds.model.BudsUiState
import com.pulse4pro.buds.model.ConnectionMode
import com.pulse4pro.buds.model.EqEngineMode
import com.pulse4pro.buds.model.EqPreset
import com.pulse4pro.buds.model.EqPresets
import com.pulse4pro.buds.model.FitStatus
import com.pulse4pro.buds.model.GestureAction
import com.pulse4pro.buds.model.HwEqPreset
import com.pulse4pro.buds.model.NoiseControlMode
import com.pulse4pro.buds.model.PacketLogEntry
import com.pulse4pro.buds.model.SceneProfile
import com.pulse4pro.buds.protocol.BudsProtocol
import com.pulse4pro.buds.protocol.BudsSppClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class BudsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as Pulse4ProApp
    private val sppClient = app.sppClient
    private val dspEngine = app.dspEngine
    private val prefs = app.prefs
    private val tonePlayer = TestTonePlayer()

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<BudsUiState> = _uiState.asStateFlow()

    private var fitJob: Job? = null

    init {
        observeSppEvents()
        syncDspEngine()
        refreshPairedDevices()
        logSystemPacket("SPP Ready · GEARMANAGER UUID 2e73a4ad...23f2")
    }

    private fun loadInitialState(): BudsUiState {
        val customPresets = prefs.loadCustomPresets()
        val savedMode = prefs.loadLastNoiseMode()
        val savedPresetId = prefs.loadActivePresetId() ?: EqPresets.ENDGAME.id
        val savedBands = prefs.loadActiveBands()?.takeIf { it.size == 9 } ?: EqPresets.ENDGAME.gainsDb
        val preamp = EqMath.computeAutoHeadroomDb(savedBands, 0.22f, true)

        return BudsUiState(
            connectionMode = ConnectionMode.DEMO_PREVIEW,
            noiseMode = savedMode,
            customPresets = customPresets,
            activeEqPresetId = savedPresetId,
            eqBandsDb = savedBands,
            preampDb = preamp,
            dspBackendLabel = dspEngine.backendLabel,
            dspActive = dspEngine.isActive,
            needsBluetoothPermission = !sppClient.hasConnectPermission()
        )
    }

    private fun observeSppEvents() {
        viewModelScope.launch {
            sppClient.events.collect { event ->
                when (event) {
                    is BudsSppClient.ConnectionEvent.Connected -> {
                        prefs.saveLastDeviceAddress(event.address)
                        _uiState.update {
                            it.copy(
                                connectionMode = if (event.isSmepOnly) ConnectionMode.LIVE_SMEP else ConnectionMode.LIVE_SPP,
                                deviceName = event.name,
                                deviceAddress = event.address,
                                statusBanner = if (event.isSmepOnly) {
                                    "Connected via SMEP read-only (${event.strategy})"
                                } else {
                                    "Connected via ${event.strategy}"
                                }
                            )
                        }
                        appendLog("SYS", "OK", "Connected via ${event.strategy}", event.address)
                    }

                    is BudsSppClient.ConnectionEvent.AudioOnlyConnected -> {
                        prefs.saveLastDeviceAddress(event.address)
                        _uiState.update {
                            it.copy(
                                connectionMode = ConnectionMode.AUDIO_ONLY,
                                deviceName = event.name,
                                deviceAddress = event.address,
                                leftBattery = event.batteryPercent ?: it.leftBattery,
                                rightBattery = event.batteryPercent ?: it.rightBattery,
                                statusBanner = "A2DP + 9-Band DSP active · Force-stop Galaxy Buds app to unlock direct SPP ANC"
                            )
                        }
                        appendLog("SYS", "A2DP", "Audio connected (SPP held by Samsung service)", event.reason)
                    }

                    is BudsSppClient.ConnectionEvent.Diagnostic -> {
                        appendLog("SYS", event.tag, event.message, event.detail)
                    }

                    is BudsSppClient.ConnectionEvent.Disconnected -> {
                        _uiState.update {
                            it.copy(
                                connectionMode = ConnectionMode.DEMO_PREVIEW,
                                statusBanner = event.reason ?: "Disconnected — switched to Studio Demo"
                            )
                        }
                        appendLog("SYS", "DISC", event.reason ?: "Link closed", "")
                    }

                    is BudsSppClient.ConnectionEvent.FrameSent -> {
                        appendLog(
                            direction = "TX",
                            msgIdHex = "0x%02X".format(event.msgId),
                            summary = frameSummary(event.msgId),
                            rawHex = BudsProtocol.toHex(event.rawBytes)
                        )
                    }

                    is BudsSppClient.ConnectionEvent.FrameReceived -> {
                        handleIncomingFrame(event.frame)
                    }
                }
            }
        }
    }

    private fun handleIncomingFrame(frame: BudsProtocol.SppFrame) {
        appendLog(
            direction = "RX",
            msgIdHex = "0x%02X".format(frame.msgId),
            summary = frameSummary(frame.msgId),
            rawHex = BudsProtocol.toHex(frame.rawBytes)
        )
        when (frame.msgId) {
            BudsProtocol.MSG_STATUS_UPDATED -> {
                BudsProtocol.parseStatusUpdated(frame.payload)?.let { status ->
                    _uiState.update {
                        it.copy(
                            leftBattery = status.leftBattery.takeIf { b -> b > 0 } ?: it.leftBattery,
                            rightBattery = status.rightBattery.takeIf { b -> b > 0 } ?: it.rightBattery,
                            caseBattery = status.caseBattery.takeIf { b -> b > 0 } ?: it.caseBattery,
                            leftPlacement = status.leftPlacement,
                            rightPlacement = status.rightPlacement,
                            leftCharging = status.leftCharging,
                            rightCharging = status.rightCharging,
                            caseCharging = status.caseCharging
                        )
                    }
                }
            }

            BudsProtocol.MSG_EXTENDED_STATUS_UPDATED -> {
                BudsProtocol.parseExtendedStatus(frame.payload)?.let { ext ->
                    _uiState.update {
                        it.copy(
                            leftBattery = ext.leftBattery ?: it.leftBattery,
                            rightBattery = ext.rightBattery ?: it.rightBattery,
                            caseBattery = ext.caseBattery ?: it.caseBattery,
                            leftPlacement = ext.leftPlacement,
                            rightPlacement = ext.rightPlacement,
                            activeHwPreset = ext.eqPreset ?: it.activeHwPreset,
                            noiseMode = ext.noiseMode ?: it.noiseMode,
                            ambientVolume = ext.ambientVolume ?: it.ambientVolume,
                            touchLocked = ext.touchLocked ?: it.touchLocked,
                            voiceDetectEnabled = ext.voiceDetect ?: it.voiceDetectEnabled,
                            extraHighAmbient = ext.extraHighAmbient ?: it.extraHighAmbient,
                            leftCharging = ext.leftCharging ?: it.leftCharging,
                            rightCharging = ext.rightCharging ?: it.rightCharging,
                            caseCharging = ext.caseCharging ?: it.caseCharging
                        )
                    }
                }
            }

            BudsProtocol.MSG_FIT_TEST_RESULT -> {
                BudsProtocol.parseFitTestResult(frame.payload)?.let { res ->
                    fitJob?.cancel()
                    _uiState.update {
                        it.copy(
                            fitTestRunning = false,
                            fitTestProgress = 1f,
                            leftFitStatus = res.left,
                            rightFitStatus = res.right
                        )
                    }
                }
            }
        }
    }

    fun onBluetoothPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(needsBluetoothPermission = !granted) }
        if (granted) {
            refreshPairedDevices()
        }
    }

    fun refreshPairedDevices() {
        val paired = sppClient.listPairedDevices()
        _uiState.update {
            it.copy(
                pairedDevices = paired,
                needsBluetoothPermission = !sppClient.hasConnectPermission()
            )
        }
    }

    fun connectToDevice(address: String, name: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionMode = ConnectionMode.CONNECTING,
                    deviceName = name,
                    deviceAddress = address,
                    statusBanner = "Opening RFCOMM channel to $name..."
                )
            }
            val result = sppClient.connect(address)
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.message ?: "Could not open SPP channel"
                _uiState.update {
                    it.copy(
                        connectionMode = ConnectionMode.DEMO_PREVIEW,
                        statusBanner = "Live SPP unavailable ($msg) · Demo active"
                    )
                }
                appendLog("SYS", "ERR", msg, address)
            }
        }
    }

    fun enableDemoMode() {
        sppClient.disconnect()
        _uiState.update {
            it.copy(
                connectionMode = ConnectionMode.DEMO_PREVIEW,
                deviceName = "Galaxy Buds4 Pro",
                deviceAddress = "SM-R640",
                statusBanner = "Studio Demo Mode active"
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    // ---- Noise control & audio features ----

    fun setNoiseMode(mode: NoiseControlMode) {
        prefs.saveLastNoiseMode(mode)
        _uiState.update { it.copy(noiseMode = mode) }
        sendCommand(BudsProtocol.buildNoiseControl(mode), BudsProtocol.MSG_NOISE_CONTROLS)
    }

    fun setAncStrength(level: Int) {
        val clamped = level.coerceIn(0, 4)
        _uiState.update { it.copy(ancStrength = clamped) }
        // Buds4 Pro shares noise control mode + ambient level frames
        appendLog("SYS", "ANC", "ANC strength set to ${clamped + 1}/5", "")
    }

    fun setAmbientVolume(level: Int) {
        val clamped = level.coerceIn(0, 4)
        _uiState.update { it.copy(ambientVolume = clamped) }
        sendCommand(BudsProtocol.buildAmbientVolume(clamped), BudsProtocol.MSG_AMBIENT_VOLUME)
    }

    fun setExtraHighAmbient(enabled: Boolean) {
        _uiState.update { it.copy(extraHighAmbient = enabled) }
        sendCommand(BudsProtocol.buildExtraHighAmbient(enabled), BudsProtocol.MSG_EXTRA_HIGH_AMBIENT)
    }

    fun setVoiceDetect(enabled: Boolean) {
        _uiState.update { it.copy(voiceDetectEnabled = enabled) }
        sendCommand(BudsProtocol.buildDetectConversations(enabled), BudsProtocol.MSG_DETECT_CONVERSATIONS)
    }

    fun setVoiceDetectTimeout(seconds: Int) {
        _uiState.update { it.copy(voiceDetectTimeoutSec = seconds) }
        sendCommand(
            BudsProtocol.buildDetectConversationsDuration(seconds),
            BudsProtocol.MSG_DETECT_CONVERSATIONS_DURATION
        )
    }

    fun setSirenDetect(enabled: Boolean) {
        _uiState.update { it.copy(sirenDetectEnabled = enabled) }
    }

    fun setNoiseControlOneEar(enabled: Boolean) {
        _uiState.update { it.copy(noiseControlOneEar = enabled) }
        sendCommand(BudsProtocol.buildNoiseControlOneEar(enabled), BudsProtocol.MSG_NOISE_CONTROL_ONE_EAR)
    }

    fun setSpatialAudio(enabled: Boolean) {
        _uiState.update {
            it.copy(
                spatialAudioEnabled = enabled,
                headTrackingEnabled = if (!enabled) false else it.headTrackingEnabled
            )
        }
    }

    fun setHeadTracking(enabled: Boolean) {
        _uiState.update {
            it.copy(
                headTrackingEnabled = enabled,
                spatialAudioEnabled = if (enabled) true else it.spatialAudioEnabled
            )
        }
    }

    fun setSideTone(enabled: Boolean) {
        _uiState.update { it.copy(sideToneEnabled = enabled) }
        sendCommand(BudsProtocol.buildAmbientDuringCall(enabled), BudsProtocol.MSG_AMBIENT_DURING_CALL)
    }

    // ---- Gestures & controls ----

    fun setTouchLocked(locked: Boolean) {
        _uiState.update { it.copy(touchLocked = locked) }
        sendCommand(BudsProtocol.buildTouchLock(locked), BudsProtocol.MSG_LOCK_TOUCHPAD)
    }

    fun setBladeSwipeVolume(enabled: Boolean) {
        _uiState.update { it.copy(bladeSwipeVolume = enabled) }
    }

    fun setHeadGestures(enabled: Boolean) {
        _uiState.update { it.copy(headGesturesEnabled = enabled) }
    }

    fun setHoldActions(left: GestureAction, right: GestureAction) {
        _uiState.update { it.copy(leftHoldAction = left, rightHoldAction = right) }
        sendCommand(BudsProtocol.buildTouchHoldAction(left, right), BudsProtocol.MSG_SET_TOUCHPAD_OPTION)
    }

    fun toggleCycleMode(mode: NoiseControlMode) {
        _uiState.update { state ->
            when (mode) {
                NoiseControlMode.ANC -> state.copy(cycleAnc = !state.cycleAnc)
                NoiseControlMode.AMBIENT -> state.copy(cycleAmbient = !state.cycleAmbient)
                NoiseControlMode.ADAPTIVE -> state.copy(cycleAdaptive = !state.cycleAdaptive)
                NoiseControlMode.OFF -> state.copy(cycleOff = !state.cycleOff)
            }
        }
    }

    // ---- Equalizer ----

    fun setEqEngineMode(mode: EqEngineMode) {
        _uiState.update { it.copy(eqEngineMode = mode) }
        if (mode == EqEngineMode.BUDS_HARDWARE) {
            // Keep phone-side DSP flat to avoid double-stacking EQ curves
            dspEngine.applySettings(
                bandsDb = EqPresets.FLAT.gainsDb,
                bypassed = true,
                autoHeadroomEnabled = false,
                bassBoostAmount = 0f,
                spatialWidthAmount = 0f,
                stereoBalance = _uiState.value.stereoBalance
            )
            sendCommand(BudsProtocol.buildEqualizer(_uiState.value.activeHwPreset), BudsProtocol.MSG_EQUALIZER)
        } else {
            syncDspEngine()
        }
    }

    fun selectHwPreset(preset: HwEqPreset) {
        _uiState.update { it.copy(activeHwPreset = preset) }
        sendCommand(BudsProtocol.buildEqualizer(preset), BudsProtocol.MSG_EQUALIZER)
    }

    fun selectEqPreset(preset: EqPreset) {
        val gains = preset.gainsDb.take(9).let {
            if (it.size == 9) it else EqPresets.FLAT.gainsDb
        }
        val preamp = EqMath.computeAutoHeadroomDb(
            gains,
            _uiState.value.bassBoostAmount,
            _uiState.value.autoHeadroomEnabled
        )
        _uiState.update {
            it.copy(
                activeEqPresetId = preset.id,
                eqBandsDb = gains,
                preampDb = preamp,
                eqBypassed = false
            )
        }
        prefs.saveActiveEq(preset.id, gains)
        syncDspEngine()
    }

    fun setEqBand(index: Int, gainDb: Float) {
        if (index !in 0..8) return
        val clamped = EqMath.clampGain(gainDb)
        val updated = _uiState.value.eqBandsDb.toMutableList().apply { this[index] = clamped }
        val preamp = EqMath.computeAutoHeadroomDb(
            updated,
            _uiState.value.bassBoostAmount,
            _uiState.value.autoHeadroomEnabled
        )
        _uiState.update {
            it.copy(
                activeEqPresetId = "custom",
                eqBandsDb = updated,
                preampDb = preamp,
                eqBypassed = false
            )
        }
        prefs.saveActiveEq("custom", updated)
        syncDspEngine()
    }

    fun saveCustomPreset(name: String) {
        val trimmed = name.trim().ifEmpty { "Custom ${_uiState.value.customPresets.size + 1}" }
        val preset = EqPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            tag = "Saved",
            gainsDb = _uiState.value.eqBandsDb,
            isCustom = true
        )
        val list = (_uiState.value.customPresets + preset).takeLast(12)
        prefs.saveCustomPresets(list)
        prefs.saveActiveEq(preset.id, preset.gainsDb)
        _uiState.update { it.copy(customPresets = list, activeEqPresetId = preset.id) }
    }

    fun deleteCustomPreset(id: String) {
        val list = _uiState.value.customPresets.filterNot { it.id == id }
        prefs.saveCustomPresets(list)
        _uiState.update {
            it.copy(
                customPresets = list,
                activeEqPresetId = if (it.activeEqPresetId == id) "custom" else it.activeEqPresetId
            )
        }
    }

    fun setEqBypassed(bypassed: Boolean) {
        _uiState.update { it.copy(eqBypassed = bypassed) }
        syncDspEngine()
    }

    fun setAutoHeadroom(enabled: Boolean) {
        val preamp = EqMath.computeAutoHeadroomDb(
            _uiState.value.eqBandsDb,
            _uiState.value.bassBoostAmount,
            enabled
        )
        _uiState.update { it.copy(autoHeadroomEnabled = enabled, preampDb = preamp) }
        syncDspEngine()
    }

    fun setBassBoost(amount: Float) {
        val clamped = amount.coerceIn(0f, 1f)
        val preamp = EqMath.computeAutoHeadroomDb(
            _uiState.value.eqBandsDb,
            clamped,
            _uiState.value.autoHeadroomEnabled
        )
        _uiState.update { it.copy(bassBoostAmount = clamped, preampDb = preamp) }
        syncDspEngine()
    }

    fun setSpatialWidth(amount: Float) {
        _uiState.update { it.copy(spatialWidthAmount = amount.coerceIn(0f, 1f)) }
        syncDspEngine()
    }

    fun setStereoBalance(balance: Float) {
        val clamped = balance.coerceIn(-1f, 1f)
        _uiState.update { it.copy(stereoBalance = clamped) }
        syncDspEngine()
        sendCommand(BudsProtocol.buildSoundBalance(clamped), BudsProtocol.MSG_SOUND_BALANCE)
    }

    fun resetEqFlat() {
        selectEqPreset(EqPresets.FLAT)
        _uiState.update {
            it.copy(
                bassBoostAmount = 0f,
                spatialWidthAmount = 0f,
                preampDb = 0f
            )
        }
        syncDspEngine()
    }

    // ---- Fit test, Find My Buds, Hearing test, Scenes ----

    fun runFitTest() {
        if (_uiState.value.fitTestRunning) return
        sendCommand(BudsProtocol.buildFitTest(true), BudsProtocol.MSG_FIT_TEST)
        fitJob?.cancel()
        fitJob = viewModelScope.launch {
            _uiState.update { it.copy(fitTestRunning = true, fitTestProgress = 0f) }
            val steps = 28
            for (i in 1..steps) {
                delay(110)
                _uiState.update { it.copy(fitTestProgress = i.toFloat() / steps) }
            }
            if (_uiState.value.connectionMode != ConnectionMode.LIVE_SPP) {
                _uiState.update {
                    it.copy(
                        fitTestRunning = false,
                        fitTestProgress = 1f,
                        leftFitStatus = FitStatus.GOOD,
                        rightFitStatus = FitStatus.GOOD
                    )
                }
            } else {
                _uiState.update { it.copy(fitTestRunning = false) }
            }
        }
    }

    fun toggleFindMyBuds() {
        val next = !_uiState.value.findMyBudsActive
        _uiState.update {
            it.copy(
                findMyBudsActive = next,
                findMuteLeft = if (!next) false else it.findMuteLeft,
                findMuteRight = if (!next) false else it.findMuteRight
            )
        }
        sendCommand(
            BudsProtocol.buildFindMyEarbuds(next),
            if (next) BudsProtocol.MSG_FIND_MY_EARBUDS_START else BudsProtocol.MSG_FIND_MY_EARBUDS_STOP
        )
    }

    fun toggleFindMuteLeft() {
        val nextLeft = !_uiState.value.findMuteLeft
        _uiState.update { it.copy(findMuteLeft = nextLeft) }
        sendCommand(
            BudsProtocol.buildMuteEarbud(nextLeft, _uiState.value.findMuteRight),
            BudsProtocol.MSG_MUTE_EARBUD
        )
    }

    fun toggleFindMuteRight() {
        val nextRight = !_uiState.value.findMuteRight
        _uiState.update { it.copy(findMuteRight = nextRight) }
        sendCommand(
            BudsProtocol.buildMuteEarbud(_uiState.value.findMuteLeft, nextRight),
            BudsProtocol.MSG_MUTE_EARBUD
        )
    }

    fun selectHearingEar(ear: String) {
        _uiState.update { it.copy(hearingTestEar = ear) }
    }

    fun selectHearingFreq(freqHz: Int) {
        _uiState.update { it.copy(hearingTestFreqHz = freqHz) }
    }

    fun toggleHearingTestTone() {
        if (_uiState.value.hearingTestPlaying) {
            tonePlayer.stop()
            _uiState.update { it.copy(hearingTestPlaying = false) }
        } else {
            val state = _uiState.value
            _uiState.update { it.copy(hearingTestPlaying = true) }
            tonePlayer.playTone(
                scope = viewModelScope,
                frequencyHz = state.hearingTestFreqHz,
                ear = state.hearingTestEar,
                durationMs = 2400L,
                onFinished = { _uiState.update { it.copy(hearingTestPlaying = false) } }
            )
        }
    }

    fun applySceneProfile(scene: SceneProfile) {
        _uiState.update {
            it.copy(
                activeSceneId = scene.id,
                noiseMode = scene.noiseMode,
                ancStrength = scene.ancStrength,
                ambientVolume = scene.ambientVolume,
                spatialAudioEnabled = scene.spatialAudio,
                voiceDetectEnabled = scene.voiceDetect,
                statusBanner = "Applied ${scene.name} profile"
            )
        }
        prefs.saveLastNoiseMode(scene.noiseMode)
        sendCommand(BudsProtocol.buildNoiseControl(scene.noiseMode), BudsProtocol.MSG_NOISE_CONTROLS)
        EqPresets.BUILT_IN.firstOrNull { it.id == scene.eqPresetId }?.let { selectEqPreset(it) }
    }

    fun clearPacketLog() {
        _uiState.update { it.copy(packetLog = emptyList()) }
    }

    private fun syncDspEngine() {
        val s = _uiState.value
        if (s.eqEngineMode == EqEngineMode.BUDS_HARDWARE) return
        dspEngine.applySettings(
            bandsDb = s.eqBandsDb,
            bypassed = s.eqBypassed,
            autoHeadroomEnabled = s.autoHeadroomEnabled,
            bassBoostAmount = s.bassBoostAmount,
            spatialWidthAmount = s.spatialWidthAmount,
            stereoBalance = s.stereoBalance
        )
    }

    private fun sendCommand(frame: ByteArray, msgId: Int) {
        if (_uiState.value.connectionMode == ConnectionMode.LIVE_SPP) {
            viewModelScope.launch {
                sppClient.send(frame, msgId)
            }
        } else {
            appendLog(
                direction = "TX",
                msgIdHex = "0x%02X".format(msgId),
                summary = "${frameSummary(msgId)} (demo)",
                rawHex = BudsProtocol.toHex(frame)
            )
        }
    }

    private fun logSystemPacket(message: String) {
        appendLog("SYS", "INIT", message, "")
    }

    private fun appendLog(direction: String, msgIdHex: String, summary: String, rawHex: String) {
        val entry = PacketLogEntry(
            timestampMs = System.currentTimeMillis(),
            direction = direction,
            msgIdHex = msgIdHex,
            summary = summary,
            rawHex = rawHex
        )
        _uiState.update { state ->
            state.copy(packetLog = (listOf(entry) + state.packetLog).take(30))
        }
    }

    private fun frameSummary(msgId: Int): String = when (msgId) {
        BudsProtocol.MSG_STATUS_UPDATED -> "STATUS_UPDATED"
        BudsProtocol.MSG_EXTENDED_STATUS_UPDATED -> "EXTENDED_STATUS_UPDATED"
        BudsProtocol.MSG_NOISE_CONTROLS -> "SET_NOISE_CONTROL"
        BudsProtocol.MSG_AMBIENT_VOLUME -> "AMBIENT_VOLUME"
        BudsProtocol.MSG_EXTRA_HIGH_AMBIENT -> "EXTRA_HIGH_AMBIENT"
        BudsProtocol.MSG_EQUALIZER -> "SET_EQUALIZER"
        BudsProtocol.MSG_MANAGER_INFO -> "MANAGER_INFO"
        BudsProtocol.MSG_SOUND_BALANCE -> "SOUND_BALANCE"
        BudsProtocol.MSG_DETECT_CONVERSATIONS -> "VOICE_DETECT"
        BudsProtocol.MSG_DETECT_CONVERSATIONS_DURATION -> "VOICE_DETECT_TIMER"
        BudsProtocol.MSG_LOCK_TOUCHPAD -> "LOCK_TOUCHPAD"
        BudsProtocol.MSG_SET_TOUCHPAD_OPTION -> "HOLD_ACTION"
        BudsProtocol.MSG_AMBIENT_DURING_CALL -> "AMBIENT_IN_CALL"
        BudsProtocol.MSG_NOISE_CONTROL_ONE_EAR -> "ONE_EAR_ANC"
        BudsProtocol.MSG_FIND_MY_EARBUDS_START -> "FIND_BUDS_START"
        BudsProtocol.MSG_FIND_MY_EARBUDS_STOP -> "FIND_BUDS_STOP"
        BudsProtocol.MSG_MUTE_EARBUD -> "MUTE_EARBUD"
        BudsProtocol.MSG_FIT_TEST -> "FIT_TEST_CMD"
        BudsProtocol.MSG_FIT_TEST_RESULT -> "FIT_TEST_RESULT"
        else -> "SPP_FRAME"
    }

    override fun onCleared() {
        tonePlayer.stop()
        fitJob?.cancel()
        super.onCleared()
    }
}
