package com.callguardai.client

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object Haptics {
    fun triggerScamAlert(context: Context, bypassCooldown: Boolean = false) {
        val vibrator = vibratorFor(context) ?: return
        if (!vibrator.hasVibrator()) {
            return
        }
        val timings = if (bypassCooldown) {
            longArrayOf(0L, 280L, 80L, 280L, 80L, 460L)
        } else {
            longArrayOf(0L, 180L, 90L, 180L, 90L, 340L)
        }
        val amplitudes = if (bypassCooldown) {
            intArrayOf(0, 255, 140, 255, 140, 255)
        } else {
            intArrayOf(0, 190, 120, 220, 120, 255)
        }
        val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
        vibrateSafely(vibrator, effect)
    }

    fun triggerCautionAlert(context: Context) {
        val vibrator = vibratorFor(context) ?: return
        if (!vibrator.hasVibrator()) {
            return
        }
        val effect = VibrationEffect.createOneShot(150L, VibrationEffect.DEFAULT_AMPLITUDE)
        vibrateSafely(vibrator, effect)
    }

    @Suppress("DEPRECATION")
    private fun vibratorFor(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun vibrateSafely(vibrator: Vibrator, effect: VibrationEffect) {
        try {
            vibrator.vibrate(effect)
        } catch (exception: SecurityException) {
            return
        } catch (exception: Exception) {
            return
        }
    }
}
