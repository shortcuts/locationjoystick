package com.locationjoystick.app.smoke

import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.TeleportUseCase
import com.locationjoystick.core.location.MapController
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.Waypoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Collections
import java.util.UUID
import javax.inject.Inject

/**
 * Listens on the GPS provider like the target app does. Each movement that ends while spoofing stays on
 * must leave mock fixes flowing; with none, the target app falls back to the real position.
 */
@HiltAndroidTest
class MockFeedSmokeTest : BaseSmokeTest() {
    @Inject lateinit var mapController: MapController

    @Inject lateinit var locationRepository: LocationRepository

    @Inject lateinit var settingsRepository: SettingsRepository

    @Inject lateinit var routeRepository: RouteRepository

    @Inject lateinit var teleportUseCase: TeleportUseCase

    private lateinit var recorder: MovementRecorder
    private lateinit var feed: MockFeed

    @Before
    override fun setup() {
        super.setup()
        runBlocking {
            settingsRepository.setDriveSpeed(STEP_M)
            settingsRepository.setActiveProfileId("drive")
        }
        recorder = MovementRecorder(locationRepository).also { it.start() }
        feed = MockFeed(InstrumentationRegistry.getInstrumentation().targetContext).also { it.start() }
        // Each test picks its own start: a route started with spoofing off takes a path that one started while on does not.
        mapController.stopSpoofing()
        recorder.waitUntil(what = "service stopped") { !isServiceRunning() }
    }

    @After
    fun teardown() {
        if (::feed.isInitialized) feed.stop()
        if (::recorder.isInitialized) recorder.stop()
        mapController.stopSpoofing()
    }

    @Test
    fun spoofing_feeds_until_stopped() {
        startSpoofing()
        feed.assertFed("idle spoofing")

        mapController.stopSpoofing()
        recorder.waitUntil(what = "service stopped") { !isServiceRunning() }
        feed.assertNotFed("after Stop")
    }

    @Test
    fun widget_pause_ends_the_feed() {
        startSpoofing()
        feed.assertFed("idle spoofing")

        mapController.parkSpoofingKeepWidget()
        recorder.waitUntil(what = "spoofing parked") { locationRepository.mockLocationState.value == MockLocationState.IDLE }
        feed.assertNotFed("after the widget Pause")
    }

    @Test
    fun widget_pause_then_teleport_resumes_the_feed() {
        startSpoofing()
        mapController.parkSpoofingKeepWidget()
        recorder.waitUntil(what = "spoofing parked") { locationRepository.mockLocationState.value == MockLocationState.IDLE }
        feed.assertNotFed("after the widget Pause")

        runBlocking { teleportUseCase.execute(offset(ORIGIN, 0.0, 5 * STEP_M)) }
        recorder.waitUntil(what = "spoofing resumed") { locationRepository.mockLocationState.value == MockLocationState.RUNNING }
        feed.assertFed("after the teleport while paused")
    }

    @Test
    fun route_started_while_off_keeps_feeding_after_it_ends() {
        val id = insertRoute(ORIGIN, offset(ORIGIN, 0.0, 3 * STEP_M))
        mapController.startRouteReplay(id, RouteStartConfig(teleportToStart = true))
        waitForRouteStart(id)
        waitForRouteEnd()

        feed.assertFed("after the route ended")
    }

    @Test
    fun paused_route_keeps_feeding_and_feeds_after_it_ends() {
        val id = insertRoute(ORIGIN, STOP_1)
        mapController.startRouteReplay(id, RouteStartConfig(teleportToStart = true))
        waitForRouteStart(id)
        waitForSteps(2)
        mapController.pauseRouteReplay()
        recorder.waitUntil(what = "route paused") { locationRepository.mockLocationState.value == MockLocationState.PAUSED }
        feed.assertFed("while the route is paused")

        mapController.resumeRouteReplay()
        waitForRouteEnd()
        feed.assertFed("after the resumed route ended")
    }

    @Test
    fun finished_walk_keeps_feeding() {
        startSpoofing()
        val target = offset(recorder.positions.last(), 90.0, 3 * STEP_M)
        mapController.walkTo(target)
        recorder.waitForArrival(target)

        feed.assertFed("after the walk arrived")
    }

