package com.locationjoystick.feature.widget.impl

import android.graphics.Bitmap
import java.io.File
import kotlin.math.abs

/**
 * Debug-only store of search crops the detector read as no control, pulled with `adb pull` to find the next blind spot.
 * The grid compare is size-independent, so a near-identical crop is skipped on any screen.
 */
internal class NoControlCropArchive(
    private val dir: File,
    private val maxFiles: Int = MAX_FILES,
    private val encode: (IntArray, Int, Int, File) -> Unit = ::encodePng,
) {
    private var last: IntArray? = null
    private var seq = 0

    fun save(
        pixels: IntArray,
        width: Int,
        height: Int,
    ): Boolean {
        val grid = sampleGrid(pixels, width, height)
        if (last?.let { meanAbsDiff(it, grid) < SAME_THRESHOLD } == true) return false
        dir.mkdirs()
        encode(pixels, width, height, File(dir, "crop_%013d_%05d.png".format(System.currentTimeMillis(), seq++)))
        last = grid
        dir
            .listFiles()
            ?.sortedBy { it.name }
            ?.dropLast(maxFiles)
            ?.forEach { it.delete() }
        return true
    }

    private fun sampleGrid(
        pixels: IntArray,
        width: Int,
        height: Int,
    ): IntArray = IntArray(GRID * GRID) { i -> pixels[(i / GRID * height / GRID) * width + (i % GRID * width / GRID)] }

    private fun meanAbsDiff(
        a: IntArray,
        b: IntArray,
    ): Int =
        a.indices.sumOf { i ->
            (0..16 step 8).sumOf { shift -> abs(((a[i] shr shift) and 0xFF) - ((b[i] shr shift) and 0xFF)) }
        } / (a.size * 3)

    companion object {
        const val MAX_FILES = 100
        private const val GRID = 16

        // Mean channel difference out of 255; below this the crop shows the same scene.
        private const val SAME_THRESHOLD = 4

        private fun encodePng(
            pixels: IntArray,
            width: Int,
            height: Int,
            file: File,
        ) {
            val bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }
}
