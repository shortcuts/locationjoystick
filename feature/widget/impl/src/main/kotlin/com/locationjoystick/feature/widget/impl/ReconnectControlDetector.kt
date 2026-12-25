package com.locationjoystick.feature.widget.impl

import com.locationjoystick.core.common.constants.AppConstants.ReconnectTapConstants
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class ReconnectState { ON, OFF, SEARCHING }

/** [centerX]/[centerY] are screen pixels at the ball's center; [state] is what its colors say. */
data class ReconnectControl(
    val state: ReconnectState,
    val centerX: Int,
    val centerY: Int,
)

/**
 * Finds the companion-device control in a screenshot and reads whether it is connected.
 *
 * Pure over ARGB pixels (no Bitmap) so it tests on the JVM. No fixed colors and no text, so it holds
 * in every UI language, theme and brightness. It finds the ball by shape (an upper half and a lower
 * half stacked into a circle, with a dot across the split line) among the window's flat-color
 * regions, then classifies from the dot's color alone: ON is a green dot, OFF is a dark non-green
 * dot. An OFF ball inside the game's own search ring (a
 * near-white arc that spins around it) reads SEARCHING instead: the game is already connecting. Returns null for anything it cannot positively
 * read; null never means "tap".
 */
object ReconnectControlDetector {
    // A pixel is flat when every in-window neighbor differs by at most this per channel.
    private const val FLAT_STEP = 4
    private const val MIN_PIXELS = 12

    // Ball diameter ~7.2% of the short screen side, so wide screens (foldable, tablet) keep the same fraction; a half is a semicircle.
    private const val MIN_HALF_WIDTH = 0.03f
    private const val MAX_HALF_WIDTH = 0.10f
    private const val MIN_HALF_ASPECT = 0.2f
    private const val MAX_HALF_ASPECT = 0.6f

    // The game draws the ball at a fixed inset from the right edge, 0.085 to 0.09 of the short side on every phone measured. The
    // Max Potion icon of the item bag passes every shape test and sits at 0.236.
    private const val MAX_RIGHT_INSET = 0.16f

    // A merged half is clipped to this many radii of the other half (anti-aliased rim), then must fill this share of the
    // half-disc. Measured: the ball's lower half fills about 0.76, the dot alone 0.14.
    private const val CLIP_RADIUS = 1.1f
    private const val MIN_CLIP_FILL = 0.5f

    // Search ring: a near-white arc at this many ball radii that spins, so it is counted in sectors, not at one angle.
    private const val RING_INNER = 1.15f
    private const val RING_OUTER = 1.55f
    private const val RING_SECTORS = 24
    private const val RING_WHITE_MIN = 190
    private const val RING_WHITE_SPREAD = 45
    private const val RING_SECTOR_SHARE = 0.3f

    // The arc is brighter than the map just outside it; a pale sky is as bright outside as inside, so it is no ring.
    // Measured at a contrast of 10: ring frames keep 8 to 10 sectors, a pale sky behind an idle OFF ball 2.
    private const val RING_OUTSIDE_INNER = 1.6f
    private const val RING_OUTSIDE_OUTER = 1.9f
    private const val RING_MIN_CONTRAST = 10

    // Measured on device frames: ring frames fill 9 to 12 sectors, idle OFF frames 0.
    private const val RING_MIN_SECTORS = 6

    /** First screen column and one past the last row of the search window; the caller crops to these. */
    fun searchX0(width: Int): Int = (width * ReconnectTapConstants.SEARCH_X_MIN_PCT).toInt()

    fun searchY1(height: Int): Int = (height * ReconnectTapConstants.SEARCH_Y_MAX_PCT).toInt()

    // The dot is about 2.3% of the short side on every screen size and density measured; the ball does not scale with dp.
    private const val MIN_DOT_WIDTH = 0.012f
    private const val MAX_DOT_WIDTH = 0.05f
    private const val DOT_HINT_REACH = 0.03f

