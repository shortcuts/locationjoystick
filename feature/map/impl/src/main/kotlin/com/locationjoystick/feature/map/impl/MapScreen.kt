package com.locationjoystick.feature.map.impl

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.data.CooldownState
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.LocalHideCooldownHints
import com.locationjoystick.core.designsystem.component.LjOverlayPill
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.core.designsystem.component.LjSnackbarHost
import com.locationjoystick.core.designsystem.component.NewLocationWait
import com.locationjoystick.core.designsystem.component.NominatimSearchBar
import com.locationjoystick.core.designsystem.component.SpoofStatusBubble
import com.locationjoystick.core.designsystem.component.TeleportStandingCooldown
import com.locationjoystick.core.location.rememberSpoofToggleState
import com.locationjoystick.core.map.geojson.buildCirclePolygonGeoJson
import com.locationjoystick.core.map.geojson.buildLineGeoJson
import com.locationjoystick.core.map.geojson.buildMarkerGeoJson
import com.locationjoystick.core.map.geojson.buildPointsGeoJson
import com.locationjoystick.core.map.geojson.buildPositionGeoJson
import com.locationjoystick.core.map.geojson.buildRoamAreaGeoJson
import com.locationjoystick.core.map.geojson.buildRouteTraceGeoJson
import com.locationjoystick.core.map.geojson.emptyGeoJson
import com.locationjoystick.core.map.maplibre.SavedPlacesLayerSources
import com.locationjoystick.core.map.maplibre.addEphemeralRouteLayers
import com.locationjoystick.core.map.maplibre.addLocationLayers
import com.locationjoystick.core.map.maplibre.addSavedPlacesLayers
import com.locationjoystick.core.map.maplibre.applyZoomBounds
import com.locationjoystick.core.map.maplibre.followOrSnapTo
import com.locationjoystick.core.map.maplibre.rememberMapView
import com.locationjoystick.core.map.maplibre.savedPlaceAt
import com.locationjoystick.core.map.projection.projection
import com.locationjoystick.core.map.ui.DrawLineLayer
import com.locationjoystick.core.map.ui.MapAttribution
import com.locationjoystick.core.map.ui.RoamAreaLayer
import com.locationjoystick.core.model.CompletionKind
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.RecentSearch
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.isActive
import com.locationjoystick.core.model.reviewedArea
import com.locationjoystick.feature.map.api.MAP_ROUTE
import com.locationjoystick.feature.map.impl.R
import kotlinx.coroutines.flow.Flow
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.geometry.LatLng as MapLatLng

private fun fadeInScale(): EnterTransition =
    fadeIn(
        animationSpec =
            spring(
                dampingRatio = AppConstants.AnimationConstants.SPRING_DAMPING_RATIO,
                stiffness = AppConstants.AnimationConstants.SPRING_STIFFNESS,
            ),
    ) +
        scaleIn(
            initialScale = 0.95f,
            animationSpec =
                spring(
                    dampingRatio = AppConstants.AnimationConstants.SPRING_DAMPING_RATIO,
                    stiffness = AppConstants.AnimationConstants.SPRING_STIFFNESS,
                ),
        )

private fun fadeOutScale(): ExitTransition =
    fadeOut(
        animationSpec =
            spring(
                dampingRatio = AppConstants.AnimationConstants.SPRING_DAMPING_RATIO,
                stiffness = AppConstants.AnimationConstants.SPRING_STIFFNESS,
            ),
    ) +
        scaleOut(
            targetScale = 0.95f,
            animationSpec =
                spring(
                    dampingRatio = AppConstants.AnimationConstants.SPRING_DAMPING_RATIO,
                    stiffness = AppConstants.AnimationConstants.SPRING_STIFFNESS,
                ),
        )

fun NavGraphBuilder.mapScreen(
    onOpenDrawer: () -> Unit,
    onNavigateToRoutes: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
) {
    composable(
        route = MAP_ROUTE,
        enterTransition = { fadeInScale() },
        exitTransition = { fadeOutScale() },
        popEnterTransition = { fadeInScale() },
        popExitTransition = { fadeOutScale() },
    ) {
        MapRoute(onOpenDrawer = onOpenDrawer, onNavigateToRoutes = onNavigateToRoutes, bottomBar = bottomBar)
    }
}

// Scaffold keeps the FAB column this far above the bottom bar.
private val FAB_EDGE_MARGIN = 16.dp

