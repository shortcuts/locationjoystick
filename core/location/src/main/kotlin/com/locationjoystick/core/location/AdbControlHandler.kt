package com.locationjoystick.core.location

import android.content.Context
import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants.ServiceConstants
import com.locationjoystick.core.common.constants.AppConstants.SyncConstants
import com.locationjoystick.core.common.util.RandomCode
import com.locationjoystick.core.data.GroupRepository
import com.locationjoystick.core.data.MockLocationServiceStarter
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.GroupRole
import com.locationjoystick.core.model.GroupState
import com.locationjoystick.core.model.followerModeEnabled
import com.locationjoystick.core.model.role
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AdbControlHandler"

/** `goAsync` allows about ten seconds, so the wait for the leader state stays below it. */
internal const val CREATE_TIMEOUT_MS = 8_000L

private const val STARTED = "started"

/** Extras of one adb broadcast, already read from the intent so a JVM test needs no `Bundle`. */
data class AdbExtras(
    val enabled: Boolean? = null,
    val api: Boolean = false,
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
                    ServiceConstants.ACTION_ADB_GROUP_LEAVE -> leave()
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
            when (groupRepository.groupState.first()) {
                is GroupState.Follower -> return "already_follower"
                is GroupState.Leader -> {}
                GroupState.None -> {
                    if (!hasMockLocationPermission(context)) return "no_permission"
                    startLeader()?.let { return it }
                }
            }
            if (enableApi) leaderSyncServer.enableApi(groupRepository.getOrCreateApiKey())
            return null
        }

        /** Null once the service reports the group, else the refusal code. */
        private suspend fun startLeader(): String? {
            val code = RandomCode.generate(SyncConstants.GROUP_CODE_LENGTH)
            val outcome =
                withTimeoutOrNull(CREATE_TIMEOUT_MS) {
                    coroutineScope {
                        // Subscribe before the start: the event is not replayed.
                        val noLan = async(start = CoroutineStart.UNDISPATCHED) { groupRepository.noLanAddressEvent.first() }
                        val leader = async { groupRepository.groupState.first { it is GroupState.Leader && it.groupId == code } }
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
            json.put("disclosureAccepted", settingsRepository.getAccessibilityDisclosureAccepted().first())
            return json.toString()
        }
    }
