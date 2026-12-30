package com.callguardai.client

import org.junit.Assert.assertEquals
import org.junit.Test

class PhishingLinkHeuristicsTest {

    @Test
    fun testIpUrlRisk() {
        assertEquals("HIGH_RISK_IP_URL", PhishingLinkHeuristics.evaluateUrl("http://192.168.1.1/login"))
    }

    @Test
    fun testLookalikeDomainRisk() {
        assertEquals("HIGH_RISK_BANK_LOOKALIKE", PhishingLinkHeuristics.evaluateUrl("http://hbl-verify-account.com"))
    }

    @Test
    fun testShortenerUrlRisk() {
        assertEquals("MEDIUM_RISK_SHORTENER", PhishingLinkHeuristics.evaluateUrl("https://bit.ly/3xXyZ"))
    }

    @Test
    fun testLegitUrl() {
        assertEquals("LOW_RISK", PhishingLinkHeuristics.evaluateUrl("https://hbl.com"))
    }
}
