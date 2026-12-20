package com.locationjoystick.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos

class RoamAreaTest {
    private val centre = LatLng(48.8566, 2.3522)

    private fun at(
        eastM: Double,
        northM: Double,
    ): LatLng =
        LatLng(
            centre.latitude + northM / 111_194.9266,
            centre.longitude + eastM / (111_194.9266 * cos(Math.toRadians(centre.latitude))),
        )

    private fun area(
        width: Double,
        height: Double,
        angle: Double,
    ) = RoamArea.fromCenter(centre, width, height, angle)

    @Test
    fun `axis-aligned box contains points by its sides`() {
        val a = area(400.0, 100.0, 0.0)
        assertTrue(a.contains(at(190.0, 40.0)))
        assertFalse(a.contains(at(210.0, 0.0)))
        assertFalse(a.contains(at(0.0, 60.0)))
    }

    @Test
    fun `box turned 90 degrees swaps its sides`() {
        val a = area(400.0, 100.0, 90.0)
        assertTrue(a.contains(at(40.0, 190.0)))
        assertFalse(a.contains(at(190.0, 0.0)))
    }

    @Test
    fun `thin box turned 45 degrees rejects a point its bounding box accepts`() {
        val a = area(400.0, 20.0, 45.0)
        assertFalse(a.contains(at(100.0, 100.0)))
        assertTrue(a.contains(at(100.0, -100.0)))
    }

    @Test
    fun `distance outside is zero inside and the gap to the edge outside`() {
        val a = area(400.0, 100.0, 0.0)
        assertEquals(0.0, a.distanceOutsideMeters(at(10.0, 10.0)), 0.001)
        assertEquals(30.0, a.distanceOutsideMeters(at(0.0, 80.0)), 0.5)
        assertEquals(42.4, a.distanceOutsideMeters(at(230.0, 80.0)), 0.5)
    }

    @Test
    fun `nearest inside of a far point lies strictly inside the turned box`() {
        val a = area(400.0, 20.0, 45.0)
        val p = a.nearestInside(at(1000.0, 1000.0))
        assertTrue(a.contains(p))
        assertTrue(a.distanceOutsideMeters(at(1000.0, 1000.0)) > 100.0)
        assertEquals(0.0, a.distanceOutsideMeters(p), 0.0)
    }

    @Test
    fun `random points stay inside at every tested angle`() {
        listOf(0.0, 45.0, 90.0).forEach { angle ->
            val a = area(300.0, 40.0, angle)
            repeat(200) { assertTrue("angle $angle", a.contains(a.randomPointInside())) }
        }
    }

    @Test
    fun `dragging a corner keeps the opposite corner in place`() {
        val a = area(400.0, 100.0, 30.0)
        val pinned = a.corners()[RoamArea.Corner.SW.ordinal]
        val dragged = a.dragCorner(RoamArea.Corner.NE, at(300.0, 200.0))
        val after = dragged.corners()[RoamArea.Corner.SW.ordinal]
        assertEquals(pinned.latitude, after.latitude, 1e-6)
        assertEquals(pinned.longitude, after.longitude, 1e-6)
        assertEquals(30.0, dragged.angleDeg, 0.0)
    }

    @Test
    fun `dragging a corner past the minimum keeps the side at the floor`() {
        val dragged = area(400.0, 100.0, 0.0).dragCorner(RoamArea.Corner.NE, at(-199.0, -49.0))
        assertEquals(20.0, dragged.widthMeters, 0.5)
        assertEquals(20.0, dragged.heightMeters, 0.5)
    }

    @Test
    fun `rotate to a point east of the centre sets 90 degrees`() {
        assertEquals(90.0, area(400.0, 100.0, 0.0).rotateTo(at(100.0, 0.0)).angleDeg, 0.01)
        assertEquals(270.0, area(400.0, 100.0, 0.0).rotateTo(at(-100.0, 0.0)).angleDeg, 0.01)
    }

    @Test
    fun `validity rejects bad order, small sides and bad angle`() {
        assertTrue(area(400.0, 100.0, 359.0).isValid())
        assertFalse(area(400.0, 100.0, 360.0).isValid())
        assertFalse(area(10.0, 100.0, 0.0).isValid())
        assertFalse(area(400.0, 100.0, 0.0).let { RoamArea(it.ne, it.sw) }.isValid())
    }
}
