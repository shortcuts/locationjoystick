package com.locationjoystick.core.data

import android.content.Context
import com.locationjoystick.core.model.effectiveLaunchPackage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Opens the app the user picked in Settings, else the guided path's game, once a map link was handled. */
@Singleton
class LaunchAfterLinkUseCase
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val captureRepository: CaptureCoordinatesRepository,
        private val settingsRepository: SettingsRepository,
    ) {
        suspend fun launch() {
            val pkg =
                effectiveLaunchPackage(
                    captureRepository.launchAfterLinkPackage.first(),
                    captureRepository.launchAfterLinkChosen.first(),
                    settingsRepository.getGuidedPath().first(),
                ) { context.packageManager.getLaunchIntentForPackage(it) != null }
            if (pkg != null) context.launchPackage(pkg)
        }
    }
