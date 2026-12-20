package com.locationjoystick.core.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * A rectangle that confines a walk-around roam. [sw] and [ne] are the corners of the unrotated box;
 * the box turns clockwise from north by [angleDeg] about its centre.
 *
 * All geometry runs in a local east/north metre frame about the centre. A bounding-box test is wrong
 * for a rotated box, so every caller must go through these functions.
 */
data class RoamArea(
    val sw: LatLng,
    val ne: LatLng,
    val angleDeg: Double = 0.0,
) {
    /** Handles of [corners], in the box's own frame: SW, NW, NE, SE. */
    enum class Corner(
        internal val signE: Int,
        internal val signN: Int,
    ) {
        SW(-1, -1),
        NW(-1, 1),
        NE(1, 1),
        SE(1, -1),
        ;

        val opposite: Corner get() = entries[(ordinal + 2) % 4]
    }

    private val centerLat get() = (sw.latitude + ne.latitude) / 2.0
    private val centerLng get() = (sw.longitude + ne.longitude) / 2.0
    private val mPerDegLng get() = M_PER_DEG_LAT * cos(Math.toRadians(centerLat))
    private val rad get() = Math.toRadians(angleDeg)

    val center: LatLng get() = LatLng(centerLat, centerLng)
    val widthMeters: Double get() = (ne.longitude - sw.longitude) * mPerDegLng
    val heightMeters: Double get() = (ne.latitude - sw.latitude) * M_PER_DEG_LAT

    /** Metre offset of [p] from the centre, east and north, in world axes. */
    private fun toWorld(p: LatLng): Pair<Double, Double> =
        (p.longitude - centerLng) * mPerDegLng to (p.latitude - centerLat) * M_PER_DEG_LAT

    private fun fromWorld(
        e: Double,
        n: Double,
    ): LatLng = LatLng(centerLat + n / M_PER_DEG_LAT, centerLng + e / mPerDegLng)

    /** World offset to box-frame offset: turns the point back counter-clockwise by the angle. */
    private fun toBox(
        e: Double,
        n: Double,
    ): Pair<Double, Double> = (e * cos(rad) - n * sin(rad)) to (e * sin(rad) + n * cos(rad))

    /** Box-frame offset to world offset: turns the point clockwise by the angle. */
    private fun toWorldFromBox(
        e: Double,
        n: Double,
    ): Pair<Double, Double> = (e * cos(rad) + n * sin(rad)) to (-e * sin(rad) + n * cos(rad))

    private fun boxOffset(p: LatLng): Pair<Double, Double> = toWorld(p).let { toBox(it.first, it.second) }

    fun contains(p: LatLng): Boolean {
        val (e, n) = boxOffset(p)
        return abs(e) <= widthMeters / 2.0 && abs(n) <= heightMeters / 2.0
    }

    /** Metres from [p] to the rectangle; zero inside. */
    fun distanceOutsideMeters(p: LatLng): Double {
        val (e, n) = boxOffset(p)
        return hypot(max(abs(e) - widthMeters / 2.0, 0.0), max(abs(n) - heightMeters / 2.0, 0.0))
    }

    private val insetMeters: Double get() = min(TARGET_INSET_METERS, min(widthMeters, heightMeters) / 4.0)

    /** The closest point of the rectangle, pulled in by the target inset so it is strictly inside. */
    fun nearestInside(p: LatLng): LatLng {
        val (e, n) = boxOffset(p)
        val limitE = widthMeters / 2.0 - insetMeters
        val limitN = heightMeters / 2.0 - insetMeters
        val (we, wn) = toWorldFromBox(e.coerceIn(-limitE, limitE), n.coerceIn(-limitN, limitN))
        return fromWorld(we, wn)
    }

    /** A uniformly random point strictly inside the rectangle. */
    fun randomPointInside(random: Random = Random): LatLng {
        val limitE = widthMeters / 2.0 - insetMeters
        val limitN = heightMeters / 2.0 - insetMeters
        val (we, wn) = toWorldFromBox((random.nextDouble() * 2 - 1) * limitE, (random.nextDouble() * 2 - 1) * limitN)
        return fromWorld(we, wn)
    }

    /** The four corners, in [Corner] order, with the rotation applied. */
    fun corners(): List<LatLng> =
        Corner.entries.map { c ->
            val (we, wn) = toWorldFromBox(c.signE * widthMeters / 2.0, c.signN * heightMeters / 2.0)
            fromWorld(we, wn)
        }

    /** The rectangle after dragging [corner] to [to]. The opposite corner stays where it is in the world. */
    fun dragCorner(
        corner: Corner,
        to: LatLng,
    ): RoamArea {
        val pinned = corners()[corner.opposite.ordinal]
        val (pe, pn) = toWorld(pinned)
        val (te, tn) = toWorld(to)
        val (de, dn) = toBox(te - pe, tn - pn)
        val sizeE = clampSide(abs(de), widthMeters)
        val sizeN = clampSide(abs(dn), heightMeters)
        val signE =
            if (de == 0.0) {
                corner.signE
            } else if (de > 0) {
                1
            } else {
                -1
            }
        val signN =
            if (dn == 0.0) {
                corner.signN
            } else if (dn > 0) {
                1
            } else {
                -1
            }
        val (ce, cn) = toWorldFromBox(signE * sizeE / 2.0, signN * sizeN / 2.0)
        val newCenter = fromWorld(pe + ce, pn + cn)
        return fromCenter(newCenter, sizeE, sizeN, angleDeg)
    }

    fun moveBy(
        dLat: Double,
        dLng: Double,
    ): RoamArea = copy(sw = LatLng(sw.latitude + dLat, sw.longitude + dLng), ne = LatLng(ne.latitude + dLat, ne.longitude + dLng))

    /** The rectangle turned so its top edge points at [touch], about the centre. */
    fun rotateTo(touch: LatLng): RoamArea {
        val (e, n) = toWorld(touch)
        if (e == 0.0 && n == 0.0) return this
        val bearing = Math.toDegrees(atan2(e, n))
        return copy(angleDeg = (bearing % 360.0 + 360.0) % 360.0)
    }

    /** True when both corners are finite and ordered, every side is within the limits and the angle is in [0, 360). */
    fun isValid(): Boolean =
        sw.isValid() &&
            ne.isValid() &&
            angleDeg.isFinite() &&
            angleDeg >= 0.0 &&
            angleDeg < 360.0 &&
            sw.latitude < ne.latitude &&
            sw.longitude < ne.longitude &&
            widthMeters in SIDE_MIN_METERS..SIDE_MAX_METERS &&
            heightMeters in SIDE_MIN_METERS..SIDE_MAX_METERS

    companion object {
        /** Shortest side: fits one roam target and the excursion limit. */
        const val SIDE_MIN_METERS = 20.0

        /** Longest side: twice the radius maximum. */
        const val SIDE_MAX_METERS = 200_000.0

        /** How far a route leg may step outside the rectangle before it is dropped. */
        const val MAX_EXCURSION_METERS = 100.0

        private const val TARGET_INSET_METERS = 1.0

        // core:model has no core:common dependency; keep in sync with AppConstants.LocationConstants.EARTH_RADIUS_METERS.
        private const val M_PER_DEG_LAT = 6_371_000.0 * PI / 180.0

        private fun clampSide(
            wanted: Double,
            current: Double,
        ): Double = if (wanted.isNaN()) current else wanted.coerceIn(SIDE_MIN_METERS, SIDE_MAX_METERS)

        /** A rectangle of [widthM] by [heightM] about [center], turned by [angleDeg]. */
        fun fromCenter(
            center: LatLng,
            widthM: Double,
            heightM: Double,
            angleDeg: Double = 0.0,
        ): RoamArea {
            val dLat = heightM / 2.0 / M_PER_DEG_LAT
            val dLng = widthM / 2.0 / (M_PER_DEG_LAT * cos(Math.toRadians(center.latitude)))
            return RoamArea(
                sw = LatLng(center.latitude - dLat, center.longitude - dLng),
                ne = LatLng(center.latitude + dLat, center.longitude + dLng),
                angleDeg = angleDeg,
            )
        }
    }
}
