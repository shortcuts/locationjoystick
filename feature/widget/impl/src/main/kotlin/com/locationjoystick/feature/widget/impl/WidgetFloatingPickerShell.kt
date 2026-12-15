package com.locationjoystick.feature.widget.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.LjSuccess
import com.locationjoystick.core.designsystem.component.DeleteItemType
import com.locationjoystick.core.designsystem.component.ListSearchField
import com.locationjoystick.core.designsystem.component.LjTextButton
import com.locationjoystick.core.designsystem.component.SavedItemSortMenu
import com.locationjoystick.core.model.SavedItemSortMode
import com.locationjoystick.feature.widget.impl.R
import com.locationjoystick.core.designsystem.R as DesignR

@Composable
internal fun overlaySheetShape(): CornerBasedShape =
    MaterialTheme.shapes.large.copy(
        bottomStart = ZeroCornerSize,
        bottomEnd = ZeroCornerSize,
    )

@Composable
internal fun FloatingPickerShell(
    title: String,
    onDismiss: () -> Unit,
    hasBack: Boolean,
    onBack: () -> Unit,
    searchEnabled: Boolean = false,
    searchVisible: Boolean = false,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onToggleSearch: () -> Unit = {},
    showShareCurrentLocation: Boolean = false,
    onShareCurrentLocation: () -> Unit = {},
    sortMode: SavedItemSortMode? = null,
    onSortModeSelected: (SavedItemSortMode) -> Unit = {},
    manualOrderActive: Boolean = false,
    searchLabel: String = stringResource(R.string.widget_search),
    compactOverlay: Boolean = false,
    minimized: Boolean = false,
    onToggleMinimize: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (compactOverlay) {
        CompactFloatingPickerShell(
            title = title,
            colors = colors,
            minimized = minimized,
            onToggleMinimize = onToggleMinimize,
            onDismiss = onDismiss,
            content = content,
        )
        return
    }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f))
                .clickable { if (hasBack) onBack() else onDismiss() },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(LjSpacing.md)
                    .background(colors.background, MaterialTheme.shapes.medium)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    .clickable { /* consume touches inside panel */ },
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(LjSpacing.md),
                ) {
                    FloatingPickerTitleRow(
                        title = title,
                        colors = colors,
                        hasBack = hasBack,
                        onBack = onBack,
                        searchEnabled = searchEnabled,
                        searchVisible = searchVisible,
                        onToggleSearch = onToggleSearch,
                        showShareCurrentLocation = showShareCurrentLocation,
                        onShareCurrentLocation = onShareCurrentLocation,
                        sortMode = sortMode,
                        onSortModeSelected = onSortModeSelected,
                        manualOrderActive = manualOrderActive,
                        onDismiss = onDismiss,
                        onToggleMinimize = null,
                        minimized = false,
                    )
                    if (!hasBack && searchEnabled && searchVisible) {
                        ListSearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            label = searchLabel,
                            autoFocus = true,
                            modifier = Modifier.padding(top = LjSpacing.sm),
                        )
                    }
                    Spacer(Modifier.height(LjSpacing.smMd))
                    content()
                }
            }
        }
    }
}

// Overlay window is wrap-content, so LocalWindowInfo reports the window, not the screen.
@Suppress("ConfigurationScreenWidthHeight")
@Composable
private fun CompactFloatingPickerShell(
    title: String,
    colors: ColorScheme,
    minimized: Boolean,
    onToggleMinimize: (() -> Unit)?,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).dp
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    colors.background,
                    overlaySheetShape(),
                ).navigationBarsPadding()
                .imePadding()
                .padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
            FloatingPickerTitleRow(
                title = title,
                colors = colors,
                hasBack = false,
                onBack = onDismiss,
                searchEnabled = false,
                searchVisible = false,
                onToggleSearch = {},
                sortMode = null,
                onSortModeSelected = {},
                manualOrderActive = false,
                onDismiss = onDismiss,
                onToggleMinimize = onToggleMinimize,
                minimized = minimized,
            )
            if (minimized) {
                Text(
                    text = stringResource(R.string.widget_panel_content_switch_apps_to_copy_then_expand_to_paste),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LjSpacing.sm),
                )
            } else {
                Spacer(Modifier.height(LjSpacing.sm))
            }
            // Keep the form composed while shrunk so pasted text is not reset.
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (minimized) {
                                Modifier.size(0.dp).clipToBounds()
                            } else {
                                Modifier.heightIn(max = maxHeight)
                            },
                        ),
                content = content,
            )
        }
    }
}

