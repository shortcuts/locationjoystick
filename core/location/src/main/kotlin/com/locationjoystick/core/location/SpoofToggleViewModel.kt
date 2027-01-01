package com.locationjoystick.core.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.geocoding.Geocoding
import com.locationjoystick.core.data.LaunchAfterStartUseCase
import com.locationjoystick.core.data.TeleportUseCase
import com.locationjoystick.core.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private val DEFAULT_CENTER = LatLng(AppConstants.MapConstants.DEFAULT_LAT, AppConstants.MapConstants.DEFAULT_LON)

/**
 * Thin Hilt ViewModel wrapping [MapController.isSpoofing] / [MapController.toggleSpoofing] so any
 * screen's top bar can drive the global start/stop spoofing state without each feature's own
 * ViewModel needing to depend on [MapController] directly.
 *
 * Also reverse-geocodes the current position via Nominatim and exposes [locationLabel] so the
 * "Start" button can show a hint like "Start · Paris, France".
 */
@HiltViewModel
class SpoofToggleViewModel
    @Inject
    constructor(
        private val mapController: MapController,
        private val launchAfterStartUseCase: LaunchAfterStartUseCase,
        teleportUseCase: TeleportUseCase,
    ) : ViewModel() {
        val isSpoofing: StateFlow<Boolean> = mapController.isSpoofing

        private val _locationLabel = MutableStateFlow<String?>(null)
        val locationLabel: StateFlow<String?> = _locationLabel.asStateFlow()

        init {
            viewModelScope.launch {
                mapController.sharedState
                    .map { it.currentPosition }
                    .distinctUntilChanged { old, new ->
                        if (old == null && new == null) {
                            true
                        } else if (old == null || new == null) {
                            false
                        } else {
                            Math.round(old.latitude * 100) == Math.round(new.latitude * 100) &&
                                Math.round(old.longitude * 100) == Math.round(new.longitude * 100)
                        }
                    }.collect { pos ->
                        if (pos != null) {
                            _locationLabel.value = reverseGeocode(pos.latitude, pos.longitude)
                        }
                    }
            }
        }

        /** False while the position is only the map's default centre: Start would fake a place nobody chose. */
        val hasChosenPlace: StateFlow<Boolean> =
            mapController.sharedState
                .map { state -> state.currentPosition.let { it != null && it != DEFAULT_CENTER } }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

        val waitEndMs: StateFlow<Long> =
            teleportUseCase.standingWaitEndMs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

        private var launchJob: Job? = null

        fun toggle() {
            launchJob?.cancel()
            val starting = !isSpoofing.value
            mapController.toggleSpoofing()
            // Only this button opens the app: a widget, route or Control API start happens while the user is elsewhere.
            if (starting) launchJob = viewModelScope.launch { launchAfterStartUseCase.launch() }
        }

        private suspend fun reverseGeocode(
            lat: Double,
            lon: Double,
        ): String? {
            val r = Geocoding.provider.reverse(lat, lon) ?: return null
            val locality = r.locality ?: return null
            return r.country?.let { "$locality, $it" } ?: locality
        }
    }

data class SpoofToggleState(
    val isSpoofing: Boolean,
    val onToggle: () -> Unit,
    val locationLabel: String? = null,
    val hasChosenPlace: Boolean = true,
    val waitEndMs: Long = 0L,
)

/**
 * Collects the global start/stop spoofing state from [SpoofToggleViewModel] so every screen's
 * `LjScaffold` call site doesn't need to repeat `hiltViewModel()` + `collectAsStateWithLifecycle()`.
 */
@Composable
fun rememberSpoofToggleState(): SpoofToggleState {
    val viewModel: SpoofToggleViewModel = hiltViewModel()
    val isSpoofing by viewModel.isSpoofing.collectAsStateWithLifecycle()
    val locationLabel by viewModel.locationLabel.collectAsStateWithLifecycle()
    val hasChosenPlace by viewModel.hasChosenPlace.collectAsStateWithLifecycle()
    val waitEndMs by viewModel.waitEndMs.collectAsStateWithLifecycle()
    return SpoofToggleState(isSpoofing, viewModel::toggle, locationLabel, hasChosenPlace, waitEndMs)
}
