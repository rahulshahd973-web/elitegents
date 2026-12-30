package com.elitegents.app

import com.elitegents.app.core.model.RiskLevel
import com.elitegents.app.core.security.ConfirmationGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmationGateTest {

    @Test
    fun `delete_file is always critical and requires confirmation`() {
        val assessment = ConfirmationGate.assess(
            toolName = "delete_file",
            arguments = mapOf("path" to "secret.txt"),
            strictConfirmations = false
        )
        assertEquals(RiskLevel.CRITICAL, assessment.riskLevel)
        assertTrue(assessment.requiresConfirmation)
    }

    @Test
    fun `read_notifications is safe and does not require confirmation`() {
        val assessment = ConfirmationGate.assess(
            toolName = "read_notifications",
            arguments = emptyMap(),
            strictConfirmations = true
        )
        assertEquals(RiskLevel.LOW, assessment.riskLevel)
        assertFalse(assessment.requiresConfirmation)
    }

    @Test
    fun `send_notification_reply always requires confirmation`() {
        val assessment = ConfirmationGate.assess(
            toolName = "send_notification_reply",
            arguments = mapOf("text" to "ok"),
            strictConfirmations = false
        )
        assertEquals(RiskLevel.HIGH, assessment.riskLevel)
        assertTrue(assessment.requiresConfirmation)
    }
}
