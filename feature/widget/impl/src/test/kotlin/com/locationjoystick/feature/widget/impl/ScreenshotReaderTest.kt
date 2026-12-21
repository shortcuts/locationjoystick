package com.locationjoystick.feature.widget.impl

import android.graphics.Bitmap
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenshotReaderTest {
    private val screenshot = mockk<Bitmap>(relaxed = true) { every { config } returns Bitmap.Config.HARDWARE }

    @Test
    fun `a software copy that fails reads nothing and recycles the screenshot`() =
        runTest {
            every { screenshot.copy(any(), any()) } returns null

            assertNull(readSoftwareCopy(screenshot) { it.width })

            verify(exactly = 1) { screenshot.recycle() }
        }

    @Test
    fun `a read cancelled before the copy still recycles the screenshot`() =
        runTest {
            launch {
                cancel()
                readSoftwareCopy(screenshot) { it.width }
            }.join()

            verify(exactly = 1) { screenshot.recycle() }
        }
}
