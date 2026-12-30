package com.callguardai.client

import android.content.Context
import android.media.MediaPlayer
import android.provider.Settings

object UrduVoicePromptPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun playWarningPrompt(context: Context) {
        stop()
        try {
            val player = MediaPlayer.create(
                context.applicationContext,
                Settings.System.DEFAULT_NOTIFICATION_URI,
            )
            player?.start()
            player?.setOnCompletionListener {
                it.release()
            }
            mediaPlayer = player
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
