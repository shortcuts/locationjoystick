package com.locationjoystick.feature.widget.impl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NoControlCropArchiveTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun archive(maxFiles: Int = 100) = NoControlCropArchive(tmp.root, maxFiles) { _, _, _, f -> f.writeText("x") }

    private fun crop(argb: Int) = IntArray(48 * 64) { argb }

    @Test
    fun differentCrop_isSaved_andNearIdenticalCropIsSkipped() {
        val archive = archive()
        assertTrue(archive.save(crop(0xFF102030.toInt()), 48, 64))
        assertFalse(archive.save(crop(0xFF112131.toInt()), 48, 64))
        assertTrue(archive.save(crop(0xFFF0E0D0.toInt()), 48, 64))
        assertEquals(2, tmp.root.listFiles()!!.size)
    }

    @Test
    fun folderStaysUnderCap_dropsOldest() {
        val archive = archive(maxFiles = 2)
        listOf(0xFF000000, 0xFF404040, 0xFF808080, 0xFFC0C0C0).forEach { assertTrue(archive.save(crop(it.toInt()), 48, 64)) }
        assertEquals(2, tmp.root.listFiles()!!.size)
    }
}
