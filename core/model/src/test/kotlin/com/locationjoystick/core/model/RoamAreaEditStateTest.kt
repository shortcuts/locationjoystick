package com.locationjoystick.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoamAreaEditStateTest {
    private val area = RoamArea(listOf(LatLng(48.85, 2.35), LatLng(48.86, 2.35), LatLng(48.86, 2.37)))

    @Test
    fun `begin without a saved area waits for a drawing, with one shows it`() {
        assertEquals(RoamAreaEditState.Drawing(), RoamAreaEditState.Off.next(RoamAreaEditEvent.Begin(null)))
        assertEquals(RoamAreaEditState.Review(area), RoamAreaEditState.Off.next(RoamAreaEditEvent.Begin(area)))
    }

    @Test
    fun `a valid drawing is shown and an invalid one is refused until the next drawing`() {
        assertEquals(RoamAreaEditState.Review(area), RoamAreaEditState.Drawing().next(RoamAreaEditEvent.Drawn(area)))
        val refused = RoamAreaEditState.Drawing().next(RoamAreaEditEvent.Drawn(RoamArea(area.points.take(2))))
        assertEquals(RoamAreaEditState.Drawing(rejected = true), refused)
        assertEquals(RoamAreaEditState.Review(area), refused?.next(RoamAreaEditEvent.Drawn(area)))
    }

    @Test
    fun `redraw goes back to drawing, finish and cancel go off`() {
        assertEquals(RoamAreaEditState.Drawing(), RoamAreaEditState.Review(area).next(RoamAreaEditEvent.Redraw))
        assertEquals(RoamAreaEditState.Off, RoamAreaEditState.Review(area).next(RoamAreaEditEvent.Finish))
        assertEquals(RoamAreaEditState.Off, RoamAreaEditState.Review(area).next(RoamAreaEditEvent.Cancel))
        assertEquals(RoamAreaEditState.Off, RoamAreaEditState.Drawing().next(RoamAreaEditEvent.Cancel))
    }

    @Test
    fun `illegal events are rejected`() {
        assertNull(RoamAreaEditState.Review(area).next(RoamAreaEditEvent.Begin(null)))
        assertNull(RoamAreaEditState.Off.next(RoamAreaEditEvent.Drawn(area)))
        assertNull(RoamAreaEditState.Review(area).next(RoamAreaEditEvent.Drawn(area)))
        assertNull(RoamAreaEditState.Drawing().next(RoamAreaEditEvent.Finish))
        assertNull(RoamAreaEditState.Drawing().next(RoamAreaEditEvent.Redraw))
        assertNull(RoamAreaEditState.Off.next(RoamAreaEditEvent.Redraw))
        assertNull(RoamAreaEditState.Off.next(RoamAreaEditEvent.Cancel))
    }
}
