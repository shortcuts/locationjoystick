package com.locationjoystick.feature.routes.impl

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.UiConstants
import com.locationjoystick.core.designsystem.component.FavoritesList
import com.locationjoystick.core.designsystem.component.LjAlertDialog
import com.locationjoystick.core.designsystem.component.LjButton
import com.locationjoystick.core.designsystem.component.LjMapIconButton
import com.locationjoystick.core.designsystem.component.LjModalBottomSheet
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.core.designsystem.component.LjTextButton
import com.locationjoystick.core.designsystem.component.NominatimSearchBar
import com.locationjoystick.core.location.rememberSpoofToggleState
import com.locationjoystick.core.map.geojson.buildPositionGeoJson
import com.locationjoystick.core.map.geojson.buildSegmentsGeoJson
import com.locationjoystick.core.map.geojson.buildWaypointsGeoJson
import com.locationjoystick.core.map.maplibre.addCreatorLayers
import com.locationjoystick.core.map.maplibre.applyZoomBounds
import com.locationjoystick.core.map.maplibre.rememberMapView
import com.locationjoystick.core.map.projection.projection
import com.locationjoystick.core.map.ui.MapAttribution
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RecentSearch
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.overlay.OverlayService
import com.locationjoystick.feature.routes.impl.R
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import kotlin.math.hypot
import org.maplibre.android.geometry.LatLng as MapLatLng

@Composable
fun RouteCreatorRoute(
    onRouteSaved: () -> Unit,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
) {
    val viewModel: RouteCreatorViewModel = hiltViewModel()
    val spoofToggle = rememberSpoofToggleState()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val livePosition by viewModel.livePosition.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val tileSource by viewModel.mapTileSource.collectAsStateWithLifecycle()

    RouteCreatorScreen(
        state = state,
        routeType = viewModel.routeType,
        initialPosition = viewModel.currentPosition,
        favorites = favorites,
        currentPosition = livePosition,
        recentSearches = recentSearches,
        tileSource = tileSource,
        onAddWaypoint = viewModel::addWaypoint,
        isEditing = viewModel.isEditing,
        onInsertWaypoint = viewModel::insertWaypoint,
        onMoveWaypoint = viewModel::moveWaypoint,
        onDeleteWaypoint = viewModel::deleteWaypoint,
        onUndo = viewModel::undoLastWaypoint,
        onSaveRoute = { name ->
            viewModel.saveRoute(name)
            onRouteSaved()
        },
        onSearchCommitted = viewModel::addRecentSearch,
        onBack = onBack,
        isSpoofing = spoofToggle.isSpoofing,
        onToggleSpoofing = spoofToggle.onToggle,
        locationLabel = spoofToggle.locationLabel,
        bottomBar = bottomBar,
    )
}

