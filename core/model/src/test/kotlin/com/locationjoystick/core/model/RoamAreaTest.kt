package com.locationjoystick.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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

    private fun shape(vararg corners: Pair<Int, Int>) = RoamArea(corners.map { (e, n) -> at(e.toDouble(), n.toDouble()) })

    /** Two 100 m wide towers, 100 m apart, joined at the bottom. */
    private val u =
        shape(-150 to -150, 150 to -150, 150 to 150, 50 to 150, 50 to -50, -50 to -50, -50 to 150, -150 to 150)

    /** One closed stroke that crosses itself in the middle. */
    private val bowTie = shape(-100 to -100, 100 to 100, 100 to -100, -100 to 100)

    /** A pentagram: its middle is wound twice, so the even-odd rule leaves it out. */
    private val star = RoamArea(List(5) { at(200 * sin(it * 4 * Math.PI / 5), 200 * cos(it * 4 * Math.PI / 5)) })

    private val sliver = shape(-2000 to -2000, 2000 to 1995, 2000 to 2000, -2000 to -1995)

    private val shapes = mapOf("u" to u, "bow tie" to bowTie, "star" to star, "sliver" to sliver)

    @Test
    fun `contains follows the drawn shape, not its bounding box`() {
        assertTrue(u.contains(at(100.0, 100.0)))
        assertTrue(u.contains(at(0.0, -100.0)))
        assertFalse(u.contains(at(0.0, 100.0)))
        assertFalse(u.contains(at(200.0, 0.0)))
    }

    @Test
    fun `a shape that crosses itself uses the even-odd rule`() {
        assertTrue(bowTie.contains(at(80.0, 0.0)))
        assertFalse(bowTie.contains(at(0.0, 80.0)))
        assertTrue(star.contains(at(0.0, 150.0)))
        assertFalse(star.contains(at(0.0, 0.0)))
    }

    @Test
    fun `a segment is inside only when all of it is`() {
        assertTrue(u.containsSegment(at(-100.0, 100.0), at(-100.0, -100.0)))
        assertFalse(u.containsSegment(at(-100.0, 100.0), at(100.0, 100.0)))
        assertFalse(u.containsSegment(at(0.0, 0.0), at(-100.0, 0.0)))
        // Leaves exactly through a corner of the gap.
        assertFalse(u.containsSegment(at(-100.0, -100.0), at(0.0, 0.0)))
        assertTrue(u.containsSegment(at(-100.0, 0.0), at(-100.0, 0.0)))
    }

    @Test
    fun `part way stops before the gap`() {
        val stop = u.partWay(at(-100.0, 100.0), at(100.0, 100.0))
        assertEquals(25.0, stop.distanceTo(at(-100.0, 100.0)), 1.0)
        assertTrue(u.containsSegment(at(-100.0, 100.0), stop))
    }

    @Test
    fun `distance outside is zero inside and the gap to the edge outside`() {
        assertEquals(0.0, u.distanceOutsideMeters(at(-100.0, 0.0)), 0.0)
        assertEquals(50.0, u.distanceOutsideMeters(at(0.0, 100.0)), 0.5)
        assertEquals(30.0, u.distanceOutsideMeters(at(180.0, 0.0)), 0.5)
    }

    @Test
    fun `a path strays when only the middle of a leg is far outside`() {
        val wide = shape(-450 to -150, 450 to -150, 450 to 450, 250 to 450, 250 to -50, -250 to -50, -250 to 450, -450 to 450)
        assertFalse(wide.staysWithin(listOf(at(-300.0, 400.0), at(300.0, 400.0)), 100.0))
        assertTrue(u.staysWithin(listOf(at(-100.0, 100.0), at(100.0, 100.0)), 100.0))
    }

    @Test
    fun `nearest inside is strictly inside and close to the edge that faces the point`() {
        val p = u.nearestInside(at(0.0, 0.0))
        assertTrue(u.contains(p))
        assertEquals(51.0, p.distanceTo(at(0.0, 0.0)), 0.5)
        listOf(at(1000.0, 1000.0), at(-1000.0, 30.0), at(0.0, 5.0)).forEach { far ->
            shapes.forEach { (name, area) -> assertTrue(name, area.contains(area.nearestInside(far))) }
        }
    }

    @Test
    fun `random points stay inside every shape and move about`() {
        shapes.forEach { (name, area) ->
            val drawn = List(200) { area.randomPointInside() }
            drawn.forEach { assertTrue(name, area.contains(it)) }
            assertTrue(name, drawn.distinct().size > 100)
        }
    }

    @Test
    fun `random point ends when every try misses`() {
        val stuck =
            object : Random() {
                override fun nextBits(bitCount: Int) = 0
            }
        shapes.forEach { (name, area) -> assertTrue(name, area.contains(area.randomPointInside(stuck))) }
    }

    @Test
    fun `validity accepts drawn shapes and refuses ones that cannot hold a roam`() {
        shapes.forEach { (name, area) -> assertTrue(name, area.isValid()) }
        val square = shape(-50 to -50, 50 to -50, 50 to 50, -50 to 50)
        val refused =
            mapOf(
                "no points" to RoamArea(emptyList()),
                "two points" to RoamArea(square.points.take(2)),
                "straight scribble" to shape(0 to 0, 100 to 100, 200 to 200),
                "there and back" to shape(0 to 0, 100 to 100, 200 to 200, 100 to 100),
                "too small" to shape(0 to 0, 10 to 0, 10 to 10, 0 to 10),
                "too large" to shape(0 to 0, 210_000 to 0, 210_000 to 1000, 0 to 1000),
                "not finite" to RoamArea(square.points + LatLng(Double.NaN, 2.35)),
                "out of range" to RoamArea(square.points + LatLng(48.85, 181.0)),
                "across the 180 degree meridian" to
                    RoamArea(listOf(LatLng(0.0, 179.999), LatLng(0.002, 179.999), LatLng(0.002, -179.999), LatLng(0.0, -179.999))),
                "too many points" to RoamArea(List(201) { at(100 * cos(it * 0.03), 100 * sin(it * 0.03)) }),
            )
        refused.forEach { (name, area) -> assertFalse(name, area.isValid()) }
    }

    @Test
    fun `the smallest allowed square holds a roam`() {
        val side = 20.0001
        val area = RoamArea(listOf(at(0.0, 0.0), at(side, 0.0), at(side, side), at(0.0, side)))
        assertTrue(area.isValid())
    }
}
