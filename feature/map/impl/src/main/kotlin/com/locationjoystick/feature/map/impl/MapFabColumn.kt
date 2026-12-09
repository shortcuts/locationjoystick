package com.locationjoystick.feature.map.impl

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.designsystem.ActivityState
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSuccess
import com.locationjoystick.core.designsystem.UiConstants
import com.locationjoystick.core.designsystem.activityState
import com.locationjoystick.core.designsystem.component.LjMapIconButton
import com.locationjoystick.core.designsystem.component.RouteProgressBadgeInMapFabSlot
import com.locationjoystick.core.designsystem.component.rememberStopConfirm
import com.locationjoystick.core.designsystem.component.routeProgressStopContentDescription
import com.locationjoystick.core.designsystem.containerColor
import com.locationjoystick.core.designsystem.contentColor
import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.feature.map.impl.R
import com.locationjoystick.core.designsystem.R as DesignR
import com.locationjoystick.core.map.R as CoreMapR

@Composable
internal fun MapFabColumn(
    uiState: MapUiState,
    isFollowingCamera: Boolean,
    lastFollowedPosition: LatLng?,
    onAction: (MapAction) -> Unit,
    onToggleSearch: () -> Unit,
    maxHeight: Dp,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4),
        horizontalAlignment = Alignment.End,
    ) {
        LjMapIconButton(
            icon = LjIcons.MyLocation,
            contentDescription =
                if (
                    uiState.mockLocationState == MockLocationState.IDLE ||
                    uiState.mockLocationState == MockLocationState.ERROR
                ) {
                    stringResource(R.string.map_fab_recenter_gps_cd)
                } else {
                    stringResource(R.string.map_fab_recenter_mock_cd)
                },
            containerColor = ActivityState.IDLE.containerColor(MaterialTheme.colorScheme),
            contentColor =
                if (isFollowingCamera) MaterialTheme.colorScheme.primary else ActivityState.IDLE.contentColor(MaterialTheme.colorScheme),
            onClick = { onAction(MapAction.RecenterCamera(lastFollowedPosition)) },
        )

        if (uiState.walkTarget != null) {
            val walkState = activityState(active = true, paused = uiState.isWalkPaused)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4),
            ) {
                AnimatedVisibility(visible = uiState.isWalkControlsExpanded) {
                    Row(horizontalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4)) {
                        LjMapIconButton(
                            icon = LjIcons.Stop,
                            contentDescription = stringResource(R.string.map_fab_stop_walk_cd),
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                            onClick = { onAction(MapAction.StopWalk) },
                        )
                        LjMapIconButton(
                            icon = if (uiState.isWalkPaused) LjIcons.PlayArrow else LjIcons.Pause,
                            contentDescription =
                                stringResource(
                                    if (uiState.isWalkPaused) {
                                        R.string.map_fab_resume_walk_cd
                                    } else {
                                        R.string.map_fab_pause_walk_cd
                                    },
                                ),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = {
                                if (uiState.isWalkPaused) {
                                    onAction(MapAction.ResumeWalk)
                                } else {
                                    onAction(MapAction.PauseWalk)
                                }
                            },
                        )
                    }
                }
                LjMapIconButton(
                    icon = LjIcons.DirectionsWalk,
                    contentDescription = stringResource(R.string.map_fab_walk_in_progress_cd),
                    containerColor = walkState.containerColor(MaterialTheme.colorScheme),
                    contentColor = walkState.contentColor(MaterialTheme.colorScheme),
                    onClick = { onAction(MapAction.ToggleWalkControls) },
                )
            }
        }

        val shown = uiState.mapFeatureOrder.filter { uiState.isFabShown(it) }
        val folded =
            foldedFabFeatures(
                shown = shown,
                pinned = shown.filter { uiState.isFabActive(it) }.toSet(),
                slots = fabSlotsLeft(maxHeight, uiState),
            )
        shown.filter { it !in folded }.forEach { feature ->
            FeatureFab(feature, uiState, onAction, onToggleSearch)
        }
        if (folded.isNotEmpty()) {
            var moreOpen by remember { mutableStateOf(false) }
            Box {
                LjMapIconButton(
                    icon = LjIcons.MoreVert,
                    contentDescription = stringResource(R.string.map_fab_more_cd),
                    containerColor = ActivityState.IDLE.containerColor(MaterialTheme.colorScheme),
                    contentColor = ActivityState.IDLE.contentColor(MaterialTheme.colorScheme),
                    onClick = { moreOpen = true },
                )
                DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4),
                    ) {
                        shown.filter { it in folded }.forEach { feature ->
                            FeatureFab(
                                feature,
                                uiState,
                                {
                                    moreOpen = false
                                    onAction(it)
                                },
                                {
                                    moreOpen = false
                                    onToggleSearch()
                                },
                            )
                        }
                    }
                }
            }
        }

        // Walk and replay own their Stop controls, so Clear map covers only the markers they do not.
        if (uiState.hasClearableContent) {
            LjMapIconButton(
                icon = LjIcons.Delete,
                contentDescription = stringResource(R.string.map_fab_clear_map_cd),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onClick = { onAction(MapAction.ClearMap) },
            )
        }

        val progress = uiState.routeProgress
        if (uiState.isRouteReplay && progress != null) {
            RouteProgressBadgeInMapFabSlot(
                label = progress.label,
                contentDescription = routeProgressStopContentDescription(progress.current, progress.total),
            )
        }
    }
}

