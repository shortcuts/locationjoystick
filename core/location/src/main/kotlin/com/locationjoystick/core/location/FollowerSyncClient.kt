package com.locationjoystick.core.location

import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.model.GroupInvite
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.LeaderActivity
import com.locationjoystick.core.model.ReconnectStatus
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.SyncPositionUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FollowerSyncClient"
private const val HTTP_FORBIDDEN = 403

data class FollowerPositionUpdate(
    val lat: Double,
    val lon: Double,
    val speedMs: Float,
    val bearing: Float,
    val active: Boolean,
    val teleportSeq: Long = 0L,
    val activity: LeaderActivity? = null,
)

/** The follower's own state, sent on each poll so the leader's status can list it. */
data class FollowerSelfState(
    val spoofing: Boolean,
    val following: Boolean,
    val position: LatLng?,
    val odometerM: Long? = null,
    val reconnect: ReconnectStatus? = null,
)

enum class GroupProbe { FOUND, REJECTED, UNREACHABLE }

@Singleton
class FollowerSyncClient
    @Inject
    constructor() {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val client =
            OkHttpClient
                .Builder()
                .connectTimeout(AppConstants.SyncConstants.POLL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .readTimeout(AppConstants.SyncConstants.POLL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .build()

        @Volatile private var pollJob: Job? = null

        @Volatile private var polledLeader: GroupInvite? = null
        private var lastSeq: Long = -1L
        private var consecutiveFailures = 0

        val isPolling: Boolean get() = pollJob?.isActive == true

        fun isPollingLeader(leader: GroupInvite): Boolean = isPolling && polledLeader == leader

        private val _followerCount = MutableStateFlow(0)
        val followerCount: StateFlow<Int> = _followerCount.asStateFlow()

        fun startPolling(
            host: String,
            port: Int,
            groupId: String,
            pollIntervalMs: Long = AppConstants.SyncConstants.POLL_INTERVAL_MS,
            onGroupLost: () -> Unit = {},
            selfState: () -> FollowerSelfState? = { null },
            onPosition: (FollowerPositionUpdate) -> Unit,
        ) {
            stopPolling()
            lastSeq = -1L
            consecutiveFailures = 0
            polledLeader = GroupInvite(host, port, groupId)
            pollJob =
                scope.launch {
                    while (isActive) {
                        try {
                            when (val result = fetchPosition(host, port, groupId, selfState())) {
                                FetchResult.GroupGone -> {
                                    Log.w(TAG, "Group $groupId no longer recognized by leader $host:$port")
                                    onGroupLost()
                                    break
                                }

                                is FetchResult.Failed -> {
                                    Log.w(TAG, "Poll returned ${result.code} from $host:$port")
                                    consecutiveFailures++
                                    if (consecutiveFailures >= AppConstants.SyncConstants.MAX_CONSECUTIVE_POLL_FAILURES) {
                                        Log.w(TAG, "Leader $host:$port unreachable after $consecutiveFailures attempts — giving up")
                                        onGroupLost()
                                        break
                                    }
                                }

                                is FetchResult.Success -> {
                                    consecutiveFailures = 0
                                    val update = result.update
                                    if (update != null) {
                                        // ageMs is on the leader's clock; the two device clocks can differ by minutes.
                                        val ageMs = update.ageMs ?: (System.currentTimeMillis() - update.timestamp)
                                        val stale = ageMs > AppConstants.SyncConstants.POSITION_STALE_THRESHOLD_MS
                                        // An inactive leader's last record keeps its old timestamp forever — never drop the pause as stale.
                                        if ((!stale || !update.active) && update.seq > lastSeq) {
                                            lastSeq = update.seq
                                            onPosition(
                                                FollowerPositionUpdate(
                                                    lat = update.latitude,
                                                    lon = update.longitude,
                                                    speedMs = update.speedMs,
                                                    bearing = update.bearing,
                                                    active = update.active,
                                                    teleportSeq = update.teleportSeq,
                                                    activity = update.activity,
                                                ),
                                            )
                                        }
                                    }
                                }

                                FetchResult.Empty -> {
                                    consecutiveFailures = 0
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Poll failed", e)
                            consecutiveFailures++
                            if (consecutiveFailures >= AppConstants.SyncConstants.MAX_CONSECUTIVE_POLL_FAILURES) {
                                Log.w(TAG, "Leader $host:$port unreachable after $consecutiveFailures attempts — giving up")
                                onGroupLost()
                                break
                            }
                        }
                        delay(pollIntervalMs)
                    }
                }
            Log.i(TAG, "Polling started: $host:$port")
        }

        /** Only a leader's refusal counts as gone: one failed request must not end a group. */
        suspend fun checkGroupExists(
            host: String,
            port: Int,
            groupId: String,
        ): Boolean = probeGroup(GroupInvite(host, port, groupId)) != GroupProbe.REJECTED

        suspend fun probeGroup(leader: GroupInvite): GroupProbe =
            withContext(Dispatchers.IO) {
                try {
                    when (fetchPosition(leader.host, leader.port, leader.groupId)) {
                        FetchResult.GroupGone -> GroupProbe.REJECTED
                        is FetchResult.Failed -> GroupProbe.UNREACHABLE
                        is FetchResult.Success, FetchResult.Empty -> GroupProbe.FOUND
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Group existence check failed", e)
                    GroupProbe.UNREACHABLE
                }
            }

        fun stopPolling() {
            pollJob?.cancel()
            pollJob = null
            _followerCount.value = 0
            Log.i(TAG, "Polling stopped")
        }

        private sealed class FetchResult {
            data class Success(
                val update: SyncPositionUpdate?,
            ) : FetchResult()

            data object GroupGone : FetchResult()

            data object Empty : FetchResult()

            /** Non-2xx, non-403 HTTP response — a routine polling failure, not an exceptional one. */
            data class Failed(
                val code: Int,
            ) : FetchResult()
        }

        private fun fetchPosition(
            host: String,
            port: Int,
            groupId: String,
            self: FollowerSelfState? = null,
        ): FetchResult {
            val state =
                self?.let {
                    "&spoofing=${if (it.spoofing) 1 else 0}&following=${if (it.following) 1 else 0}" +
                        (it.position?.let { p -> "&lat=${p.latitude}&lon=${p.longitude}" } ?: "") +
                        (it.odometerM?.let { m -> "&odometerM=$m" } ?: "") +
                        (
                            it.reconnect?.let { r ->
                                "&reconnect=${r.result.name}&reconnectAgeMs=${maxOf(0L, System.currentTimeMillis() - r.atMillis)}"
                            } ?: ""
                        )
                } ?: ""
            val request =
                Request
                    .Builder()
                    .url("http://$host:$port/position?token=$groupId$state")
                    .get()
                    .build()
            client.newCall(request).execute().use { response ->
                if (response.code == HTTP_FORBIDDEN) {
                    return FetchResult.GroupGone
                }
                if (!response.isSuccessful) {
                    return FetchResult.Failed(response.code)
                }
                val body = response.body?.string() ?: return FetchResult.Empty
                try {
                    _followerCount.value = JSONObject(body).optInt("followers", 0)
                } catch (_: Exception) {
                }
                return FetchResult.Success(parsePosition(body))
            }
        }

        private fun parsePosition(json: String): SyncPositionUpdate? =
            try {
                val obj = JSONObject(json)
                SyncPositionUpdate(
                    timestamp = obj.getLong("ts"),
                    latitude = obj.getDouble("lat"),
                    longitude = obj.getDouble("lon"),
                    speedMs = obj.optDouble("speedMs", 0.0).toFloat(),
                    bearing = obj.optDouble("bearing", 0.0).toFloat(),
                    seq = obj.getLong("seq"),
                    active = obj.optBoolean("active", true),
                    // Old leaders omit it: 0 forever, so the follower never sees a change and just walks.
                    teleportSeq = obj.optLong("teleportSeq", 0L),
                    ageMs = if (obj.has("ageMs")) obj.getLong("ageMs") else null,
                    activity = parseActivity(obj),
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse position JSON", e)
                null
            }

        private fun parseActivity(obj: JSONObject): LeaderActivity? {
            val paused = obj.optBoolean("activityPaused", false)
            return when (obj.optString("activity")) {
                "route" ->
                    LeaderActivity.Route(
                        paused,
                        if (obj.has("routeCurrent") &&
                            obj.has("routeTotal")
                        ) {
                            RouteProgress(obj.getInt("routeCurrent"), obj.getInt("routeTotal"))
                        } else {
                            null
                        },
                    )

                "roaming" -> LeaderActivity.Roaming(paused)

                "walking" ->
                    LeaderActivity.Walking(
                        paused,
                        if (obj.has("walkLat") && obj.has("walkLon")) LatLng(obj.getDouble("walkLat"), obj.getDouble("walkLon")) else null,
                    )

                else -> null
            }
        }
    }
