package com.locationjoystick.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.LjTheme
import com.locationjoystick.core.designsystem.LocalGuidedPath
import com.locationjoystick.core.designsystem.R
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.LatLng
import kotlinx.coroutines.flow.Flow

@Composable
fun LjRouteStartCheckboxes(
    loop: Boolean,
    onLoopChange: (Boolean) -> Unit,
    reverse: Boolean,
    onReverseChange: (Boolean) -> Unit,
    returnToLocation: Boolean,
    onReturnToLocationChange: (Boolean) -> Unit,
    followRoads: Boolean,
    onFollowRoadsChange: (Boolean) -> Unit,
    planting: Boolean,
    onPlantingChange: (Boolean) -> Unit,
    walkBack: Boolean = false,
    onWalkBackChange: ((Boolean) -> Unit)? = null,
    teleportBetweenWaypoints: Boolean = false,
    onTeleportBetweenWaypointsChange: (Boolean) -> Unit = {},
    teleportBetweenDelaySecondsText: String =
        AppConstants.RouteConstants.TELEPORT_BETWEEN_DEFAULT_DELAY_SECONDS.toString(),
    onTeleportBetweenDelaySecondsTextChange: (String) -> Unit = {},
    hideTeleport: Boolean = false,
    enabled: Boolean = true,
    isTeleportRoute: Boolean = false,
    plantingLocked: Boolean = false,
    followRoadsLocked: Boolean = false,
    textColor: Color = Color.Unspecified,
) {
    // Drop the 48.dp checkbox min size so Loop/Planting/Reverse/Return/Follow roads/
    // Teleport between waypoints fit a phone sheet without scrolling past Start.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LjSelectionRow(
                mode = LjSelectionMode.Multi,
                title = stringResource(R.string.route_start_options_loop),
                checked = loop || planting,
                enabled = enabled && !returnToLocation && !planting,
                onCheckedChange = onLoopChange,
                textColor = textColor,
            )
            if (onWalkBackChange != null && loop && !planting && !isTeleportRoute) {
                LjSelectionRow(
                    mode = LjSelectionMode.Multi,
                    title = stringResource(R.string.route_start_options_walk_back),
                    checked = walkBack,
                    enabled = enabled,
                    onCheckedChange = onWalkBackChange,
                    textColor = textColor,
                    modifier = Modifier.padding(start = LjSpacing.lg),
                )
            }
            if (LocalGuidedPath.current.showsPlanting) {
                LjSelectionRow(
                    mode = LjSelectionMode.Multi,
                    title = stringResource(R.string.lj_route_start_options_planting),
                    checked = planting,
                    enabled = enabled && !isTeleportRoute && !plantingLocked,
                    onCheckedChange = onPlantingChange,
                    textColor = textColor,
                )
            }
            LjSelectionRow(
                mode = LjSelectionMode.Multi,
                title = stringResource(R.string.route_start_options_reverse),
                checked = reverse,
                enabled = enabled,
                onCheckedChange = onReverseChange,
                textColor = textColor,
            )
            LjSelectionRow(
                mode = LjSelectionMode.Multi,
                title = stringResource(R.string.lj_route_start_options_return_to_location),
                checked = returnToLocation && !planting,
                enabled = enabled && !loop && !planting,
                onCheckedChange = onReturnToLocationChange,
                textColor = textColor,
            )
            LjSelectionRow(
                mode = LjSelectionMode.Multi,
                title = stringResource(R.string.lj_route_start_options_follow_roads),
                checked = followRoads,
                enabled = enabled && !isTeleportRoute && !followRoadsLocked,
                onCheckedChange = onFollowRoadsChange,
                textColor = textColor,
            )
            if (!hideTeleport && !isTeleportRoute) {
                LjSelectionRow(
                    mode = LjSelectionMode.Multi,
                    title = stringResource(R.string.lj_route_start_options_teleport_between_waypoints),
                    checked = teleportBetweenWaypoints,
                    enabled = enabled,
                    onCheckedChange = onTeleportBetweenWaypointsChange,
                    textColor = textColor,
                )
                if (teleportBetweenWaypoints) {
                    OutlinedTextField(
                        value = teleportBetweenDelaySecondsText,
                        onValueChange = { text ->
                            if (text.isEmpty() || text.all { it.isDigit() }) {
                                onTeleportBetweenDelaySecondsTextChange(text.take(3))
                            }
                        },
                        enabled = enabled,
                        singleLine = true,
                        label = { Text(stringResource(R.string.lj_route_start_options_delay_s)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(start = LjSpacing.lg + LjSpacing.sm, end = LjSpacing.sm),
                    )
                }
            }
        }
    }
}

