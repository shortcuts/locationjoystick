package com.locationjoystick.core.data

import com.locationjoystick.core.common.util.haversineDistance
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RealPositionSnapshot
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Saves the real position before the mock provider registers, because a real fix is unreadable afterwards. */
@Singleton
class RealPositionSnapshotter
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val realLocationRepository: RealLocationRepository,
    ) {
        /**
         * The phone's last real fix, or null. A fix at the last spoofed position is ours, even if a
         * hide-mock module stripped its mock flag.
         */
        suspend fun read(): LatLng? {
            val position = realLocationRepository.lastKnownRealPosition() ?: return null
            val spoofed = settingsRepository.getLastLocation().first() ?: return position
            return position.takeIf { haversineDistance(it, spoofed) >= SPOOFED_MATCH_METERS }
        }

        suspend fun capture() {
            if (!settingsRepository.getLastKnownPositionEnabled().first()) return
            val position = read() ?: return
            settingsRepository.setRealPositionSnapshot(RealPositionSnapshot(position, System.currentTimeMillis()))
        }

        private companion object {
            const val SPOOFED_MATCH_METERS = 100.0
        }
    }
