package com.locationjoystick.app.smoke

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.locationjoystick.app.privacy.AppUpdater
import com.locationjoystick.app.privacy.CloneInstaller
import com.locationjoystick.app.privacy.CloneStore
import com.locationjoystick.app.privacy.UpdatePrepareResult
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.OutputStream

/**
 * GitHub flavor only. The installed APK stands in for the release. A phone that aborts self-updates cannot be
 * reproduced here, so the test checks that the system installer can open the kept APK through the FileProvider.
 */
@RunWith(AndroidJUnit4::class)
class SystemInstallerFallbackSmokeTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dir = File(context.cacheDir, "system-installer-test")

    @After
    fun tearDown() {
        dir.deleteRecursively()
        File(context.cacheDir, "privacy-clone").deleteRecursively()
    }

    @Test
    fun system_installer_opens_the_kept_update_apk() {
        val release = File(context.applicationInfo.sourceDir).copyTo(File(dir, "release.apk"), overwrite = true)
        val ready = AppUpdater(context, CloneStore(File(dir, "store")), Dispatchers.IO).installable(release, isCopy = false)
        check(ready is UpdatePrepareResult.Ready) { "prepare failed: $ready" }

        val intent = CloneInstaller(context, Dispatchers.IO).systemInstallerIntent()

        assertNotNull(intent.resolveActivity(context.packageManager))
        // The debug APK is too large to read into memory.
        val sink =
            object : OutputStream() {
                override fun write(b: Int) = Unit

                override fun write(
                    b: ByteArray,
                    off: Int,
                    len: Int,
                ) = Unit
            }
        val bytes = context.contentResolver.openInputStream(intent.data!!)!!.use { it.copyTo(sink) }
        assertEquals(ready.apk.length(), bytes)
    }
}
