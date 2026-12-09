package com.locationjoystick.core.designsystem

import com.locationjoystick.core.designsystem.component.StopConfirm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopConfirmTest {
    @Test
    fun `first tap arms without stopping`() {
        var stops = 0
        val confirm = StopConfirm()
        confirm.tap { stops++ }
        assertTrue(confirm.armed)
        assertEquals(0, stops)
    }

    @Test
    fun `second tap stops once and disarms`() {
        var stops = 0
        val confirm = StopConfirm()
        confirm.tap { stops++ }
        confirm.tap { stops++ }
        assertFalse(confirm.armed)
        assertEquals(1, stops)
    }

    @Test
    fun `a tap after disarm arms again`() {
        var stops = 0
        val confirm = StopConfirm()
        confirm.tap { stops++ }
        confirm.disarm()
        confirm.tap { stops++ }
        assertTrue(confirm.armed)
        assertEquals(0, stops)
    }
}
