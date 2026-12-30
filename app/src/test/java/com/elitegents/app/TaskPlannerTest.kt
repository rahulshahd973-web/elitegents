package com.elitegents.app

import com.elitegents.app.core.model.RiskLevel
import com.elitegents.app.engine.TaskPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskPlannerTest {

    @Test
    fun `open app command plans open_app tool`() {
        val steps = TaskPlanner.plan("Open Camera")
        assertEquals(1, steps.size)
        assertEquals("open_app", steps[0].toolName)
        assertEquals("Camera", steps[0].arguments["app"])
        assertEquals(false, steps[0].requiresConfirmation)
    }

    @Test
    fun `chained command splits into sequential steps`() {
        val steps = TaskPlanner.plan("Open Settings wifi and then read notifications")
        assertEquals(2, steps.size)
        assertEquals("open_settings_panel", steps[0].toolName)
        assertEquals("read_notifications", steps[1].toolName)
    }

    @Test
    fun `delete file command requires confirmation with critical risk`() {
        val steps = TaskPlanner.plan("delete file notes.txt")
        assertEquals(1, steps.size)
        assertEquals("delete_file", steps[0].toolName)
        assertEquals(RiskLevel.CRITICAL, steps[0].riskLevel)
        assertTrue(steps[0].requiresConfirmation)
    }

    @Test
    fun `alarm command extracts hour and minute`() {
        val steps = TaskPlanner.plan("Set an alarm for 07:45 for gym")
        assertEquals(1, steps.size)
        assertEquals("create_alarm", steps[0].toolName)
        assertEquals("07", steps[0].arguments["hour"])
        assertEquals("45", steps[0].arguments["minute"])
    }
}