    /**
     * [cropX] is the screen column of `pixels[0]`: a caller may pass only the columns from [searchX0] on
     * (row stride `width - cropX`, row 0 is screen row 0). Results stay in screen coordinates.
     * [hint] is the last control read on this screen: when no whole ball is found, a green dot at that spot
     * still reads ON. The game's item reward pill hides a half of the ball while the companion spins a stop,
     * and ON never taps, so the shortcut adds no tap path.
     */
    fun detect(
        pixels: IntArray,
        width: Int,
        height: Int,
        cropX: Int = 0,
        hint: ReconnectControl? = null,
    ): ReconnectControl? {
        val x0 = searchX0(width)
        val y1 = searchY1(height)
        require(cropX <= x0) { "cropX $cropX is right of the search window at $x0" }
        val regions = flatRegions(pixels, width, x0, y1, cropX)
        val flats = regions.flats
        val shortSide = minOf(width, height)

        fun isHalf(f: Flat) =
            f.width >= shortSide * MIN_HALF_WIDTH &&
                f.width <= shortSide * MAX_HALF_WIDTH &&
                f.height >= f.width * MIN_HALF_ASPECT &&
                f.height <= f.width * MAX_HALF_ASPECT
        val halves = flats.filter(::isHalf)
        var off: ReconnectControl? = null
        // The OFF ball is translucent, so one half can merge with a same-colour background into one region.
        val wholeOrLowerMerged =
            halves.flatMap { u ->
                halves
                    .filter { stacked(u, it) }
                    .ifEmpty {
                        flats.mapNotNull { clippedHalf(u, it, regions, below = true) }.filter { isHalf(it) && stacked(u, it) }
                    }.map { u to it }
            }
        val upperMerged =
            halves.filter { l -> halves.none { stacked(it, l) } }.flatMap { l ->
                flats.mapNotNull { clippedHalf(l, it, regions, below = false) }.filter { isHalf(it) && stacked(it, l) }.map { it to l }
            }
        for ((u, l) in wholeOrLowerMerged + upperMerged) {
            val split = (u.bottom + l.top) / 2
            val dot = flats.firstOrNull { isDot(it, l, split) } ?: continue
            if (width - dot.centerX > shortSide * MAX_RIGHT_INSET) continue
            when (stateOf(l, dot)) {
                ReconnectState.ON -> return ReconnectControl(ReconnectState.ON, dot.centerX, dot.centerY)
                ReconnectState.SEARCHING -> Unit
                ReconnectState.OFF ->
                    if (off == null) {
                        val ring = hasSearchRing(pixels, width, y1, cropX, dot.centerX, split, l.width / 2f)
                        off = ReconnectControl(if (ring) ReconnectState.SEARCHING else ReconnectState.OFF, dot.centerX, split)
                    }
                null -> Unit
            }
        }
        if (off != null || hint == null) return off
        val dot =
            flats.firstOrNull {
                it.width >= shortSide * MIN_DOT_WIDTH &&
                    it.width <= shortSide * MAX_DOT_WIDTH &&
                    it.height >= 0.6f * it.width &&
                    it.height <= 1.6f * it.width &&
                    abs(it.centerX - hint.centerX) <= shortSide * DOT_HINT_REACH &&
                    abs(it.centerY - hint.centerY) <= shortSide * DOT_HINT_REACH &&
                    isGreen(it)
            } ?: return null
        return ReconnectControl(ReconnectState.ON, dot.centerX, dot.centerY)
    }

    /**
     * True when the band around the ball holds near-white pixels, brighter than the band outside it, in at least
     * [RING_MIN_SECTORS] sectors.
     */
    private fun hasSearchRing(
        pixels: IntArray,
        width: Int,
        y1: Int,
        cropX: Int,
        cx: Int,
        cy: Int,
        radius: Float,
    ): Boolean {
        val stride = width - cropX
        val total = IntArray(RING_SECTORS)
        val white = IntArray(RING_SECTORS)
        val gray = LongArray(RING_SECTORS)
        val outside = IntArray(RING_SECTORS)
        val outsideGray = LongArray(RING_SECTORS)
        val reach = (radius * RING_OUTSIDE_OUTER).toInt() + 1
        for (y in maxOf(cy - reach, 0)..minOf(cy + reach, y1 - 1)) {
            for (x in maxOf(cx - reach, cropX)..minOf(cx + reach, width - 1)) {
                val d = hypot((x - cx).toFloat(), (y - cy).toFloat())
                val inBand = d >= radius * RING_INNER && d <= radius * RING_OUTER
                if (!inBand && (d < radius * RING_OUTSIDE_INNER || d > radius * RING_OUTSIDE_OUTER)) continue
                val sector = (atan2((y - cy).toFloat(), (x - cx).toFloat()) / (2 * PI) * RING_SECTORS).toInt().mod(RING_SECTORS)
                val p = pixels[y * stride + (x - cropX)]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                if (!inBand) {
                    outside[sector]++
                    outsideGray[sector] += (r + g + b) / 3
                    continue
                }
                total[sector]++
                gray[sector] += (r + g + b) / 3
                if (minOf(r, g, b) >= RING_WHITE_MIN && maxOf(r, g, b) - minOf(r, g, b) <= RING_WHITE_SPREAD) white[sector]++
            }
        }
        return total.indices.count {
            total[it] > 0 &&
                white[it] >= RING_SECTOR_SHARE * total[it] &&
                outside[it] > 0 &&
                gray[it] / total[it] - outsideGray[it] / outside[it] >= RING_MIN_CONTRAST
        } >= RING_MIN_SECTORS
    }

