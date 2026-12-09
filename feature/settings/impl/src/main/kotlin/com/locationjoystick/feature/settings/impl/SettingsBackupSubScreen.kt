package com.locationjoystick.feature.settings.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.component.LjOutlinedButton
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.feature.settings.impl.R

@Composable
internal fun SettingsBackupSubScreen(
    onNavigateBack: () -> Unit,
    isSpoofing: Boolean,
    onToggleSpoofing: () -> Unit,
    locationLabel: String? = null,
    onAction: (SettingsAction) -> Unit,
    bottomBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
) {
    LjScaffold(
        title = stringResource(R.string.settings_hub_backup),
        isSpoofing = isSpoofing,
        onToggleSpoofing = onToggleSpoofing,
        locationLabel = locationLabel,
        onNavigationClick = onNavigateBack,
        navigationIcon = LjIcons.ArrowBack,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(settingsScrollPadding()),
        ) {
            BackupActionGroup(
                title = stringResource(R.string.settings_hub_export),
                actions =
                    listOf(
                        R.string.settings_export_via_qr_code to SettingsAction.QrShare,
                        R.string.settings_export_settings to SettingsAction.Export,
                    ),
                onAction = onAction,
            )
            SettingsSectionDivider()
            BackupActionGroup(
                title = stringResource(R.string.settings_hub_import),
                actions =
                    listOf(
                        R.string.settings_import_from_qr_code to SettingsAction.QrScan,
                        R.string.settings_import_via_code to SettingsAction.QrEnterCode,
                        R.string.settings_import_from_file to SettingsAction.Import,
                        R.string.settings_import_from_gps_joystick to SettingsAction.ImportGpsJoystick,
                        R.string.settings_import_from_yamla to SettingsAction.ImportYamla,
                    ),
                onAction = onAction,
            )
            SettingsSectionDivider()
            LjOutlinedButton(
                onClick = { onAction(SettingsAction.ResetAllData) },
                destructive = true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(LjIcons.Delete, contentDescription = null)
                Spacer(Modifier.width(LjSpacing.xs))
                Text(stringResource(R.string.settings_reset_all_data))
            }
        }
    }
}

@Composable
private fun BackupActionGroup(
    title: String,
    actions: List<Pair<Int, SettingsAction>>,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSectionHeader(title)
    Spacer(Modifier.height(LjSpacing.sm))
    Column(verticalArrangement = Arrangement.spacedBy(LjSpacing.sm)) {
        actions.forEach { (label, action) ->
            LjOutlinedButton(onClick = { onAction(action) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(label))
            }
        }
    }
}
