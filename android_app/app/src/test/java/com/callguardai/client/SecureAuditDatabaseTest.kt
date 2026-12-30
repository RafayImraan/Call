package com.callguardai.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class SecureAuditDatabaseTest {

    @Test
    fun testSensitiveTextRedaction() {
        val raw = "apka CNIC 42101-1234567-1 hai aur OTP 482109"
        val redacted = SensitiveTextRedactor.redact(raw)
        assertNotNull(redacted)
        assertFalse(redacted.contains("42101-1234567-1"))
        assertFalse(redacted.contains("482109"))
    }

    @Test
    fun testRedactorMasking() {
        val raw = "test account number 1234567890123"
        val redacted = SensitiveTextRedactor.redact(raw)
        assertNotNull(redacted)
        assertEquals(true, redacted.contains("[REDACTED]"))
    }
}
