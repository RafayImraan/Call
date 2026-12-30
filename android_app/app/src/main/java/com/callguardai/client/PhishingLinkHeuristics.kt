package com.callguardai.client

object PhishingLinkHeuristics {
    private val ipPattern = Regex("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b")
    private val shorteners = listOf("bit.ly", "tinyurl.com", "t.co", "is.gd", "buff.ly", "ow.ly")
    private val bankLookalikes = listOf(
        "hbl-verify",
        "jazzcash-claim",
        "easypaisa-bonus",
        "bisp-8171-claim",
        "nadra-verify",
    )

    fun evaluateUrl(urlText: String): String {
        val lower = urlText.lowercase()
        if (ipPattern.containsMatchIn(lower)) {
            return "HIGH_RISK_IP_URL"
        }
        if (bankLookalikes.any { lower.contains(it) }) {
            return "HIGH_RISK_BANK_LOOKALIKE"
        }
        if (shorteners.any { lower.contains(it) }) {
            return "MEDIUM_RISK_SHORTENER"
        }
        if (lower.startsWith("http://") && lower.contains("login")) {
            return "MEDIUM_RISK_HTTP_LOGIN"
        }
        return "LOW_RISK"
    }
}
