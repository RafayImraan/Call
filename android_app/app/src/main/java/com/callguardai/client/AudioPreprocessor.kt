package com.callguardai.client

import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor

object AudioPreprocessor {
    fun applyAudioEffects(audioSessionId: Int): Boolean {
        var applied = false
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                val aec = AcousticEchoCanceler.create(audioSessionId)
                aec?.enabled = true
                applied = true
            }
            if (NoiseSuppressor.isAvailable()) {
                val ns = NoiseSuppressor.create(audioSessionId)
                ns?.enabled = true
                applied = true
            }
        } catch (_: Exception) {
        }
        return applied
    }
}
