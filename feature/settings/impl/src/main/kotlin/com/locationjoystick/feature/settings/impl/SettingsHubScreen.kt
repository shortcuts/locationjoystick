package com.locationjoystick.feature.settings.impl

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.component.DestinationCardSpec
import com.locationjoystick.core.designsystem.component.DestinationHub
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.feature.settings.api.SettingsExtension
import com.locationjoystick.feature.settings.impl.R

@Composable
internal fun SettingsHubScreen(
    guidedPath: GuidedPath,
    onNavigateBack: () -> Unit,
    onNavigate: (SettingsSection) -> Unit,
    extensions: List<SettingsExtension>,
    onOpenExtension: (String) -> Unit,
    isSpoofing: Boolean,
    onToggleSpoofing: () -> Unit,
    locationLabel: String? = null,
    bottomBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
) {
    LjScaffold(
        title = stringResource(R.string.settings_hub_settings),
        isSpoofing = isSpoofing,
        onToggleSpoofing = onToggleSpoofing,
        locationLabel = locationLabel,
        onNavigationClick = onNavigateBack,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
    ) { paddingValues ->
        DestinationHub(
            paddingValues = paddingValues,
            cards =
                listOf(
                    DestinationCardSpec(
                        icon = LjIcons.Settings,
                        title = stringResource(R.string.settings_hub_general),
                        description = stringResource(R.string.settings_hub_general_desc),
                        onClick = { onNavigate(SettingsSection.GENERAL) },
                    ),
                    DestinationCardSpec(
                        icon = LjIcons.Speed,
                        title = stringResource(R.string.settings_hub_movement_and_gps),
                        description = stringResource(R.string.settings_hub_movement_and_gps_desc),
                        onClick = { onNavigate(SettingsSection.GPS) },
                    ),
                    DestinationCardSpec(
                        icon = LjIcons.MyLocation,
                        title = stringResource(R.string.settings_hub_realism),
                        description = stringResource(R.string.settings_hub_realism_desc),
                        onClick = { onNavigate(SettingsSection.REALISM) },
                    ),
                    DestinationCardSpec(
                        icon = LjIcons.Joystick,
                        title = stringResource(R.string.settings_hub_menus),
                        description = stringResource(R.string.settings_hub_menus_desc),
                        onClick = { onNavigate(SettingsSection.MENUS) },
                    ),
                ) +
                    listOfNotNull(
                        DestinationCardSpec(
                            icon = LjIcons.Visibility,
                            title = stringResource(R.string.settings_hub_screen_helpers),
                            description = stringResource(R.string.settings_hub_screen_helpers_desc),
                            onClick = { onNavigate(SettingsSection.SCREEN_HELPERS) },
                        ).takeIf { showsScreenHelpersCard(guidedPath) },
                    ) +
                    listOf(
                        DestinationCardSpec(
                            icon = LjIcons.Favorite,
                            title = stringResource(R.string.settings_hub_favorites_and_routes),
                            description = stringResource(R.string.settings_hub_favorites_and_routes_desc),
                            onClick = { onNavigate(SettingsSection.FAVORITES_ROUTES) },
                        ),
                        DestinationCardSpec(
                            icon = LjIcons.Explore,
                            title = stringResource(R.string.settings_hub_roaming),
                            description = stringResource(R.string.settings_hub_roaming_desc),
                            onClick = { onNavigate(SettingsSection.ROAMING) },
                        ),
                        DestinationCardSpec(
                            icon = LjIcons.Link,
                            title = stringResource(R.string.settings_hub_capture),
                            description = stringResource(R.string.settings_hub_capture_desc),
                            onClick = { onNavigate(SettingsSection.CAPTURE) },
                        ),
                        DestinationCardSpec(
                            icon = LjIcons.Save,
                            title = stringResource(R.string.settings_hub_backup),
                            description = stringResource(R.string.settings_hub_backup_desc),
                            onClick = { onNavigate(SettingsSection.BACKUP) },
                        ),
                    ) +
                    extensions.map { extension ->
                        DestinationCardSpec(
                            icon = extension.icon,
                            title = extension.title(),
                            description = extension.description(),
                            onClick = { onOpenExtension(extension.id) },
                        )
                    },
        )
    }
}
