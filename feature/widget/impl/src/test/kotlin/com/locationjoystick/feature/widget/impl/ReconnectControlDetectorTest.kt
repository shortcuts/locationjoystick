package com.locationjoystick.feature.widget.impl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

// 486x819 top-right crops of a 1080x2340 screen: 819 rows is searchY1 and 486 columns is the width past searchX0.
private const val SEARCH_SCREEN_WIDTH = 1080
private const val SEARCH_SCREEN_HEIGHT = 2340

/** Real night-map screenshots, 864x1920, control at about (791, 240) in both states. */
class ReconnectControlDetectorTest {
    private class Shot(
        val pixels: IntArray,
        val width: Int,
        val height: Int,
    )

    private fun load(path: String): Shot {
        val img = ImageIO.read(checkNotNull(javaClass.classLoader.getResourceAsStream(path)) { "Missing fixture $path" })
        val px = IntArray(img.width * img.height)
        img.getRGB(0, 0, img.width, img.height, px, 0, img.width)
        return Shot(px, img.width, img.height)
    }

    private fun detect(path: String): ReconnectControl? = load(path).let { ReconnectControlDetector.detect(it.pixels, it.width, it.height) }

    private fun assertNearControl(c: ReconnectControl) {
        assertTrue("x=${c.centerX}", abs(c.centerX - 791) <= 6)
        assertTrue("y=${c.centerY}", abs(c.centerY - 240) <= 6)
    }

    @Test
    fun connected_readsOn() {
        val c = checkNotNull(detect("reconnect/hud_on_night.png"))
        assertEquals(ReconnectState.ON, c.state)
        assertNearControl(c)
    }

    @Test
    fun disconnected_readsOff() {
        val c = checkNotNull(detect("reconnect/hud_off_night.png"))
        assertEquals(ReconnectState.OFF, c.state)
        assertNearControl(c)
    }

    @Test
    fun `detect on a cropped region with offset returns the same control as the full frame`() {
        for (path in listOf("reconnect/hud_on_night.png", "reconnect/hud_off_night.png")) {
            val s = load(path)
            val x0 = ReconnectControlDetector.searchX0(s.width)
            val y1 = ReconnectControlDetector.searchY1(s.height)
            val stride = s.width - x0
            val cropped = IntArray(stride * y1) { s.pixels[(it / stride) * s.width + x0 + it % stride] }
            val full = checkNotNull(ReconnectControlDetector.detect(s.pixels, s.width, s.height))
            val crop = checkNotNull(ReconnectControlDetector.detect(cropped, s.width, s.height, cropX = x0))
            assertEquals(path, full, crop)
        }
    }

    private fun detectCrop(path: String): ReconnectControl? {
        val s = load(path)
        return ReconnectControlDetector.detect(
            s.pixels,
            SEARCH_SCREEN_WIDTH,
            SEARCH_SCREEN_HEIGHT,
            cropX = ReconnectControlDetector.searchX0(SEARCH_SCREEN_WIDTH),
        )
    }

    private fun assertCropControl(
        path: String,
        state: ReconnectState,
    ) {
        val c = checkNotNull(detectCrop(path))
        assertEquals(state, c.state)
        assertTrue("x=${c.centerX}", abs(c.centerX - 987) <= 6)
        assertTrue("y=${c.centerY}", abs(c.centerY - 299) <= 6)
    }

    @Test
    fun searchRing_readsSearching_wherever_theArcIs() {
        assertCropControl("reconnect/ring_a.png", ReconnectState.SEARCHING)
        assertCropControl("reconnect/ring_b.png", ReconnectState.SEARCHING)
    }

    @Test
    fun idleOffBesideBusyMap_readsOff() = assertCropControl("reconnect/ring_idle_off.png", ReconnectState.OFF)

    // The OFF ball is translucent: its lower half blends into the skyline building behind it, so the two form one flat region.
    @Test
    fun translucentOffOverSameColourBackground_readsOff() =
        assertCropControl("reconnect/off_translucent_over_skyline.png", ReconnectState.OFF)

