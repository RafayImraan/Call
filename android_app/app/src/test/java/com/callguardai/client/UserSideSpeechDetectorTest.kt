package com.callguardai.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSideSpeechDetectorTest {

    @Test
    fun testUserDisclosureDetection() {
        assertTrue(UserSideSpeechDetector.isUserDisclosingSensitiveData("ji OTP bata raha hoon 4821"))
        assertTrue(UserSideSpeechDetector.isUserDisclosingSensitiveData("anydesk install ho gaya hai bhai"))
    }

    @Test
    fun testUserNormalSpeech() {
        assertFalse(UserSideSpeechDetector.isUserDisclosingSensitiveData("Assalam o alaikum bhai kya haal hai"))
    }
}
