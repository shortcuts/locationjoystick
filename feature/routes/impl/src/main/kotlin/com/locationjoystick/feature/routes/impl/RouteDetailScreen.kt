package com.locationjoystick.feature.routes.impl

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.locationjoystick.core.common.util.clampPlantingRadius
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.LocalGuidedPath
import com.locationjoystick.core.designsystem.component.DeleteItemType
import com.locationjoystick.core.designsystem.component.LjDeleteConfirmDialog
import com.locationjoystick.core.designsystem.component.LjListItemCard
import com.locationjoystick.core.designsystem.component.LjOutlinedButton
import com.locationjoystick.core.designsystem.component.LjOverflowMenu
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.core.designsystem.component.LjSelectionMode
import com.locationjoystick.core.designsystem.component.LjSelectionRow
import com.locationjoystick.core.designsystem.component.LjSnackbarHost
import com.locationjoystick.core.designsystem.component.formatLatLng
import com.locationjoystick.core.designsystem.component.speedProfileLabel
import com.locationjoystick.core.designsystem.tabular
import com.locationjoystick.core.location.rememberSpoofToggleState
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.SpeedProfile
import com.locationjoystick.core.model.Waypoint
import com.locationjoystick.core.model.isHot
import com.locationjoystick.feature.routes.impl.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RouteDetailViewModel
    @Inject
    constructor(
        private val routeRepository: RouteRepository,
        private val settingsRepository: SettingsRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        companion object {
            private const val TAG = "RouteDetailViewModel"
        }

        private val routeId: String = checkNotNull(savedStateHandle["routeId"])

        val route: StateFlow<Route?> =
            routeRepository.getRouteWithWaypoints(routeId).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )

        val speedProfiles: StateFlow<List<SpeedProfile>> =
            settingsRepository.getSpeedProfiles().stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

        private val _nameError = MutableStateFlow(false)
        val nameError: StateFlow<Boolean> = _nameError.asStateFlow()

        fun removeWaypoint(waypointId: String) {
            viewModelScope.launch {
                routeRepository.removeWaypoint(waypointId)
            }
        }

        fun restoreWaypoint(waypoint: Waypoint) {
            viewModelScope.launch {
                routeRepository.restoreWaypoint(routeId, waypoint)
            }
        }

        // Suspends so the caller navigates away only after the write, not into a cancelled viewModelScope.
        suspend fun deleteRoute() {
            routeRepository.deleteRoute(routeId)
        }

        /** Returns true when the name is saved, false when it is blank or the write fails. */
        suspend fun renameRoute(name: String): Boolean {
            if (name.isBlank()) {
                _nameError.value = true
                return false
            }
            val saved = routeRepository.renameRoute(routeId, name).isSuccess
            _nameError.value = !saved
            return saved
        }

        fun setSpeedProfile(speedProfileId: String?) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    routeRepository.setRouteSpeedProfile(routeId, speedProfileId)
                } catch (e: Exception) {
                    Log.e(TAG, "set speed profile failed", e)
                }
            }
        }

        fun setWaypointWaitSeconds(
            waypointId: String,
            waitSeconds: Int,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    routeRepository.setWaypointWaitSeconds(waypointId, waitSeconds)
                } catch (e: Exception) {
                    Log.e(TAG, "set waypoint wait seconds failed", e)
                }
            }
        }

        fun setAllWaypointsWaitSeconds(waitSeconds: Int) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    routeRepository.setAllWaypointsWaitSeconds(routeId, waitSeconds)
                } catch (e: Exception) {
                    Log.e(TAG, "set all waypoints wait seconds failed", e)
                }
            }
        }

        /** Switch Planting on (seeded from the Settings radius) or off for this route. */
        fun setPlanting(enabled: Boolean) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val radius = if (enabled) settingsRepository.getPlantingRadius().first() else null
                    routeRepository.setPlantingRadius(routeId, radius)
                } catch (e: Exception) {
                    Log.e(TAG, "set planting failed", e)
                }
            }
        }

        fun setPlantingRadius(meters: Double) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    routeRepository.setPlantingRadius(routeId, meters)
                } catch (e: Exception) {
                    Log.e(TAG, "set planting radius failed", e)
                }
            }
        }

        fun setRandomizeTeleportOrder(randomize: Boolean) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    routeRepository.setRandomizeTeleportOrder(routeId, randomize)
                } catch (e: Exception) {
                    Log.e(TAG, "set randomize teleport order failed", e)
                }
            }
        }
    }