    // The upper half takes the colour of the area beside it, so the two form one flat region and no whole upper half exists.
    @Test
    fun translucentOffUpperHalfMergedIntoBackground_readsOff() =
        assertCropControl("reconnect/off_upper_merged_into_background.png", ReconnectState.OFF)

    /**
     * Places the 1080x2340 crop [path] at the top right of a [screenWidth]x[screenHeight] search window, scaled by the
     * short side as the game scales its HUD. Rows or columns the crop does not cover stay gray.
     */
    private fun detectCropOnScreen(
        path: String,
        screenWidth: Int,
        screenHeight: Int,
    ): Pair<ReconnectControl?, Float> {
        val k = minOf(screenWidth, screenHeight) / SEARCH_SCREEN_WIDTH.toFloat()
        val s = load(path)
        val cw = (s.width * k).toInt()
        val ch = (s.height * k).toInt()
        val scaled = scaled(path, cw, ch)
        val x0 = ReconnectControlDetector.searchX0(screenWidth)
        val y1 = ReconnectControlDetector.searchY1(screenHeight)
        val w = screenWidth - x0
        val px = IntArray(w * y1) { 0xFF808080.toInt() }
        for (y in 0 until minOf(y1, ch)) {
            for (x in 0 until minOf(w, cw)) px[y * w + (w - 1 - x)] = scaled.pixels[y * cw + (cw - 1 - x)]
        }
        return ReconnectControlDetector.detect(px, screenWidth, screenHeight, cropX = x0) to k
    }

    @Test
    fun translucentOffOverSameColourBackground_readsOff_onOtherScreens() {
        // Taller 20:9, QHD+, HD+ and a landscape tablet or unfolded foldable.
        for (path in listOf("reconnect/off_translucent_over_skyline.png", "reconnect/off_upper_merged_into_background.png")) {
            for ((sw, sh) in listOf(1080 to 2400, 1440 to 3120, 720 to 1600, 2560 to 1600)) {
                val (c, k) = detectCropOnScreen(path, sw, sh)
                val got = checkNotNull(c) { "$path ${sw}x$sh: no control" }
                assertEquals("$path ${sw}x$sh", ReconnectState.OFF, got.state)
                assertTrue("$path ${sw}x$sh x=${got.centerX}", abs(got.centerX - (sw - (SEARCH_SCREEN_WIDTH - 987) * k)) <= 6 * k + 2)
                assertTrue("$path ${sw}x$sh y=${got.centerY}", abs(got.centerY - 299 * k) <= 6 * k + 2)
            }
        }
    }

    // The reward pill covers the top half and the strip under the dot, so no whole ball exists; only the hint reads it.
    @Test
    fun pillOverBall_readsOn_onlyWithAHintAtTheBall() {
        val s = load("reconnect/pill_over_ball.png")
        val x0 = ReconnectControlDetector.searchX0(SEARCH_SCREEN_WIDTH)

        fun detect(hint: ReconnectControl?) =
            ReconnectControlDetector.detect(s.pixels, SEARCH_SCREEN_WIDTH, SEARCH_SCREEN_HEIGHT, cropX = x0, hint = hint)
        assertNull(detect(null))
        assertNull(detect(ReconnectControl(ReconnectState.ON, 900, 500)))
        val c = checkNotNull(detect(ReconnectControl(ReconnectState.OFF, 987, 299)))
        assertEquals(ReconnectState.ON, c.state)
        assertTrue("x=${c.centerX}", abs(c.centerX - 986) <= 6)
        assertTrue("y=${c.centerY}", abs(c.centerY - 303) <= 6)
    }

    @Test
    fun hintNeverReadsOff() {
        val s = load("reconnect/screen_without_control.png")
        assertNull(ReconnectControlDetector.detect(s.pixels, s.width, s.height, hint = ReconnectControl(ReconnectState.OFF, 791, 240)))
    }

