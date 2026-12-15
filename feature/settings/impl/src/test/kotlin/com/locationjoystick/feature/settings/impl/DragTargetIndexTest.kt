package com.locationjoystick.feature.settings.impl

import org.junit.Assert.assertEquals
import org.junit.Test

class DragTargetIndexTest {
    @Test
    fun `uniform rows move one slot per row pitch`() {
        val h = listOf(64f, 64f, 64f)
        assertEquals(1, dragTargetIndex(0, 72f, h, 8f))
        assertEquals(0, dragTargetIndex(1, -72f, h, 8f))
        assertEquals(0, dragTargetIndex(0, 20f, h, 8f))
    }

    @Test
    fun `tall rows need a longer drag`() {
        val h = listOf(64f, 160f, 64f)
        assertEquals(1, dragTargetIndex(0, 100f, h, 8f))
        assertEquals(2, dragTargetIndex(0, 220f, h, 8f))
    }

    @Test
    fun `drag past the ends clamps`() {
        val h = listOf(64f, 64f)
        assertEquals(1, dragTargetIndex(0, 900f, h, 8f))
        assertEquals(0, dragTargetIndex(1, -900f, h, 8f))
    }
}
