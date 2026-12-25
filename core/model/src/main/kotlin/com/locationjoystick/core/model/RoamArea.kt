package com.locationjoystick.core.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * A freehand shape that confines a walk-around roam: [points] in drawing order, the last one joined
 * to the first. A shape may be concave and may cross itself. Inside means the even-odd rule
 * everywhere, the same rule the editor fills with.
 *
 * Only [isValid] and [points] are safe on an invalid shape.
 */
data class RoamArea(
    val points: List<LatLng>,
) {
    private val ring by lazy { Ring(points) }

    /** True when the shape has 3 to [MAX_POINTS] real points, sides within the limits and room inside to walk to. */
    fun isValid(): Boolean =
        points.size in MIN_POINTS..MAX_POINTS &&
            points.all { it.isValid() } &&
            points.maxOf { it.longitude } - points.minOf { it.longitude } <= 180.0 &&
            ring.width in SIDE_MIN_METERS..SIDE_MAX_METERS &&
            ring.height in SIDE_MIN_METERS..SIDE_MAX_METERS &&
            ring.interior.clearance >= TARGET_INSET_METERS

    fun contains(p: LatLng): Boolean = ring.contains(ring.x(p), ring.y(p))

    /** True when no part of the straight line from [from] to [to] leaves the shape. */
    fun containsSegment(
        from: LatLng,
        to: LatLng,
    ): Boolean = ring.containsSegment(ring.x(from), ring.y(from), ring.x(to), ring.y(to))

    /** Halfway from [from] to where the straight line to [to] first meets the edge. Always reachable from an inside [from]. */
    fun partWay(
        from: LatLng,
        to: LatLng,
    ): LatLng {
        val t = ring.cuts(ring.x(from), ring.y(from), ring.x(to), ring.y(to)).first { it > 0.0 } / 2.0
        return LatLng(
            from.latitude + (to.latitude - from.latitude) * t,
            from.longitude + (to.longitude - from.longitude) * t,
        ).takeIf { contains(it) } ?: from
    }

    /** Metres from [p] to the shape; zero inside. */
    fun distanceOutsideMeters(p: LatLng): Double = ring.distanceOutside(ring.x(p), ring.y(p))

    /** True when [path] never strays more than [meters] outside, between its points too: a gap in a concave shape hides there. */
    fun staysWithin(
        path: List<LatLng>,
        meters: Double,
    ): Boolean =
        path.zipWithNext().all { (a, b) ->
            val dx = ring.x(b) - ring.x(a)
            val dy = ring.y(b) - ring.y(a)
            val steps = max(1, ceil(hypot(dx, dy) / PATH_SAMPLE_METERS).toInt())
            (0..steps).all { ring.distanceOutside(ring.x(a) + dx * it / steps, ring.y(a) + dy * it / steps) <= meters }
        }

    /** The point of the shape closest to an outside [p], pulled in from the edge so it is strictly inside. */
    fun nearestInside(p: LatLng): LatLng = ring.nearestInside(ring.x(p), ring.y(p)).let { (x, y) -> ring.latLng(x, y) }

    /** A random point strictly inside. Always ends: bounded tries, then the middle of the shape at a random height. */
    fun randomPointInside(random: Random = Random): LatLng = ring.randomInside(random).let { (x, y) -> ring.latLng(x, y) }

    companion object {
        const val MIN_POINTS = 3

        /** Bounds the cost of every inside test and the size of the stored and exported shape. */
        const val MAX_POINTS = 200

        /** Least width and height: fits a few roam targets. */
        const val SIDE_MIN_METERS = 20.0

        /** Most width and height: twice the radius maximum. */
        const val SIDE_MAX_METERS = 200_000.0

        /** How far a road leg may step outside the shape before it is dropped. */
        const val MAX_EXCURSION_METERS = 100.0
    }
}

// core:model has no core:common dependency; keep in sync with AppConstants.LocationConstants.EARTH_RADIUS_METERS.
private const val M_PER_DEG_LAT = 6_371_000.0 * PI / 180.0
private const val TARGET_INSET_METERS = 1.0
private const val PATH_SAMPLE_METERS = 10.0
private const val MAX_RANDOM_TRIES = 100

/** Gaps between edge crossings under this are float noise at a shared corner, not a way out. */
private const val TOUCH_METERS = 1e-3

private class Interior(
    val x: Double,
    val y: Double,
    val clearance: Double,
)

