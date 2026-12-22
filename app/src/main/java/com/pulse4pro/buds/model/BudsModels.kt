package com.pulse4pro.buds.model

enum class ConnectionMode {
    DISCONNECTED,
    CONNECTING,
    LIVE_SPP,
    LIVE_SMEP,
    AUDIO_ONLY,
    DEMO_PREVIEW
}

enum class NoiseControlMode(val wireValue: Int, val label: String, val shortLabel: String) {
    OFF(0, "Off", "Off"),
    ANC(1, "Noise Cancelling", "ANC"),
    AMBIENT(2, "Ambient Sound", "Ambient"),
    ADAPTIVE(3, "Adaptive ANC 2.0", "Adaptive");

    companion object {
        fun fromWire(value: Int): NoiseControlMode = entries.firstOrNull { it.wireValue == value } ?: OFF
    }
}

enum class EarPlacement(val wireValue: Int, val label: String) {
    UNKNOWN(0, "Unknown"),
    IN_EAR(1, "In ear"),
    OUT(2, "Out"),
    IN_CASE_OPEN(3, "In case"),
    IN_CASE_CLOSED(4, "Case closed");

    companion object {
        fun fromWire(value: Int): EarPlacement = entries.firstOrNull { it.wireValue == value } ?: UNKNOWN
    }
}

enum class GestureAction(val wireValue: Int, val label: String) {
    NONE(0, "None"),
    VOICE_ASSISTANT(1, "Voice Assistant"),
    VOLUME(2, "Volume Control"),
    NOISE_CONTROL(3, "Switch Noise Control"),
    SPOTIFY_PLAY(4, "Spotify Tap"),
    PLAY_PAUSE(5, "Play / Pause"),
    NEXT_TRACK(6, "Next Track"),
    PREV_TRACK(7, "Previous Track");

    companion object {
        fun fromWire(value: Int): GestureAction = entries.firstOrNull { it.wireValue == value } ?: NOISE_CONTROL
    }
}

enum class FitStatus(val wireValue: Int, val label: String) {
    NOT_TESTED(-1, "Not tested"),
    LOOSE(0, "Adjust fit"),
    GOOD(1, "Good seal"),
    FAILED(2, "Retry test");

    companion object {
        fun fromWire(value: Int): FitStatus = entries.firstOrNull { it.wireValue == value } ?: FAILED
    }
}

enum class EqEngineMode(val label: String) {
    STUDIO_DSP("9-Band Studio DSP"),
    BUDS_HARDWARE("Buds HW Preset")
}

enum class HwEqPreset(val wireValue: Int, val label: String, val subtitle: String) {
    BALANCED(0, "Balanced", "Default tuning"),
    BASS_BOOST(1, "Bass Boost", "Low-end lift"),
    SOFT(2, "Soft", "Gentle highs"),
    DYNAMIC(3, "Dynamic", "Punchy V-shape"),
    CLEAR(4, "Clear", "Vocal forward"),
    TREBLE_BOOST(5, "Treble Boost", "Extra sparkle");

    companion object {
        fun fromWire(value: Int): HwEqPreset = entries.firstOrNull { it.wireValue == value } ?: BALANCED
    }
}

data class PacketLogEntry(
    val timestampMs: Long,
    val direction: String, // "TX" or "RX" or "SYS"
    val msgIdHex: String,
    val summary: String,
    val rawHex: String
)

data class PairedBudsDevice(
    val name: String,
    val address: String,
    val isLikelyBuds4Pro: Boolean,
    val isConnected: Boolean = false,
    val batteryPercent: Int? = null
)

data class SceneProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val noiseMode: NoiseControlMode,
    val ancStrength: Int,
    val ambientVolume: Int,
    val eqPresetId: String,
    val spatialAudio: Boolean,
    val voiceDetect: Boolean
)

data class BudsUiState(
    val connectionMode: ConnectionMode = ConnectionMode.DEMO_PREVIEW,
    val deviceName: String = "Galaxy Buds4 Pro",
    val deviceAddress: String = "SM-R640",
    val firmwareVersion: String = "R640XXU0AZB4",
    val codecLabel: String = "SSC-UHQ",
    val sampleRateLabel: String = "24-bit / 96 kHz",
    val pairedDevices: List<PairedBudsDevice> = emptyList(),
    val needsBluetoothPermission: Boolean = false,
    val statusBanner: String? = null,

    // Battery & placement
    val leftBattery: Int = 88,
    val rightBattery: Int = 84,
    val caseBattery: Int = 72,
    val leftCharging: Boolean = false,
    val rightCharging: Boolean = false,
    val caseCharging: Boolean = true,
    val leftPlacement: EarPlacement = EarPlacement.IN_EAR,
    val rightPlacement: EarPlacement = EarPlacement.IN_EAR,

    // Noise control & audio features
    val noiseMode: NoiseControlMode = NoiseControlMode.ADAPTIVE,
    val ancStrength: Int = 3, // 0..4 (Buds4 Pro expanded strength)
    val ambientVolume: Int = 2, // 0..4
    val extraHighAmbient: Boolean = false,
    val voiceDetectEnabled: Boolean = true,
    val voiceDetectTimeoutSec: Int = 10, // 5, 10, 15
    val sirenDetectEnabled: Boolean = true,
    val noiseControlOneEar: Boolean = false,
    val spatialAudioEnabled: Boolean = true,
    val headTrackingEnabled: Boolean = true,
    val sideToneEnabled: Boolean = false,

    // Controls & gestures
    val touchLocked: Boolean = false,
    val bladeSwipeVolume: Boolean = true,
    val headGesturesEnabled: Boolean = true,
    val leftHoldAction: GestureAction = GestureAction.NOISE_CONTROL,
    val rightHoldAction: GestureAction = GestureAction.VOICE_ASSISTANT,
    val cycleAnc: Boolean = true,
    val cycleAmbient: Boolean = true,
    val cycleAdaptive: Boolean = true,
    val cycleOff: Boolean = false,

    // EQ state
    val eqEngineMode: EqEngineMode = EqEngineMode.STUDIO_DSP,
    val activeHwPreset: HwEqPreset = HwEqPreset.BALANCED,
    val activeEqPresetId: String = "endgame",
    val eqBandsDb: List<Float> = EqPresets.ENDGAME.gainsDb,
    val customPresets: List<EqPreset> = emptyList(),
    val eqBypassed: Boolean = false,
    val autoHeadroomEnabled: Boolean = true,
    val bassBoostAmount: Float = 0.22f, // 0..1
    val spatialWidthAmount: Float = 0.35f, // 0..1
    val stereoBalance: Float = 0f, // -1 (L) .. +1 (R)
    val preampDb: Float = -3.5f,
    val dspBackendLabel: String = "DynamicsProcessing 9-Band",
    val dspActive: Boolean = false,

    // Fit Test & Find My Buds
    val fitTestRunning: Boolean = false,
    val fitTestProgress: Float = 0f,
    val leftFitStatus: FitStatus = FitStatus.GOOD,
    val rightFitStatus: FitStatus = FitStatus.GOOD,
    val findMyBudsActive: Boolean = false,
    val findMuteLeft: Boolean = false,
    val findMuteRight: Boolean = false,

    // Hearing balance check
    val hearingTestEar: String = "L",
    val hearingTestFreqHz: Int = 1000,
    val hearingTestPlaying: Boolean = false,
    val activeSceneId: String = "focus",

    // Diagnostics log
    val packetLog: List<PacketLogEntry> = emptyList()
)