    @Test
    fun stopped_roaming_keeps_feeding() {
        startSpoofing()
        mapController.startRoaming(
            RoamingDefaults(speedProfileId = "drive", followRoads = false, radiusMeters = LEG_M, distanceMeters = 2 * LEG_M),
            recorder.positions.last(),
        )
        recorder.waitUntil(what = "roaming") { locationRepository.currentMode.value == MockMode.ROAMING }
        waitForSteps(2)
        mapController.stopRoaming()
        recorder.waitUntil(what = "roaming ended") { locationRepository.currentMode.value != MockMode.ROAMING }

        feed.assertFed("after roaming stopped")
    }

    private fun startSpoofing() {
        mapController.startSpoofing()
        recorder.waitUntil(what = "spoofing") { locationRepository.mockLocationState.value == MockLocationState.RUNNING }
        recorder.waitUntil(what = "first position") { recorder.positions.isNotEmpty() }
    }

    private fun waitForRouteStart(id: String) =
        recorder.waitUntil(what = "route $id playing") {
            locationRepository.activeRouteId.value == id && locationRepository.currentMode.value == MockMode.ROUTE_REPLAY
        }

    private fun waitForRouteEnd() =
        recorder.waitUntil(what = "route ended") {
            locationRepository.activeRouteId.value == null && locationRepository.currentMode.value != MockMode.ROUTE_REPLAY
        }

    private fun waitForSteps(steps: Int) {
        val from = recorder.positions.last()
        recorder.waitUntil(what = "$steps steps") { distance(recorder.positions.last(), from) >= steps * STEP_M }
    }

    private fun insertRoute(vararg stops: LatLng): String {
        val id = UUID.randomUUID().toString()
        val waypoints = stops.mapIndexed { i, p -> Waypoint(UUID.randomUUID().toString(), p, i, 0) }
        runBlocking {
            routeRepository
                .insertRoute(
                    Route(id = id, name = "feed-$id", waypoints = waypoints, routeType = RouteType.STRAIGHT, speedProfileId = "drive"),
                ).getOrThrow()
        }
        return id
    }
}

/** Records when each mock fix reaches the GPS provider. Real fixes are ignored, because the provider falls back to them. */
private class MockFeed(
    context: Context,
) {
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val arrivals = Collections.synchronizedList(mutableListOf<Long>())
    private val listener = LocationListener { if (it.isMockFix()) arrivals.add(SystemClock.elapsedRealtime()) }

    @Suppress("MissingPermission") // HiltTestRunner grants fine location before any test runs.
    fun start() = locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper())

    fun stop() = locationManager.removeUpdates(listener)

    fun assertFed(what: String) {
        val gaps = gapsOver(WINDOW_MS)
        assertTrue("no mock fix for ${gaps.max()} ms $what; gaps $gaps", gaps.max() <= MAX_GAP_MS)
    }

    fun assertNotFed(what: String) {
        // A fix pushed just before the provider was removed can still be in flight.
        Thread.sleep(SETTLE_MS)
        val gaps = gapsOver(WINDOW_MS)
        assertTrue("mock fixes kept coming $what; gaps $gaps", gaps.size == 1)
    }

    /** Gaps between the window edges and every mock fix inside the window. */
    private fun gapsOver(windowMs: Long): List<Long> {
        val from = SystemClock.elapsedRealtime()
        Thread.sleep(windowMs)
        val to = SystemClock.elapsedRealtime()
        val inside = synchronized(arrivals) { arrivals.filter { it in from..to } }
        return (listOf(from) + inside + to).zipWithNext { a, b -> b - a }
    }

    private fun Location.isMockFix(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            isMock
        } else {
            @Suppress("DEPRECATION")
            isFromMockProvider
        }

    private companion object {
        /** The push loop runs at 1 Hz; more than two missed ticks is a stall, not scheduling jitter. */
        const val MAX_GAP_MS = 2_500L
        const val WINDOW_MS = 5_000L
        const val SETTLE_MS = 1_000L
    }
}
