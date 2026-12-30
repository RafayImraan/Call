package com.callguardai.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalRiskDetectorTest {

    @Test
    fun testOtpScamDetectionEnglish() {
        val result = LocalRiskDetector.classify("Please tell me your 6 digit OTP verification code immediately.")
        assertEquals("SCAM", result.label)
        assertEquals("TIER_1", result.tier)
        assertTrue(result.score > 0.8)
        assertTrue(result.reasons.any { it.contains("otp") })
    }

    @Test
    fun testOtpScamDetectionRomanUrdu() {
        val result = LocalRiskDetector.classify("apna 6 digit code batao warna account block ho jayega")
        assertEquals("SCAM", result.label)
        assertEquals("TIER_1", result.tier)
        assertTrue(result.reasons.any { it.contains("otp") })
    }

    @Test
    fun testAnyDeskRemoteAccessScam() {
        val result = LocalRiskDetector.classify("Play Store se AnyDesk app download karo aur screen share karo")
        assertEquals("SCAM", result.label)
        assertEquals("TIER_1", result.tier)
        assertTrue(result.reasons.any { it.contains("remote_access") })
    }

    @Test
    fun testExtortionBlackmailScamUrdu() {
        val result = LocalRiskDetector.classify("tumhari video leak kar dunga agar paise nahi bheje")
        assertEquals("SCAM", result.label)
        assertEquals("TIER_1", result.tier)
        assertTrue(result.reasons.any { it.contains("extortion_threat") })
    }

    @Test
    fun testNormalConversation() {
        val result = LocalRiskDetector.classify("Hello bhai, kal milte hain chai peene ke liye.")
        assertEquals("NORMAL", result.label)
        assertEquals("NONE", result.tier)
        assertEquals(0.0, result.score, 0.001)
    }
}
