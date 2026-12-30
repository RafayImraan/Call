package com.callguardai.client

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Locale

object AlertDispatcher {
    private const val CHANNEL_ID = "callguard_alerts"
    private const val CHANNEL_NAME = "CallGuard alerts"

    fun dispatch(context: Context, event: AlertEvent) {
        val appContext = context.applicationContext
        // Wire encrypted storage directly on every alert
        SecureAuditDatabase.storeEncryptedIncident(appContext, event.callId, event.toJson().toString())

        if (event.vibrate || event.label == "SCAM") {
            CallGuardAnalyticsStore.incrementScamsBlocked(appContext)
            Haptics.triggerScamAlert(appContext, event.cooldownBypass)
            if (event.label == "SCAM") {
                UrduVoicePromptPlayer.playWarningPrompt(appContext)
                ScamOverlayManager.showWarning(appContext, event.label, event.snippet)
            }
        } else if (event.label == "CAUTION") {
            CallGuardAnalyticsStore.incrementCautionsFlagged(appContext)
            Haptics.triggerCautionAlert(appContext)
        }
        postNotification(appContext, event)
    }

    private fun postNotification(context: Context, event: AlertEvent) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(notificationManager)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("CallGuard alert: ${event.label}")
            .setContentText(notificationSnippet(event))
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBody(event)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        val notificationId = event.callId.hashCode() * 31 + event.seq
        try {
            notificationManager.notify(notificationId, notification)
        } catch (exception: SecurityException) {
            return
        }
    }

    private fun ensureChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        )
        channel.description = "High-priority scam and caution call alerts"
        notificationManager.createNotificationChannel(channel)
    }

    private fun notificationBody(event: AlertEvent): String {
        val reasonsText = event.reasons.joinToString(", ").ifBlank { "no reasons" }
        val scoreText = String.format(Locale.US, "%.3f", event.score)
        return listOf(
            "Label: ${event.label}",
            "Tier: ${event.tier}",
            "Score: $scoreText",
            "Reasons: $reasonsText",
            "Snippet: ${notificationSnippet(event)}"
        ).joinToString("\n")
    }

    private fun notificationSnippet(event: AlertEvent): String {
        return SensitiveTextRedactor.redact(event.snippet).take(240)
    }
}

class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val safeContext = context ?: return
        val rawAlert = intent?.getStringExtra(EXTRA_ALERT_JSON)
            ?: intent?.getStringExtra("raw_alert")
            ?: return
        val event = AlertParser.fromJson(rawAlert) ?: return
        AlertDispatcher.dispatch(safeContext, event)
    }

    companion object {
        const val ACTION_ALERT_EVENT = "com.callguardai.client.ALERT_EVENT"
        const val EXTRA_ALERT_JSON = "alert_json"
    }
}