private val FabGap = UiConstants.FAB_CONTAINER_SIZE / 4

private val MapUiState.hasClearableContent: Boolean
    get() = !isRoaming && (roamingPreviewWaypoints != null || pendingTapPosition != null)

private fun MapUiState.isFabShown(feature: AppFeature): Boolean {
    val enabled = feature in enabledMapFeatures
    return when (feature) {
        AppFeature.FAVORITES, AppFeature.SEARCH, AppFeature.PASTE_COORDINATES, AppFeature.DRAW_LINE -> enabled
        AppFeature.ROUTES -> enabled || isRouteReplay
        AppFeature.ROAMING ->
            (enabled || isRoaming || isRoamingSheetMinimized) &&
                (isRoaming || !(isRouteReplay && mockLocationState == MockLocationState.RUNNING))
        else -> false
    }
}

private fun MapUiState.isFabActive(feature: AppFeature): Boolean =
    when (feature) {
        AppFeature.ROUTES -> isRouteReplay
        AppFeature.ROAMING -> isRoaming || isRoamingSheetMinimized
        AppFeature.DRAW_LINE -> isDrawLineActive
        else -> false
    }

/** Feature buttons that fit under [maxHeight] after My location, walk, Clear map and the progress badge. */
private fun fabSlotsLeft(
    maxHeight: Dp,
    uiState: MapUiState,
): Int {
    val fixed =
        1 + (if (uiState.walkTarget != null) 1 else 0) + (if (uiState.hasClearableContent) 1 else 0) +
            (if (uiState.isRouteReplay && uiState.routeProgress != null) 1 else 0)
    return fabSlotCount(maxHeight) - fixed
}

internal fun fabSlotCount(maxHeight: Dp): Int = ((maxHeight + FabGap) / (UiConstants.FAB_CONTAINER_SIZE + FabGap)).toInt()

/**
 * Features to move into the More menu so [shown] fits in [slots]. The More button takes one slot.
 * Folds from the end of the user's order and never folds a [pinned] (running) feature.
 */
internal fun foldedFabFeatures(
    shown: List<AppFeature>,
    pinned: Set<AppFeature>,
    slots: Int,
): Set<AppFeature> {
    if (shown.size <= slots) return emptySet()
    val toFold = shown.size - (slots - 1).coerceAtLeast(0)
    return shown
        .asReversed()
        .filter { it !in pinned }
        .take(toFold)
        .toSet()
}

