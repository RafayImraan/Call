package com.callguardai.client

import org.junit.Assert.assertEquals
import org.junit.Test

class OTADictionarySyncManagerTest {

    @Test
    fun testPayloadHashCalculation() {
        val payload = "{\"version\": 142, \"categories\": [\"bank_otp\"]}"
        val hash = OTADictionarySyncManager.calculatePayloadHash(payload)
        assertEquals(64, hash.length)
    }
}
