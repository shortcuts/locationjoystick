package com.locationjoystick.core.location

import android.content.Context
import com.locationjoystick.core.common.geocoding.GeocodeResult
import com.locationjoystick.core.common.geocoding.Geocoding
import com.locationjoystick.core.common.geocoding.GeocodingProvider
import com.locationjoystick.core.data.CooldownState
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RealLocationRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.SpoofingEvent
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.LoopMode
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.ReconnectRunResult
import com.locationjoystick.core.model.ReconnectStatus
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamEndReason
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteEndReason
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.SpeedProfile
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class ControlApiRoutesTest {
    private val server = LeaderSyncServer()
    private val mapController: MapController = mockk(relaxed = true)
    private val locationRepository = LocationRepository()
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val realLocationRepository: RealLocationRepository = mockk(relaxed = true)
    private val routeRepository: RouteRepository = mockk(relaxed = true)
    private val context: Context = mockk(relaxed = true)
    private val reconnectStatus = MutableStateFlow<ReconnectStatus?>(null)
    private val reconnectLoopActiveFlow = MutableStateFlow(false)
    private val screenCaptureSource: ScreenCaptureSource =
        mockk {
            every { reconnectStatus } returns
                this@ControlApiRoutesTest.reconnectStatus
            every { reconnectLoopActive } returns reconnectLoopActiveFlow
        }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val teleportTime = MutableStateFlow(0L)
    private var port = 0

    @Before
    fun setup() {
        coEvery { mapController.currentCooldown(any()) } returns CooldownState.Ready
        every { mapController.teleportTo(any()) } answers { locationRepository.setPositionInternal(firstArg()) }
        val walk = SpeedProfile("walk", "Walk", 10.0)
        every { settingsRepository.getSpeedProfiles() } returns flowOf(listOf(walk, SpeedProfile("bike", "Bike", 20.0)))
        every { settingsRepository.getActiveSpeedProfile() } returns flowOf(walk)
        every { settingsRepository.getRoamingDefaults() } returns flowOf(RoamingDefaults())
        every { settingsRepository.getRememberLastLocation() } returns flowOf(true)
        every { settingsRepository.getLastLocation() } returns flowOf(null)
        every { settingsRepository.getLastStopTime() } returns flowOf(0L)
        every { settingsRepository.getLastTeleportTime() } returns teleportTime
        every { settingsRepository.getCooldownClock() } returns flowOf(0L)
        every { settingsRepository.getLastCooldownEndTime() } returns flowOf(0L)
        every { realLocationRepository.lastKnownRealPosition() } returns null
        every { routeRepository.getRouteWithWaypoints("r1") } returns flowOf(Route(id = "r1", name = "R", waypoints = emptyList()))
        every { routeRepository.getRouteWithWaypoints("nope") } returns flowOf(null)
        ControlApiRoutes(
            context,
            server,
            mapController,
            locationRepository,
            realLocationRepository,
            settingsRepository,
            routeRepository,
            screenCaptureSource,
            ApiEventLog(server, locationRepository, settingsRepository, scope),
            scope,
        ).install()
        port = server.start("gid")
        server.enableApi("k")
    }

    @After
    fun tearDown() {
        server.stop()
        scope.cancel()
    }

    private fun call(
        path: String,
        method: String = "POST",
        body: String? = "{}",
    ): Pair<Int, String> {
        val conn = URL("http://localhost:$port/api/v1/$path").openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.setRequestProperty("Authorization", "Bearer k")
        if (method == "POST") {
            conn.doOutput = true
            val bytes = (body ?: "").toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
        }
        val code = conn.responseCode
        val text = (if (code < 400) conn.inputStream else conn.errorStream).bufferedReader().readText()
        conn.disconnect()
        return code to text
    }

    private fun waitFor(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 3_000
        while (!condition() && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertTrue("condition not met in time", condition())
    }

    @Test
    fun `teleport calls the UI teleport once with no warning when ready`() {
        val (code, body) = call("teleport", body = """{"lat":1.5,"lon":2.5}""")
        assertEquals(200, code)
        assertFalse(JSONObject(body).has("warning"))
        verify(exactly = 1) { mapController.teleportTo(LatLng(1.5, 2.5)) }
    }

    @Test
    fun `teleport during cooldown still teleports and returns a warning`() {
        coEvery { mapController.currentCooldown(any()) } returns CooldownState.Cooling(30, 60, 1234.0)
        val (code, body) = call("teleport", body = """{"lat":1.5,"lon":2.5}""")
        assertEquals(200, code)
        val warning = JSONObject(body).getJSONObject("warning")
        assertEquals("teleport_cooldown", warning.getString("code"))
        assertEquals(30, warning.getInt("remainingSeconds"))
        verify(exactly = 1) { mapController.teleportTo(LatLng(1.5, 2.5)) }
    }

    @Test
    fun `state carries the stop time and the standing cooldown while spoofing is off`() {
        val now = System.currentTimeMillis()
        every { settingsRepository.getLastStopTime() } returns flowOf(now - 5_000L)
        every { settingsRepository.getLastTeleportTime() } returns flowOf(now - 10_000L)
        every { settingsRepository.getLastCooldownEndTime() } returns flowOf(now + 90_000L)
        val cooldown = JSONObject(call("state", "GET", null).second).getJSONObject("cooldown")
        assertEquals(now - 5_000L, cooldown.getLong("stoppedAt"))
        assertEquals(now - 10_000L, cooldown.getLong("lastTeleportAt"))
        assertEquals(now + 90_000L, cooldown.getLong("endsAt"))
        assertEquals(90L, cooldown.getLong("remainingSeconds"))
    }

    @Test
    fun `state cooldown is null and 0 when nothing is recorded`() {
        val cooldown = JSONObject(call("state", "GET", null).second).getJSONObject("cooldown")
        assertTrue(cooldown.isNull("stoppedAt"))
        assertTrue(cooldown.isNull("lastTeleportAt"))
        assertTrue(cooldown.isNull("endsAt"))
        assertEquals(0L, cooldown.getLong("remainingSeconds"))
    }

    @Test
    fun `teleport cooldown read reports the target cooldown without moving`() {
        val now = System.currentTimeMillis()
        every { settingsRepository.getCooldownClock() } returns flowOf(now - 10_000L)
        coEvery { mapController.currentCooldown(LatLng(1.5, 2.5)) } returns CooldownState.Cooling(50, 60, 1234.0)
        val (code, body) = call("teleport/cooldown?lat=1.5&lon=2.5", "GET", null)
        assertEquals(200, code)
        val cooldown = JSONObject(body).getJSONObject("cooldown")
        assertEquals(50L, cooldown.getLong("remainingSeconds"))
        assertEquals(60L, cooldown.getLong("totalSeconds"))
        assertEquals(1234.0, cooldown.getDouble("distanceMeters"), 0.0)
        assertEquals(now - 10_000L + 60_000L, cooldown.getLong("endsAt"))
        verify(exactly = 0) { mapController.teleportTo(any()) }
    }

    @Test
    fun `teleport cooldown read is ready for a free target and 400 for bad coordinates`() {
        val cooldown = JSONObject(call("teleport/cooldown?lat=1.5&lon=2.5", "GET", null).second).getJSONObject("cooldown")
        assertEquals(0L, cooldown.getLong("remainingSeconds"))
        assertTrue(cooldown.isNull("endsAt"))
        assertEquals(400, call("teleport/cooldown?lat=91&lon=2", "GET", null).first)
        assertEquals(400, call("teleport/cooldown", "GET", null).first)
    }

    @Test
    fun `teleport with out-of-range or malformed input is 400 and does nothing`() {
        assertEquals(400, call("teleport", body = """{"lat":91,"lon":2}""").first)
        assertEquals(400, call("teleport", body = "{not json").first)
        verify(exactly = 0) { mapController.teleportTo(any()) }
    }

    @Test
    fun `walk picks straight or road walking and pause resume stop map to the controller`() {
        call("walk", body = """{"lat":1,"lon":2}""")
        call("walk", body = """{"lat":3,"lon":4,"viaRoads":true}""")
        call("walk/pause")
        call("walk/resume")
        call("walk/stop")
        verify { mapController.walkTo(LatLng(1.0, 2.0)) }
        verify { mapController.walkViaRoads(LatLng(3.0, 4.0)) }
        verify { mapController.pauseWalk() }
        verify { mapController.resumeWalk() }
        verify { mapController.stopWalk() }
    }

    @Test
    fun `route and roam and spoofing controls map to the controller`() {
        call("route/pause")
        call("route/resume")
        call("route/stop")
        call("roam/pause")
        call("roam/resume")
        call("roam/stop")
        verify { mapController.pauseRouteReplay() }
        verify { mapController.resumeRouteReplay() }
        verify { mapController.stopRouteReplay() }
        verify { mapController.pauseRoaming() }
        verify { mapController.resumeRoaming() }
        verify { mapController.stopRoaming() }
    }

    @Test
    fun `route start maps the body and bypasses hide teleport, unknown route is 404`() {
        assertEquals(200, call("route/start", body = """{"routeId":"r1","loop":true,"teleportBetweenWaypoints":true}""").first)
        verify {
            mapController.startRouteReplay(
                "r1",
                RouteStartConfig(loopMode = LoopMode.RESTART, teleportBetweenWaypoints = true),
                true,
            )
        }
        assertEquals(200, call("route/start", body = """{"routeId":"r1","loopMode":"WALK_BACK"}""").first)
        verify { mapController.startRouteReplay("r1", RouteStartConfig(loopMode = LoopMode.WALK_BACK), true) }
        assertEquals(200, call("route/start", body = """{"routeId":"r1","loop":true,"loopMode":"OFF"}""").first)
        verify { mapController.startRouteReplay("r1", RouteStartConfig(loopMode = LoopMode.OFF), true) }
        assertEquals(200, call("route/start", body = """{"routeId":"r1","teleportBetweenDelaySeconds":9999}""").first)
        verify { mapController.startRouteReplay("r1", RouteStartConfig(teleportBetweenDelaySeconds = 600), true) }
        assertEquals(200, call("route/start", body = """{"routeId":"r1","teleportBetweenDelaySeconds":-5}""").first)
        verify { mapController.startRouteReplay("r1", RouteStartConfig(teleportBetweenDelaySeconds = 0), true) }
        assertEquals(400, call("route/start", body = """{"routeId":"r1","loopMode":"SIDEWAYS"}""").first)
        val (code, body) = call("route/start", body = """{"routeId":"nope"}""")
        assertEquals(404, code)
        assertTrue(body.contains("route_not_found"))
        verify(exactly = 5) { mapController.startRouteReplay(any(), any(), any()) }
    }

    @Test
    fun `roam start needs a position and no playing route, and applies overrides to defaults`() {
        assertEquals(409, call("roam/start").first)
        locationRepository.setPositionInternal(LatLng(5.0, 6.0))
        assertEquals(200, call("roam/start", body = """{"radiusMeters":250}""").first)
        verify { mapController.startRoaming(RoamingDefaults(radiusMeters = 250.0), LatLng(5.0, 6.0), any()) }

        assertEquals(200, call("roam/start", body = """{"plantingSpacingMeters":0,"plantingExpandOnly":true}""").first)
        verify {
            mapController.startRoaming(
                RoamingDefaults(plantingSpacingMeters = 1, plantingExpandOnly = true),
                LatLng(5.0, 6.0),
                any(),
            )
        }

        locationRepository.setMockMode(MockMode.ROUTE_REPLAY)
        locationRepository.sendSpoofingEvent(SpoofingEvent.START)
        assertEquals(409, call("roam/start").first)
        verify(exactly = 2) { mapController.startRoaming(any(), any(), any()) }
    }

    @Test
    fun `roam start with NaN or huge distance is 400 and never starts roaming`() {
        locationRepository.setPositionInternal(LatLng(5.0, 6.0))
        assertEquals(400, call("roam/start", body = """{"distanceMeters":"NaN"}""").first)
        assertEquals(400, call("roam/start", body = """{"radiusMeters":"Infinity"}""").first)
        assertEquals(400, call("roam/start", body = """{"speedProfileId":"warp"}""").first)
        verify(exactly = 0) { mapController.startRoaming(any(), any(), any()) }
        assertEquals(200, call("roam/start", body = """{"distanceMeters":1e12,"radiusMeters":-5}""").first)
        verify { mapController.startRoaming(RoamingDefaults(radiusMeters = 1.0, distanceMeters = 50_000.0), LatLng(5.0, 6.0), any()) }
    }

    private val roamArea = RoamArea(listOf(LatLng(5.0, 6.0), LatLng(5.01, 6.0), LatLng(5.01, 6.02), LatLng(5.0, 6.02)))
    private val roamPoints = """{"lat":5.0,"lon":6.0},{"lat":5.01,"lon":6.0},{"lat":5.01,"lon":6.02},{"lat":5.0,"lon":6.02}"""

    @Test
    fun `roam start takes a drawn area, and a request without one ignores the saved area`() {
        locationRepository.setPositionInternal(LatLng(5.0, 6.0))
        assertEquals(200, call("roam/start", body = """{"roamArea":{"points":[$roamPoints]}}""").first)
        verify { mapController.startRoaming(RoamingDefaults(area = roamArea), LatLng(5.0, 6.0), any()) }

        every { settingsRepository.getRoamingDefaults() } returns flowOf(RoamingDefaults(area = roamArea))
        assertEquals(200, call("roam/start", body = """{"radiusMeters":250}""").first)
        verify { mapController.startRoaming(RoamingDefaults(radiusMeters = 250.0, area = null), LatLng(5.0, 6.0), any()) }
    }

    @Test
    fun `roam start with an invalid area is 400 and never starts roaming`() {
        locationRepository.setPositionInternal(LatLng(5.0, 6.0))
        listOf(
            """{"roamArea":[$roamPoints]}""",
            """{"roamArea":{}}""",
            """{"roamArea":{"points":[]}}""",
            """{"roamArea":{"points":[{"lat":5.0,"lon":6.0},{"lat":5.01,"lon":6.02}]}}""",
            """{"roamArea":{"points":[$roamPoints,{"lat":5.0}]}}""",
            """{"roamArea":{"points":[$roamPoints,{"lat":91,"lon":6.0}]}}""",
            """{"roamArea":{"points":[$roamPoints,7]}}""",
            """{"roamArea":{"points":[{"lat":5.0,"lon":6.0},{"lat":5.01,"lon":6.01},{"lat":5.02,"lon":6.02}]}}""",
            """{"roamArea":{"points":[${List(51) { roamPoints }.joinToString(",")}]}}""",
            """{"kind":"PLANTING","roamArea":{"points":[$roamPoints]}}""",
        ).forEach { assertEquals(it, 400, call("roam/start", body = it).first) }
        verify(exactly = 0) { mapController.startRoaming(any(), any(), any()) }
    }

    @Test
    fun `state roaming reports the area of a running roam`() {
        locationRepository.beginRoam(0.0, roamArea)
        val reported = JSONObject(call("state", method = "GET").second).getJSONObject("roaming").getJSONObject("area")
        val points = reported.getJSONArray("points")
        assertEquals(4, points.length())
        assertEquals(5.01, points.getJSONObject(2).getDouble("lat"), 0.0)
        assertEquals(6.02, points.getJSONObject(2).getDouble("lon"), 0.0)
    }

    @Test
    fun `two concurrent joystick requests advance only one hold`() {
        locationRepository.setPositionInternal(LatLng(10.0, 10.0))
        val start = java.util.concurrent.CountDownLatch(1)
        val threads =
            List(64) {
                Thread {
                    start.await()
                    call("joystick", body = """{"bearingDegrees":0,"force":1,"durationMs":1000}""")
                }.also { it.start() }
            }
        start.countDown()
        threads.forEach { it.join() }
        // Cancelled holds may have ticked early; what remains after the last request must be one hold.
        val before = locationRepository.currentPosition.value!!.latitude
        waitFor { locationRepository.currentMode.value == MockMode.TELEPORT }
        Thread.sleep(300)
        // One 1 s hold at 10 m/s is 10 m; leaked holds would multiply it.
        val movedMeters = (locationRepository.currentPosition.value!!.latitude - before) * 111_000.0
        assertTrue("moved $movedMeters m", movedMeters <= 12.0)
    }

    @Test
    fun `speed profile rejects unknown ids and selects known ones`() {
        coEvery { settingsRepository.setActiveProfileId(any()) } returns Unit
        assertEquals(400, call("speed-profile", body = """{"id":"warp"}""").first)
        assertEquals(200, call("speed-profile", body = """{"id":"walk"}""").first)
        coVerify(exactly = 1) { settingsRepository.setActiveProfileId("walk") }
    }

    @Test
    fun `spoofing start with coordinates starts there and warns inside the cooldown`() {
        coEvery { mapController.currentCooldown(LatLng(1.5, 2.5)) } returns CooldownState.Cooling(30, 60, 1234.0)
        val (code, body) = call("spoofing/start", body = """{"lat":1.5,"lon":2.5}""")
        assertEquals(200, code)
        val json = JSONObject(body)
        assertEquals("request", json.getString("source"))
        assertEquals(1.5, json.getJSONObject("position").getDouble("lat"), 0.0)
        assertEquals(30, json.getJSONObject("warning").getInt("remainingSeconds"))
        verify(exactly = 1) { mapController.startSpoofingAt(LatLng(1.5, 2.5)) }
    }

    @Test
    fun `spoofing start without coordinates starts at the known position`() {
        coEvery { mapController.knownStartPosition() } returns (LatLng(3.0, 4.0) to "home")
        listOf("{}", "").forEach { sent ->
            val (code, body) = call("spoofing/start", body = sent)
            assertEquals(200, code)
            assertEquals("home", JSONObject(body).getString("source"))
            assertFalse(JSONObject(body).has("warning"))
        }
        verify(exactly = 2) { mapController.startSpoofingAt(LatLng(3.0, 4.0)) }
    }

    @Test
    fun `spoofing start with no known position is refused and starts nothing`() {
        coEvery { mapController.knownStartPosition() } returns null
        // The map's default centre, which must never become the start.
        locationRepository.setPositionInternal(LatLng(48.85, 2.35))
        val (code, body) = call("spoofing/start")
        assertEquals(409, code)
        assertTrue(body, body.contains("no_position"))
        verify(exactly = 0) { mapController.startSpoofingAt(any()) }
        verify(exactly = 0) { mapController.startSpoofing() }
    }

    @Test
    fun `spoofing start with bad coordinates is refused`() {
        listOf("""{"lat":91,"lon":2}""", """{"lat":1}""", """{"lon":1}""").forEach {
            assertEquals(it, 400, call("spoofing/start", body = it).first)
        }
        verify(exactly = 0) { mapController.startSpoofingAt(any()) }
    }

    @Test
    fun `spoofing start while running or paused never moves`() {
        locationRepository.sendSpoofingEvent(SpoofingEvent.START)

        fun check(state: MockLocationState) {
            assertEquals(state, locationRepository.mockLocationState.value)
            val (code, body) = call("spoofing/start", body = """{"lat":1.5,"lon":2.5}""")
            assertEquals(409, code)
            assertTrue(body, body.contains("already_running"))
            // A client that sends no coordinates always got a 200 no-op here.
            assertEquals(200, call("spoofing/start").first)
        }
        check(MockLocationState.RUNNING)
        locationRepository.setMockMode(MockMode.ROUTE_REPLAY)
        locationRepository.pauseReplay()
        check(MockLocationState.PAUSED)
        verify(exactly = 0) { mapController.startSpoofingAt(any()) }
        verify(exactly = 0) { mapController.startSpoofing() }
    }

    @Test
    fun `spoofing start after an idle teleport starts at the teleport target`() {
        coEvery { mapController.knownStartPosition() } returns (LatLng(3.0, 4.0) to "saved")
        // The service moves the position later, on its own thread.
        every { mapController.teleportTo(any()) } answers {
            val target = firstArg<LatLng>()
            scope.launch {
                delay(300)
                locationRepository.setPositionInternal(target)
            }
        }
        assertEquals(200, call("teleport", body = """{"lat":1.5,"lon":2.5}""").first)
        assertEquals("request", JSONObject(call("spoofing/start").second).getString("source"))
        verify(exactly = 1) { mapController.startSpoofingAt(LatLng(1.5, 2.5)) }

        // The position moved on since, so the old target is no longer what the client asked for.
        locationRepository.setPositionInternal(LatLng(9.0, 9.0))
        assertEquals("saved", JSONObject(call("spoofing/start").second).getString("source"))
    }

    @Test
    fun `a teleport that never moves the position is 504 while off and 200 while spoofing`() {
        every { mapController.teleportTo(any()) } returns Unit
        val (code, body) = call("teleport", body = """{"lat":1.5,"lon":2.5}""")
        assertEquals(504, code)
        assertTrue(body, body.contains("teleport_timeout"))
        locationRepository.sendSpoofingEvent(SpoofingEvent.START)
        assertEquals(200, call("teleport", body = """{"lat":1.5,"lon":2.5}""").first)
    }

    @Test
    fun `spoofing stop answers 200 once the state is idle`() {
        locationRepository.sendSpoofingEvent(SpoofingEvent.START)
        every { mapController.stopSpoofing() } answers { locationRepository.sendSpoofingEvent(SpoofingEvent.STOP) }
        assertEquals(200, call("spoofing/stop").first)
        assertEquals(MockLocationState.IDLE, locationRepository.mockLocationState.value)
    }

    @Test
    fun `spoofing stop answers 504 when the state never reaches idle`() {
        locationRepository.sendSpoofingEvent(SpoofingEvent.START)
        val (code, body) = call("spoofing/stop")
        assertEquals(504, code)
        assertTrue(body.contains("stop_timeout"))
    }

    @Test
    fun `position and state reflect the repository`() {
        assertEquals(409, call("position", method = "GET").first)
        locationRepository.setPositionInternal(LatLng(7.0, 8.0))
        locationRepository.sendSpoofingEvent(SpoofingEvent.START)
        val position = JSONObject(call("position", method = "GET").second)
        assertEquals(7.0, position.getDouble("lat"), 0.0)
        assertEquals("mock", position.getString("source"))
        val state = JSONObject(call("state", method = "GET").second)
        assertEquals(MockLocationState.RUNNING.name, state.getString("spoofState"))
        assertEquals("walk", state.getString("speedProfileId"))
        assertEquals(8.0, state.getJSONObject("position").getDouble("lon"), 0.0)
    }

    @Test
    fun `position while off serves the saved location as mock`() {
        every { settingsRepository.getLastLocation() } returns flowOf(LatLng(3.0, 4.0))
        val (code, text) = call("position", method = "GET")
        assertEquals(200, code)
        assertEquals(3.0, JSONObject(text).getDouble("lat"), 0.0)
        assertEquals("mock", JSONObject(text).getString("source"))
    }

    @Test
    fun `position while off with remember off serves the real fix`() {
        every { settingsRepository.getRememberLastLocation() } returns flowOf(false)
        every { settingsRepository.getLastLocation() } returns flowOf(LatLng(3.0, 4.0))
        every { realLocationRepository.lastKnownRealPosition() } returns LatLng(5.0, 6.0)
        val (code, text) = call("position", method = "GET")
        assertEquals(200, code)
        assertEquals(5.0, JSONObject(text).getDouble("lat"), 0.0)
        assertEquals("real", JSONObject(text).getString("source"))
    }

    @Test
    fun `position while off ignores the in-memory startup position`() {
        locationRepository.setPositionInternal(LatLng(7.0, 8.0))
        assertEquals(409, call("position", method = "GET").first)
    }

    @Test
    fun `search returns the provider results in order and decodes q`() {
        val provider: GeocodingProvider = mockk()
        coEvery { provider.search("paris les tuileries") } returns
            listOf(GeocodeResult(48.86, 2.33, "Jardin des Tuileries"), GeocodeResult(1.0, 2.0, "Second"))
        mockkObject(Geocoding)
        try {
            every { Geocoding.provider } returns provider
            val (code, text) = call("search?q=paris%20les%20tuileries", method = "GET")
            assertEquals(200, code)
            val results = JSONObject(text).getJSONArray("results")
            assertEquals(2, results.length())
            assertEquals("Jardin des Tuileries", results.getJSONObject(0).getString("name"))
            assertEquals(48.86, results.getJSONObject(0).getDouble("lat"), 0.0)
            assertEquals(2.0, results.getJSONObject(1).getDouble("lon"), 0.0)
        } finally {
            unmockkObject(Geocoding)
        }
    }

    @Test
    fun `search without q is 400`() {
        assertEquals(400, call("search", method = "GET").first)
        assertEquals(400, call("search?q=", method = "GET").first)
    }

    @Test
    fun `search is 502 when the provider throws`() {
        val provider: GeocodingProvider = mockk()
        coEvery { provider.search(any()) } throws java.io.IOException("down")
        mockkObject(Geocoding)
        try {
            every { Geocoding.provider } returns provider
            assertEquals(502, call("search?q=x", method = "GET").first)
        } finally {
            unmockkObject(Geocoding)
        }
    }

    @Test
    fun `state walk paused is true while a walk fetch holds a pause`() {
        val job = Job()
        locationRepository.beginRoadRouteFetch(job)
        assertFalse(JSONObject(call("state", method = "GET").second).getJSONObject("walk").getBoolean("paused"))
        locationRepository.pauseWalkFetch()
        assertTrue(JSONObject(call("state", method = "GET").second).getJSONObject("walk").getBoolean("paused"))
    }

    @Test
    fun `state speedMs reflects reported speed`() {
        locationRepository.setReportedSpeed(2.5f)
        val state = JSONObject(call("state", method = "GET").second)
        assertEquals(2.5, state.getDouble("speedMs"), 0.0)
    }

    @Test
    fun `state odometerM reports whole metres moved`() {
        locationRepository.addOdometer(12.4)
        val state = JSONObject(call("state", method = "GET").second)
        assertEquals(12L, state.getLong("odometerM"))
    }

    @Test
    fun `state roaming reports progress during a roam and the end reason after`() {
        val idle = JSONObject(call("state", method = "GET").second).getJSONObject("roaming")
        assertTrue(idle.isNull("plannedM") && idle.isNull("doneM") && idle.isNull("lastEnd"))

        locationRepository.addOdometer(100.0)
        locationRepository.beginRoam(locationRepository.odometerMeters.value)
        locationRepository.setRoamPlannedMeters(1000.0)
        locationRepository.addOdometer(250.4)
        val running = JSONObject(call("state", method = "GET").second).getJSONObject("roaming")
        assertEquals(1000L, running.getLong("plannedM"))
        assertEquals(250L, running.getLong("doneM"))

        locationRepository.endRoam(RoamEndReason.COMPLETED, 5L)
        val ended = JSONObject(call("state", method = "GET").second).getJSONObject("roaming")
        assertTrue(ended.isNull("plannedM") && ended.isNull("doneM"))
        assertEquals("COMPLETED", ended.getJSONObject("lastEnd").getString("reason"))
        assertEquals(5L, ended.getJSONObject("lastEnd").getLong("at"))
    }

    @Test
    fun `state route reports the stops during a replay and the end reason after`() {
        val idle = JSONObject(call("state", method = "GET").second).getJSONObject("route")
        assertFalse(idle.getBoolean("active"))
        assertTrue(listOf("currentStop", "totalStops", "loop", "lastEnd").all(idle::isNull))

        locationRepository.setMockMode(MockMode.ROUTE_REPLAY)
        locationRepository.beginRoute("r1", isLooping = true)
        locationRepository.setRouteProgress(RouteProgress(3, 8))
        val running = JSONObject(call("state", method = "GET").second).getJSONObject("route")
        assertTrue(running.getBoolean("active") && running.getBoolean("loop"))
        assertEquals(3, running.getInt("currentStop"))
        assertEquals(8, running.getInt("totalStops"))

        locationRepository.endRoute(RouteEndReason.STOPPED, 5L)
        val ended = JSONObject(call("state", method = "GET").second).getJSONObject("route")
        assertTrue(listOf("currentStop", "totalStops", "loop").all(ended::isNull))
        val lastEnd = ended.getJSONObject("lastEnd")
        assertEquals("r1", lastEnd.getString("routeId"))
        assertEquals("STOPPED", lastEnd.getString("reason"))
        assertEquals(5L, lastEnd.getLong("at"))
    }

    @Test
    fun `state reconnect is null without a check and carries result and age after one`() {
        assertTrue(JSONObject(call("state", method = "GET").second).isNull("reconnect"))
        reconnectStatus.value = ReconnectStatus(ReconnectRunResult.NOT_OFF, System.currentTimeMillis() - 1000)
        val r = JSONObject(call("state", method = "GET").second).getJSONObject("reconnect")
        assertEquals("NOT_OFF", r.getString("result"))
        assertTrue(r.getLong("ageMs") >= 1000)
    }

    @Test
    fun `state reports the loop flag and the time of the last check`() {
        val idle = JSONObject(call("state", method = "GET").second)
        assertEquals(false, idle.getBoolean("reconnectLoopActive"))
        assertTrue(idle.isNull("reconnectCheckedAt"))
        reconnectLoopActiveFlow.value = true
        reconnectStatus.value = ReconnectStatus(ReconnectRunResult.NOT_OFF, 1234L)
        val s = JSONObject(call("state", method = "GET").second)
        assertEquals(true, s.getBoolean("reconnectLoopActive"))
        assertEquals(1234L, s.getLong("reconnectCheckedAt"))
    }

    @Test
    fun `joystick hold moves the position, takes over, then releases to teleport mode`() {
        locationRepository.setPositionInternal(LatLng(10.0, 10.0))
        assertEquals(200, call("joystick", body = """{"bearingDegrees":0,"force":1,"durationMs":300}""").first)
        verify { mapController.pauseAutomatedMovement() }
        waitFor { locationRepository.currentMode.value == MockMode.JOYSTICK }
        waitFor { locationRepository.currentMode.value == MockMode.TELEPORT }
        assertTrue(locationRepository.currentPosition.value!!.latitude > 10.0)
        assertTrue("a joystick step is movement the game sees", locationRepository.lastMovedAtMs > 0L)
        verify { context.startService(any()) }
    }

    @Test
    fun `joystick rejects invalid input and force zero releases`() {
        locationRepository.setPositionInternal(LatLng(10.0, 10.0))
        assertEquals(400, call("joystick", body = """{"bearingDegrees":0,"force":1,"durationMs":999999}""").first)
        assertEquals(400, call("joystick", body = """{"force":1,"durationMs":100}""").first)
        locationRepository.setMockMode(MockMode.JOYSTICK)
        assertEquals(200, call("joystick", body = """{"force":0,"durationMs":100}""").first)
        assertEquals(MockMode.TELEPORT, locationRepository.currentMode.value)
    }

    @Test
    fun `new routes stay behind the api key`() {
        server.disableApi()
        assertEquals(404, call("teleport", body = """{"lat":1,"lon":2}""").first)
        verify(exactly = 0) { mapController.teleportTo(any()) }
    }

    private fun events(query: String = ""): Pair<Int, JSONObject> =
        call("events$query", method = "GET").let { it.first to JSONObject(it.second) }

    private fun eventTypes(body: JSONObject) =
        (0 until body.getJSONArray("events").length()).map {
            body.getJSONArray("events").getJSONObject(it)
        }

    /** Runs [action] on another thread while the caller long-polls. */
    private fun changeDuringPoll(
        since: Long,
        action: () -> Unit,
    ): JSONObject {
        Thread {
            Thread.sleep(200)
            action()
        }.start()
        val started = System.currentTimeMillis()
        val body = events("?since=$since&timeoutMs=10000").second
        assertTrue("poll returned only at its timeout", System.currentTimeMillis() - started < 5_000)
        return body
    }

    @Test
    fun `events without since returns the current seq and no events`() {
        val (code, body) = events()
        assertEquals(200, code)
        assertEquals(0L, body.getLong("seq"))
        assertEquals(0, body.getJSONArray("events").length())
        assertFalse(body.getBoolean("truncated"))
    }

    @Test
    fun `events returns a mode change that happens during the wait`() {
        val body = changeDuringPoll(0) { locationRepository.setMockMode(MockMode.JOYSTICK) }
        val e = eventTypes(body).single()
        assertEquals("mode", e.getString("type"))
        assertEquals("JOYSTICK", e.getString("mode"))
        assertEquals(1L, e.getLong("seq"))
        assertEquals(1L, body.getLong("seq"))
    }

    @Test
    fun `events returns the roam end reason`() {
        locationRepository.beginRoam(0.0)
        val body = changeDuringPoll(0) { locationRepository.endRoam(RoamEndReason.COMPLETED, 5L) }
        val e = eventTypes(body).single()
        assertEquals("roam_end", e.getString("type"))
        assertEquals("COMPLETED", e.getString("reason"))
    }

    @Test
    fun `events returns the route end reason once, with the route id`() {
        locationRepository.beginRoute("r1", isLooping = false)
        val body =
            changeDuringPoll(0) {
                locationRepository.endRoute(RouteEndReason.COMPLETED)
                locationRepository.endRoute(RouteEndReason.STOPPED)
            }
        val e = eventTypes(body).single()
        assertEquals("route_end", e.getString("type"))
        assertEquals("r1", e.getString("routeId"))
        assertEquals("COMPLETED", e.getString("reason"))
    }

    @Test
    fun `an end from before the log started is not reported when the next roam or route begins`() {
        val repository = LocationRepository()
        repository.beginRoam(0.0)
        repository.endRoam(RoamEndReason.COMPLETED, 5L)
        repository.beginRoute("old", isLooping = false)
        repository.endRoute(RouteEndReason.COMPLETED, 6L)
        // Unconfined, so each change is recorded before the next one can replace it.
        val log = ApiEventLog(server, repository, settingsRepository, CoroutineScope(scope.coroutineContext + Dispatchers.Unconfined))
        log.install()

        repository.beginRoam(0.0)
        repository.beginRoute("new", isLooping = false)
        assertEquals(emptyList<String>(), eventTypes(JSONObject(log.poll(0, 0).body)).map { it.getString("type") })

        repository.endRoam(RoamEndReason.STOPPED, 7L)
        repository.endRoute(RouteEndReason.STOPPED, 8L)
        assertEquals(
            listOf("roam_end STOPPED", "route_end STOPPED"),
            eventTypes(JSONObject(log.poll(0, 0).body)).map { "${it.getString("type")} ${it.getString("reason")}" },
        )
    }

    @Test
    fun `events returns a recorded teleport`() {
        val body = changeDuringPoll(0) { teleportTime.value = 99L }
        assertEquals("teleport", eventTypes(body).single().getString("type"))
    }

    @Test
    fun `events names a follower that stopped polling`() {
        val conn = URL("http://localhost:$port/position?token=gid").openConnection() as HttpURLConnection
        conn.responseCode
        conn.disconnect()
        val e = eventTypes(events("?since=0&timeoutMs=15000").second).single()
        assertEquals("follower_dropped", e.getString("type"))
        assertTrue(e.getString("id").isNotEmpty())
    }

    @Test
    fun `events with no change returns empty at the timeout and keeps the seq`() {
        val body = events("?since=0&timeoutMs=100").second
        assertEquals(0, body.getJSONArray("events").length())
        assertEquals(0L, body.getLong("seq"))
        assertFalse(body.getBoolean("truncated"))
    }

    @Test
    fun `events since ahead of the seq is truncated`() {
        val body = events("?since=5").second
        assertTrue(body.getBoolean("truncated"))
        assertEquals(0, body.getJSONArray("events").length())
    }

    @Test
    fun `events since older than the buffer is truncated and returns the retained events`() {
        repeat(260) { i ->
            locationRepository.setMockMode(if (i % 2 == 0) MockMode.JOYSTICK else MockMode.TELEPORT)
            waitFor { events().second.getLong("seq") == i + 1L }
        }
        val body = events("?since=0").second
        assertTrue(body.getBoolean("truncated"))
        assertEquals(256, body.getJSONArray("events").length())
        assertFalse(events("?since=10").second.getBoolean("truncated"))
    }

    @Test
    fun `events rejects a bad since or timeout`() {
        assertEquals(400, call("events?since=abc", method = "GET").first)
        assertEquals(400, call("events?since=-1", method = "GET").first)
        assertEquals(400, call("events?since=0&timeoutMs=-5", method = "GET").first)
    }
}
