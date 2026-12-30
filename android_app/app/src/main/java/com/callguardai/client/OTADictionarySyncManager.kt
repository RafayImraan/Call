package com.callguardai.client

import android.content.Context
import androidx.core.content.edit
import java.security.MessageDigest

object OTADictionarySyncManager {
    private const val PREFS_NAME = "callguard_ota_sync"
    private const val KEY_CURRENT_VERSION = "current_version"
    private const val KEY_PREVIOUS_VERSION = "previous_version"

    fun calculatePayloadHash(jsonPayload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(jsonPayload.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun applyPackage(context: Context, newVersion: Int, jsonPayload: String): Boolean {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getInt(KEY_CURRENT_VERSION, 1)
            prefs.edit {
                putInt(KEY_PREVIOUS_VERSION, current)
                putInt(KEY_CURRENT_VERSION, newVersion)
                putString("payload_v$newVersion", jsonPayload)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun rollbackPackage(context: Context): Boolean {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prev = prefs.getInt(KEY_PREVIOUS_VERSION, 1)
            prefs.edit { putInt(KEY_CURRENT_VERSION, prev) }
            true
        } catch (_: Exception) {
            false
        }
    }
}