@Composable
fun LjRouteStartOptions(
    loop: Boolean,
    onLoopChange: (Boolean) -> Unit,
    reverse: Boolean,
    onReverseChange: (Boolean) -> Unit,
    returnToLocation: Boolean,
    onReturnToLocationChange: (Boolean) -> Unit,
    followRoads: Boolean,
    onFollowRoadsChange: (Boolean) -> Unit,
    planting: Boolean,
    onPlantingChange: (Boolean) -> Unit,
    walkBack: Boolean = false,
    onWalkBackChange: ((Boolean) -> Unit)? = null,
    teleportBetweenWaypoints: Boolean = false,
    onTeleportBetweenWaypointsChange: (Boolean) -> Unit = {},
    teleportBetweenDelaySecondsText: String =
        AppConstants.RouteConstants.TELEPORT_BETWEEN_DEFAULT_DELAY_SECONDS.toString(),
    onTeleportBetweenDelaySecondsTextChange: (String) -> Unit = {},
    onTeleportAndStart: () -> Unit,
    onCancel: () -> Unit,
    onStart: () -> Unit,
    hideTeleport: Boolean = false,
    isTeleportRoute: Boolean = false,
    plantingLocked: Boolean = false,
    followRoadsLocked: Boolean = false,
    textColor: Color = Color.Unspecified,
    isStarting: Boolean = false,
    optionsSummary: String? = null,
    optionsExpanded: Boolean = true,
    onOptionsExpandedChange: ((Boolean) -> Unit)? = null,
    teleportTarget: LatLng? = null,
    cooldownFor: ((LatLng) -> Flow<Pair<Long, Double>?>)? = null,
) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        if (onOptionsExpandedChange != null) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    optionsSummary.orEmpty(),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                LjTextButton(onClick = { onOptionsExpandedChange(!optionsExpanded) }) {
                    Text(stringResource(R.string.route_start_options_toggle))
                    Icon(if (optionsExpanded) LjIcons.ExpandLess else LjIcons.ExpandMore, contentDescription = null)
                }
            }
        }
        if (optionsExpanded) {
            LjRouteStartCheckboxes(
                loop = loop,
                onLoopChange = onLoopChange,
                reverse = reverse,
                onReverseChange = onReverseChange,
                returnToLocation = returnToLocation,
                onReturnToLocationChange = onReturnToLocationChange,
                followRoads = followRoads,
                onFollowRoadsChange = onFollowRoadsChange,
                isTeleportRoute = isTeleportRoute,
                plantingLocked = plantingLocked,
                followRoadsLocked = followRoadsLocked,
                planting = planting,
                onPlantingChange = onPlantingChange,
                walkBack = walkBack,
                onWalkBackChange = onWalkBackChange,
                teleportBetweenWaypoints = teleportBetweenWaypoints,
                onTeleportBetweenWaypointsChange = onTeleportBetweenWaypointsChange,
                teleportBetweenDelaySecondsText = teleportBetweenDelaySecondsText,
                onTeleportBetweenDelaySecondsTextChange = onTeleportBetweenDelaySecondsTextChange,
                hideTeleport = hideTeleport,
                textColor = textColor,
            )
        }
        Spacer(Modifier.height(LjSpacing.sm))
        // Hops reach the first stop by a jump too, so walking there is not on offer.
        val walkOffered = !isTeleportRoute && !teleportBetweenWaypoints
        if (!hideTeleport) {
            TeleportCooldownBadge(teleportTarget, cooldownFor, Modifier.padding(bottom = LjSpacing.xs))
            LjButton(onClick = onTeleportAndStart, enabled = !isStarting, modifier = Modifier.fillMaxWidth()) {
                StartLabel(stringResource(R.string.route_start_teleport_and_start), isStarting, textColor)
            }
            if (walkOffered) {
                Spacer(Modifier.height(LjSpacing.sm))
                LjOutlinedButton(onClick = onStart, enabled = !isStarting, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.route_start_walk_and_start), color = textColor)
                }
            }
        } else {
            LjButton(onClick = onStart, enabled = !isStarting, modifier = Modifier.fillMaxWidth()) {
                StartLabel(stringResource(R.string.route_start_walk_and_start), isStarting, textColor)
            }
        }
        LjTextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.route_start_options_cancel), color = textColor)
        }
    }
}

@Composable
private fun StartLabel(
    label: String,
    isStarting: Boolean,
    textColor: Color,
) {
    if (isStarting) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
    } else {
        Text(label, color = textColor)
    }
}

@Preview(showBackground = true, name = "Dark")
@Composable
private fun LjRouteStartOptionsPreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT) {
        LjRouteStartOptions(
            loop = true,
            onLoopChange = {},
            reverse = false,
            onReverseChange = {},
            returnToLocation = false,
            onReturnToLocationChange = {},
            followRoads = false,
            onFollowRoadsChange = {},
            planting = false,
            onPlantingChange = {},
            onTeleportAndStart = {},
            onCancel = {},
            onStart = {},
        )
    }
}

@Preview(showBackground = true, name = "Collapsed")
@Composable
private fun LjRouteStartOptionsCollapsedPreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT) {
        LjRouteStartOptions(
            loop = true,
            onLoopChange = {},
            reverse = false,
            onReverseChange = {},
            returnToLocation = false,
            onReturnToLocationChange = {},
            followRoads = false,
            onFollowRoadsChange = {},
            planting = false,
            onPlantingChange = {},
            onTeleportAndStart = {},
            onCancel = {},
            onStart = {},
            optionsSummary = "Loop, Follow roads",
            optionsExpanded = false,
            onOptionsExpandedChange = {},
        )
    }
}

@Preview(showBackground = true, name = "Light")
@Composable
private fun LjRouteStartOptionsLightPreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT, darkTheme = false) {
        LjRouteStartOptions(
            loop = true,
            onLoopChange = {},
            reverse = false,
            onReverseChange = {},
            returnToLocation = false,
            onReturnToLocationChange = {},
            followRoads = false,
            onFollowRoadsChange = {},
            planting = false,
            onPlantingChange = {},
            onTeleportAndStart = {},
            onCancel = {},
            onStart = {},
        )
    }
}

@Preview(showBackground = true, name = "Dark")
@Composable
private fun LjRouteStartCheckboxesPreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT) {
        LjRouteStartCheckboxes(
            loop = true,
            onLoopChange = {},
            reverse = false,
            onReverseChange = {},
            returnToLocation = false,
            onReturnToLocationChange = {},
            followRoads = false,
            onFollowRoadsChange = {},
            planting = false,
            onPlantingChange = {},
        )
    }
}
