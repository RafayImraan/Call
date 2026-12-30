package com.callguardai.client

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

class CallStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val safeContext = context?.applicationContext ?: return
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            return
        }
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state == TelephonyManager.EXTRA_STATE_OFFHOOK) {
            // Call is active (Offhook) - Auto-arm CallGuard Live Guard if permissions are granted
            CallGuardAnalyticsStore.incrementMonitoredCalls(safeContext)
            try {
                ContextCompat.startForegroundService(
                    safeContext,
                    LiveGuardService.createStartIntent(
                        context = safeContext,
                        callId = "auto-call-${System.currentTimeMillis() / 1000L}",
                        languageTag = "",
                        backendUrl = "",
                        apiKey = "",
                    ),
                )
            } catch (_: Exception) {
                // Foreground service start restriction in background; notification prompt handled via AlertDispatcher
            }
        }
    }
}
