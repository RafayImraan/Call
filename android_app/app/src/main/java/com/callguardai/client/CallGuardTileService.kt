package com.callguardai.client

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat

class CallGuardTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val isListening = LiveGuardService.latestState == LiveGuardState.LISTENING ||
            LiveGuardService.latestState == LiveGuardState.ALERT
        if (isListening) {
            stopService(Intent(this, LiveGuardService::class.java))
        } else {
            try {
                ContextCompat.startForegroundService(
                    this,
                    LiveGuardService.createStartIntent(
                        context = this,
                        callId = "qs-tile-call",
                        languageTag = "",
                        backendUrl = "",
                        apiKey = "",
                    ),
                )
            } catch (_: Exception) {
            }
        }
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val isListening = LiveGuardService.latestState == LiveGuardState.LISTENING ||
            LiveGuardService.latestState == LiveGuardState.ALERT
        tile.state = if (isListening) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "CallGuard"
        tile.updateTile()
    }
}
