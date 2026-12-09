package com.locationjoystick.feature.map.impl

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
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

        uiState.mapFeatureOrder.forEach { feature ->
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

        // ClearMap — visible when there's clearable content
        val hasClearableContent =
            !uiState.isRoaming &&
                (
                    uiState.roamingPreviewWaypoints != null ||
                        uiState.ephemeralWaypoints.isNotEmpty() ||
                        uiState.walkTarget != null ||
                        uiState.pendingTapPosition != null
                )
        if (hasClearableContent) {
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
