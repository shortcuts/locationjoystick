package com.locationjoystick.feature.widget.impl

import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Failure-rate benchmark of [ReconnectControlDetector] over the labelled corpus that scripts/reconnect_bench.py builds.
 * Not part of `make test`: the corpus is gitignored, so the build excludes this class unless `make reconnect-bench`
 * passes the corpus root. See docs/features/bluetooth-reconnect-tap.md, "Benchmark".
 *
 * A frame fails when the read could cost the user: an OFF frame that does not read OFF (no reconnect tap), or an ON or
 * no-control frame that reads OFF (a tap that is not a reconnect). A search-ring frame never fails: a tap during the
 * game's own search does not cancel the connect. An ON frame read as no control is neutral (never taps).
 * Every frame also runs on other screens, scaled by the short side as the game scales its HUD.
 */
class ReconnectDetectorBench {
    private class Row(
        val path: String,
        val screenW: Int,
        val screenH: Int,
        val truth: String,
        val group: String,
    ) {
        // Whole cycles or bursts go to one side, so the held-out side never sees a near copy of a dev frame.
        val heldOut get() = Math.floorMod(group.hashCode(), 10) < HELD_OUT_TENTHS
    }

    private class Tally {
        var frames = 0
        var missed = 0
        var falseTaps = 0
        val failures = mutableListOf<String>()

        val failRate get() = if (frames == 0) 0.0 else (missed + falseTaps).toDouble() / frames
    }

    @Test
    fun bench() {
        val root = File(checkNotNull(System.getProperty("reconnectBench")) { "Run through make reconnect-bench" })
        val rows =
            File(root, "bench/labels.csv").readLines().drop(1).filter { it.isNotBlank() }.map {
                val c = it.split(",")
                Row(c[0], c[1].toInt(), c[2].toInt(), c[3], c[4])
            }
        assertTrue("empty corpus", rows.isNotEmpty())
        val tallies = sortedMapOf<String, Tally>()
        for (row in rows) {
            val window = searchWindow(File(root, row.path), row)
            for ((sw, sh) in listOf(row.screenW to row.screenH) + OTHER_SCREENS) {
                val read = detectOn(window, row, sw, sh)?.state?.name ?: "NONE"
                val side = if (row.heldOut) "held-out" else "dev"
                for (key in listOf("$side all", "$side ${sw}x$sh")) {
                    val t = tallies.getOrPut(key) { Tally() }
                    t.frames++
                    val missed = row.truth == "OFF" && read != "OFF"
                    val falseTap = (row.truth == "ON" || row.truth == "NONE") && read == "OFF"
                    if (missed) t.missed++
                    if (falseTap) t.falseTaps++
                    if ((missed || falseTap) && key.endsWith("all")) t.failures += "${row.path} ${sw}x$sh truth=${row.truth} read=$read"
                }
            }
        }
        val report =
            buildString {
                appendLine("key frames missed falseTaps failRate")
                tallies.forEach { (k, t) -> appendLine("$k ${t.frames} ${t.missed} ${t.falseTaps} ${"%.4f".format(t.failRate)}") }
                // Held-out failures stay unnamed: reading them would tune the detector to the held-out frames.
                appendLine("dev failures:")
                tallies["dev all"]?.failures?.forEach { appendLine("  $it") }
            }
        println(report)
        File(root, "bench/report.txt").writeText(report)
    }

    /** The detector's search window of a frame at its own screen size, as ARGB, whether the file is a full screen or a crop. */
    private fun searchWindow(
        file: File,
        row: Row,
    ): BufferedImage {
        val img = ImageIO.read(file)
        val x0 = ReconnectControlDetector.searchX0(row.screenW)
        val y1 = ReconnectControlDetector.searchY1(row.screenH)
        val left = if (img.width == row.screenW) x0 else 0
        val out = BufferedImage(row.screenW - x0, y1, BufferedImage.TYPE_INT_ARGB)
        out.createGraphics().apply {
            drawImage(img.getSubimage(left, 0, minOf(img.width - left, out.width), minOf(img.height, y1)), 0, 0, null)
            dispose()
        }
        return out
    }

    /** Places [window] at the top right of a [sw]x[sh] search window, scaled by the short side; uncovered pixels stay gray. */
    private fun detectOn(
        window: BufferedImage,
        row: Row,
        sw: Int,
        sh: Int,
    ): ReconnectControl? {
        val k = minOf(sw, sh).toDouble() / minOf(row.screenW, row.screenH)
        val cw = maxOf(1, (window.width * k).toInt())
        val ch = maxOf(1, (window.height * k).toInt())
        val scaled =
            if (k == 1.0) {
                window
            } else {
                BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB).also {
                    it.createGraphics().apply {
                        setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                        drawImage(window, 0, 0, cw, ch, null)
                        dispose()
                    }
                }
            }
        val x0 = ReconnectControlDetector.searchX0(sw)
        val y1 = ReconnectControlDetector.searchY1(sh)
        val w = sw - x0
        val px = IntArray(w * y1) { GRAY }
        for (y in 0 until minOf(y1, scaled.height)) {
            for (x in 0 until minOf(w, scaled.width)) px[y * w + (w - 1 - x)] = scaled.getRGB(scaled.width - 1 - x, y)
        }
        return ReconnectControlDetector.detect(px, sw, sh, cropX = x0)
    }

    private companion object {
        const val HELD_OUT_TENTHS = 3
        const val GRAY = 0xFF808080.toInt()

        // HD+, QHD+ and a landscape tablet or unfolded foldable.
        val OTHER_SCREENS = listOf(720 to 1600, 1440 to 3120, 2560 to 1600)
    }
}
