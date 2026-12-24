package com.locationjoystick.core.location

import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.di.ApplicationScope
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.withLock

/**
 * Numbered change log behind `GET /api/v1/events`. The seq never resets, not even when the server
 * stops, so a stale client cannot wait on a seq it already passed.
 * See docs/features/group-sync.md, "Control API".
 */
@Singleton
class ApiEventLog
    @Inject
    constructor(
        private val server: LeaderSyncServer,
        private val locationRepository: LocationRepository,
        private val settingsRepository: SettingsRepository,
        @param:ApplicationScope private val appScope: CoroutineScope,
    ) {
        private val lock = ReentrantLock()
        private val changed = lock.newCondition()
        private val buffer = ArrayDeque<JSONObject>()
        private var seq = 0L

        @Volatile private var collectors: Job? = null

        /** Idempotent: a second call keeps the first set of collectors. */
        @Synchronized
        fun install() {
            if (collectors != null) return
            collectors =
                appScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    // A state flow's first value is the baseline a client reads from /state, not a change.
                    on(locationRepository.mockLocationState.drop(1)) { append("spoof_state") { put("state", it.name) } }
                    on(locationRepository.currentMode.drop(1)) { append("mode") { put("mode", it.name) } }
                    on(
                        locationRepository.roamStatus
                            .drop(1)
                            .map { it.lastEnd }
                            .filterNotNull()
                            .distinctUntilChanged(),
                    ) {
                        append("roam_end") { put("reason", it.reason.name) }
                    }
                    on(
                        locationRepository.routeStatus
                            .drop(1)
                            .map { it.lastEnd }
                            .filterNotNull()
                            .distinctUntilChanged(),
                    ) {
                        append("route_end") { put("routeId", it.routeId ?: JSONObject.NULL).put("reason", it.reason.name) }
                    }
                    on(settingsRepository.getLastTeleportTime().drop(1)) { append("teleport") }
                    on(server.droppedFollowers) { append("follower_dropped") { put("id", it) } }
                }
        }

        private fun <T> CoroutineScope.on(
            flow: Flow<T>,
            record: (T) -> Unit,
        ) {
            // Undispatched, so each flow is subscribed before install() returns and no change slips past drop(1).
            launch(start = CoroutineStart.UNDISPATCHED) { flow.collect(record) }
        }

        private fun append(
            type: String,
            fields: JSONObject.() -> Unit = {},
        ) = lock.withLock {
            buffer.addLast(
                JSONObject()
                    .put("seq", ++seq)
                    .put("type", type)
                    .put("at", System.currentTimeMillis())
                    .apply(fields),
            )
            if (buffer.size > AppConstants.SyncConstants.API_EVENTS_BUFFER) buffer.removeFirst()
            changed.signalAll()
        }

        /** A null [since] is the bootstrap: current seq, no events. */
        fun poll(
            since: Long?,
            timeoutMs: Long,
        ): ApiResponse =
            lock.withLock {
                if (since == null) return reply(emptyList(), false)
                if (since > seq) return reply(emptyList(), true)
                var remainingNs = TimeUnit.MILLISECONDS.toNanos(timeoutMs)
                while (seq <= since && remainingNs > 0) remainingNs = changed.awaitNanos(remainingNs)
                reply(buffer.filter { it.getLong("seq") > since }, since < seq - buffer.size)
            }

        private fun reply(
            events: List<JSONObject>,
            truncated: Boolean,
        ) = ApiResponse(
            200,
            JSONObject()
                .put("seq", seq)
                .put("events", JSONArray(events))
                .put("truncated", truncated)
                .toString(),
        )
    }
