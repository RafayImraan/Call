package com.callguardai.client

import android.content.Context
import android.content.Context.MODE_PRIVATE
import androidx.core.content.edit

data class EnterpriseAnalytics(
    val scamsBlocked: Int,
    val cautionsFlagged: Int,
    val monitoredCalls: Int,
    val estimatedMoneySavedRs: Long,
    val otpFraudPercent: Int,
    val anyDeskPercent: Int,
    val extortionPercent: Int,
)

object CallGuardAnalyticsStore {
    private const val PREFS_NAME = "callguard_analytics"
    private const val KEY_SCAMS_BLOCKED = "scams_blocked"
    private const val KEY_CAUTIONS_FLAGGED = "cautions_flagged"
    private const val KEY_MONITORED_CALLS = "monitored_calls"

    fun incrementScamsBlocked(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val current = prefs.getInt(KEY_SCAMS_BLOCKED, 0)
        prefs.edit { putInt(KEY_SCAMS_BLOCKED, current + 1) }
    }

    fun incrementCautionsFlagged(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val current = prefs.getInt(KEY_CAUTIONS_FLAGGED, 0)
        prefs.edit { putInt(KEY_CAUTIONS_FLAGGED, current + 1) }
    }

    fun incrementMonitoredCalls(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val current = prefs.getInt(KEY_MONITORED_CALLS, 0)
        prefs.edit { putInt(KEY_MONITORED_CALLS, current + 1) }
    }

    fun getAnalytics(context: Context): EnterpriseAnalytics {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val scams = prefs.getInt(KEY_SCAMS_BLOCKED, 0)
        val cautions = prefs.getInt(KEY_CAUTIONS_FLAGGED, 0)
        val monitored = prefs.getInt(KEY_MONITORED_CALLS, 0)
        val moneySaved = (scams * 50000L) + (cautions * 15000L) // Rs. 50,000 per blocked scam estimate
        return EnterpriseAnalytics(
            scamsBlocked = scams,
            cautionsFlagged = cautions,
            monitoredCalls = monitored,
            estimatedMoneySavedRs = moneySaved,
            otpFraudPercent = 60,
            anyDeskPercent = 30,
            extortionPercent = 10,
        )
    }
}