    /**
     * The pixels of [f] inside the half-disc under (or, when not [below], over) the half [a], as a region of their own. Null when they
     * fill too little of that half-disc to be the other half, which rejects the dot and thin background strips.
     */
    private fun clippedHalf(
        a: Flat,
        f: Flat,
        regions: Regions,
        below: Boolean,
    ): Flat? {
        if (f === a || f.right < a.left || f.left > a.right) return null
        val gap = 0.15f * a.width
        if (below && (f.bottom <= a.bottom || f.top > a.bottom + gap)) return null
        if (!below && (f.top >= a.top || f.bottom < a.top - gap)) return null
        val radius = a.width / 2f
        val reach = radius * CLIP_RADIUS
        val cx = (a.left + a.right) / 2f
        val cy = (if (below) a.bottom else a.top).toFloat()
        val rows =
            if (below) {
                maxOf(f.top, a.bottom + 1)..minOf(f.bottom, (cy + reach).toInt())
            } else {
                maxOf(f.top, (cy - reach).toInt())..minOf(f.bottom, a.top - 1)
            }
        var l = Int.MAX_VALUE
        var t = Int.MAX_VALUE
        var r = Int.MIN_VALUE
        var b = Int.MIN_VALUE
        var n = 0
        var sr = 0L
        var sg = 0L
        var sb = 0L
        for (y in rows) {
            for (x in maxOf(f.left, (cx - reach).toInt())..minOf(f.right, (cx + reach).toInt())) {
                if (regions.label(x, y) != f.id || hypot(x - cx, y - cy) > reach) continue
                val p = regions.pixel(x, y)
                l = minOf(l, x)
                r = maxOf(r, x)
                t = minOf(t, y)
                b = maxOf(b, y)
                sr += (p shr 16) and 0xFF
                sg += (p shr 8) and 0xFF
                sb += p and 0xFF
                n++
            }
        }
        if (n < MIN_CLIP_FILL * PI * radius * radius / 2) return null
        return Flat(f.id, l, t, r, b, (sr / n).toInt(), (sg / n).toInt(), (sb / n).toInt())
    }

    /** [u] sits directly above [l], both about as wide and as centered as one ball's halves, forming a circle. */
    private fun stacked(
        u: Flat,
        l: Flat,
    ): Boolean {
        if (u === l) return false
        val w = l.width
        val gap = l.top - u.bottom
        val unionW = maxOf(u.right, l.right) - minOf(u.left, l.left) + 1
        val unionH = l.bottom - u.top + 1
        return abs(u.width - w) <= 0.2f * w &&
            abs(u.centerX - l.centerX) <= 0.1f * w &&
            gap >= 0 &&
            gap <= 0.15f * w &&
            unionH >= 0.85f * unionW &&
            unionH <= 1.15f * unionW
    }

    /** The center dot straddles the split line of the ball whose lower half is [l]. */
    private fun isDot(
        f: Flat,
        l: Flat,
        split: Int,
    ): Boolean {
        val w = l.width
        return f.width >= 0.12f * w &&
            f.width <= 0.5f * w &&
            f.height >= 0.12f * w &&
            f.height <= 0.5f * w &&
            abs(f.centerX - l.centerX) <= 0.1f * w &&
            abs(f.centerY - split) <= 0.2f * w
    }

