package com.locationjoystick.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.locationjoystick.core.common.util.InstalledApp
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val LAUNCH_ICON_PX = 96

/** Card that shows the picked app and opens the list of installed apps; null means None. */
@Composable
fun LaunchAppPicker(
    title: String,
    apps: List<InstalledApp>,
    selected: InstalledApp?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    if (showSheet) {
        LaunchAppSheet(
            title = title,
            apps = apps,
            selectedPackage = selected?.packageName,
            onSelect = { pkg ->
                showSheet = false
                onSelect(pkg)
            },
            onDismiss = { showSheet = false },
        )
    }
    LjCard(onClick = { showSheet = true }, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(LjSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LjSpacing.md),
        ) {
            AppIcon(selected?.packageName)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    selected?.label ?: stringResource(R.string.launch_app_none),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Icon(LjIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AppIcon(packageName: String?) {
    val context = LocalContext.current
    val iconState =
        produceState<ImageBitmap?>(null, packageName) {
            value =
                packageName?.let {
                    withContext(Dispatchers.Default) {
                        runCatching {
                            context.packageManager
                                .getApplicationIcon(it)
                                .toBitmap(LAUNCH_ICON_PX, LAUNCH_ICON_PX)
                                .asImageBitmap()
                        }.getOrNull()
                    }
                }
        }
    val icon = iconState.value
    if (icon != null) {
        Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(40.dp))
    } else {
        Icon(
            LjIcons.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(40.dp).padding(LjSpacing.sm),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaunchAppSheet(
    title: String,
    apps: List<InstalledApp>,
    selectedPackage: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    LjModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm),
        )
        LazyColumn {
            item {
                LaunchAppRow(null, stringResource(R.string.launch_app_none), selectedPackage == null) {
                    onSelect(null)
                }
            }
            items(apps, key = { it.packageName }) { app ->
                LaunchAppRow(app, app.label, app.packageName == selectedPackage) { onSelect(app.packageName) }
            }
        }
    }
}

@Composable
private fun LaunchAppRow(
    app: InstalledApp?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LjSpacing.md),
    ) {
        AppIcon(app?.packageName)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        RadioButton(selected = selected, onClick = null)
    }
}
