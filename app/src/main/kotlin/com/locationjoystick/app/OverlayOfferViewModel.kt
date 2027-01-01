package com.locationjoystick.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.location.MapController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class OverlayOfferViewModel
    @Inject
    constructor(
        private val mapController: MapController,
        private val settingsRepository: SettingsRepository,
    ) : ViewModel() {
        fun onShown() {
            viewModelScope.launch { settingsRepository.setOverlayOfferShown() }
        }

        fun onGranted() = mapController.showOverlays()
    }
