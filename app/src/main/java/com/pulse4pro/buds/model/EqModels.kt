package com.pulse4pro.buds.model

data class EqPreset(
    val id: String,
    val name: String,
    val tag: String,
    val gainsDb: List<Float>,
    val isCustom: Boolean = false
)

object EqPresets {
    /**
     * Exact 9-band center frequencies matching Samsung Galaxy Buds4 Pro's 9-band EQ layout.
     */
    val BAND_FREQUENCIES_HZ = listOf(63, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    val BAND_LABELS = listOf("63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f

    val FLAT = EqPreset(
        id = "flat",
        name = "Flat",
        tag = "Reference",
        gainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    )

    val ENDGAME = EqPreset(
        id = "endgame",
        name = "Buds4 Endgame",
        tag = "Signature",
        gainsDb = listOf(3.5f, 2.5f, -0.5f, -1.0f, 0.5f, 2.0f, 3.0f, 2.5f, 1.5f)
    )

    val HARMAN = EqPreset(
        id = "harman",
        name = "Harman 2026",
        tag = "Neutral",
        gainsDb = listOf(2.5f, 1.5f, 0.0f, -0.5f, 0.0f, 1.5f, 2.5f, 1.0f, 0.5f)
    )

    val SUB_BASS = EqPreset(
        id = "sub_bass",
        name = "Sub-Bass Punch",
        tag = "Bass",
        gainsDb = listOf(6.5f, 5.0f, 2.5f, -1.0f, -0.5f, 0.5f, 1.5f, 2.0f, 1.0f)
    )

    val VOCAL_CLARITY = EqPreset(
        id = "vocal",
        name = "Vocal Clarity",
        tag = "Speech",
        gainsDb = listOf(-2.0f, -1.5f, -0.5f, 1.5f, 3.5f, 4.0f, 2.5f, 1.0f, 0.0f)
    )

    val ACOUSTIC = EqPreset(
        id = "acoustic",
        name = "Acoustic Warmth",
        tag = "Studio",
        gainsDb = listOf(1.5f, 2.5f, 2.0f, 1.0f, 0.0f, 1.0f, 1.5f, 0.5f, -0.5f)
    )

    val LOFI = EqPreset(
        id = "lofi",
        name = "Midnight Lo-Fi",
        tag = "Chill",
        gainsDb = listOf(4.0f, 3.5f, 1.5f, 0.0f, -1.0f, -1.5f, -2.5f, -3.5f, -4.0f)
    )

    val GAMING = EqPreset(
        id = "gaming",
        name = "Footsteps",
        tag = "Gaming",
        gainsDb = listOf(-2.5f, -1.5f, 0.0f, 1.0f, 2.5f, 4.5f, 5.0f, 3.5f, 1.0f)
    )

    val BUILT_IN = listOf(
        ENDGAME,
        HARMAN,
        SUB_BASS,
        VOCAL_CLARITY,
        ACOUSTIC,
        LOFI,
        GAMING,
        FLAT
    )

    val DEFAULT_SCENES = listOf(
        SceneProfile(
            id = "commute",
            name = "Commute",
            subtitle = "Max ANC · Sub-Bass Punch",
            noiseMode = NoiseControlMode.ANC,
            ancStrength = 4,
            ambientVolume = 1,
            eqPresetId = "sub_bass",
            spatialAudio = false,
            voiceDetect = true
        ),
        SceneProfile(
            id = "focus",
            name = "Deep Focus",
            subtitle = "Adaptive ANC · Buds4 Endgame",
            noiseMode = NoiseControlMode.ADAPTIVE,
            ancStrength = 3,
            ambientVolume = 2,
            eqPresetId = "endgame",
            spatialAudio = true,
            voiceDetect = true
        ),
        SceneProfile(
            id = "gym",
            name = "Gym Energy",
            subtitle = "ANC 2 · Sub-Bass Punch",
            noiseMode = NoiseControlMode.ANC,
            ancStrength = 2,
            ambientVolume = 2,
            eqPresetId = "sub_bass",
            spatialAudio = false,
            voiceDetect = false
        ),
        SceneProfile(
            id = "cinema",
            name = "Cinema 360",
            subtitle = "ANC 3 · Harman + Head Tracking",
            noiseMode = NoiseControlMode.ANC,
            ancStrength = 3,
            ambientVolume = 2,
            eqPresetId = "harman",
            spatialAudio = true,
            voiceDetect = false
        ),
        SceneProfile(
            id = "night",
            name = "Midnight Chill",
            subtitle = "Ambient 1 · Midnight Lo-Fi",
            noiseMode = NoiseControlMode.AMBIENT,
            ancStrength = 1,
            ambientVolume = 1,
            eqPresetId = "lofi",
            spatialAudio = true,
            voiceDetect = true
        )
    )
}