@Composable
fun MapRoute(
    onOpenDrawer: () -> Unit,
    onNavigateToRoutes: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    viewModel: MapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val walkComplete = stringResource(R.string.map_walk_complete)
    val routeComplete = stringResource(R.string.map_route_complete)
    val roamingComplete = stringResource(R.string.map_roaming_complete)
    LaunchedEffect(Unit) {
        viewModel.completionMessages.collect { kind ->
            snackbarHostState.showSnackbar(
                when (kind) {
                    CompletionKind.WALK -> walkComplete
                    CompletionKind.ROUTE -> routeComplete
                    CompletionKind.ROAMING -> roamingComplete
                },
            )
        }
    }
    LaunchedEffect(Unit) {
        viewModel.routingErrors.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    MapScreen(
        uiState = uiState,
        recentSearches = recentSearches,
        onOpenDrawer = onOpenDrawer,
        onAction = viewModel::onAction,
        onSearchCommitted = viewModel::addRecentSearch,
        onTeleportPastedCoordinates = viewModel::teleportFromPastedCoordinates,
        cooldownFor = viewModel::cooldownFor,
        onWalkPastedCoordinates = { viewModel.walkFromPastedCoordinates(it, viaRoads = false) },
        onWalkViaRoadsPastedCoordinates = { viewModel.walkFromPastedCoordinates(it, viaRoads = true) },
        onSavePastedFavorite = viewModel::savePastedFavorite,
        onSavePastedRoute = viewModel::savePastedRoute,
        onStartPastedRoute = viewModel::startPastedRoute,
        onNavigateToRoutes = onNavigateToRoutes,
        bottomBar = bottomBar,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
internal fun MapScreen(
    uiState: MapUiState,
    onOpenDrawer: () -> Unit,
    onAction: (MapAction) -> Unit,
    recentSearches: List<RecentSearch> = emptyList(),
    onSearchCommitted: ((String, Double, Double) -> Unit)? = null,
    onTeleportPastedCoordinates: (LatLng) -> Unit = {},
    cooldownFor: ((LatLng) -> Flow<Pair<Long, Double>?>)? = null,
    onWalkPastedCoordinates: (LatLng) -> Unit = {},
    onWalkViaRoadsPastedCoordinates: (LatLng) -> Unit = {},
    onSavePastedFavorite: (String, LatLng) -> Unit = { _, _ -> },
    onSavePastedRoute: (String, List<LatLng>) -> Unit = { _, _ -> },
    onStartPastedRoute: (List<LatLng>, RouteStartConfig) -> Unit = { _, _ -> },
    onNavigateToRoutes: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    val initialPosition = remember { uiState.currentPosition }

    val mapView = rememberMapView()
    val mapRef = remember { mutableStateOf<MapLibreMap?>(null) }
    val positionSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val tracedSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val remainingSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val endpointsSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val ephemeralRouteSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val ephemeralEndpointsSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val roamAreaSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val savedPlacesSources = remember { mutableStateOf<SavedPlacesLayerSources?>(null) }
    val searchMarkerSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val pendingTapMarkerSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val jitterRadiusSource = remember { mutableStateOf<GeoJsonSource?>(null) }
    val showSearch = remember { mutableStateOf(false) }
    val isFollowingCamera = remember { mutableStateOf(true) }
    val lastFollowedPosition = remember { mutableStateOf<com.locationjoystick.core.model.LatLng?>(null) }
    val spoofToggle = rememberSpoofToggleState()

    // Base-map provider + the WGS-84 <-> map-datum projection that goes with it. Everything drawn
    // on or read back from the MapLibre map passes through `proj`; the app's own state stays WGS-84.
    val tileSource = uiState.mapTileSource
    val proj = tileSource.projection
    val appliedTileSource = remember { mutableStateOf<MapTileSource?>(null) }
    // Map callbacks outlive recomposition; read the latest source instead of a first-composition capture.
    val currentTileSource by rememberUpdatedState(tileSource)

    fun LatLng.toMapLatLng(): MapLatLng = proj.toMap(this).let { MapLatLng(it.latitude, it.longitude) }

    val applyStyle: (MapLibreMap) -> Unit = { map ->
        val source = currentTileSource
        appliedTileSource.value = source
        map.applyZoomBounds(source)
        map.setStyle(Style.Builder().fromUri(source.styleUrl ?: AppConstants.MapConstants.EMPTY_MAP_STYLE_URI)) { style ->
            val layers = style.addLocationLayers(tileSource = source, includeSearchMarker = true)
            positionSource.value = layers.positionSource
            tracedSource.value = layers.tracedSource
            remainingSource.value = layers.remainingSource
            endpointsSource.value = layers.endpointsSource
            searchMarkerSource.value = layers.searchMarkerSource
            pendingTapMarkerSource.value = layers.pendingTapSource
            jitterRadiusSource.value = layers.jitterRadiusSource
            val ephemeralSrcs = style.addEphemeralRouteLayers()
            ephemeralRouteSource.value = ephemeralSrcs.routeSource
            ephemeralEndpointsSource.value = ephemeralSrcs.endpointsSource
            roamAreaSource.value = ephemeralSrcs.areaSource
            savedPlacesSources.value = style.addSavedPlacesLayers()
        }
    }

    // Keyed on the data, not the position, so the saved layer is not rebuilt on every location tick.
    LaunchedEffect(savedPlacesSources.value, uiState.favoritesOnMap, uiState.routesOnMap, proj) {
        savedPlacesSources.value?.show(uiState.favoritesOnMap, uiState.routesOnMap, proj)
    }

    LaunchedEffect(uiState.isUserPanning) {
        isFollowingCamera.value = !uiState.isUserPanning
    }

    DisposableEffect(lifecycleOwner) {
        mapView.onCreate(null)
        // Stop the renderer with the activity; otherwise its GL thread outlives the window surface
        // and renders into a destroyed native peer when the map is disposed on resume (SIGSEGV).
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
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(uiState.showPasteCoordinatesSheet) {
        if (uiState.showPasteCoordinatesSheet) showSearch.value = false
    }

    LaunchedEffect(uiState.pendingCameraTarget) {
        val target = uiState.pendingCameraTarget ?: return@LaunchedEffect
        val zoom =
            if (uiState.favoriteTarget != null) {
                AppConstants.MapConstants.FAVORITE_CAMERA_ZOOM
            } else {
                AppConstants.MapConstants.DEFAULT_ZOOM
            }
        mapRef.value?.moveCamera(
            CameraUpdateFactory.newLatLngZoom(target.toMapLatLng(), zoom),
        )
        lastFollowedPosition.value = target
        onAction(MapAction.CameraTargetConsumed)
    }

    // Re-create the style when the user switches base map in Settings. The camera is re-anchored
    // on the same WGS-84 point so the view does not visibly jump by the datum offset.
    LaunchedEffect(tileSource) {
        val map = mapRef.value ?: return@LaunchedEffect
        val previous = appliedTileSource.value ?: return@LaunchedEffect
        if (previous == tileSource) return@LaunchedEffect
        val prevProj = previous.projection
        val centerWgs = map.cameraPosition.target?.let { prevProj.fromMap(LatLng(it.latitude, it.longitude)) }
        applyStyle(map)
        if (centerWgs != null) map.moveCamera(CameraUpdateFactory.newLatLng(centerWgs.toMapLatLng()))
    }

    var fabMaxHeight by remember { mutableStateOf(10_000.dp) }

    LjScaffold(
        title = stringResource(R.string.map_screen_title),
        isSpoofing = spoofToggle.isSpoofing,
        onToggleSpoofing = spoofToggle.onToggle,
        locationLabel = spoofToggle.locationLabel,
        onNavigationClick = onOpenDrawer,
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = bottomBar,
        snackbarHost = { LjSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!uiState.hasModalSheetOpen) {
                MapFabColumn(
                    uiState = uiState,
                    isFollowingCamera = isFollowingCamera.value,
                    lastFollowedPosition = lastFollowedPosition.value,
                    onAction = onAction,
                    onToggleSearch = { showSearch.value = !showSearch.value },
                    maxHeight = fabMaxHeight,
                )
            }
        },
    ) { paddingValues ->
        val density = LocalDensity.current
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding())
                    .onSizeChanged {
                        fabMaxHeight = with(density) { it.height.toDp() } - paddingValues.calculateTopPadding() - FAB_EDGE_MARGIN
                    },
        ) {
            AndroidView(
                factory = { _ ->
                    mapView.apply {
                        getMapAsync { map ->
                            mapRef.value = map
                            map.uiSettings.isAttributionEnabled = false
                            map.uiSettings.isLogoEnabled = false
                            map.uiSettings.isScrollGesturesEnabled = true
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
                                val slopPx =
                                    with(density) {
                                        AppConstants.MapConstants.SAVED_PLACE_TAP_SLOP_DP.dp
                                            .toPx()
                                    }
                                map.savedPlaceAt(map.projection.toScreenLocation(latLng), slopPx)?.let {
                                    onAction(MapAction.SavedPlaceTapped(it))
                                    return@addOnMapClickListener true
                                }
                                onAction(
                                    MapAction.TapToTeleport(
                                        currentTileSource.projection.fromMap(LatLng(latLng.latitude, latLng.longitude)),
                                    ),
                                )
                                true
                            }

                            map.addOnMapLongClickListener { latLng ->
                                onAction(
                                    MapAction.LongPressTapToWalk(
                                        currentTileSource.projection.fromMap(LatLng(latLng.latitude, latLng.longitude)),
                                    ),
                                )
                                true
                            }

                            map.addOnCameraMoveStartedListener { reason ->
                                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                    isFollowingCamera.value = false
                                    onAction(MapAction.UserStartedPanning)
                                }
                            }
                        }
                    }
                },
                update = { _ ->
                    val src = positionSource.value ?: return@AndroidView
                    val map = mapRef.value ?: return@AndroidView
                    val tracedSrc = tracedSource.value ?: return@AndroidView
                    val remainingSrc = remainingSource.value ?: return@AndroidView
                    val endpointsSrc = endpointsSource.value ?: return@AndroidView
                    val ephemeralRouteSrc = ephemeralRouteSource.value ?: return@AndroidView
                    val ephemeralEndpointsSrc = ephemeralEndpointsSource.value ?: return@AndroidView
                    val position = uiState.currentPosition
                    val mapPosition = position?.let(proj::toMap)

                    src.setGeoJson(buildPositionGeoJson(mapPosition))

                    jitterRadiusSource.value?.setGeoJson(
                        if (uiState.showJitterRadiusOverlay && mapPosition != null) {
                            buildCirclePolygonGeoJson(mapPosition, uiState.jitterRadiusMeters)
                        } else {
                            emptyGeoJson()
                        },
                    )

                    // The editor layer draws the shape itself while it is open, so the map outline would double it.
                    roamAreaSource.value?.setGeoJson(
                        buildRoamAreaGeoJson(uiState.roamAreaOnMap.takeIf { !uiState.roamAreaEdit.isActive }, proj),
                    )

                    pendingTapMarkerSource.value?.setGeoJson(buildPositionGeoJson(uiState.pendingTapPosition?.let(proj::toMap)))

                    val traceWaypoints =
                        uiState.routeTrace
                            ?: uiState.ephemeralWaypoints.takeIf { it.size >= 2 }
                    if (traceWaypoints != null && mapPosition != null) {
                        val mapWaypoints = proj.toMap(traceWaypoints)
                        val (tracedGeoJson, remainingGeoJson) = buildRouteTraceGeoJson(mapWaypoints, mapPosition)
                        tracedSrc.setGeoJson(tracedGeoJson)
                        remainingSrc.setGeoJson(remainingGeoJson)
                        endpointsSrc.setGeoJson(buildPointsGeoJson(mapWaypoints))
                    } else if (uiState.walkStart != null && uiState.walkTarget != null && mapPosition != null) {
                        val walkPoints = proj.toMap(listOfNotNull(uiState.walkStart, uiState.walkTarget))
                        val (tracedGeoJson, remainingGeoJson) = buildRouteTraceGeoJson(walkPoints, mapPosition)
                        tracedSrc.setGeoJson(tracedGeoJson)
                        remainingSrc.setGeoJson(remainingGeoJson)
                        endpointsSrc.setGeoJson(buildPointsGeoJson(walkPoints))
                    } else {
                        tracedSrc.setGeoJson(emptyGeoJson())
                        remainingSrc.setGeoJson(emptyGeoJson())
                        endpointsSrc.setGeoJson(emptyGeoJson())
                    }

                    // Ephemeral route preview polyline — show roaming preview when the sheet is open or minimized
                    val displayWaypoints =
                        if (uiState.showRoamingSheet || uiState.isRoamingSheetMinimized) {
                            uiState.roamingPreviewWaypoints ?: emptyList()
                        } else {
                            uiState.ephemeralWaypoints
                        }
                    if (displayWaypoints.size >= 2) {
                        val mapDisplayWaypoints = proj.toMap(displayWaypoints)
                        ephemeralRouteSrc.setGeoJson(buildLineGeoJson(mapDisplayWaypoints))
                        ephemeralEndpointsSrc.setGeoJson(buildPointsGeoJson(mapDisplayWaypoints))
                    } else {
                        ephemeralRouteSrc.setGeoJson(emptyGeoJson())
                        ephemeralEndpointsSrc.setGeoJson(emptyGeoJson())
                    }

                    if (isFollowingCamera.value && position != null) {
                        val previous = lastFollowedPosition.value
                        lastFollowedPosition.value = position
                        map.followOrSnapTo(previous?.let(proj::toMap), proj.toMap(position))
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (uiState.isDrawLineActive) {
                DrawLineLayer(
                    map = mapRef.value,
                    projection = proj,
                    onLine = { onAction(MapAction.DrawLineFinished(it)) },
                )
            }

            if (uiState.roamAreaEdit.isActive) {
                val reviewed = uiState.roamAreaEdit.reviewedArea
                if (reviewed == null) {
                    DrawLineLayer(
                        map = mapRef.value,
                        projection = proj,
                        onLine = { onAction(MapAction.RoamAreaDrawn(it)) },
                        onTooShort = { onAction(MapAction.RoamAreaDrawn(emptyList())) },
                    )
                } else {
                    RoamAreaLayer(map = mapRef.value, projection = proj, area = reviewed)
                }
                RoamAreaEditBar(
                    state = uiState.roamAreaEdit,
                    onAction = onAction,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = paddingValues.calculateTopPadding() + LjSpacing.sm),
                )
            }

            val showStatusBubble =
                !showSearch.value &&
                    !uiState.roamAreaEdit.isActive &&
                    !uiState.hideTeleportFeatures &&
                    !LocalHideCooldownHints.current &&
                    uiState.lastStopMs > 0L &&
                    uiState.mockLocationState != MockLocationState.RUNNING &&
                    uiState.mockLocationState != MockLocationState.PAUSED

            MapAttribution(
                tileSource = tileSource,
                modifier = Modifier.align(Alignment.BottomStart).padding(LjSpacing.xs),
            )

            if (uiState.walkTarget == null && !uiState.isRouteReplay && !uiState.isRoaming && uiState.showMapHint) {
                LjOverlayPill(
                    text =
                        stringResource(
                            if (uiState.hideTeleportFeatures) {
                                R.string.map_hint_long_press_to_walk
                            } else {
                                R.string.map_hint_tap_to_teleport_long_press
                            },
                        ),
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = LjSpacing.smMd, start = LjSpacing.md, end = LjSpacing.md),
                )
            }

            if (!showSearch.value &&
                (uiState.mockLocationState == MockLocationState.RUNNING || uiState.mockLocationState == MockLocationState.PAUSED)
            ) {
                MapSpeedStrip(
                    speedMps = uiState.currentSpeedMps,
                    unit = uiState.speedUnit,
                    etaSeconds = uiState.etaSeconds,
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(top = paddingValues.calculateTopPadding() + LjSpacing.sm, start = LjSpacing.smMd),
                )
            }

            val showStandingCooldown =
                !showSearch.value && !showStatusBubble && !uiState.hideTeleportFeatures && uiState.cooldownEndMs > 0L
            if (showStatusBubble || showStandingCooldown) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(
                                top = paddingValues.calculateTopPadding() + LjSpacing.sm,
                                start = LjSpacing.sm,
                                end = LjSpacing.sm,
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(LjSpacing.xs),
                ) {
                    if (showStatusBubble) {
                        SpoofStatusBubble(
                            modifier = Modifier.fillMaxWidth(),
                            stopMs = uiState.lastStopMs,
                            showNewLocation = uiState.idleTapTarget != null,
                            newLocationWait =
                                (uiState.idleTapCooldown as? CooldownState.Cooling)?.let {
                                    NewLocationWait(it.remainingSeconds, it.totalSeconds, it.distanceMeters)
                                },
                            savedCooldownEndMs = uiState.cooldownEndMs,
                            savedMinimumSeconds = ((uiState.cooldownEndMs - uiState.lastTeleportMs) / 1000L).coerceAtLeast(0L),
                        )
                    }
                    if (showStandingCooldown) TeleportStandingCooldown(endMs = uiState.cooldownEndMs)
                }
            }

            if (showSearch.value) {
                NominatimSearchBar(
                    near = {
                        mapRef.value
                            ?.cameraPosition
                            ?.target
                            ?.let { proj.fromMap(LatLng(it.latitude, it.longitude)) }
                    },
                    onLocationSelected = { lat, lon, _ ->
                        val position = LatLng(latitude = lat, longitude = lon)
                        val mapPos = proj.toMap(position)
                        lastFollowedPosition.value = position
                        mapRef.value?.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(position.toMapLatLng(), AppConstants.MapConstants.DEFAULT_ZOOM),
                        )
                        searchMarkerSource.value?.setGeoJson(buildMarkerGeoJson(mapPos.latitude, mapPos.longitude))
                        showSearch.value = false
                        onAction(MapAction.TapToTeleport(position))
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

    if (uiState.showRoutesSheet) {
        RoutesPickerSheet(
            uiState = uiState,
            onAction = onAction,
            cooldownFor = cooldownFor,
        )
    }

    if (uiState.showFavoritesSheet) {
        FavoritesPickerSheet(
            uiState = uiState,
            onAction = onAction,
        )
    }

    if (uiState.showPasteCoordinatesSheet) {
        key(uiState.pasteFormNonce) {
            PasteCoordinatesSheet(
                onDismiss = { onAction(MapAction.ClosePasteCoordinates) },
                onTeleport = onTeleportPastedCoordinates,
                onWalk = onWalkPastedCoordinates,
                onWalkViaRoads = onWalkViaRoadsPastedCoordinates,
                onSaveFavorite = onSavePastedFavorite,
                onSaveRoute = onSavePastedRoute,
                onStartRoute = onStartPastedRoute,
                hideTeleportFeatures = uiState.hideTeleportFeatures,
                title =
                    when (uiState.pasteSheetTitle) {
                        PasteSheetTitle.GPX -> stringResource(R.string.map_paste_sheet_title_gpx)
                        PasteSheetTitle.DEFAULT -> null
                    },
                initialText = uiState.pasteInitialText,
                initialRouteName = uiState.pasteInitialRouteName,
                cooldownFor = cooldownFor,
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { onAction(MapAction.ClearPinnedPoint) }
    }

    val pending = uiState.pendingTapPosition
    if (uiState.isPendingTapSheetOpen && pending != null) {
        PendingTapSheet(
            position = pending,
            isRouteReplay = uiState.isRouteReplay,
            isWalkActive = uiState.isWalkActive,
            cooldownState = uiState.cooldownState,
            isEphemeralReplay = uiState.ephemeralWaypoints.isNotEmpty(),
            onAction = onAction,
            hideTeleportFeatures = uiState.hideTeleportFeatures,
            isRoadRouteFetchInFlight = uiState.isRoadRouteFetchInFlight,
        )
    }

    val idleSpoof =
        uiState.mockLocationState != MockLocationState.RUNNING && uiState.mockLocationState != MockLocationState.PAUSED
    LaunchedEffect(idleSpoof) { if (!idleSpoof) onAction(MapAction.DismissIdleCooldown) }

    val roamingDraft = uiState.roamingDraft
    if (uiState.showRoamingSheet && !uiState.isRoamingSheetMinimized && roamingDraft != null) {
        RoamingSheet(
            draft = roamingDraft,
            hasCurrentPosition = uiState.currentPosition != null,
            isSpoofingActive =
                uiState.mockLocationState == MockLocationState.RUNNING ||
                    uiState.mockLocationState == MockLocationState.PAUSED,
            speedUnit = uiState.speedUnit,
            hasPreview = uiState.roamingPreviewWaypoints != null,
            isPreviewLoading = uiState.isRoamingPreviewLoading,
            routePlaying = uiState.isRouteReplay && uiState.mockLocationState == MockLocationState.RUNNING,
            onAction = onAction,
            onGeneratePreview = { onAction(MapAction.GenerateRoamingPreview) },
            onMinimize = { onAction(MapAction.MinimizeRoamingSheet) },
            onDismiss = { onAction(MapAction.DismissRoamingSheet) },
        )
    }
}
