package com.callguardai.client

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

object SensitiveTextRedactor {
    private val cnicPattern = Regex("\\b\\d{5}-?\\d{7}-?\\d\\b")
    private val ibanPattern = Regex(
        "\\bPK\\d{2}(?:[\\s-]?\\d{4}){3,5}(?:[\\s-]?\\d{1,4})?\\b",
        RegexOption.IGNORE_CASE,
    )
    private val mobilePattern = Regex(
        "(?:\\+92[\\s-]?3\\d{2}[\\s-]?(?:\\d{7}|\\d{3}[\\s-]?\\d{4})" +
            "|\\b03\\d{2}[\\s-]?(?:\\d{7}|\\d{3}[\\s-]?\\d{4}))\\b",
    )
    private val cardPattern = Regex("\\b\\d(?:[ -]?\\d){12,18}\\b")
    private val codePattern = Regex(
        "\\b(otp|oh tee pee|o t p|one time password|verification code|secret code" +
            "|pin|mpin|cvv|passcode|password|code)\\b([^0-9]{0,20}?)(\\d{4,8})\\b",
        RegexOption.IGNORE_CASE,
    )
    private val accountPattern = Regex(
        "\\b(account|card|number|cell|mobile|phone)\\b([^0-9]{0,20}?)(\\d[\\d\\s-]{5,}\\d)\\b",
        RegexOption.IGNORE_CASE,
    )

    fun redact(text: String): String {
        if (text.isBlank()) {
            return text
        }
        var redacted = cnicPattern.replace(text, "[REDACTED]")
        redacted = ibanPattern.replace(redacted, "[REDACTED]")
        redacted = mobilePattern.replace(redacted, "[REDACTED]")
        redacted = cardPattern.replace(redacted, "[REDACTED]")
        redacted = codePattern.replace(redacted) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED]"
        }
        redacted = accountPattern.replace(redacted) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED]"
        }
        return redacted
    }
}

class NotificationGuardService : NotificationListenerService() {
    private val monitoredPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.google.android.dialer",
        "com.android.dialer",
    )
    private val monitoredPackageMarkers = listOf("messaging", "dialer")

    override fun onNotificationPosted(statusBarNotification: StatusBarNotification?) {
        val notification = statusBarNotification?.notification ?: return
        val sourcePackage = statusBarNotification.packageName.orEmpty()
        if (sourcePackage.isBlank() || sourcePackage == packageName) {
            return
        }
        if (!isMonitoredPackage(sourcePackage)) {
            return
        }
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val directText = extras
            ?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?.toString()
            ?.takeIf { text -> text.isNotBlank() }
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val messagingText = NotificationCompat.MessagingStyle
            .extractMessagingStyleFromNotification(notification)
            ?.messages
            ?.joinToString("\n") { message ->
                message.text?.toString().orEmpty()
            }
            ?.trim()
            .orEmpty()
        val bodyText = listOf(directText, messagingText)
            .filter { text -> text.isNotBlank() }
            .distinct()
            .joinToString("\n")
        if (title.isBlank() && bodyText.isBlank()) {
            return
        }
        val combinedText = listOf(title, bodyText)
            .filter { text -> text.isNotBlank() }
            .joinToString(" ")
        val redactedText = SensitiveTextRedactor.redact(combinedText)
        val assessment = LocalRiskDetector.classify(redactedText, reasonPrefix = "notification")
        if (assessment.label == "NORMAL" || assessment.label == "PROMO") {
            return
        }
        val event = AlertEvent(
            callId = "notification-${statusBarNotification.id}-${statusBarNotification.postTime}",
            seq = (statusBarNotification.postTime / 1000L).toInt(),
            mode = "OPT_IN_GUARD",
            label = assessment.label,
            tier = assessment.tier,
            score = assessment.score,
            reasons = assessment.reasons,
            snippet = redactedText.take(240),
            cooldownBypass = false,
            vibrate = assessment.label == "SCAM",
            sttDegraded = false,
            latencyMs = 0,
        )
        AlertDispatcher.dispatch(this, event)
    }

    private fun isMonitoredPackage(sourcePackage: String): Boolean {
        if (sourcePackage in monitoredPackages) {
            return true
        }
        return monitoredPackageMarkers.any { marker -> sourcePackage.contains(marker) }
    }
}