@Preview(showBackground = true)
@Composable
private fun RouteCreatorScreenPreview() {
    RouteCreatorScreen(
        state = CreatorState(),
        routeType = RouteType.STRAIGHT,
        initialPosition = null,
        onAddWaypoint = { _, _ -> },
        onUndo = {},
        onSaveRoute = {},
        onBack = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RouteCreatorScreen(
    state: CreatorState,
    routeType: RouteType = RouteType.STRAIGHT,
    initialPosition: LatLng? = null,
    favorites: List<FavoriteLocation> = emptyList(),
    currentPosition: LatLng? = null,
    recentSearches: List<RecentSearch> = emptyList(),
    onAddWaypoint: (LatLng, Int) -> Unit,
    isEditing: Boolean = false,
    onInsertWaypoint: (Int, LatLng, Int) -> Unit = { _, _, _ -> },
    onMoveWaypoint: (Int, LatLng) -> Unit = { _, _ -> },
    onDeleteWaypoint: (Int) -> Unit = {},
    onUndo: () -> Unit,
    onSaveRoute: (String) -> Unit,
    onSearchCommitted: ((String, Double, Double) -> Unit)? = null,
    onBack: () -> Unit,
    isSpoofing: Boolean = false,
    onToggleSpoofing: () -> Unit = {},
    locationLabel: String? = null,
    bottomBar: @Composable () -> Unit = {},
    tileSource: MapTileSource = MapTileSource.DEFAULT,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // WGS-84 <-> map-tile CRS boundary; persisted route data always stays WGS-84.
    val proj = tileSource.projection
    val appliedTileSource = remember { mutableStateOf<MapTileSource?>(null) }
    // Map callbacks outlive recomposition; read the latest source instead of a first-composition capture.
    val currentTileSource by rememberUpdatedState(tileSource)

    fun LatLng.toMapLatLng(): MapLatLng = proj.toMap(this).let { MapLatLng(it.latitude, it.longitude) }

    val mapView = rememberMapView()
    val mapRef = remember { mutableStateOf<MapLibreMap?>(null) }
    val segmentsSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val waypointsSource = remember { mutableStateOf<GeoJsonSource?>(null) }

    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    val requestBack = rememberDiscardGuardedBack(hasWaypoints = state.waypoints.isNotEmpty(), onBack = onBack)
    var showSearch by remember { mutableStateOf(false) }
    var showFavoritesSheet by remember { mutableStateOf(false) }
    var pendingWaitPrompt by remember { mutableStateOf<LatLng?>(null) }
    var stopAction by remember { mutableStateOf<StopAction?>(null) }
    val hitRadiusPx = with(LocalDensity.current) { STOP_HIT_RADIUS.toPx() }

    // Map callbacks outlive recomposition; read the latest tap handler instead of a first-composition capture.
    val onMapTap by rememberUpdatedState { tap: MapLatLng ->
        val position = currentTileSource.projection.fromMap(LatLng(tap.latitude, tap.longitude))
        val action = stopAction
        val hitStop = if (isEditing) nearestStop(mapRef.value, state.waypoints.map { it.toMapLatLng() }, tap, hitRadiusPx) else null
        when {
            action is StopAction.Move -> {
                onMoveWaypoint(action.index, position)
                stopAction = null
            }
            action is StopAction.InsertAfter -> {
                if (routeType == RouteType.TELEPORT) pendingWaitPrompt = position else onInsertWaypoint(action.index + 1, position, 0)
                if (routeType != RouteType.TELEPORT) stopAction = null
            }
            hitStop != null -> stopAction = StopAction.Selected(hitStop)
            routeType == RouteType.TELEPORT -> pendingWaitPrompt = position
            else -> onAddWaypoint(position, 0)
        }
    }
    var pendingFavoriteStop by remember { mutableStateOf<FavoriteLocation?>(null) }

    val applyStyle: (MapLibreMap) -> Unit = { map ->
        val source = currentTileSource
        val sourceProj = source.projection
        appliedTileSource.value = source
        map.applyZoomBounds(source)
        map.setStyle(Style.Builder().fromUri(source.styleUrl ?: AppConstants.MapConstants.EMPTY_MAP_STYLE_URI)) { style ->
            val layers =
                style.addCreatorLayers(
                    tileSource = source,
                    currentPosGeoJson = initialPosition?.let { buildPositionGeoJson(sourceProj.toMap(it)) },
                )
            segmentsSource.value = layers.segmentsSource
            waypointsSource.value = layers.waypointsSource
            segmentsSource.value?.setGeoJson(buildSegmentsGeoJson(state.segments.map(sourceProj::toMap)))
            waypointsSource.value?.setGeoJson(buildWaypointsGeoJson(sourceProj.toMap(state.waypoints)))
        }
    }

    LaunchedEffect(tileSource) {
        val map = mapRef.value ?: return@LaunchedEffect
        val previous = appliedTileSource.value ?: return@LaunchedEffect
        if (previous == tileSource) return@LaunchedEffect
        val prevProj = previous.projection
        val centerWgs = map.cameraPosition.target?.let { prevProj.fromMap(LatLng(it.latitude, it.longitude)) }
        applyStyle(map)
        if (centerWgs != null) map.moveCamera(CameraUpdateFactory.newLatLng(centerWgs.toMapLatLng()))
    }

    LaunchedEffect(showSaveDialog) {
        context.sendBroadcast(
            Intent(
                if (showSaveDialog) {
                    OverlayService.ACTION_OVERLAY_HIDE
                } else {
                    OverlayService.ACTION_OVERLAY_SHOW
                },
            ),
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    LjScaffold(
        title =
            stringResource(if (isEditing) R.string.route_creator_edit_route else R.string.route_creator_create_route),
        isSpoofing = isSpoofing,
        onToggleSpoofing = onToggleSpoofing,
        locationLabel = locationLabel,
        onNavigationClick = requestBack,
        navigationIcon = LjIcons.ArrowBack,
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = bottomBar,
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(UiConstants.FAB_SPACING),
            ) {
                LjMapIconButton(
                    icon = LjIcons.Search,
                    contentDescription = stringResource(R.string.route_creator_search_location_cd),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { showSearch = !showSearch },
                )
                if (currentPosition != null) {
                    LjMapIconButton(
                        icon = LjIcons.MyLocation,
                        contentDescription = stringResource(R.string.route_creator_center_on_location_cd),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = {
                            mapRef.value?.moveCamera(
                                CameraUpdateFactory.newLatLng(
                                    currentPosition.toMapLatLng(),
                                ),
                            )
                        },
                    )
                }
                LjMapIconButton(
                    icon = LjIcons.Favorite,
                    contentDescription = stringResource(R.string.route_creator_pick_from_favorites_cd),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { showFavoritesSheet = true },
                )
                LjMapIconButton(
                    icon = LjIcons.Undo,
                    contentDescription = stringResource(R.string.route_creator_undo_last_waypoint_cd),
                    containerColor =
                        if (state.waypoints.isNotEmpty()) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    contentColor =
                        if (state.waypoints.isNotEmpty()) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    onClick = onUndo,
                )
                if (state.waypoints.size >= 2) {
                    LjMapIconButton(
                        icon = LjIcons.Save,
                        contentDescription = stringResource(R.string.route_creator_save_route),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { if (isEditing) onSaveRoute("") else showSaveDialog = true },
                    )
                }
            }
        },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding()),
        ) {
            AndroidView(
                factory = { _ ->
                    mapView.apply {
                        getMapAsync { map ->
                            mapRef.value = map
                            map.uiSettings.isAttributionEnabled = false
                            map.uiSettings.isLogoEnabled = false
                            map.cameraPosition =
                                CameraPosition
                                    .Builder()
                                    .target(
                                        (initialPosition ?: currentTileSource.defaultCenter)
                                            .let { currentTileSource.projection.toMap(it) }
                                            .let { MapLatLng(it.latitude, it.longitude) },
                                    ).zoom(AppConstants.MapConstants.DEFAULT_ZOOM)
                                    .build()

                            applyStyle(map)

                            map.addOnMapClickListener { latLng ->
                                onMapTap(latLng)
                                true
                            }
                        }
                    }
                },
                update = { _ ->
                    val segSrc = segmentsSource.value ?: return@AndroidView
                    val wpSrc = waypointsSource.value ?: return@AndroidView

                    segSrc.setGeoJson(buildSegmentsGeoJson(state.segments.map(proj::toMap)))
                    wpSrc.setGeoJson(buildWaypointsGeoJson(proj.toMap(state.waypoints)))
                },
                modifier = Modifier.fillMaxSize(),
            )

            MapAttribution(
                tileSource = tileSource,
                modifier = Modifier.align(Alignment.BottomStart).padding(LjSpacing.xs),
            )

            (stopAction as? StopAction.Placing)?.let {
                PlacementHint(
                    onCancel = { stopAction = null },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = paddingValues.calculateTopPadding() + LjSpacing.sm),
                )
            }

            if (state.isLoadingSegment) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            // Search bar — top overlay, shown when toggled
            if (showSearch) {
                NominatimSearchBar(
                    near = {
                        mapRef.value
                            ?.cameraPosition
                            ?.target
                            ?.let { proj.fromMap(LatLng(it.latitude, it.longitude)) }
                    },
                    onLocationSelected = { lat, lon, _ ->
                        // Search only recenters the map — the user places waypoints themselves via map tap,
                        // matching the long-press/tap-to-add flow (issue: auto-added a waypoint on search).
                        showSearch = false
                        val map = mapRef.value ?: return@NominatimSearchBar
                        map.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon).toMapLatLng(), AppConstants.MapConstants.DEFAULT_ZOOM),
                        )
                    },
                    recentSearches = recentSearches,
                    onSearchCommitted = onSearchCommitted,
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = paddingValues.calculateTopPadding() + LjSpacing.sm,
                                start = LjSpacing.smMd,
                                end = LjSpacing.smMd,
                            ),
                )
            }
        }
    }

    if (showSaveDialog && !isEditing) {
        SaveRouteDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                onSaveRoute(name)
                showSaveDialog = false
            },
        )
    }

    if (showFavoritesSheet) {
        CreatorFavoritesSheet(
            favorites = favorites,
            onSelect = { favorite ->
                showFavoritesSheet = false
                mapRef.value?.moveCamera(
                    CameraUpdateFactory.newLatLng(favorite.position.toMapLatLng()),
                )
                pendingFavoriteStop = favorite
            },
            onDismiss = { showFavoritesSheet = false },
        )
    }

    pendingFavoriteStop?.let { favorite ->
        FavoriteStopConfirmSheet(
            favoriteName = favorite.name,
            onAdd = {
                pendingFavoriteStop = null
                if (routeType == RouteType.TELEPORT) {
                    pendingWaitPrompt = favorite.position
                } else {
                    onAddWaypoint(favorite.position, 0)
                }
            },
            onDismiss = { pendingFavoriteStop = null },
        )
    }

    (stopAction as? StopAction.Selected)?.let { selected ->
        StopActionsSheet(
            onMove = { stopAction = StopAction.Move(selected.index) },
            onInsertAfter = { stopAction = StopAction.InsertAfter(selected.index) },
            onDelete = {
                onDeleteWaypoint(selected.index)
                stopAction = null
            },
            onDismiss = { stopAction = null },
        )
    }

    pendingWaitPrompt?.let { position ->
        TeleportWaitDialog(
            onDismiss = { pendingWaitPrompt = null },
            onConfirm = { seconds ->
                val insertAfter = stopAction as? StopAction.InsertAfter
                if (insertAfter != null) onInsertWaypoint(insertAfter.index + 1, position, seconds) else onAddWaypoint(position, seconds)
                stopAction = null
                pendingWaitPrompt = null
            },
        )
    }
}

