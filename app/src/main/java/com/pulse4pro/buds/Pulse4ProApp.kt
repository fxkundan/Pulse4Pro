package com.pulse4pro.buds

import android.app.Application
import com.pulse4pro.buds.audio.AudioDspEngine
import com.pulse4pro.buds.data.PreferencesRepository
import com.pulse4pro.buds.model.NoiseControlMode
import com.pulse4pro.buds.protocol.BudsProtocol
import com.pulse4pro.buds.protocol.BudsSppClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class Pulse4ProApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var prefs: PreferencesRepository
        private set

    lateinit var sppClient: BudsSppClient
        private set

    lateinit var dspEngine: AudioDspEngine
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = PreferencesRepository(this)
        sppClient = BudsSppClient(this)
        dspEngine = AudioDspEngine()
        dspEngine.initialize(audioSessionId = 0)
    }

    fun requestNoiseModeFromTile(mode: NoiseControlMode) {
        appScope.launch {
            val frame = BudsProtocol.buildNoiseControl(mode)
            sppClient.send(frame, BudsProtocol.MSG_NOISE_CONTROLS)
        }
    }
}