    /**
     * Reads the center dot alone, relative to the ball, so brightness, tint and the half colors do not matter.
     * ON: green dot. OFF: non-green dot darker than the lower half.
     */
    private fun stateOf(
        l: Flat,
        d: Flat,
    ): ReconnectState? {
        if (isGreen(d)) return ReconnectState.ON
        val dotGreen = d.g - maxOf(d.r, d.b)
        val darkDot = dotGreen < 0.1f * d.g + 5 && d.r + d.g + d.b <= 0.7f * (l.r + l.g + l.b)
        return if (darkDot) ReconnectState.OFF else null
    }

    private fun isGreen(d: Flat): Boolean {
        val dotGreen = d.g - maxOf(d.r, d.b)
        return dotGreen > 0 && dotGreen >= 0.4f * d.g
    }

    /** A flat region: its label in [Regions], bounding box and mean color. */
    private class Flat(
        val id: Int,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val r: Int,
        val g: Int,
        val b: Int,
    ) {
        val width get() = right - left + 1
        val height get() = bottom - top + 1
        val centerX get() = (left + right) / 2
        val centerY get() = (top + bottom) / 2
    }

    /** The flat regions of the search window, with each window pixel's region label so a region can be clipped later. */
    private class Regions(
        val flats: List<Flat>,
        private val labels: IntArray,
        private val pixels: IntArray,
        private val x0: Int,
        private val w: Int,
        private val stride: Int,
        private val cropX: Int,
    ) {
        fun label(
            x: Int,
            y: Int,
        ) = labels[y * w + x - x0]

        fun pixel(
            x: Int,
            y: Int,
        ) = pixels[y * stride + x - cropX]
    }

    /** 4-connected components of flat pixels (columns [x0] until [width], rows 0 until [y1]), at least [MIN_PIXELS] big. */
    private fun flatRegions(
        pixels: IntArray,
        width: Int,
        x0: Int,
        y1: Int,
        cropX: Int,
    ): Regions {
        val w = width - x0
        val stride = width - cropX
        if (w <= 0 || y1 <= 0) return Regions(emptyList(), IntArray(0), pixels, x0, 0, stride, cropX)

        fun at(
            x: Int,
            y: Int,
        ) = pixels[y * stride + (x0 - cropX) + x]

        fun close(
            a: Int,
            b: Int,
        ) = abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)) <= FLAT_STEP &&
            abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)) <= FLAT_STEP &&
            abs((a and 0xFF) - (b and 0xFF)) <= FLAT_STEP

        // 0: not flat. UNVISITED: flat, no region yet. Above 0: the region id.
        val label = IntArray(w * y1)
        for (y in 0 until y1) {
            for (x in 0 until w) {
                val p = at(x, y)
                val flat =
                    (x == 0 || close(p, at(x - 1, y))) &&
                        (x == w - 1 || close(p, at(x + 1, y))) &&
                        (y == 0 || close(p, at(x, y - 1))) &&
                        (y == y1 - 1 || close(p, at(x, y + 1)))
                if (flat) label[y * w + x] = UNVISITED
            }
        }
        val out = ArrayList<Flat>()
        val stack = ArrayDeque<Int>()
        var id = 0

        fun push(j: Int) {
            if (label[j] != UNVISITED) return
            label[j] = id
            stack.add(j)
        }
        for (start in label.indices) {
            if (label[start] != UNVISITED) continue
            id++
            push(start)
            var l = w
            var t = y1
            var rt = 0
            var b = 0
            var n = 0
            var sr = 0L
            var sg = 0L
            var sb = 0L
            while (stack.isNotEmpty()) {
                val i = stack.removeLast()
                val x = i % w
                val y = i / w
                l = minOf(l, x)
                rt = maxOf(rt, x)
                t = minOf(t, y)
                b = maxOf(b, y)
                val p = at(x, y)
                sr += (p shr 16) and 0xFF
                sg += (p shr 8) and 0xFF
                sb += p and 0xFF
                n++
                if (x > 0) push(i - 1)
                if (x < w - 1) push(i + 1)
                if (y > 0) push(i - w)
                if (y < y1 - 1) push(i + w)
            }
            if (n >= MIN_PIXELS) {
                out.add(Flat(id, x0 + l, t, x0 + rt, b, (sr / n).toInt(), (sg / n).toInt(), (sb / n).toInt()))
            }
        }
        return Regions(out, label, pixels, x0, w, stride, cropX)
    }

    private const val UNVISITED = -1
}
