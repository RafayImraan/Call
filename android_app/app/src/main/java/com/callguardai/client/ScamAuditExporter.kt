package com.callguardai.client

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScamAuditExporter {
    fun exportReport(
        context: Context,
        callId: String,
        riskLabel: String,
        score: Double,
        reasons: List<String>,
        transcript: String,
    ): String {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "CallGuard_Report_${callId}_$timeStamp.txt"
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: context.filesDir
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, fileName)

            val formattedScore = String.format(Locale.US, "%.3f", score)
            val content = buildString {
                appendLine("==========================================")
                appendLine("   CALLGUARD AI - INCIDENT SUMMARY / LOG  ")
                appendLine("==========================================")
                appendLine("Timestamp: ${Date()}")
                appendLine("Call ID: $callId")
                appendLine("Risk Label: $riskLabel")
                appendLine("Risk Score: $formattedScore")
                appendLine("Reasons: ${reasons.joinToString(", ")}")
                appendLine("------------------------------------------")
                appendLine("REDACTED TRANSCRIPT SNIPPET:")
                appendLine(SensitiveTextRedactor.redact(transcript))
                appendLine("==========================================")
                appendLine("Verified by CallGuard Edge AI Engine")
            }

            file.writeText(content)
            return file.absolutePath
        } catch (_: Exception) {
            return ""
        }
    }
}
