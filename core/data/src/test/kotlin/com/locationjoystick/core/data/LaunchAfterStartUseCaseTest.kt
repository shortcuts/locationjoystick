package com.locationjoystick.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchAfterStartUseCaseTest {
    private val intent = mockk<Intent>(relaxed = true) { every { addFlags(any()) } returns this@mockk }
    private val pm = mockk<PackageManager> { every { getLaunchIntentForPackage("game") } returns intent }
    private val context =
        mockk<Context>(relaxed = true) {
            every { packageName } returns "com.locationjoystick.app"
            every { packageManager } returns pm
        }
    private val settings = SettingsRepository(FakeAppPreferencesDataSource())
    private val location = LocationRepository()
    private val useCase = LaunchAfterStartUseCase(context, settings, location)

    @Before
    fun setUp() {
        mockkStatic(Settings::class)
        every { Settings.canDrawOverlays(context) } returns true
    }

    @After
    fun tearDown() = unmockkStatic(Settings::class)

    private fun TestScope.tapStart() {
        backgroundScope.launch { useCase.launch() }
        runCurrent()
    }

    private fun verifyLaunches(count: Int) = verify(exactly = count) { context.startActivity(intent) }

    @Test
    fun `opens the app only once the mock provider is accepted`() =
        runTest {
            settings.setLaunchAfterStartPackage("game")
            tapStart()
            location.sendSpoofingEvent(SpoofingEvent.START)
            runCurrent()
            verifyLaunches(0)
            location.setMockProviderReady(true)
            runCurrent()
            verifyLaunches(1)
        }

    @Test
    fun `a retry after an error opens the app`() =
        runTest {
            settings.setLaunchAfterStartPackage("game")
            location.sendSpoofingEvent(SpoofingEvent.FAIL)
            tapStart()
            location.sendSpoofingEvent(SpoofingEvent.CLEAR_ERROR)
            location.sendSpoofingEvent(SpoofingEvent.START)
            location.setMockProviderReady(true)
            runCurrent()
            verifyLaunches(1)
        }

    @Test
    fun `a failed start opens nothing, even when a later start works`() =
        runTest {
            settings.setLaunchAfterStartPackage("game")
            val tap = launch { useCase.launch() }
            location.sendSpoofingEvent(SpoofingEvent.START)
            location.sendSpoofingEvent(SpoofingEvent.FAIL)
            tap.join()
            location.sendSpoofingEvent(SpoofingEvent.CLEAR_ERROR)
            location.sendSpoofingEvent(SpoofingEvent.START)
            location.setMockProviderReady(true)
            advanceUntilIdle()
            verifyLaunches(0)
        }

    @Test
    fun `without the overlay permission the app opens only after the user saw the request`() =
        runTest {
            every { Settings.canDrawOverlays(context) } returns false
            settings.setLaunchAfterStartPackage("game")
            location.sendSpoofingEvent(SpoofingEvent.START)
            location.setMockProviderReady(true)
            tapStart()
            verifyLaunches(0)
            settings.setOverlayOfferShown()
            tapStart()
            verifyLaunches(1)
        }

    @Test
    fun `none by default`() =
        runTest {
            location.sendSpoofingEvent(SpoofingEvent.START)
            location.setMockProviderReady(true)
            tapStart()
            verifyLaunches(0)
        }
}