@Composable
private fun FloatingPickerTitleRow(
    title: String,
    colors: ColorScheme,
    hasBack: Boolean,
    onBack: () -> Unit,
    searchEnabled: Boolean,
    searchVisible: Boolean,
    onToggleSearch: () -> Unit,
    showShareCurrentLocation: Boolean = false,
    onShareCurrentLocation: () -> Unit = {},
    sortMode: SavedItemSortMode?,
    onSortModeSelected: (SavedItemSortMode) -> Unit,
    manualOrderActive: Boolean,
    onDismiss: () -> Unit,
    onToggleMinimize: (() -> Unit)?,
    minimized: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasBack) {
            IconButton(onClick = onBack) {
                Icon(LjIcons.ArrowBack, contentDescription = stringResource(R.string.widget_panel_content_back), tint = colors.onBackground)
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (!hasBack && showShareCurrentLocation) {
            IconButton(onClick = onShareCurrentLocation) {
                Icon(
                    imageVector = LjIcons.Share,
                    contentDescription = stringResource(R.string.widget_panel_content_share_current_location),
                    tint = colors.onBackground,
                )
            }
        }
        if (!hasBack && sortMode != null) {
            SavedItemSortMenu(selected = sortMode, onSelected = onSortModeSelected, manualOrderActive = manualOrderActive)
        }
        if (!hasBack && searchEnabled) {
            IconButton(onClick = onToggleSearch) {
                Icon(
                    imageVector = LjIcons.Search,
                    contentDescription =
                        if (searchVisible) {
                            stringResource(
                                R.string.widget_hide_search,
                            )
                        } else {
                            stringResource(R.string.widget_search)
                        },
                    tint = if (searchVisible) LjSuccess else colors.onBackground,
                )
            }
        }
        if (onToggleMinimize != null) {
            IconButton(onClick = onToggleMinimize) {
                Icon(
                    imageVector = if (minimized) LjIcons.ExpandLess else LjIcons.ExpandMore,
                    contentDescription =
                        if (minimized) {
                            stringResource(
                                R.string.widget_expand_paste_box,
                            )
                        } else {
                            stringResource(R.string.widget_shrink_paste_box)
                        },
                    tint = colors.onBackground,
                )
            }
        }
        if (!hasBack) {
            IconButton(onClick = onDismiss) {
                Icon(LjIcons.Close, contentDescription = stringResource(R.string.widget_panel_content_close), tint = colors.onBackground)
            }
        }
    }
}

// A Dialog needs an activity window token, which this service overlay lacks; a Popup attaches to the overlay window.
@Composable
internal fun WidgetRenameDialog(
    title: String,
    text: String,
    onTextChange: (String) -> Unit,
    onConfirm: (trimmedName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.widthIn(min = 280.dp).padding(LjSpacing.lg)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(LjSpacing.md))
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    label = { Text(stringResource(R.string.widget_panel_content_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(LjSpacing.md))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    LjTextButton(onClick = onDismiss) { Text(stringResource(R.string.widget_panel_content_cancel)) }
                    LjTextButton(enabled = text.isNotBlank(), onClick = { onConfirm(text.trim()) }) {
                        Text(stringResource(R.string.widget_panel_content_save))
                    }
                }
            }
        }
    }
}

@Composable
internal fun WidgetDeleteConfirmDialog(
    name: String,
    itemType: DeleteItemType,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.widthIn(min = 280.dp).padding(LjSpacing.lg)) {
                Text(stringResource(DesignR.string.delete_confirm_dialog_title, name), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(LjSpacing.md))
                Text(stringResource(itemType.messageRes))
                Spacer(Modifier.height(LjSpacing.md))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    LjTextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.delete_confirm_dialog_cancel)) }
                    LjTextButton(onClick = onConfirm) {
                        Text(stringResource(DesignR.string.delete_confirm_dialog_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