/** The closed ring of a [RoamArea] in a local metre frame, x east and y north of the middle of its bounding box. */
private class Ring(
    points: List<LatLng>,
) {
    private val midLat = (points.minOf { it.latitude } + points.maxOf { it.latitude }) / 2.0
    private val midLng = (points.minOf { it.longitude } + points.maxOf { it.longitude }) / 2.0
    private val mPerDegLng = M_PER_DEG_LAT * cos(Math.toRadians(midLat))

    fun x(p: LatLng): Double = (p.longitude - midLng) * mPerDegLng

    fun y(p: LatLng): Double = (p.latitude - midLat) * M_PER_DEG_LAT

    fun latLng(
        x: Double,
        y: Double,
    ): LatLng = LatLng(midLat + y / M_PER_DEG_LAT, midLng + x / mPerDegLng)

    private val xs = points.map(::x)
    private val ys = points.map(::y)
    val width = xs.max() - xs.min()
    val height = ys.max() - ys.min()

    private inline fun forEachEdge(edge: (ax: Double, ay: Double, bx: Double, by: Double) -> Unit) {
        for (i in xs.indices) {
            val j = (i + 1) % xs.size
            edge(xs[i], ys[i], xs[j], ys[j])
        }
    }

    /** Where the horizontal line at [y] crosses the ring, west to east. The shape lies between crossings 0-1, 2-3 and so on. */
    private fun crossings(y: Double): List<Double> {
        val found = mutableListOf<Double>()
        forEachEdge { ax, ay, bx, by -> if ((ay > y) != (by > y)) found += ax + (bx - ax) * (y - ay) / (by - ay) }
        return found.sorted()
    }

    fun contains(
        x: Double,
        y: Double,
    ): Boolean {
        var inside = false
        forEachEdge { ax, ay, bx, by -> if ((ay > y) != (by > y) && x < ax + (bx - ax) * (y - ay) / (by - ay)) inside = !inside }
        return inside
    }

    private fun edgeDistance(
        x: Double,
        y: Double,
    ): Double {
        var best = Double.MAX_VALUE
        forEachEdge { ax, ay, bx, by ->
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 == 0.0) 0.0 else (((x - ax) * dx + (y - ay) * dy) / len2).coerceIn(0.0, 1.0)
            best = min(best, hypot(x - ax - t * dx, y - ay - t * dy))
        }
        return best
    }

    fun distanceOutside(
        x: Double,
        y: Double,
    ): Double = if (contains(x, y)) 0.0 else edgeDistance(x, y)

    /** Fractions of the line from a to b where it meets the ring, in order, with 0 and 1 at the ends. */
    fun cuts(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
    ): List<Double> {
        val dx = bx - ax
        val dy = by - ay
        val found = mutableListOf(0.0, 1.0)
        forEachEdge { px, py, qx, qy ->
            val ex = qx - px
            val ey = qy - py
            val cross = dx * ey - dy * ex
            if (cross != 0.0) {
                val t = ((px - ax) * ey - (py - ay) * ex) / cross
                val u = ((px - ax) * dy - (py - ay) * dx) / cross
                // The slack keeps a line through a corner from slipping between its two edges.
                if (t in 0.0..1.0 && u in -1e-9..1.0 + 1e-9) found += t
            }
        }
        return found.sorted()
    }

    fun containsSegment(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
    ): Boolean {
        if (!contains(ax, ay) || !contains(bx, by)) return false
        val noise = TOUCH_METERS / hypot(bx - ax, by - ay)
        return cuts(ax, ay, bx, by).zipWithNext().all { (t0, t1) ->
            val mid = (t0 + t1) / 2.0
            t1 - t0 <= noise || contains(ax + (bx - ax) * mid, ay + (by - ay) * mid)
        }
    }

    /**
     * The roomiest of the span middles halfway between each two neighbouring corner heights. Every part
     * of the shape spans such a height, so only a shape with no inside has no clearance here.
     */
    val interior: Interior by lazy {
        ys
            .distinct()
            .sorted()
            .zipWithNext { a, b -> (a + b) / 2.0 }
            .flatMap { y -> crossings(y).chunked(2) { (west, east) -> (west + east) / 2.0 }.map { Interior(it, y, edgeDistance(it, y)) } }
            .maxByOrNull { it.clearance }
            ?: Interior(0.0, 0.0, 0.0)
    }

    fun randomInside(random: Random): Pair<Double, Double> {
        val inset = min(TARGET_INSET_METERS, interior.clearance / 2.0)
        val west = xs.min()
        val south = ys.min()
        repeat(MAX_RANDOM_TRIES) {
            val x = west + random.nextDouble() * width
            val y = south + random.nextDouble() * height
            if (contains(x, y) && edgeDistance(x, y) >= inset) return x to y
        }
        // A thin shape fills little of its bounding box. A fixed point alone would leave its roam with no movement.
        val y = south + random.nextDouble() * height
        val widest = crossings(y).chunked(2).maxByOrNull { (a, b) -> b - a }
        val x = widest?.let { (a, b) -> (a + b) / 2.0 }
        return if (x != null && contains(x, y)) x to y else interior.x to interior.y
    }

    fun nearestInside(
        x: Double,
        y: Double,
    ): Pair<Double, Double> {
        var best = interior.x to interior.y
        var bestDistance = Double.MAX_VALUE
        forEachEdge { ax, ay, bx, by ->
            val len = hypot(bx - ax, by - ay)
            if (len == 0.0) return@forEachEdge
            val ux = (bx - ax) / len
            val uy = (by - ay) / len
            val margin = min(TARGET_INSET_METERS, len / 2.0)
            val along = ((x - ax) * ux + (y - ay) * uy).coerceIn(margin, len - margin)
            // The deepest step off the edge that lands clear of every edge. A sharp corner only has room for a small one.
            for (step in listOf(1.0, -1.0, 0.25, -0.25, 0.05, -0.05)) {
                val px = ax + ux * along - uy * step * TARGET_INSET_METERS
                val py = ay + uy * along + ux * step * TARGET_INSET_METERS
                if (!contains(px, py) || edgeDistance(px, py) < abs(step) * TARGET_INSET_METERS / 2.0) continue
                val distance = hypot(px - x, py - y)
                if (distance < bestDistance) {
                    best = px to py
                    bestDistance = distance
                }
                break
            }
        }
        return best
    }
}
