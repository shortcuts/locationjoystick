package com.locationjoystick.core.location

import android.content.Context
import android.content.Intent
import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants.ServiceConstants
import com.locationjoystick.core.data.GroupRepository
import com.locationjoystick.core.data.MockLocationServiceStarter
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.GroupState
import com.locationjoystick.core.model.ReconnectRunResult
import com.locationjoystick.core.model.ReconnectStatus
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdbControlHandlerTest {
    private val context = mockk<Context>(relaxed = true)
    private val groups = mockk<GroupRepository>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val server = mockk<LeaderSyncServer>()
    private val starter = mockk<MockLocationServiceStarter>(relaxed = true)
    private val groupState = MutableStateFlow<GroupState>(GroupState.None)
    private val noLan = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val startIntent = mockk<Intent>()
    private val exitIntent = mockk<Intent>()
    private val capture = mockk<ScreenCaptureSource>()
    private val handler = AdbControlHandler(context, groups, settings, server, starter, capture)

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
        every { server.state } returns MutableStateFlow(LeaderServerState.Stopped)
    }

    @After
    fun tearDown() = unmockkAll()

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
            advanceTimeBy(CREATE_TIMEOUT_MS + 1)
            val (ok, json) = result.await()
            assertFalse(ok)
            assertEquals("timeout", json.getString("error"))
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