    private fun mapped(
        path: String,
        f: (Int, Int, Int) -> Triple<Int, Int, Int>,
    ): Shot {
        val s = load(path)
        val px =
            IntArray(s.pixels.size) {
                val p = s.pixels[it]
                val (r, g, b) = f((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
                (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
            }
        return Shot(px, s.width, s.height)
    }

    private fun Shot.detect() = ReconnectControlDetector.detect(pixels, width, height)

    private fun dim(path: String) = mapped(path) { r, g, b -> Triple(r * 6 / 10, g * 6 / 10, b * 6 / 10) }

    private fun tint(path: String) = mapped(path) { r, g, b -> Triple(r * 9 / 10, g, b * 8 / 10) }

    private fun scaled(
        path: String,
        newWidth: Int,
        newHeight: Int,
    ): Shot {
        val s = load(path)
        val src = BufferedImage(s.width, s.height, BufferedImage.TYPE_INT_ARGB)
        src.setRGB(0, 0, s.width, s.height, s.pixels, 0, s.width)
        val dst = BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB)
        val g = dst.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(src, 0, 0, newWidth, newHeight, null)
        g.dispose()
        val px = IntArray(newWidth * newHeight)
        dst.getRGB(0, 0, newWidth, newHeight, px, 0, newWidth)
        return Shot(px, newWidth, newHeight)
    }

    private fun assertRead(
        c: ReconnectControl?,
        state: ReconnectState,
        scale: Float = 1f,
        tolPx: Float = 6f,
    ) {
        val got = checkNotNull(c)
        assertEquals(state, got.state)
        assertTrue("x=${got.centerX}", abs(got.centerX - 791 * scale) <= tolPx)
        assertTrue("y=${got.centerY}", abs(got.centerY - 240 * scale) <= tolPx)
    }

    @Test
    fun dimmedOn_stillReadsOn() = assertRead(dim("reconnect/hud_on_night.png").detect(), ReconnectState.ON)

    @Test
    fun dimmedOff_stillReadsOff() = assertRead(dim("reconnect/hud_off_night.png").detect(), ReconnectState.OFF)

    @Test
    fun tintedOn_stillReadsOn() = assertRead(tint("reconnect/hud_on_night.png").detect(), ReconnectState.ON)

    @Test
    fun tintedOff_stillReadsOff() = assertRead(tint("reconnect/hud_off_night.png").detect(), ReconnectState.OFF)

    @Test
    fun scaledTo1080x2400_readsBothStates() {
        val k = 1080f / 864f
        assertRead(scaled("reconnect/hud_on_night.png", 1080, 2400).detect(), ReconnectState.ON, k, 1f * k + 6)
        assertRead(scaled("reconnect/hud_off_night.png", 1080, 2400).detect(), ReconnectState.OFF, k, 1f * k + 6)
    }

    @Test
    fun scaledTo691x1536_readsBothStates() {
        val k = 691f / 864f
        assertRead(scaled("reconnect/hud_on_night.png", 691, 1536).detect(), ReconnectState.ON, k, 8f)
        assertRead(scaled("reconnect/hud_off_night.png", 691, 1536).detect(), ReconnectState.OFF, k, 8f)
    }

    @Test
    fun wideLandscapeScreen_stillReadsOff() {
        val s = load("reconnect/hud_off_night.png")
        val w = 2560
        val h = 1600
        val px = IntArray(w * h) { 0xFF202020.toInt() }
        val half = 60
        val dx = w - 140
        val dy = 200
        for (y in -half until half) {
            for (x in -half until half) px[(dy + y) * w + dx + x] = s.pixels[(240 + y) * s.width + 791 + x]
        }
        val c = checkNotNull(ReconnectControlDetector.detect(px, w, h))
        assertEquals(ReconnectState.OFF, c.state)
        assertTrue("x=${c.centerX}", abs(c.centerX - dx) <= 6)
    }

    /** The Max Potion icon in the item bag reads as an OFF ball at 1100 of 1440 px, and two taps opened it. */
    @Test
    fun ballShapeAwayFromTheRightEdge_readsNull() {
        val s = load("reconnect/hud_off_night.png")
        val w = s.width + 130
        val px = IntArray(w * s.height) { i -> if (i % w < s.width) s.pixels[i / w * s.width + i % w] else 0xFF202020.toInt() }
        assertNull(ReconnectControlDetector.detect(px, w, s.height))
    }

    @Test
    fun grayscaleBall_readsOff() {
        val gray = mapped("reconnect/hud_on_night.png") { r, g, b -> ((r + g + b) / 3).let { Triple(it, it, it) } }
        assertEquals(ReconnectState.OFF, checkNotNull(gray.detect()).state)
    }

    private fun isDotColor(
        dot: Int,
        r: Int,
        g: Int,
        b: Int,
    ) = abs(r - ((dot shr 16) and 0xFF)) <= 30 && abs(g - ((dot shr 8) and 0xFF)) <= 30 && abs(b - (dot and 0xFF)) <= 30

    /** Recolours the ball's halves (a 40 px box around the control), keeping pixels near the dot color. */
    private fun halvesRecolored(
        path: String,
        f: (Int, Int, Int) -> Triple<Int, Int, Int>,
    ): Shot {
        val s = load(path)
        val dot = s.pixels[240 * s.width + 791]
        val px =
            IntArray(s.pixels.size) {
                val p = s.pixels[it]
                val (r, g, b) = Triple((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
                val inBall = abs(it % s.width - 791) <= 40 && abs(it / s.width - 240) <= 40
                if (!inBall || isDotColor(dot, r, g, b)) {
                    p
                } else {
                    val (nr, ng, nb) = f(r, g, b)
                    (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        return Shot(px, s.width, s.height)
    }

    @Test
    fun otherAccessoryColours_stillReadBothStates() {
        val rotate = { r: Int, g: Int, b: Int -> Triple(b, r, g) }
        assertRead(halvesRecolored("reconnect/hud_on_night.png", rotate).detect(), ReconnectState.ON)
        assertRead(halvesRecolored("reconnect/hud_off_night.png", rotate).detect(), ReconnectState.OFF)
    }

    @Test
    fun nonGreenBrightDot_returnsNull() {
        val s = load("reconnect/hud_off_night.png")
        val dot = s.pixels[240 * s.width + 791]
        val white =
            mapped("reconnect/hud_off_night.png") { r, g, b ->
                if (isDotColor(dot, r, g, b) && abs(r - 47) <= 30) Triple(250, 250, 250) else Triple(r, g, b)
            }
        assertNull(white.detect())
    }

    @Test
    fun blackDot_readsOff() {
        val s = load("reconnect/hud_on_night.png")
        val dot = s.pixels[240 * s.width + 791]
        val black = mapped("reconnect/hud_on_night.png") { r, g, b -> if (isDotColor(dot, r, g, b)) Triple(0, 0, 0) else Triple(r, g, b) }
        assertEquals(ReconnectState.OFF, checkNotNull(black.detect()).state)
    }

    @Test
    fun screenWithoutControl_returnsNull() {
        assertNull(detect("reconnect/screen_without_control.png"))
    }

    @Test
    fun blank_returnsNull() {
        assertNull(ReconnectControlDetector.detect(IntArray(200 * 400), 200, 400))
    }

    /**
     * Device corpus from scripts/reconnect_matrix.py corpus. Runs only when RECONNECT_FIXTURE_DIR is set.
     * Filenames are `<on|off|search>_<day|night>_<min|max>_<device>.png`; the prefix is the expected state.
     */
    @Test
    fun deviceCorpus_classifiesEveryFileAsItsLabel() {
        val dir = System.getenv("RECONNECT_FIXTURE_DIR")
        assumeTrue("RECONNECT_FIXTURE_DIR not set", !dir.isNullOrBlank())
        val files = File(dir).listFiles { f -> f.name.endsWith(".png") }.orEmpty().sortedBy { it.name }
        assumeTrue("no .png files in $dir", files.isNotEmpty())
        val misclassified =
            files.mapNotNull { f ->
                val expected =
                    when {
                        f.name.startsWith("on_") -> ReconnectState.ON
                        f.name.startsWith("search_") -> ReconnectState.SEARCHING
                        else -> ReconnectState.OFF
                    }
                val img = ImageIO.read(f)
                val px = IntArray(img.width * img.height)
                img.getRGB(0, 0, img.width, img.height, px, 0, img.width)
                val got = ReconnectControlDetector.detect(px, img.width, img.height)?.state
                if (got == expected) null else "${f.name}: expected $expected, got $got"
            }
        assertTrue("misclassified: $misclassified", misclassified.isEmpty())
    }
}
