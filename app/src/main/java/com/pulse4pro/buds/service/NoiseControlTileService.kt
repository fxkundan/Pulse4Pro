package com.pulse4pro.buds.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.pulse4pro.buds.Pulse4ProApp
import com.pulse4pro.buds.model.NoiseControlMode

/**
 * Android Quick Settings tile letting the user cycle ANC -> Adaptive -> Ambient -> Off
 * right from the notification shade.
 */
class NoiseControlTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as Pulse4ProApp
        val current = app.prefs.loadLastNoiseMode()
        val next = when (current) {
            NoiseControlMode.OFF -> NoiseControlMode.ANC
            NoiseControlMode.ANC -> NoiseControlMode.ADAPTIVE
            NoiseControlMode.ADAPTIVE -> NoiseControlMode.AMBIENT
            NoiseControlMode.AMBIENT -> NoiseControlMode.OFF
        }
        app.prefs.saveLastNoiseMode(next)
        if (app.sppClient.isConnected.value) {
            app.requestNoiseModeFromTile(next)
        }
        refreshTile(next)
    }

    private fun refreshTile(modeOverride: NoiseControlMode? = null) {
        val tile = qsTile ?: return
        val app = applicationContext as Pulse4ProApp
        val mode = modeOverride ?: app.prefs.loadLastNoiseMode()
        tile.label = mode.shortLabel
        tile.subtitle = if (app.sppClient.isConnected.value) "Buds4 Pro" else "Saved mode"
        tile.state = if (mode == NoiseControlMode.OFF) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.updateTile()
    }
}
