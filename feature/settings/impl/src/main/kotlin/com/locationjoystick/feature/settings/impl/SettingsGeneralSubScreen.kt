package com.locationjoystick.feature.settings.impl

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import com.locationjoystick.core.common.util.InstalledApp
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.component.LaunchAppPicker
import com.locationjoystick.core.designsystem.component.LjLanguageDropdown
import com.locationjoystick.core.designsystem.component.LjOutlinedButton
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.core.designsystem.component.LjSelectionMode
import com.locationjoystick.core.designsystem.component.LjSelectionRow
import com.locationjoystick.core.designsystem.component.LjSelectionStyle
import com.locationjoystick.core.model.AppLanguage
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.ThemeMode
import com.locationjoystick.feature.settings.impl.R
import com.locationjoystick.core.designsystem.R as DesignR

@Composable
internal fun SettingsGeneralSubScreen(
    screenState: SettingsScreenState,
    launchableApps: List<InstalledApp>,
    languageTag: String? = null,
    onNavigateBack: () -> Unit,
    isSpoofing: Boolean,
    onToggleSpoofing: () -> Unit,
    locationLabel: String? = null,
    onAction: (SettingsAction) -> Unit,
    bottomBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
) {
    LjScaffold(
        title = stringResource(R.string.settings_general_general),
        isSpoofing = isSpoofing,
        onToggleSpoofing = onToggleSpoofing,
        locationLabel = locationLabel,
        onNavigationClick = onNavigateBack,
        navigationIcon = LjIcons.ArrowBack,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when (screenState) {
                SettingsScreenState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                is SettingsScreenState.Loaded -> {
                    val uiState = screenState.state
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(settingsScrollPadding()),
                    ) {
                        GuidedPathSection(uiState, onAction)
                        SettingsSectionDivider()
                        LaunchAfterStartSection(uiState, launchableApps, onAction)
                        SettingsSectionDivider()
                        LanguageSection(languageTag, onAction)
                        SettingsSectionDivider()
                        ThemeSection(uiState, onAction)
                        SettingsSectionDivider()
                        MapSourceSection(uiState, onAction)
                        SettingsSectionDivider()
                        GeocodingSection(uiState, onAction)
                        SettingsSectionDivider()
                        TeleportWalkingSection(uiState, onAction)
                        SettingsSectionDivider()
                        HideAppSection(uiState, onAction)
                        SettingsSectionDivider()
                        ExternalAppsSection(uiState, onAction)
                        SettingsSectionDivider()
                        DebugSection(uiState, onAction)
                    }
                }
            }
        }
    }
}

@Composable
internal fun LanguageSection(
    languageTag: String?,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_language))
    Spacer(Modifier.height(LjSpacing.xs))
    LjLanguageDropdown(
        selected = AppLanguage.fromTag(languageTag),
        onSelect = { language -> onAction(SettingsAction.SetLanguage(language.languageTag)) },
    )
}

@Composable
private fun GuidedPathSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_guided_path))
    Spacer(Modifier.height(LjSpacing.xs))
    Text(
        stringResource(R.string.settings_menus_guided_path_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(LjSpacing.sm))
    Column(verticalArrangement = Arrangement.spacedBy(LjSpacing.sm)) {
        GuidedPath.entries.forEach { path ->
            LjSelectionRow(
                mode = LjSelectionMode.Single,
                style = LjSelectionStyle.Card,
                title = stringResource(path.titleRes()),
                description = stringResource(path.descriptionRes()),
                checked = path == uiState.settings.guidedPath,
                onCheckedChange = { onAction(SettingsAction.SetGuidedPath(path)) },
            )
        }
    }
}

@Composable
private fun LaunchAfterStartSection(
    uiState: SettingsUiState,
    launchableApps: List<InstalledApp>,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(DesignR.string.launch_after_start_section))
    Spacer(Modifier.height(LjSpacing.xs))
    Text(
        stringResource(DesignR.string.launch_after_start_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(LjSpacing.sm))
    LaunchAppPicker(
        title = stringResource(DesignR.string.launch_after_start_title),
        apps = launchableApps,
        selected = launchableApps.find { it.packageName == uiState.launchAfterStartPackage },
        onSelect = { onAction(SettingsAction.SetLaunchAfterStartPackage(it)) },
    )
}

