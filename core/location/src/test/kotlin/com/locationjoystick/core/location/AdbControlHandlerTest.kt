package com.locationjoystick.core.location

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.locationjoystick.core.common.constants.AppConstants.ServiceConstants
import com.locationjoystick.core.common.util.NetworkUtils
import com.locationjoystick.core.common.util.isMockLocationEnabled
import com.locationjoystick.core.common.util.isOverlayPermissionGranted
import com.locationjoystick.core.data.GroupRepository
import com.locationjoystick.core.data.MockLocationServiceStarter
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.GroupInvite
import com.locationjoystick.core.model.GroupState
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.ReconnectRunResult
import com.locationjoystick.core.model.ReconnectStatus
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import io.mockk.verifySequence
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdbControlHandlerTest {
    private val context = mockk<Context>(relaxed = true)
    private val groups = mockk<GroupRepository>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val server = mockk<LeaderSyncServer>()
    private val serverState = MutableStateFlow<LeaderServerState>(LeaderServerState.Stopped)
    private val client = mockk<FollowerSyncClient>()
    private val invite = GroupInvite("10.0.0.2", 8080, "ABC234")
    private val joinExtras = AdbExtras(host = "10.0.0.2", port = 8080, groupId = "ABC234")
    private val onboardingComplete = MutableStateFlow(false)
    private val starter = mockk<MockLocationServiceStarter>(relaxed = true)
    private val groupState = MutableStateFlow<GroupState>(GroupState.None)
    private val noLan = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val startIntent = mockk<Intent>()
    private val exitIntent = mockk<Intent>()
    private val followIntent = mockk<Intent>()
    private val capture = mockk<ScreenCaptureSource>()
    private val handler = AdbControlHandler(context, groups, settings, server, client, starter, capture)

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.w(any<String>(), any<String>()) } returns 0
        every { Log.w(any<String>(), any<String>(), any()) } returns 0
        mockkStatic("com.locationjoystick.core.location.MockLocationServiceStarterImplKt")
        every { hasMockLocationPermission(context) } returns true
        mockkObject(MockLocationIntentBuilder)
        every { MockLocationIntentBuilder.startLeader(context, any()) } returns startIntent
        every { MockLocationIntentBuilder.exitLeader(context) } returns exitIntent
        every { MockLocationIntentBuilder.exitFollower(context) } returns exitIntent
        every { groups.groupState } returns groupState
        every { groups.noLanAddressEvent } returns noLan
        every { settings.getReconnectTapEnabled() } returns flowOf(false)
        every { settings.getAccessibilityDisclosureAccepted() } returns flowOf(false)
        every { capture.reconnectStatus } returns MutableStateFlow(ReconnectStatus(ReconnectRunResult.NOT_OFF, 1234L))
        every { capture.reconnectLoopActive } returns MutableStateFlow(true)
        every { server.state } returns serverState
        every { server.currentPort } returns 8080
        every { server.enableApi(any()) } answers {
            serverState.value = (serverState.value as? LeaderServerState.Running)?.copy(apiKey = firstArg()) ?: serverState.value
        }
        coEvery { groups.getOrCreateApiKey() } returns "k"
        every { MockLocationIntentBuilder.enterFollower(context, invite) } returns followIntent
        mockkObject(NetworkUtils)
        every { NetworkUtils.getLocalIpAddress() } returns "10.0.0.7"
        every { client.isPollingLeader(any()) } returns false
        coEvery { client.probeGroup(any()) } returns GroupProbe.FOUND
        every { settings.getOnboardingComplete() } returns onboardingComplete
        coEvery { settings.setOnboardingComplete(any()) } answers { onboardingComplete.value = firstArg() }
        every { settings.getBypassMockLocationCheck() } returns flowOf(false)
        mockkStatic(ContextCompat::class)
        every { ContextCompat.checkSelfPermission(context, any()) } returns PackageManager.PERMISSION_GRANTED
        mockkStatic("com.locationjoystick.core.common.util.AppOpsUtilsKt")
        every { isMockLocationEnabled(context) } returns true
        every { isOverlayPermissionGranted(context) } returns true
    }

    @After
    fun tearDown() = unmockkAll()

    private fun serverRuns() {
        serverState.value = LeaderServerState.Running(mockk())
    }

    private suspend fun run(
        action: String,
        extras: AdbExtras = AdbExtras(),
    ) = handler.handle(action, extras).let { it.ok to JSONObject(it.json) }

    @Test
    fun `state as follower reports role group and follow mode`() =
        runTest {
            groupState.value = GroupState.Follower("AB12", "10.0.0.2", 8080, followerModeEnabled = true)
            val (ok, json) = run(ServiceConstants.ACTION_ADB_STATE)
            assertEquals(json.toString(), true, ok)
            assertEquals("FOLLOWER", json.getString("role"))
            assertEquals("AB12", json.getString("groupId"))
            assertEquals("10.0.0.2", json.getString("host"))
            assertEquals(8080, json.getInt("port"))
            assertEquals(true, json.getBoolean("followerMode"))
            assertEquals(false, json.getBoolean("reconnectEnabled"))
            assertEquals(false, json.getBoolean("disclosureAccepted"))
            assertEquals(true, json.getBoolean("reconnectLoopActive"))
            assertEquals(1234L, json.getLong("reconnectCheckedAt"))
        }

    @Test
    fun `create while none starts a leader and returns the leader state`() =
        runTest {
            var code = ""
            every { MockLocationIntentBuilder.startLeader(context, any()) } answers {
                code = secondArg()
                startIntent
            }
            every { starter.start(startIntent) } answers {
                serverRuns()
                groupState.value = GroupState.Leader(code, "10.0.0.2", 8080)
            }
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_CREATE)
            assertEquals(json.toString(), true, ok)
            assertEquals("LEADER", json.getString("role"))
            assertEquals("10.0.0.2", json.getString("host"))
            verify(exactly = 1) { starter.start(startIntent) }
        }

    @Test
    fun `create while leader starts nothing`() =
        runTest {
            serverRuns()
            groupState.value = GroupState.Leader("AB12", "10.0.0.2", 8080)
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_CREATE)
            assertEquals(json.toString(), true, ok)
            assertEquals("AB12", json.getString("groupId"))
            verify(exactly = 0) { starter.start(any()) }
        }

    @Test
    fun `create as follower is refused`() =
        runTest {
            groupState.value = GroupState.Follower("AB12", "10.0.0.2", 8080)
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_CREATE)
            assertFalse(ok)
            assertEquals("already_follower", json.getString("error"))
            verify(exactly = 0) { starter.start(any()) }
        }

    @Test
    fun `create without permission is refused before waiting`() =
        runTest {
            every { hasMockLocationPermission(context) } returns false
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_CREATE)
            assertFalse(ok)
            assertEquals("no_permission", json.getString("error"))
            verify(exactly = 0) { starter.start(any()) }
        }

    @Test
    fun `create with no lan address is refused`() =
        runTest {
            every { starter.start(startIntent) } answers { noLan.tryEmit(Unit) }
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_CREATE)
            assertFalse(ok)
            assertEquals("no_lan_address", json.getString("error"))
        }

    @Test
    fun `create that never gets a leader state times out`() =
        runTest {
            val result = async { run(ServiceConstants.ACTION_ADB_GROUP_CREATE) }
            runCurrent()
            advanceTimeBy(COMMAND_TIMEOUT_MS + 1)
            val (ok, json) = result.await()
            assertFalse(ok)
            assertEquals("timeout", json.getString("error"))
        }

    @Test
    fun `create while leader with a stopped server restarts the saved group and waits for the new port`() =
        runTest {
            groupState.value = GroupState.Leader("AB12", "10.0.0.2", 7000)
            val result = async { run(ServiceConstants.ACTION_ADB_GROUP_CREATE, AdbExtras(api = true)) }
            runCurrent()
            verify(exactly = 1) { MockLocationIntentBuilder.startLeader(context, "AB12") }
            verify(exactly = 1) { starter.start(startIntent) }
            serverRuns()
            runCurrent()
            assertFalse("answered with the port of the dead server", result.isCompleted)
            groupState.value = GroupState.Leader("AB12", "10.0.0.2", 8080)
            val (ok, json) = result.await()
            assertEquals(json.toString(), true, ok)
            assertEquals(8080, json.getInt("port"))
            assertEquals("k", json.getString("apiKey"))
        }

    @Test
    fun `create with api is refused when the server stops before the api is on`() =
        runTest {
            serverRuns()
            groupState.value = GroupState.Leader("AB12", "10.0.0.2", 8080)
            every { server.enableApi(any()) } answers { serverState.value = LeaderServerState.Stopped }
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_CREATE, AdbExtras(api = true))
            assertFalse(ok)
            assertEquals("api_not_started", json.getString("error"))
        }

    @Test
    fun `join probes then starts following then stores the group`() =
        runTest {
            groupState.value = GroupState.Leader("AB12", "10.0.0.7", 7000)
            every { starter.start(followIntent) } answers { every { client.isPollingLeader(invite) } returns true }
            coEvery { groups.joinGroup(invite) } answers {
                groupState.value = GroupState.Follower("ABC234", "10.0.0.2", 8080, followerModeEnabled = true)
            }
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
            assertEquals(json.toString(), true, ok)
            assertEquals("FOLLOWER", json.getString("role"))
            assertEquals("ABC234", json.getString("groupId"))
            assertEquals(true, json.getBoolean("followerMode"))
            coVerifyOrder {
                client.probeGroup(invite)
                starter.start(followIntent)
                groups.joinGroup(invite)
            }
            // An idle leader's exit stops the service, which would kill the follow that comes next.
            verify(exactly = 0) { starter.start(exitIntent) }
        }

    @Test
    fun `join of the group already followed at that address does nothing`() =
        runTest {
            groupState.value = GroupState.Follower("ABC234", "10.0.0.2", 8080, followerModeEnabled = true)
            every { client.isPollingLeader(invite) } returns true
            val (ok, _) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
            assertEquals(true, ok)
            verify(exactly = 0) { starter.start(any()) }
            coVerify(exactly = 0) { groups.joinGroup(any()) }
        }

    @Test
    fun `join of the same group on a new port reconnects`() =
        runTest {
            groupState.value = GroupState.Follower("ABC234", "10.0.0.2", 7000, followerModeEnabled = true)
            every { starter.start(followIntent) } answers { every { client.isPollingLeader(invite) } returns true }
            val (ok, _) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
            assertEquals(true, ok)
            coVerify(exactly = 1) { groups.joinGroup(invite) }
        }

    @Test
    fun `join refuses bad arguments before it touches the network`() =
        runTest {
            listOf(
                joinExtras.copy(host = null),
                joinExtras.copy(host = "8.8.8.8"),
                joinExtras.copy(host = "leader.local"),
                joinExtras.copy(host = "10.0.0.7"),
                joinExtras.copy(port = 0),
                joinExtras.copy(port = 65_536),
                joinExtras.copy(groupId = null),
                joinExtras.copy(groupId = "ABC234&x=1"),
            ).forEach { extras ->
                val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, extras)
                assertFalse("$extras", ok)
                assertEquals("$extras", "bad_args", json.getString("error"))
            }
            coVerify(exactly = 0) { client.probeGroup(any()) }
        }

    @Test
    fun `a join that cannot reach its leader keeps the group the phone had`() =
        runTest {
            val leader = GroupState.Leader("AB12", "10.0.0.7", 7000)
            listOf(
                Triple("no_permission", GroupProbe.FOUND) { every { hasMockLocationPermission(context) } returns false },
                Triple("no_local_network", GroupProbe.FOUND) {
                    every { hasMockLocationPermission(context) } returns true
                    every { NetworkUtils.getLocalIpAddress() } returns null
                },
                Triple("leader_unreachable", GroupProbe.UNREACHABLE) {
                    every { NetworkUtils.getLocalIpAddress() } returns "10.0.0.7"
                },
                Triple("group_rejected", GroupProbe.REJECTED) {},
            ).forEach { (error, probe, arrange) ->
                groupState.value = leader
                coEvery { client.probeGroup(any()) } returns probe
                arrange()
                val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
                assertFalse(error, ok)
                assertEquals(error, json.getString("error"))
                assertEquals("LEADER", json.getString("role"))
            }
            verify(exactly = 0) { starter.start(any()) }
            coVerify(exactly = 0) { groups.joinGroup(any()) }
            coVerify(exactly = 0) { groups.leaveGroup() }
        }

    @Test
    fun `join probes once more before it calls the leader unreachable`() =
        runTest {
            coEvery { client.probeGroup(any()) } returnsMany listOf(GroupProbe.UNREACHABLE, GroupProbe.FOUND)
            every { starter.start(followIntent) } answers { every { client.isPollingLeader(invite) } returns true }
            assertEquals(true, run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras).first)
        }

    @Test
    fun `join reports a refused start and a service that never follows`() =
        runTest {
            every { starter.start(followIntent) } throws IllegalStateException("background start")
            assertEquals("start_refused", run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras).second.getString("error"))
            verify(exactly = 0) { starter.start(exitIntent) }
            every { starter.start(followIntent) } returns Unit
            assertEquals("timeout", run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras).second.getString("error"))
            coVerify(exactly = 0) { groups.joinGroup(any()) }
        }

    @Test
    fun `a join that times out sends the service back to the role the phone had`() =
        runTest {
            val oldFollowIntent = mockk<Intent>()
            val oldLeader = GroupInvite("10.0.0.3", 7000, "AB12CD")
            every { MockLocationIntentBuilder.enterFollower(context, oldLeader) } returns oldFollowIntent
            listOf(
                GroupState.None to exitIntent,
                GroupState.Follower("AB12CD", "10.0.0.3", 7000, followerModeEnabled = false) to exitIntent,
                GroupState.Follower("AB12CD", "10.0.0.3", 7000, followerModeEnabled = true) to oldFollowIntent,
            ).forEach { (state, undoIntent) ->
                clearMocks(starter)
                groupState.value = state
                val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
                assertFalse("$state", ok)
                assertEquals("timeout", json.getString("error"))
                assertEquals(state, groupState.value)
                verifySequence {
                    starter.start(followIntent)
                    starter.start(undoIntent)
                }
            }
        }

    @Test
    fun `a leader whose join times out leads its group again with sharing and api as before`() =
        runTest {
            groupState.value = GroupState.Leader("AB12CD", "10.0.0.7", 7000, sharingEnabled = false)
            serverState.value = LeaderServerState.Running(mockk(), apiKey = "k")
            every { starter.start(followIntent) } answers { serverState.value = LeaderServerState.Stopped }
            every { starter.start(startIntent) } answers {
                serverRuns()
                groupState.value = GroupState.Leader("AB12CD", "10.0.0.7", 8080, sharingEnabled = true)
            }
            val (ok, json) = run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
            assertFalse(ok)
            assertEquals("timeout", json.getString("error"))
            assertEquals("LEADER", json.getString("role"))
            assertEquals("k", json.getString("apiKey"))
            verify(exactly = 1) { MockLocationIntentBuilder.startLeader(context, "AB12CD") }
            // An idle exit stops the service, which would kill the leader start.
            verify(exactly = 0) { starter.start(exitIntent) }
            coVerify(exactly = 1) { groups.setSharingEnabled(false) }
        }

    @Test
    fun `a join whose undo also hangs still answers inside the broadcast limit`() =
        runTest {
            groupState.value = GroupState.Leader("AB12CD", "10.0.0.7", 7000)
            run(ServiceConstants.ACTION_ADB_GROUP_JOIN, joinExtras)
            // The two probes before the wait can take 3.2 s of the ten.
            assertTrue("waited $currentTime ms", currentTime <= 6_000L)
        }

    @Test
    fun `onboarding complete stores the path and the flag but never the disclosure`() =
        runTest {
            val (ok, json) = run(ServiceConstants.ACTION_ADB_ONBOARDING_COMPLETE, AdbExtras(path = "POKEMON_GO"))
            assertEquals(json.toString(), true, ok)
            assertEquals(true, json.getBoolean("onboardingComplete"))
            assertEquals(false, json.getBoolean("disclosureAccepted"))
            coVerifyOrder {
                settings.setGuidedPath(GuidedPath.POKEMON_GO)
                settings.setOnboardingComplete(true)
            }
            coVerify(exactly = 0) { settings.recordAccessibilityDisclosure(any()) }
            coVerify(exactly = 0) { settings.setAccessibilityDisclosureChoice(any()) }
        }

    @Test
    fun `onboarding complete without a path keeps the stored one`() =
        runTest {
            assertEquals(true, run(ServiceConstants.ACTION_ADB_ONBOARDING_COMPLETE).first)
            coVerify(exactly = 0) { settings.setGuidedPath(any()) }
        }

    @Test
    fun `onboarding complete lists every missing grant and stores nothing`() =
        runTest {
            every { ContextCompat.checkSelfPermission(context, any()) } returns PackageManager.PERMISSION_DENIED
            every { isMockLocationEnabled(context) } returns false
            every { isOverlayPermissionGranted(context) } returns false
            val (ok, json) = run(ServiceConstants.ACTION_ADB_ONBOARDING_COMPLETE)
            assertFalse(ok)
            assertEquals("missing_permissions", json.getString("error"))
            assertEquals("""["location","overlay","mock_location"]""", json.getJSONArray("missing").toString())
            assertFalse(json.getBoolean("onboardingComplete"))
        }

    @Test
    fun `onboarding complete honours a skipped mock location check`() =
        runTest {
            every { isMockLocationEnabled(context) } returns false
            every { settings.getBypassMockLocationCheck() } returns flowOf(true)
            assertEquals(true, run(ServiceConstants.ACTION_ADB_ONBOARDING_COMPLETE).first)
        }

    @Test
    fun `onboarding complete refuses an unknown path`() =
        runTest {
            val (ok, json) = run(ServiceConstants.ACTION_ADB_ONBOARDING_COMPLETE, AdbExtras(path = "OTHER"))
            assertFalse(ok)
            assertEquals("bad_args", json.getString("error"))
            coVerify(exactly = 0) { settings.setOnboardingComplete(any()) }
        }

    @Test
    fun `leave as leader exits the leader and leaves the group`() =
        runTest {
            groupState.value = GroupState.Leader("AB12", "10.0.0.2", 8080)
            val (ok, _) = run(ServiceConstants.ACTION_ADB_GROUP_LEAVE)
            assertEquals(true, ok)
            verify { starter.start(exitIntent) }
            coVerify { groups.leaveGroup() }
        }

    @Test
    fun `leave as follower without follow mode only leaves the group`() =
        runTest {
            groupState.value = GroupState.Follower("AB12", "10.0.0.2", 8080, followerModeEnabled = false)
            run(ServiceConstants.ACTION_ADB_GROUP_LEAVE)
            verify(exactly = 0) { starter.start(any()) }
            coVerify { groups.leaveGroup() }
        }

    @Test
    fun `leave as follower in follow mode exits follower`() =
        runTest {
            groupState.value = GroupState.Follower("AB12", "10.0.0.2", 8080, followerModeEnabled = true)
            run(ServiceConstants.ACTION_ADB_GROUP_LEAVE)
            verify(exactly = 1) { starter.start(exitIntent) }
        }

    @Test
    fun `reconnect sets the flag`() =
        runTest {
            val (ok, _) = run(ServiceConstants.ACTION_ADB_RECONNECT, AdbExtras(enabled = true))
            assertEquals(true, ok)
            coVerify { settings.setReconnectTapEnabled(true) }
        }

    @Test
    fun `reconnect without the extra is refused`() =
        runTest {
            val (ok, json) = run(ServiceConstants.ACTION_ADB_RECONNECT)
            assertFalse(ok)
            assertEquals("missing_enabled", json.getString("error"))
            coVerify(exactly = 0) { settings.setReconnectTapEnabled(any()) }
        }

    @Test
    fun `restart reconnect loop restarts the bound service`() =
        runTest {
            every { capture.restartReconnectLoop() } returns true
            val (ok, _) = run(ServiceConstants.ACTION_ADB_RECONNECT_RESTART)
            assertEquals(true, ok)
            verify(exactly = 1) { capture.restartReconnectLoop() }
        }

    @Test
    fun `restart reconnect loop without a bound service is refused`() =
        runTest {
            every { capture.restartReconnectLoop() } returns false
            val (ok, json) = run(ServiceConstants.ACTION_ADB_RECONNECT_RESTART)
            assertFalse(ok)
            assertEquals("service_unbound", json.getString("error"))
        }

    @Test
    fun `unknown action is refused`() =
        runTest {
            val (ok, json) = run("nope")
            assertFalse(ok)
            assertEquals("unknown_action", json.getString("error"))
        }
}
