package com.callguardai.client

object UserSideSpeechDetector {
    private val disclosurePhrases = listOf(
        "otp bata raha",
        "code bata raha",
        "code hai",
        "ji bhej diya",
        "bhej deta hoon",
        "account number hai",
        "anydesk install ho gaya",
        "pin hai",
        "cvv hai",
    )

    fun isUserDisclosingSensitiveData(rawText: String): Boolean {
        val lower = rawText.lowercase()
        return disclosurePhrases.any { lower.contains(it) }
    }
}