@Preview(showBackground = true)
@Composable
private fun RouteDetailScreenPreview() {
    RouteDetailScreen(
        routeId = "preview",
        onNavigateBack = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(
    routeId: String,
    onNavigateBack: () -> Unit,
    onEditOnMap: (RouteType) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    viewModel: RouteDetailViewModel = hiltViewModel(),
) {
    val route by viewModel.route.collectAsStateWithLifecycle()
    val nameError by viewModel.nameError.collectAsStateWithLifecycle()
    val speedProfiles by viewModel.speedProfiles.collectAsStateWithLifecycle()
    val showPlanting = LocalGuidedPath.current.showsPlanting
    val spoofToggle = rememberSpoofToggleState()
    val coroutineScope = rememberCoroutineScope()

    var editedName by rememberSaveable { mutableStateOf("") }
    var isNameInitialized by rememberSaveable { mutableStateOf(false) }
    var editingWaypointId by remember { mutableStateOf<String?>(null) }
    var isSettingAllWait by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val waypointRemovedMessage = stringResource(R.string.route_detail_waypoint_removed)
    val undoLabel = stringResource(R.string.route_detail_undo)

    LaunchedEffect(route) {
        if (route != null && !isNameInitialized) {
            editedName = route!!.name
            isNameInitialized = true
        }
    }

    fun saveNameThen(onSaved: () -> Unit = {}) {
        val current = route ?: return
        if (editedName == current.name) {
            onSaved()
        } else {
            coroutineScope.launch { if (viewModel.renameRoute(editedName)) onSaved() }
        }
    }

    BackHandler {
        if (route?.waypoints?.isEmpty() == true) {
            confirmingDelete = true
        } else {
            saveNameThen(onNavigateBack)
        }
    }

    LjScaffold(
        title = stringResource(R.string.route_detail_route_details),
        isSpoofing = spoofToggle.isSpoofing,
        onToggleSpoofing = spoofToggle.onToggle,
        locationLabel = spoofToggle.locationLabel,
        onNavigationClick = onOpenDrawer,
        bottomBar = bottomBar,
        snackbarHost = { LjSnackbarHost(snackbarHostState) },
        actions = {
            if (route != null && editedName != route!!.name) {
                LjOverflowMenu { dismiss ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.route_detail_discard)) },
                        onClick = {
                            dismiss()
                            editedName = route!!.name
                        },
                    )
                }
            }
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (route == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                val isTeleportRoute = route!!.routeType == RouteType.TELEPORT
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = LjSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(vertical = LjSpacing.md),
                ) {
                    // Editable name field
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = editedName,
                                onValueChange = { editedName = it },
                                label = { Text(stringResource(R.string.route_detail_route_name)) },
                                isError = nameError && editedName.isBlank(),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { if (!it.isFocused) saveNameThen() },
                                singleLine = true,
                            )
                            if (nameError && editedName.isBlank()) {
                                Text(
                                    stringResource(R.string.route_detail_name_cannot_be_empty),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(top = LjSpacing.xs, start = LjSpacing.xs),
                                )
                            }
                        }
                    }

                    // Speed profile selection — hidden for teleport routes, which never read speedProfileId
                    if (!isTeleportRoute) {
                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    stringResource(R.string.route_detail_speed_profile),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(LjSpacing.sm))

                                val options = listOf<SpeedProfile?>(null) + speedProfiles
                                var expanded by remember { mutableStateOf(false) }
                                val noneLabel = stringResource(R.string.route_detail_speed_profile_none)
                                val selectedLabel =
                                    speedProfiles.find { it.id == route!!.speedProfileId }?.let { speedProfileLabel(it.id) }
                                        ?: noneLabel

                                ExposedDropdownMenuBox(
                                    expanded = expanded,
                                    onExpandedChange = { expanded = it },
                                ) {
                                    OutlinedTextField(
                                        value = selectedLabel,
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true),
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false },
                                    ) {
                                        options.forEach { profile ->
                                            DropdownMenuItem(
                                                text = { Text(profile?.let { speedProfileLabel(it.id) } ?: noneLabel) },
                                                onClick = {
                                                    viewModel.setSpeedProfile(profile?.id)
                                                    expanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Planting: any route style; radius shown while on. Takes effect at the next start.
                    // Hidden on the Pokemon Go path; the route's stored radius is left untouched.
                    if (showPlanting) {
                        item {
                            val plantingRadius = route!!.plantingRadiusMeters
                            var radiusText by remember(route!!.id) {
                                mutableStateOf(plantingRadius?.toInt()?.toString().orEmpty())
                            }
                            LjSelectionRow(
                                mode = LjSelectionMode.Toggle,
                                title = stringResource(R.string.route_detail_planting),
                                description = stringResource(R.string.route_detail_planting_description),
                                checked = plantingRadius != null,
                                onCheckedChange = { on ->
                                    if (!on) radiusText = ""
                                    viewModel.setPlanting(on)
                                },
                            )
                            if (plantingRadius != null) {
                                OutlinedTextField(
                                    value = radiusText.ifEmpty { plantingRadius.toInt().toString() },
                                    onValueChange = { text ->
                                        radiusText = text
                                        text.toDoubleOrNull()?.let { viewModel.setPlantingRadius(clampPlantingRadius(it)) }
                                    },
                                    label = { Text(stringResource(R.string.route_detail_planting_radius_meters)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier =
                                        Modifier
                                            .onFocusChanged { if (!it.isFocused) radiusText = "" }
                                            .fillMaxWidth()
                                            .padding(top = LjSpacing.sm),
                                )
                            }
                        }
                    }

                    if (!route!!.isHot()) {
                        item {
                            LjOutlinedButton(
                                onClick = { onEditOnMap(route!!.routeType) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(LjIcons.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(LjSpacing.sm))
                                Text(stringResource(R.string.route_detail_edit_on_map))
                            }
                        }
                    }

                    // Randomize order + mass wait-time edit — teleport routes only
                    if (isTeleportRoute) {
                        if (route!!.plantingRadiusMeters == null) {
                            item {
                                LjSelectionRow(
                                    mode = LjSelectionMode.Toggle,
                                    title = stringResource(R.string.route_detail_randomize_order),
                                    description = stringResource(R.string.route_detail_randomize_order_description),
                                    checked = route!!.randomizeTeleportOrder,
                                    onCheckedChange = { viewModel.setRandomizeTeleportOrder(it) },
                                )
                            }
                        }
                        item {
                            LjOutlinedButton(
                                onClick = { isSettingAllWait = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(LjIcons.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(LjSpacing.sm))
                                Text(stringResource(R.string.route_detail_set_all_wait_cd))
                            }
                        }
                    }

                    item {
                        Text(
                            stringResource(R.string.route_detail_waypoints),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    // Numbered waypoints
                    items(route!!.waypoints, key = { it.id }) { waypoint ->
                        LjListItemCard(
                            trailing = {
                                if (isTeleportRoute) {
                                    IconButton(onClick = { editingWaypointId = waypoint.id }) {
                                        Icon(
                                            LjIcons.Edit,
                                            contentDescription = stringResource(R.string.route_detail_edit_wait_cd),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.removeWaypoint(waypoint.id)
                                        coroutineScope.launch {
                                            val result =
                                                snackbarHostState.showSnackbar(
                                                    message = waypointRemovedMessage,
                                                    actionLabel = undoLabel,
                                                    duration = SnackbarDuration.Short,
                                                )
                                            if (result == SnackbarResult.ActionPerformed) viewModel.restoreWaypoint(waypoint)
                                        }
                                    },
                                ) {
                                    Icon(
                                        LjIcons.Delete,
                                        contentDescription = stringResource(R.string.route_detail_remove_waypoint_cd),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            },
                        ) {
                            Text(
                                stringResource(R.string.route_detail_waypoint_number, waypoint.orderIndex + 1),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                formatLatLng(waypoint.position.latitude, waypoint.position.longitude),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                            )
                            if (isTeleportRoute) {
                                Text(
                                    stringResource(R.string.route_detail_wait_seconds, waypoint.waitSeconds),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isSettingAllWait) {
        TeleportWaitDialog(
            titleRes = R.string.route_detail_set_all_wait_title,
            onDismiss = { isSettingAllWait = false },
            onConfirm = { seconds ->
                viewModel.setAllWaypointsWaitSeconds(seconds)
                isSettingAllWait = false
            },
        )
    }

    if (confirmingDelete) {
        LjDeleteConfirmDialog(
            name = route?.name.orEmpty(),
            itemType = DeleteItemType.ROUTE,
            onDismiss = { confirmingDelete = false },
            onConfirm = {
                confirmingDelete = false
                coroutineScope.launch {
                    viewModel.deleteRoute()
                    onNavigateBack()
                }
            },
        )
    }

    editingWaypointId?.let { waypointId ->
        val waypoint = route?.waypoints?.find { it.id == waypointId }
        if (waypoint != null) {
            TeleportWaitDialog(
                initialSeconds = waypoint.waitSeconds,
                onDismiss = { editingWaypointId = null },
                onConfirm = { seconds ->
                    viewModel.setWaypointWaitSeconds(waypointId, seconds)
                    editingWaypointId = null
                },
            )
        }
    }
}