private fun GuidedPath.titleRes(): Int =
    when (this) {
        GuidedPath.DEFAULT -> R.string.settings_menus_guided_path_default
        GuidedPath.POKEMON_GO -> R.string.settings_menus_guided_path_pokemon_go
        GuidedPath.PIKMIN_BLOOM -> R.string.settings_menus_guided_path_pikmin_bloom
    }

private fun GuidedPath.descriptionRes(): Int =
    when (this) {
        GuidedPath.DEFAULT -> R.string.settings_menus_guided_path_default_desc
        GuidedPath.POKEMON_GO -> R.string.settings_menus_guided_path_pokemon_go_desc
        GuidedPath.PIKMIN_BLOOM -> R.string.settings_menus_guided_path_pikmin_bloom_desc
    }

@Composable
private fun MapSourceSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_map_section))
    Spacer(Modifier.height(LjSpacing.xs))
    Text(
        stringResource(R.string.settings_menus_map_source_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(LjSpacing.sm))
    Text(stringResource(R.string.settings_menus_map_source), style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(LjSpacing.xs))
    var sourcePickerExpanded by remember { mutableStateOf(false) }
    var sourcePickerWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    Box(modifier = Modifier.fillMaxWidth()) {
        val chevronRotation by animateFloatAsState(
            targetValue = if (sourcePickerExpanded) 180f else 0f,
            label = "mapSourceChevronRotation",
        )
        LjOutlinedButton(
            onClick = { sourcePickerExpanded = true },
            modifier = Modifier.fillMaxWidth().onSizeChanged { sourcePickerWidth = it.width },
        ) {
            Text(
                mapTileSourceLabel(uiState.settings.mapTileSource),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                LjIcons.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
            )
        }
        // Same width as the button and the same horizontal padding as LjOutlinedButton's content,
        // so item labels line up with the selected label and the check sits under the chevron.
        DropdownMenu(
            expanded = sourcePickerExpanded,
            onDismissRequest = { sourcePickerExpanded = false },
            modifier = Modifier.width(with(density) { sourcePickerWidth.toDp() }),
        ) {
            MapTileSource.entries.forEach { source ->
                val isSelected = source == uiState.settings.mapTileSource
                DropdownMenuItem(
                    text = { Text(mapTileSourceLabel(source)) },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                LjIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    contentPadding = PaddingValues(horizontal = LjSpacing.lg),
                    onClick = {
                        onAction(SettingsAction.SetMapTileSource(source))
                        sourcePickerExpanded = false
                    },
                )
            }
        }
    }
    val sourceNote =
        when (uiState.settings.mapTileSource) {
            MapTileSource.AMAP -> R.string.settings_menus_map_source_amap_note
            MapTileSource.SATELLITE -> R.string.settings_menus_map_source_satellite_note
            MapTileSource.OPENFREEMAP_LIBERTY,
            MapTileSource.OPENFREEMAP_BRIGHT,
            MapTileSource.OPENFREEMAP_POSITRON -> R.string.settings_menus_map_source_openfreemap_note
            MapTileSource.OSM -> null
        }
    if (sourceNote != null) {
        Spacer(Modifier.height(LjSpacing.sm))
        Text(
            stringResource(sourceNote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Provider — default start city", e.g. "OpenStreetMap — Paris, France". */
@Composable
private fun mapTileSourceLabel(source: MapTileSource): String =
    when (source) {
        MapTileSource.OSM ->
            stringResource(
                R.string.settings_menus_map_source_item,
                stringResource(R.string.settings_menus_map_source_osm),
                stringResource(R.string.settings_menus_map_source_osm_default_city),
            )
        MapTileSource.AMAP ->
            stringResource(
                R.string.settings_menus_map_source_item,
                stringResource(R.string.settings_menus_map_source_amap),
                stringResource(R.string.settings_menus_map_source_amap_default_city),
            )
        MapTileSource.SATELLITE ->
            stringResource(
                R.string.settings_menus_map_source_item,
                stringResource(R.string.settings_menus_map_source_satellite),
                stringResource(R.string.settings_menus_map_source_satellite_default_city),
            )
        MapTileSource.OPENFREEMAP_LIBERTY ->
            stringResource(
                R.string.settings_menus_map_source_item,
                stringResource(R.string.settings_menus_map_source_openfreemap_liberty),
                stringResource(R.string.settings_menus_map_source_osm_default_city),
            )
        MapTileSource.OPENFREEMAP_BRIGHT ->
            stringResource(
                R.string.settings_menus_map_source_item,
                stringResource(R.string.settings_menus_map_source_openfreemap_bright),
                stringResource(R.string.settings_menus_map_source_osm_default_city),
            )
        MapTileSource.OPENFREEMAP_POSITRON ->
            stringResource(
                R.string.settings_menus_map_source_item,
                stringResource(R.string.settings_menus_map_source_openfreemap_positron),
                stringResource(R.string.settings_menus_map_source_osm_default_city),
            )
    }

@Composable
private fun ThemeSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_appearance))
    Spacer(Modifier.height(LjSpacing.xs))
    Text(
        stringResource(R.string.settings_menus_switch_to_a_light_theme_for),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(LjSpacing.sm))
    LjSelectionRow(
        mode = LjSelectionMode.Toggle,
        title = stringResource(R.string.settings_menus_light_mode),
        checked = uiState.settings.themeMode == ThemeMode.LIGHT,
        onCheckedChange = { light ->
            onAction(SettingsAction.SetThemeMode(if (light) ThemeMode.LIGHT else ThemeMode.DARK))
        },
    )
}

@Composable
private fun TeleportWalkingSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_teleport_walking))
    Spacer(Modifier.height(LjSpacing.xs))
    LjSelectionRow(
        mode = LjSelectionMode.Multi,
        checked = uiState.settings.hideTeleportFeatures,
        onCheckedChange = { onAction(SettingsAction.SetHideTeleportFeatures(it)) },
        title = stringResource(R.string.settings_menus_hide_teleport_features),
        description = stringResource(R.string.settings_menus_hide_teleport_features_desc),
    )
    Spacer(Modifier.height(LjSpacing.sm))
    LjSelectionRow(
        mode = LjSelectionMode.Multi,
        checked = uiState.settings.hideCooldownHints,
        onCheckedChange = { onAction(SettingsAction.SetHideCooldownHints(it)) },
        title = stringResource(R.string.settings_menus_hide_cooldown_hints),
        description = stringResource(R.string.settings_menus_hide_cooldown_hints_desc),
    )
    Spacer(Modifier.height(LjSpacing.sm))
    LjSelectionRow(
        mode = LjSelectionMode.Multi,
        checked = uiState.settings.floatingMapQuickWalk,
        onCheckedChange = { onAction(SettingsAction.SetFloatingMapQuickWalk(it)) },
        title = stringResource(R.string.settings_menus_floating_map_quick_walk),
        description = stringResource(R.string.settings_menus_floating_map_quick_walk_desc),
    )
}

