package com.locationjoystick.feature.map.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.locationjoystick.core.common.util.copyCoordinatesToClipboard
import com.locationjoystick.core.common.util.haversineDistance
import com.locationjoystick.core.common.util.shareLocationLink
import com.locationjoystick.core.data.CooldownState
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.component.CooldownAdvisoryBadge
import com.locationjoystick.core.designsystem.component.FavoriteTargetDetail
import com.locationjoystick.core.designsystem.component.FavoritesList
import com.locationjoystick.core.designsystem.component.LjAlertDialog
import com.locationjoystick.core.designsystem.component.LjButton
import com.locationjoystick.core.designsystem.component.LjModalBottomSheet
import com.locationjoystick.core.designsystem.component.LjOutlinedButton
import com.locationjoystick.core.designsystem.component.LjShareLocationAction
import com.locationjoystick.core.designsystem.component.LjTextButton
import com.locationjoystick.core.designsystem.component.PasteCoordinatesForm
import com.locationjoystick.core.designsystem.component.RouteStartSheetContent
import com.locationjoystick.core.designsystem.component.RoutesPickerList
import com.locationjoystick.core.designsystem.component.cooldownAdvisoryLabel
import com.locationjoystick.core.designsystem.component.cooldownBadgeText
import com.locationjoystick.core.designsystem.component.rememberCooldownStringLookup
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.startWaypoint
import com.locationjoystick.feature.map.impl.R
import kotlinx.coroutines.flow.Flow
import com.locationjoystick.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoutesPickerSheet(
    uiState: MapUiState,
    onAction: (MapAction) -> Unit,
    onCreateRoute: () -> Unit,
    cooldownFor: ((LatLng) -> Flow<Pair<Long, Double>?>)? = null,
) {
    LjModalBottomSheet(
        onDismissRequest = { onAction(MapAction.CloseRoutesSheet) },
    ) {
        val routeId = uiState.selectedRouteId
        if (routeId != null) {
            val route = uiState.routes.find { it.id == routeId }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onAction(MapAction.DeselectRoute) }) {
                        Icon(LjIcons.ArrowBack, contentDescription = stringResource(R.string.map_sheet_back_cd))
                    }
                    Text(
                        text = route?.name ?: stringResource(R.string.map_bottom_sheets_start_route),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.height(LjSpacing.sm))
                RouteStartSheetContent(
                    key = routeId,
                    onStart = { config ->
                        onAction(MapAction.StartRouteReplay(routeId, config))
                        if (!config.followRoadsToStart) onAction(MapAction.DeselectRoute)
                    },
                    onCancel = { onAction(MapAction.CloseRoutesSheet) },
                    hideTeleport = uiState.hideTeleportFeatures,
                    isTeleportRoute = route?.routeType == RouteType.TELEPORT,
                    isPlantedRoute = route?.plantingRadiusMeters != null,
                    isRoadRoute = route?.routeType == RouteType.GUIDED,
                    isRoadRouteFetchInFlight = uiState.isRoadRouteFetchInFlight,
                    remembered = uiState.lastRouteStartConfig,
                    startWaypointFor = { reverse -> route?.startWaypoint(reverse)?.position },
                    cooldownFor = cooldownFor,
                )
            }
        } else {
            RoutesPickerList(
                routes = uiState.routes,
                onSelect = { onAction(MapAction.SelectRoute(it.id)) },
                title = stringResource(R.string.map_bottom_sheets_routes),
                onAddRoute = {
                    onAction(MapAction.CloseRoutesSheet)
                    onCreateRoute()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FavoritesPickerSheet(
    uiState: MapUiState,
    onAction: (MapAction) -> Unit,
) {
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    val getString = rememberCooldownStringLookup()

    LjModalBottomSheet(
        onDismissRequest = { onAction(MapAction.CloseFavoritesPicker) },
    ) {
        val target = uiState.favoriteTarget
        if (target == null) {
            FavoritesList(
                title = stringResource(R.string.map_bottom_sheets_favorites),
                favorites = uiState.favorites,
                onSelect = { onAction(MapAction.SelectFavorite(it)) },
                homeFavoriteId = uiState.homeFavoriteId,
                onToggleHome = { onAction(MapAction.ToggleHomeFavorite(it)) },
                onSaveCurrentLocation =
                    if (uiState.currentPosition != null) {
                        { showSaveDialog = true }
                    } else {
                        null
                    },
                cooldownBadgeText = { fav ->
                    cooldownBadgeText(
                        (uiState.favoriteCooldownStates[fav.id] as? CooldownState.Cooling)
                            ?.let { it.remainingSeconds to it.distanceMeters },
                        uiState.currentPosition?.let { haversineDistance(it, fav.position) },
                        getString,
                    )
                },
            )
        } else {
            FavoriteTargetDetail(
                favorite = target,
                onSetLocation = { onAction(MapAction.SetLocationTo(target.position)) },
                onGoToLocation = { onAction(MapAction.WalkStraightTo(target.position)) },
                onGoToLocationViaRoads = { onAction(MapAction.WalkViaRoadsTo(target.position)) },
                onDismiss = { onAction(MapAction.CloseFavoritesPicker) },
                hideTeleportFeatures = uiState.hideTeleportFeatures,
                isRoadRouteFetchInFlight = uiState.isRoadRouteFetchInFlight,
            )
        }
    }

    if (showSaveDialog) {
        SaveCurrentLocationDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                onAction(MapAction.SaveCurrentLocation(name))
                showSaveDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PasteCoordinatesSheet(
    onDismiss: () -> Unit,
    onTeleport: (LatLng) -> Unit,
    onWalk: (LatLng) -> Unit,
    onWalkViaRoads: (LatLng) -> Unit,
    onSaveFavorite: (name: String, position: LatLng) -> Unit,
    onSaveRoute: (name: String, points: List<LatLng>) -> Unit,
    onStartRoute: (points: List<LatLng>, config: RouteStartConfig) -> Unit,
    hideTeleportFeatures: Boolean = false,
    title: String? = null,
    initialText: String = "",
    initialRouteName: String = "",
    cooldownFor: ((LatLng) -> Flow<Pair<Long, Double>?>)? = null,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LjModalBottomSheet(
        onDismissRequest = {
            if (shouldHonorPasteSheetDismiss(lifecycleOwner.lifecycle.currentState)) {
                onDismiss()
            }
        },
    ) {
        PasteCoordinatesForm(
            onDismiss = onDismiss,
            onTeleport = onTeleport,
            onWalk = onWalk,
            onWalkViaRoads = onWalkViaRoads,
            onSaveFavorite = onSaveFavorite,
            onSaveRoute = onSaveRoute,
            onStartRoute = onStartRoute,
            hideTeleportFeatures = hideTeleportFeatures,
            title = title,
            initialText = initialText,
            initialRouteName = initialRouteName,
            cooldownFor = cooldownFor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PendingTapSheet(
    position: com.locationjoystick.core.model.LatLng,
    isRouteReplay: Boolean,
    isWalkActive: Boolean,
    cooldownState: CooldownState,
    onAction: (MapAction) -> Unit,
    isEphemeralReplay: Boolean = false,
    hideTeleportFeatures: Boolean = false,
    isRoadRouteFetchInFlight: Boolean = false,
    isSpoofing: Boolean = true,
    placeName: String? = null,
) {
    if (!isSpoofing) {
        StartHereSheet(position, placeName, cooldownState.takeUnless { hideTeleportFeatures }, onAction)
        return
    }
    var isAwaitingRoadWalk by remember { mutableStateOf(false) }
    LaunchedEffect(isRoadRouteFetchInFlight) {
        if (isAwaitingRoadWalk && !isRoadRouteFetchInFlight) {
            onAction(MapAction.ClearPendingTap)
            isAwaitingRoadWalk = false
        }
    }

    LjModalBottomSheet(
        onDismissRequest = { onAction(MapAction.ClearPendingTap) },
    ) {
        val context = LocalContext.current
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    placeName?.takeUnless { isRouteReplay && !isEphemeralReplay } ?: stringResource(
                        if (isRouteReplay &&
                            !isEphemeralReplay
                        ) {
                            R.string.map_sheet_route_in_progress
                        } else {
                            R.string.map_sheet_move_to_this_location
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                LjShareLocationAction(
                    onCopyCoordinates = { copyCoordinatesToClipboard(context, position) },
                    onShareLink = { shareLocationLink(context, position) },
                )
            }
            if (isRouteReplay && !isEphemeralReplay) {
                Spacer(Modifier.height(LjSpacing.md))
                if (!hideTeleportFeatures) {
                    LjButton(
                        onClick = { onAction(MapAction.StopRouteAndTeleport(position)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.map_sheet_stop_route_and_teleport))
                    }
                    Spacer(Modifier.height(LjSpacing.sm))
                }
                LjOutlinedButton(
                    onClick = { onAction(MapAction.StopRouteAndWalkTo(position)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.map_sheet_stop_route_and_walk_here))
                }
                Spacer(Modifier.height(LjSpacing.sm))
                LjOutlinedButton(
                    onClick = { onAction(MapAction.FinishRouteAndWalkTo(position)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.map_sheet_finish_route_and_walk_here))
                }
            } else {
                Spacer(Modifier.height(LjSpacing.smMd))
                CooldownAdvisoryBadge(
                    (cooldownState as? CooldownState.Cooling)
                        ?.let { cooldownAdvisoryLabel(it.remainingSeconds, it.distanceMeters, rememberCooldownStringLookup()) }
                        ?: stringResource(R.string.map_sheet_no_wait_needed),
                )
                Spacer(Modifier.height(LjSpacing.sm))
                if (!hideTeleportFeatures) {
                    LjButton(
                        onClick = { onAction(MapAction.ConfirmTeleport(position)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.map_sheet_teleport_here))
                    }
                    Spacer(Modifier.height(LjSpacing.sm))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LjSpacing.sm),
                ) {
                    LjOutlinedButton(
                        onClick = {
                            onAction(MapAction.LongPressTapToWalk(position))
                            onAction(MapAction.ClearPendingTap)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.map_sheet_walk_here))
                    }
                    LjOutlinedButton(
                        onClick = {
                            isAwaitingRoadWalk = true
                            onAction(MapAction.WalkViaRoadsTo(position))
                        },
                        enabled = !isRoadRouteFetchInFlight,
                        modifier = Modifier.weight(1f).roadRouteLoadingSemantics(isRoadRouteFetchInFlight),
                    ) {
                        RoadRouteButtonLabel(stringResource(R.string.map_sheet_walk_via_roads), isRoadRouteFetchInFlight)
                    }
                }
                if (isWalkActive) {
                    Spacer(Modifier.height(LjSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LjSpacing.sm),
                    ) {
                        LjOutlinedButton(
                            onClick = { onAction(MapAction.AddEphemeralWaypoint(position, followRoads = false)) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.map_sheet_add_next_point))
                        }
                        LjOutlinedButton(
                            onClick = { onAction(MapAction.AddEphemeralWaypoint(position, followRoads = true)) },
                            enabled = !isRoadRouteFetchInFlight,
                            modifier = Modifier.weight(1f).roadRouteLoadingSemantics(isRoadRouteFetchInFlight),
                        ) {
                            RoadRouteButtonLabel(
                                stringResource(R.string.map_sheet_add_next_point_via_roads),
                                isRoadRouteFetchInFlight,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(LjSpacing.xs))
            LjTextButton(
                onClick = { onAction(MapAction.ClearPendingTap) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.map_sheet_close))
            }
        }
    }
}

/** Spoofing is off, so a picked place offers the one step that is missing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartHereSheet(
    position: LatLng,
    placeName: String?,
    cooldownState: CooldownState?,
    onAction: (MapAction) -> Unit,
) {
    LjModalBottomSheet(onDismissRequest = { onAction(MapAction.ClearPinnedPoint) }) {
        Column(modifier = Modifier.padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm)) {
            Text(stringResource(R.string.map_sheet_start_here), style = MaterialTheme.typography.titleMedium)
            if (placeName != null) {
                Text(
                    placeName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            (cooldownState as? CooldownState.Cooling)?.let {
                Spacer(Modifier.height(LjSpacing.sm))
                CooldownAdvisoryBadge(
                    cooldownBadgeText(it.remainingSeconds to it.distanceMeters, null, rememberCooldownStringLookup()),
                )
            }
            Spacer(Modifier.height(LjSpacing.md))
            LjButton(onClick = { onAction(MapAction.StartHere(position)) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(DesignR.string.common_start))
            }
        }
    }
}

@Composable
private fun Modifier.roadRouteLoadingSemantics(isLoading: Boolean): Modifier {
    val loading = stringResource(R.string.map_sheet_road_route_loading)
    return if (isLoading) semantics { stateDescription = loading } else this
}

@Composable
private fun RoadRouteButtonLabel(
    label: String,
    isLoading: Boolean,
) {
    if (isLoading) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(LjSpacing.sm))
    }
    Text(label)
}

@Composable
internal fun SaveCurrentLocationDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }

    LjAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.map_sheet_save_current_location)) },
        text = {
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.map_sheet_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        },
        confirmButton = {
            LjTextButton(
                onClick = { onSave(name.trim()) },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.map_sheet_save))
            }
        },
        dismissButton = {
            LjTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.map_sheet_cancel))
            }
        },
    )
}