@Composable
private fun FeatureFab(
    feature: AppFeature,
    uiState: MapUiState,
    onAction: (MapAction) -> Unit,
    onToggleSearch: () -> Unit,
) {
    val enabled = feature in uiState.enabledMapFeatures
    when (feature) {
        AppFeature.FAVORITES -> {
            if (enabled) {
                LjMapIconButton(
                    icon = LjIcons.Favorite,
                    contentDescription = stringResource(R.string.map_fab_open_favorites_cd),
                    containerColor = ActivityState.IDLE.containerColor(MaterialTheme.colorScheme),
                    contentColor = ActivityState.IDLE.contentColor(MaterialTheme.colorScheme),
                    onClick = { onAction(MapAction.OpenFavoritesPicker) },
                )
            }
        }

        // Routes — expandable: icon always, stop/pause expand when replay active
        AppFeature.ROUTES -> {
            if (enabled || uiState.isRouteReplay) {
                val routeState = activityState(uiState.isRouteReplay, uiState.isRoutePaused)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4),
                ) {
                    AnimatedVisibility(visible = uiState.isRouteReplay && uiState.isRouteControlsExpanded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4)) {
                            val stopConfirm = rememberStopConfirm()
                            LjMapIconButton(
                                icon = if (stopConfirm.armed) LjIcons.Check else LjIcons.Stop,
                                contentDescription =
                                    if (stopConfirm.armed) {
                                        stringResource(DesignR.string.stop_confirm_again_cd)
                                    } else {
                                        stringResource(R.string.map_fab_stop_route_cd)
                                    },
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                onClick = { stopConfirm.tap { onAction(MapAction.StopRouteReplay) } },
                            )
                            LjMapIconButton(
                                icon = if (uiState.isRoutePaused) LjIcons.PlayArrow else LjIcons.Pause,
                                contentDescription =
                                    stringResource(
                                        if (uiState.isRoutePaused) {
                                            R.string.map_fab_resume_route_cd
                                        } else {
                                            R.string.map_fab_pause_route_cd
                                        },
                                    ),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = {
                                    if (uiState.isRoutePaused) {
                                        onAction(MapAction.ResumeRouteReplay)
                                    } else {
                                        onAction(MapAction.PauseRouteReplay)
                                    }
                                },
                            )
                            if (!uiState.hideTeleportFeatures && uiState.showRouteJumpButtons) {
                                LjMapIconButton(
                                    icon = LjIcons.SkipPrevious,
                                    contentDescription = stringResource(R.string.map_fab_previous_waypoint_cd),
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = LjSuccess,
                                    onClick = { onAction(MapAction.JumpToPreviousWaypoint) },
                                )
                                LjMapIconButton(
                                    icon = LjIcons.SkipNext,
                                    contentDescription = stringResource(R.string.map_fab_next_waypoint_cd),
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = LjSuccess,
                                    onClick = { onAction(MapAction.JumpToNextWaypoint) },
                                )
                            }
                        }
                    }
                    LjMapIconButton(
                        icon = LjIcons.Route,
                        contentDescription =
                            stringResource(
                                if (uiState.isRouteReplay) {
                                    R.string.map_fab_route_active_cd
                                } else {
                                    R.string.map_fab_open_routes_cd
                                },
                            ),
                        containerColor = routeState.containerColor(MaterialTheme.colorScheme),
                        contentColor = routeState.contentColor(MaterialTheme.colorScheme),
                        onClick = {
                            if (uiState.isRouteReplay) {
                                onAction(MapAction.ToggleRouteControls)
                            } else {
                                onAction(MapAction.OpenRoutesSheet)
                            }
                        },
                    )
                }
            }
        }

        // Roaming — collapsible: compass icon always, pause/resume+stop expand to the left when roaming active
        AppFeature.ROAMING -> {
            val routePlaying =
                uiState.isRouteReplay && uiState.mockLocationState == MockLocationState.RUNNING
            if ((enabled || uiState.isRoaming || uiState.isRoamingSheetMinimized) &&
                (uiState.isRoaming || !routePlaying)
            ) {
                val roamState = activityState(uiState.isRoaming, uiState.isRoamingPaused)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4),
                ) {
                    AnimatedVisibility(visible = uiState.isRoaming && uiState.isRoamingControlsExpanded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(UiConstants.FAB_CONTAINER_SIZE / 4)) {
                            LjMapIconButton(
                                icon = LjIcons.Stop,
                                contentDescription = stringResource(R.string.map_fab_stop_roaming_cd),
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                onClick = { onAction(MapAction.StopRoaming) },
                            )
                            LjMapIconButton(
                                icon = if (uiState.isRoamingPaused) LjIcons.PlayArrow else LjIcons.Pause,
                                contentDescription =
                                    stringResource(
                                        if (uiState.isRoamingPaused) {
                                            R.string.map_fab_resume_roaming_cd
                                        } else {
                                            R.string.map_fab_pause_roaming_cd
                                        },
                                    ),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = {
                                    if (uiState.isRoamingPaused) {
                                        onAction(MapAction.ResumeRoaming)
                                    } else {
                                        onAction(MapAction.PauseRoaming)
                                    }
                                },
                            )
                        }
                    }
                    LjMapIconButton(
                        icon = LjIcons.Explore,
                        contentDescription =
                            when {
                                uiState.isRoaming -> stringResource(R.string.map_fab_roaming_active_cd)
                                uiState.isRoamingSheetMinimized ->
                                    stringResource(R.string.map_fab_expand_roaming_sheet_cd)
                                else -> stringResource(R.string.map_fab_start_roaming_cd)
                            },
                        containerColor =
                            if (!uiState.isRoaming && uiState.isRoamingSheetMinimized) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                roamState.containerColor(MaterialTheme.colorScheme)
                            },
                        contentColor =
                            when {
                                uiState.isRoaming -> roamState.contentColor(MaterialTheme.colorScheme)
                                uiState.isRoamingSheetMinimized -> MaterialTheme.colorScheme.onTertiary
                                else -> roamState.contentColor(MaterialTheme.colorScheme)
                            },
                        onClick = {
                            when {
                                uiState.isRoaming -> onAction(MapAction.ToggleRoamingControls)
                                uiState.isRoamingSheetMinimized -> onAction(MapAction.ExpandRoamingSheet)
                                else -> onAction(MapAction.OpenRoamingSheet)
                            }
                        },
                    )
                }
            }
        }

        AppFeature.SEARCH -> {
            if (enabled) {
                LjMapIconButton(
                    icon = LjIcons.Search,
                    contentDescription = stringResource(R.string.map_fab_search_location_cd),
                    containerColor = ActivityState.IDLE.containerColor(MaterialTheme.colorScheme),
                    contentColor = ActivityState.IDLE.contentColor(MaterialTheme.colorScheme),
                    onClick = onToggleSearch,
                )
            }
        }

        AppFeature.PASTE_COORDINATES -> {
            if (enabled) {
                LjMapIconButton(
                    icon = LjIcons.ContentPaste,
                    contentDescription = stringResource(R.string.map_fab_column_paste_coordinates),
                    containerColor = ActivityState.IDLE.containerColor(MaterialTheme.colorScheme),
                    contentColor = ActivityState.IDLE.contentColor(MaterialTheme.colorScheme),
                    onClick = { onAction(MapAction.OpenPasteCoordinates) },
                )
            }
        }

        AppFeature.DRAW_LINE -> {
            if (enabled) {
                val drawState = activityState(uiState.isDrawLineActive, false)
                LjMapIconButton(
                    icon = LjIcons.Gesture,
                    contentDescription = stringResource(CoreMapR.string.map_draw_line_cd),
                    containerColor = drawState.containerColor(MaterialTheme.colorScheme),
                    contentColor = drawState.contentColor(MaterialTheme.colorScheme),
                    onClick = { onAction(MapAction.ToggleDrawLine) },
                )
            }
        }

        else -> {}
    }
}
