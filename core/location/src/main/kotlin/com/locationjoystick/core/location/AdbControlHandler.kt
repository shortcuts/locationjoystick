package com.locationjoystick.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.locationjoystick.core.common.constants.AppConstants.ServiceConstants
import com.locationjoystick.core.common.constants.AppConstants.SyncConstants
import com.locationjoystick.core.common.util.NetworkUtils
import com.locationjoystick.core.common.util.RandomCode
import com.locationjoystick.core.common.util.isMockLocationEnabled
import com.locationjoystick.core.common.util.isOverlayPermissionGranted
import com.locationjoystick.core.data.GroupRepository
import com.locationjoystick.core.data.MockLocationServiceStarter
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.GroupInvite
import com.locationjoystick.core.model.GroupRole
import com.locationjoystick.core.model.GroupState
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.followerModeEnabled
import com.locationjoystick.core.model.role
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AdbControlHandler"

/** `goAsync` allows about ten seconds, so each wait for the service stays below it. */
internal const val COMMAND_TIMEOUT_MS = 8_000L

/** A join spends up to 3.2 s on its two probes first, and its undo must fit in the same `goAsync` limit. */
private const val FOLLOW_TIMEOUT_MS = 3_000L
private const val UNDO_TIMEOUT_MS = 2_500L

private const val STARTED = "started"
private const val MISSING_PERMISSIONS = "missing_permissions"
private const val FOLLOW_CHECK_INTERVAL_MS = 50L
private const val MAX_PORT = 65_535

/** Extras of one adb broadcast, already read from the intent so a JVM test needs no `Bundle`. */
data class AdbExtras(
    val enabled: Boolean? = null,
    val api: Boolean = false,
    val host: String? = null,
    val port: Int = 0,
    val groupId: String? = null,
    val path: String? = null,
)

data class AdbControlResult(
    val ok: Boolean,
    val json: String,
)

