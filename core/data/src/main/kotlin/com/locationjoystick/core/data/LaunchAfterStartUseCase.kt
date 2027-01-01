package com.locationjoystick.core.data

import android.content.Context
import com.locationjoystick.core.common.util.isOverlayPermissionGranted
import com.locationjoystick.core.model.MockLocationState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

// Long enough for a slow provider setup, short enough that the app never opens long after the tap.
private const val START_TIMEOUT_MS = 5_000L

/** Opens the app the user picked in Settings once the in-app Start works. A failed start opens nothing, so its error stays visible. */
@Singleton
class LaunchAfterStartUseCase
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val settingsRepository: SettingsRepository,
        private val locationRepository: LocationRepository,
    ) {
        suspend fun launch() {
            val pkg = settingsRepository.getLaunchAfterStartPackage().first() ?: return
            // The first Start stays here to ask for the overlay permission: the other app would open without a joystick.
            if (!isOverlayPermissionGranted(context) && !settingsRepository.getOverlayOfferShown().first()) return
            // ERROR is not an exit: a retry starts from it, and the state is still ERROR right after the tap.
            withTimeoutOrNull(START_TIMEOUT_MS) {
                combine(locationRepository.mockLocationState, locationRepository.mockProviderReady) { state, ready ->
                    state == MockLocationState.RUNNING && ready
                }.first { it }
            } ?: return
            context.launchPackage(pkg)
        }
    }
