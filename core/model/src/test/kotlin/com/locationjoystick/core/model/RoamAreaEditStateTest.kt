package com.locationjoystick.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoamAreaEditStateTest {
    private val area = RoamArea.fromCenter(LatLng(48.85, 2.35), 200.0, 100.0)
    private val moved = area.copy(angleDeg = 30.0)

    @Test
    fun `begin without a saved area waits for a drag, with one edits it`() {
        assertEquals(RoamAreaEditState.Drawing, RoamAreaEditState.Off.next(RoamAreaEditEvent.Begin(null)))
        assertEquals(RoamAreaEditState.Editing(area), RoamAreaEditState.Off.next(RoamAreaEditEvent.Begin(area)))
    }

    @Test
    fun `the first drag turns drawing into editing`() {
        assertEquals(RoamAreaEditState.Editing(area), RoamAreaEditState.Drawing.next(RoamAreaEditEvent.Drawn(area)))
    }

    @Test
    fun `a change replaces the edited box`() {
        assertEquals(RoamAreaEditState.Editing(moved), RoamAreaEditState.Editing(area).next(RoamAreaEditEvent.Changed(moved)))
    }

    @Test
    fun `redraw goes back to drawing, finish and cancel go off`() {
        assertEquals(RoamAreaEditState.Drawing, RoamAreaEditState.Editing(area).next(RoamAreaEditEvent.Redraw))
        assertEquals(RoamAreaEditState.Off, RoamAreaEditState.Editing(area).next(RoamAreaEditEvent.Finish))
        assertEquals(RoamAreaEditState.Off, RoamAreaEditState.Editing(area).next(RoamAreaEditEvent.Cancel))
        assertEquals(RoamAreaEditState.Off, RoamAreaEditState.Drawing.next(RoamAreaEditEvent.Cancel))
    }

    @Test
    fun `illegal events are rejected`() {
        assertNull(RoamAreaEditState.Editing(area).next(RoamAreaEditEvent.Begin(null)))
        assertNull(RoamAreaEditState.Off.next(RoamAreaEditEvent.Drawn(area)))
        assertNull(RoamAreaEditState.Drawing.next(RoamAreaEditEvent.Changed(area)))
        assertNull(RoamAreaEditState.Drawing.next(RoamAreaEditEvent.Finish))
        assertNull(RoamAreaEditState.Off.next(RoamAreaEditEvent.Redraw))
        assertNull(RoamAreaEditState.Off.next(RoamAreaEditEvent.Cancel))
    }
}