@Composable
private fun HideAppSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_hide_app))
    Spacer(Modifier.height(LjSpacing.xs))
    LjSelectionRow(
        mode = LjSelectionMode.Multi,
        checked = uiState.settings.hideWidgetOverlay,
        onCheckedChange = { onAction(SettingsAction.SetHideWidgetOverlay(it)) },
        title = stringResource(R.string.settings_menus_hide_floating_widget),
        description = stringResource(R.string.settings_menus_hide_floating_widget_desc),
    )
    Spacer(Modifier.height(LjSpacing.sm))
    LjSelectionRow(
        mode = LjSelectionMode.Multi,
        checked = uiState.settings.hideForegroundNotification,
        onCheckedChange = { onAction(SettingsAction.SetHideForegroundNotification(it)) },
        title = stringResource(R.string.settings_menus_hide_notification_icon),
        description = stringResource(R.string.settings_menus_hide_notification_icon_desc),
    )
}

@Composable
private fun ExternalAppsSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_external_apps))
    Spacer(Modifier.height(LjSpacing.xs))
    LjSelectionRow(
        mode = LjSelectionMode.Toggle,
        checked = uiState.externalTeleportEnabled,
        onCheckedChange = { onAction(SettingsAction.SetExternalTeleportEnabled(it)) },
        title = stringResource(R.string.settings_menus_external_teleport),
        description = stringResource(R.string.settings_menus_external_teleport_desc),
    )
}

@Composable
private fun DebugSection(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(stringResource(R.string.settings_menus_debug))
    Spacer(Modifier.height(LjSpacing.xs))
    LjSelectionRow(
        mode = LjSelectionMode.Multi,
        checked = uiState.settings.debugStatsEnabled,
        onCheckedChange = { onAction(SettingsAction.SetDebugStatsEnabled(it)) },
        title = stringResource(R.string.settings_menus_debug_stats),
        description = stringResource(R.string.settings_menus_debug_stats_desc),
    )
}
