package com.callguardai.client

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

object GuardianAlertManager {
    fun sendEmergencyAlertIntent(
        context: Context,
        guardianPhoneNumber: String,
        riskCategory: String,
    ): Boolean {
        return try {
            val message = "⚠️ HIFASATGUARD ALERT: High-Risk Scam ($riskCategory) detected on your parent's phone. Please call them immediately."
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$guardianPhoneNumber")
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e("GuardianAlertManager", "Failed to open SMS intent for guardian", e)
            false
        }
    }
}