private val STOP_HIT_RADIUS = 28.dp

private sealed interface StopAction {
    data class Selected(
        val index: Int,
    ) : StopAction

    sealed interface Placing : StopAction

    data class Move(
        val index: Int,
    ) : Placing

    data class InsertAfter(
        val index: Int,
    ) : Placing
}

/** Index of the stop whose on-screen position is within [radiusPx] of [tap], closest first. */
private fun nearestStop(
    map: MapLibreMap?,
    stops: List<MapLatLng>,
    tap: MapLatLng,
    radiusPx: Float,
): Int? {
    val projection = map?.projection ?: return null
    val tapPoint = projection.toScreenLocation(tap)
    return stops
        .mapIndexed { i, stop ->
            val p = projection.toScreenLocation(stop)
            i to hypot((p.x - tapPoint.x).toDouble(), (p.y - tapPoint.y).toDouble())
        }.filter { it.second <= radiusPx }
        .minByOrNull { it.second }
        ?.first
}

@Composable
private fun PlacementHint(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, tonalElevation = 3.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = LjSpacing.md, end = LjSpacing.xs),
        ) {
            Text(stringResource(R.string.route_creator_place_hint), style = MaterialTheme.typography.bodyMedium)
            LjTextButton(onClick = onCancel) { Text(stringResource(R.string.route_creator_cancel)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StopActionsSheet(
    onMove: () -> Unit,
    onInsertAfter: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    LjModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(LjSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LjSpacing.sm),
        ) {
            LjButton(onClick = onMove, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.route_creator_stop_move)) }
            LjButton(onClick = onInsertAfter, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.route_creator_stop_insert_after))
            }
            LjButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.route_creator_stop_delete)) }
            LjTextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.route_creator_cancel)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatorFavoritesSheet(
    favorites: List<FavoriteLocation>,
    onSelect: (FavoriteLocation) -> Unit,
    onDismiss: () -> Unit,
) {
    LjModalBottomSheet(onDismissRequest = onDismiss) {
        FavoritesList(
            title = stringResource(R.string.route_creator_jump_to_favorite),
            favorites = favorites,
            onSelect = onSelect,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoriteStopConfirmSheet(
    favoriteName: String,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    LjModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(LjSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LjSpacing.sm),
        ) {
            Text(favoriteName, style = MaterialTheme.typography.titleMedium)
            LjButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.route_creator_add_as_stop))
            }
            LjTextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.route_creator_cancel))
            }
        }
    }
}

