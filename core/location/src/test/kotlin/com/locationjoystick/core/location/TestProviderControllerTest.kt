package com.locationjoystick.core.location

import android.location.LocationManager
import android.location.provider.ProviderProperties
import com.locationjoystick.core.model.LatLng
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class TestProviderControllerTest {
    private val locationManager = mockk<LocationManager>(relaxed = true)
    private var errors = 0
    private val fix = LocationFix(1.0, 2.0, 3.0, 0f, 0f, false, 5f, 3f, 0f, 1f, null, null)

    @Before
    fun stubBuilder() {
        mockkConstructor(ProviderProperties.Builder::class)
        every { anyConstructed<ProviderProperties.Builder>().build() } returns mockk(relaxed = true)
    }

    @After
    fun unstubBuilder() = unmockkConstructor(ProviderProperties.Builder::class)

    private fun controller(sdkInt: Int) = TestProviderController(locationManager, { errors++ }, sdkInt)

    private class FakeFusedMock : FusedMockSink {
        val calls = mutableListOf<String>()
        var failNext: Exception? = null

        override fun setMockMode(
            enabled: Boolean,
            onFailure: (Exception) -> Unit,
        ) {
            calls += "mode=$enabled"
            failNext?.let { onFailure(it) }
        }

        override fun push(
            location: android.location.Location,
            onFailure: (Exception) -> Unit,
        ) {
            calls += "push"
        }
    }

    private var fusedWanted = false
    private val fused = FakeFusedMock()

    private fun fusedController() =
        TestProviderController(locationManager, { errors++ }, 34, fusedMock = fused, fusedMockWanted = { fusedWanted })

    @Test
    fun `reports ready only when Android accepts gps, and not ready after remove`() {
        val ready = mutableListOf<Boolean>()
        val provider = TestProviderController(locationManager, { errors++ }, 34, onAddedChange = { ready += it })

        every { locationManager.addTestProvider(LocationManager.GPS_PROVIDER, any<ProviderProperties>()) } throws SecurityException()
        provider.setup()
        assertEquals(emptyList<Boolean>(), ready)

        every { locationManager.addTestProvider(LocationManager.GPS_PROVIDER, any<ProviderProperties>()) } returns Unit
        provider.setup()
        provider.remove()
        assertEquals(listOf(true, false), ready)
    }

    @Test
    fun `switch off clears a mock mode a crash left on, then feeds nothing`() {
        val provider = fusedController()

        provider.setup()
        provider.applyFix(fix, 1L)
        provider.remove()

        assertEquals(listOf("mode=false"), fused.calls)
    }

    @Test
    fun `a tick that lands after remove does not turn mock mode back on`() {
        fusedWanted = true
        val provider = fusedController()
        provider.setup()
        provider.applyFix(fix, 1L)
        provider.remove()
        fused.calls.clear()

        provider.applyFix(fix, 2L)

        assertEquals(emptyList<String>(), fused.calls)
    }

    private fun cachedAt(
        lat: Double,
        lon: Double,
    ) = mockk<android.location.Location> {
        every { latitude } returns lat
        every { longitude } returns lon
    }

    private fun removeAfterOneFix(realPosition: LatLng?) {
        val provider = TestProviderController(locationManager, { errors++ }, 34, realPosition = { realPosition })
        provider.setup()
        provider.applyFix(fix, 1L)
        clearMocks(locationManager, answers = false)
        provider.remove()
    }

    // Android can keep the spoofed fix cached after the test provider is removed.
    @Test
    fun `a spoofed fix left in the cache is replaced by the real position`() {
        every { locationManager.getLastKnownLocation(any()) } returns cachedAt(fix.latitude, fix.longitude)

        removeAfterOneFix(LatLng(40.0, 50.0))

        verify(exactly = 1) { locationManager.setTestProviderLocation(LocationManager.GPS_PROVIDER, any()) }
        verify(exactly = 2) { locationManager.removeTestProvider(LocationManager.GPS_PROVIDER) }
    }

    @Test
    fun `nothing is pushed when Android cleared the cache or no real position is known`() {
        every { locationManager.getLastKnownLocation(any()) } returns null
        removeAfterOneFix(LatLng(40.0, 50.0))
        verify(exactly = 0) { locationManager.setTestProviderLocation(any(), any()) }

        every { locationManager.getLastKnownLocation(any()) } returns cachedAt(fix.latitude, fix.longitude)
        removeAfterOneFix(null)
        verify(exactly = 0) { locationManager.setTestProviderLocation(any(), any()) }
    }

    @Test
    fun `switch on enters mock mode once then pushes every fix`() {
        fusedWanted = true
        val provider = fusedController()

        provider.setup()
        provider.applyFix(fix, 1L)
        provider.applyFix(fix, 2L)

        assertEquals(listOf("mode=true", "push", "push"), fused.calls)
    }

    @Test
    fun `switch turned off mid-session leaves mock mode`() {
        fusedWanted = true
        val provider = fusedController()
        provider.setup()
        provider.applyFix(fix, 1L)

        fusedWanted = false
        provider.applyFix(fix, 2L)

        assertEquals(listOf("mode=true", "push", "mode=false"), fused.calls)
    }

    @Test
    fun `remove leaves mock mode`() {
        fusedWanted = true
        val provider = fusedController()
        provider.setup()
        provider.applyFix(fix, 1L)

        provider.remove()

        assertEquals(listOf("mode=true", "push", "mode=false"), fused.calls)
    }

    @Test
    fun `refused mock mode stops fused calls until the next session`() {
        fusedWanted = true
        fused.failNext = SecurityException()
        val provider = fusedController()
        provider.setup()

        provider.applyFix(fix, 1L)
        provider.applyFix(fix, 2L)
        provider.remove()

        assertEquals(listOf("mode=true"), fused.calls)
        assertEquals(0, errors)
    }

    @Test
    fun `api 34 registers enables and feeds gps network and fused`() {
        val provider = controller(34)

        provider.setup()
        provider.applyFix(fix, 1L)

        for (name in listOf("gps", "network", "fused")) {
            verify(exactly = 1) { locationManager.addTestProvider(name, any<ProviderProperties>()) }
            verify(exactly = 1) { locationManager.setTestProviderEnabled(name, true) }
            verify(exactly = 1) { locationManager.setTestProviderLocation(name, any()) }
        }
    }

    @Test
    fun `api 30 leaves fused alone`() {
        val provider = controller(30)

        provider.setup()
        provider.applyFix(fix, 1L)
        provider.remove()

        verify(exactly = 0) { locationManager.setTestProviderEnabled("fused", any()) }
        verify(exactly = 0) { locationManager.removeTestProvider("fused") }
        verify(exactly = 1) { locationManager.setTestProviderLocation("network", any()) }
    }

    @Test
    fun `remove clears every provider even when the first removal throws`() {
        val provider = controller(34)
        provider.setup()
        every { locationManager.removeTestProvider("gps") } throws IllegalArgumentException()
        clearMocks(locationManager, answers = false, recordedCalls = true)

        provider.remove()

        verify(exactly = 1) { locationManager.removeTestProvider("network") }
        verify(exactly = 1) { locationManager.removeTestProvider("fused") }
    }

    @Test
    fun `extra provider refusal skips it without an error`() {
        every { locationManager.addTestProvider("network", any<ProviderProperties>()) } throws IllegalArgumentException()
        val provider = controller(34)

        provider.setup()
        provider.applyFix(fix, 1L)

        assertEquals(0, errors)
        verify(exactly = 1) { locationManager.setTestProviderLocation("gps", any()) }
        verify(exactly = 0) { locationManager.setTestProviderLocation("network", any()) }
    }

    @Test
    fun `extra enable failure removes the half-registered provider and skips it`() {
        every { locationManager.setTestProviderEnabled("network", true) } throws IllegalArgumentException()
        val provider = controller(34)

        provider.setup()
        provider.applyFix(fix, 1L)

        assertEquals(0, errors)
        verify(exactly = 2) { locationManager.removeTestProvider("network") }
        verify(exactly = 0) { locationManager.setTestProviderLocation("network", any()) }
        verify(exactly = 1) { locationManager.setTestProviderLocation("gps", any()) }
    }

    @Test
    fun `gps refusal reports the error`() {
        every { locationManager.addTestProvider("gps", any<ProviderProperties>()) } throws IllegalArgumentException()

        controller(34).setup()

        assertEquals(1, errors)
    }
}