/** Runs one adb broadcast command and answers with the current state as one JSON object. */
@Singleton
class AdbControlHandler
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val groupRepository: GroupRepository,
        private val settingsRepository: SettingsRepository,
        private val leaderSyncServer: LeaderSyncServer,
        private val followerSyncClient: FollowerSyncClient,
        private val serviceStarter: MockLocationServiceStarter,
        private val screenCaptureSource: ScreenCaptureSource,
    ) {
        suspend fun handle(
            action: String?,
            extras: AdbExtras,
        ): AdbControlResult {
            val error =
                when (action) {
                    ServiceConstants.ACTION_ADB_STATE -> null
                    ServiceConstants.ACTION_ADB_GROUP_CREATE -> create(extras.api)
                    ServiceConstants.ACTION_ADB_GROUP_JOIN -> join(extras)
                    ServiceConstants.ACTION_ADB_GROUP_LEAVE -> leave()
                    ServiceConstants.ACTION_ADB_ONBOARDING_COMPLETE -> completeOnboarding(extras.path)
                    ServiceConstants.ACTION_ADB_RECONNECT -> reconnect(extras.enabled)
                    ServiceConstants.ACTION_ADB_RECONNECT_RESTART ->
                        if (screenCaptureSource.restartReconnectLoop()) null else "service_unbound"
                    else -> "unknown_action"
                }
            if (error != null) Log.w(TAG, "refused: $error")
            return AdbControlResult(error == null, stateJson(error))
        }

        private suspend fun reconnect(enabled: Boolean?): String? {
            if (enabled == null) return "missing_enabled"
            settingsRepository.setReconnectTapEnabled(enabled)
            return null
        }

        private suspend fun create(enableApi: Boolean): String? {
            val code =
                when (val state = groupRepository.groupState.first()) {
                    is GroupState.Follower -> return "already_follower"
                    is GroupState.Leader -> state.groupId
                    GroupState.None -> RandomCode.generate(SyncConstants.GROUP_CODE_LENGTH)
                }
            // The stored role outlives the process, so a leader can have no server.
            if (leaderSyncServer.state.value !is LeaderServerState.Running) {
                if (!hasMockLocationPermission(context)) return "no_permission"
                startLeader(code)?.let { return it }
            }
            if (!enableApi) return null
            leaderSyncServer.enableApi(groupRepository.getOrCreateApiKey())
            return if (leaderSyncServer.state.value.apiEnabled) null else "api_not_started"
        }

        /** Stores the new group only once the service follows it, so a failed join keeps the group the phone had. */
        private suspend fun join(extras: AdbExtras): String? {
            val host = extras.host?.takeIf(NetworkUtils::isPrivateIpv4) ?: return "bad_args"
            val groupId = extras.groupId?.takeIf(RandomCode::isGroupCode) ?: return "bad_args"
            if (extras.port !in 1..MAX_PORT) return "bad_args"
            val leader = GroupInvite(host, extras.port, groupId)
            if (!hasMockLocationPermission(context)) return "no_permission"
            val current = groupRepository.groupState.first()
            if (current is GroupState.Follower &&
                current.followerModeEnabled &&
                GroupInvite(current.host, current.port, current.groupId) == leader &&
                followerSyncClient.isPollingLeader(leader)
            ) {
                return null
            }
            val ownAddress = NetworkUtils.getLocalIpAddress()
            if (ownAddress == null || !hasLocalNetworkPermission()) return "no_local_network"
            if (ownAddress == host) return "bad_args"
            val apiWasEnabled = leaderSyncServer.state.value.apiEnabled
            startFollowing(leader)?.let { return it }
            val follows =
                withTimeoutOrNull(FOLLOW_TIMEOUT_MS) {
                    while (!followerSyncClient.isPollingLeader(leader)) delay(FOLLOW_CHECK_INTERVAL_MS)
                    true
                }
            if (follows == null) {
                returnToStoredRole(apiWasEnabled)
                return "timeout"
            }
            groupRepository.joinGroup(leader)
            return null
        }

        /**
         * Undoes a follower start that the service took but did not finish. Each role needs one intent, because an
         * exit stops an idle service and would kill a start sent next to it.
         */
        private suspend fun returnToStoredRole(apiWasEnabled: Boolean) {
            val stored = groupRepository.groupState.first()
            if (stored is GroupState.Leader) {
                startLeader(stored.groupId, UNDO_TIMEOUT_MS)?.let {
                    Log.w(TAG, "leader not restored: $it")
                    return
                }
                // A leader start turns sharing on, and a new server starts with the API off.
                if (!stored.sharingEnabled) groupRepository.setSharingEnabled(false)
                if (apiWasEnabled) leaderSyncServer.enableApi(groupRepository.getOrCreateApiKey())
                return
            }
            val undo =
                if (stored is GroupState.Follower && stored.followerModeEnabled) {
                    MockLocationIntentBuilder.enterFollower(context, GroupInvite(stored.host, stored.port, stored.groupId))
                } else {
                    MockLocationIntentBuilder.exitFollower(context)
                }
            try {
                serviceStarter.start(undo)
            } catch (e: RuntimeException) {
                Log.w(TAG, "join not undone", e)
            }
        }

        /** Null once the start is sent, else the refusal code; nothing has changed then. */
        private suspend fun startFollowing(leader: GroupInvite): String? {
            var probe = followerSyncClient.probeGroup(leader)
            // One request can miss a leader whose Wi-Fi is in power save.
            if (probe == GroupProbe.UNREACHABLE) probe = followerSyncClient.probeGroup(leader)
            when (probe) {
                GroupProbe.UNREACHABLE -> return "leader_unreachable"
                GroupProbe.REJECTED -> return "group_rejected"
                GroupProbe.FOUND -> {}
            }
            try {
                serviceStarter.start(MockLocationIntentBuilder.enterFollower(context, leader))
            } catch (e: RuntimeException) {
                Log.w(TAG, "service start refused", e)
                return "start_refused"
            }
            return null
        }

        private fun hasLocalNetworkPermission(): Boolean = Build.VERSION.SDK_INT < 37 || isGranted(Manifest.permission.ACCESS_LOCAL_NETWORK)

        private fun isGranted(permission: String): Boolean =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

        /** The accessibility disclosure is left alone: accepting it is the user's own act. */
        private suspend fun completeOnboarding(pathName: String?): String? {
            val path = pathName?.let { name -> GuidedPath.entries.firstOrNull { it.name == name } ?: return "bad_args" }
            if (missingGrants().isNotEmpty()) return MISSING_PERMISSIONS
            path?.let { settingsRepository.setGuidedPath(it) }
            settingsRepository.setOnboardingComplete(true)
            return null
        }

        /** The same three grants the onboarding screen asks for, its stored mock location skip included. */
        private suspend fun missingGrants(): List<String> =
            buildList {
                if (!isGranted(Manifest.permission.ACCESS_FINE_LOCATION)) add("location")
                if (!isOverlayPermissionGranted(context)) add("overlay")
                if (!settingsRepository.getBypassMockLocationCheck().first() && !isMockLocationEnabled(context)) add("mock_location")
            }

        /** Null once the service reports the group, else the refusal code. */
        private suspend fun startLeader(
            code: String,
            timeoutMs: Long = COMMAND_TIMEOUT_MS,
        ): String? {
            // After a failed join this server can still run, with its stop waiting in the service queue.
            val oldServer = (leaderSyncServer.state.value as? LeaderServerState.Running)?.executor
            val outcome =
                withTimeoutOrNull(timeoutMs) {
                    coroutineScope {
                        // Subscribe before the start: the event is not replayed.
                        val noLan = async(start = CoroutineStart.UNDISPATCHED) { groupRepository.noLanAddressEvent.first() }
                        // A saved group matches before the start, so only the running server's port proves the new state.
                        val leader =
                            async {
                                combine(groupRepository.groupState, leaderSyncServer.state) { group, server ->
                                    server is LeaderServerState.Running &&
                                        server.executor !== oldServer &&
                                        group is GroupState.Leader &&
                                        group.groupId == code &&
                                        group.port == leaderSyncServer.currentPort
                                }.first { it }
                            }
                        try {
                            serviceStarter.start(MockLocationIntentBuilder.startLeader(context, code))
                        } catch (e: RuntimeException) {
                            Log.w(TAG, "service start refused", e)
                            coroutineContext.cancelChildren()
                            return@coroutineScope "start_refused"
                        }
                        val result =
                            select<String> {
                                leader.onAwait { STARTED }
                                noLan.onAwait { "no_lan_address" }
                            }
                        coroutineContext.cancelChildren()
                        result
                    }
                }
            return when (outcome) {
                null -> "timeout"
                STARTED -> null
                else -> outcome
            }
        }

        private suspend fun leave(): String? {
            val state = groupRepository.groupState.first()
            when (state.role) {
                GroupRole.FOLLOWER -> if (state.followerModeEnabled) serviceStarter.start(MockLocationIntentBuilder.exitFollower(context))
                GroupRole.LEADER -> serviceStarter.start(MockLocationIntentBuilder.exitLeader(context))
                GroupRole.NONE -> {}
            }
            groupRepository.leaveGroup()
            return null
        }

        private suspend fun stateJson(error: String?): String {
            val json = JSONObject().put("ok", error == null)
            error?.let { json.put("error", it) }
            if (error == MISSING_PERMISSIONS) json.put("missing", JSONArray(missingGrants()))
            val state = groupRepository.groupState.first()
            json.put("role", state.role.name)
            when (state) {
                GroupState.None -> {}
                is GroupState.Leader -> {
                    json.put("groupId", state.groupId).put("host", state.host).put("port", state.port)
                    val key = (leaderSyncServer.state.value as? LeaderServerState.Running)?.apiKey
                    json.put("apiEnabled", key != null)
                    key?.let { json.put("apiKey", it) }
                }
                is GroupState.Follower -> {
                    json.put("groupId", state.groupId).put("host", state.host).put("port", state.port)
                    json.put("followerMode", state.followerModeEnabled)
                }
            }
            json.put("reconnectEnabled", settingsRepository.getReconnectTapEnabled().first())
            json.put("reconnectCheckedAt", screenCaptureSource.reconnectStatus.value?.atMillis ?: JSONObject.NULL)
            json.put("reconnectLoopActive", screenCaptureSource.reconnectLoopActive.value)
            json.put("onboardingComplete", settingsRepository.getOnboardingComplete().first())
            json.put("disclosureAccepted", settingsRepository.getAccessibilityDisclosureAccepted().first())
            return json.toString()
        }
    }
