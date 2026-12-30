package com.callguardai.client

import android.content.Context
import androidx.core.content.edit

object TrustedContactsManager {
    private const val PREFS_NAME = "callguard_trusted_contacts"
    private const val KEY_CONTACTS = "trusted_numbers"

    fun getTrustedNumbers(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_CONTACTS, emptySet()) ?: emptySet()
    }

    fun addTrustedNumber(context: Context, number: String) {
        val cleaned = number.trim().replace(Regex("[^0-9+]"), "")
        if (cleaned.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_CONTACTS, mutableSetOf())?.toMutableSet()
            ?: mutableSetOf()
        current.add(cleaned)
        prefs.edit { putStringSet(KEY_CONTACTS, current) }
    }

    fun removeTrustedNumber(context: Context, number: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_CONTACTS, mutableSetOf())?.toMutableSet() ?: return
        current.remove(number.trim())
        prefs.edit { putStringSet(KEY_CONTACTS, current) }
    }

    fun isTrusted(context: Context, number: String): Boolean {
        if (number.isBlank()) return false
        val cleaned = number.trim().replace(Regex("[^0-9+]"), "")
        val trusted = getTrustedNumbers(context)
        return trusted.any { cleaned.endsWith(it) || it.endsWith(cleaned) }
    }
}
