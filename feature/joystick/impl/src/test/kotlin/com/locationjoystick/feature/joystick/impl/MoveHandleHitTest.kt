package com.locationjoystick.feature.joystick.impl

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveHandleHitTest {
    // 300 px view: ring centre (150, 150), ring radius 135, handle (42.9, 42.9) with 48 px hit radius.
    private fun hit(
        x: Float,
        y: Float,
    ) = isOnMoveHandle(x, y, 42.9f, 42.9f, 48f, 150f, 150f, 135f)

    @Test
    fun `touch on the ring at 225 degrees moves the stick, not the overlay`() {
        assertFalse(hit(54.6f, 54.6f))
    }

    @Test
    fun `touch on the handle outside the ring moves the overlay`() {
        assertTrue(hit(10f, 10f))
    }

    @Test
    fun `touch beyond the hit radius is not the handle`() {
        assertFalse(hit(100f, 10f))
    }
}