@Composable
internal fun rememberDiscardGuardedBack(
    hasWaypoints: Boolean,
    onBack: () -> Unit,
): () -> Unit {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val requestBack = { if (hasWaypoints) showDialog = true else onBack() }
    BackHandler(enabled = hasWaypoints, onBack = requestBack)
    if (showDialog) DiscardRouteDialog(onDiscard = onBack, onKeepEditing = { showDialog = false })
    return requestBack
}

@Composable
private fun DiscardRouteDialog(
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
) {
    LjAlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(R.string.route_creator_discard_title)) },
        confirmButton = {
            LjTextButton(onClick = onDiscard) {
                Text(stringResource(R.string.route_detail_discard), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            LjTextButton(onClick = onKeepEditing) {
                Text(stringResource(R.string.route_creator_keep_editing))
            }
        },
    )
}

@Composable
private fun SaveRouteDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }

    LjAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.route_creator_save_route)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.route_creator_route_name)) },
                modifier = Modifier,
                singleLine = true,
            )
        },
        confirmButton = {
            LjTextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim())
                    }
                },
            ) {
                Text(stringResource(R.string.route_creator_save))
            }
        },
        dismissButton = {
            LjTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.route_creator_cancel))
            }
        },
    )
}

@Composable
internal fun TeleportWaitDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    initialSeconds: Int = AppConstants.RouteConstants.DEFAULT_TELEPORT_WAIT_SECONDS,
    titleRes: Int = R.string.route_creator_wait_duration,
) {
    var text by remember { mutableStateOf(initialSeconds.toString()) }
    val seconds = text.toIntOrNull()
    val isValid = seconds != null && seconds >= AppConstants.RouteConstants.MIN_TELEPORT_WAIT_SECONDS

    LjAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.route_creator_seconds_to_wait_here)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = {
            LjTextButton(
                onClick = { seconds?.let(onConfirm) },
                enabled = isValid,
            ) {
                Text(stringResource(R.string.route_creator_confirm))
            }
        },
        dismissButton = {
            LjTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.route_creator_cancel_2))
            }
        },
    )
}
