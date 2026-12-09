package com.locationjoystick.core.designsystem.component

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.R
import com.locationjoystick.core.designsystem.ljSuccessColor

@StringRes
internal fun navigationIconDescriptionRes(icon: ImageVector): Int =
    if (icon == LjIcons.Menu) R.string.top_bar_open_navigation_menu_cd else R.string.top_bar_navigate_up_cd

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LjTopBar(
    title: String,
    isSpoofing: Boolean,
    onToggleSpoofing: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigationClick: (() -> Unit)? = null,
    navigationIcon: ImageVector = LjIcons.Menu,
    actions: @Composable () -> Unit = {},
    showSpoofToggle: Boolean = true,
    locationLabel: String? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column {
            TopBarLayout(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                        .padding(horizontal = LjSpacing.xs, vertical = LjSpacing.xs),
            ) {
                Box {
                    if (onNavigationClick != null) {
                        IconButton(onClick = onNavigationClick) {
                            Icon(
                                imageVector = navigationIcon,
                                contentDescription = stringResource(navigationIconDescriptionRes(navigationIcon)),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Box {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    if (showSpoofToggle) {
                        val context = LocalContext.current
                        val interactionSource = remember { MutableInteractionSource() }
                        val tint = if (isSpoofing) MaterialTheme.colorScheme.error else ljSuccessColor()
                        val spoofToggleCd =
                            stringResource(
                                if (isSpoofing) {
                                    R.string.top_bar_stop_simulation_cd
                                } else {
                                    R.string.top_bar_start_simulation_cd
                                },
                            )
                        val spoofToggleLabel =
                            when {
                                isSpoofing -> stringResource(R.string.top_bar_stop)
                                locationLabel != null -> stringResource(R.string.top_bar_start_with_location, locationLabel)
                                else -> stringResource(R.string.common_start)
                            }
                        Row(
                            modifier =
                                Modifier
                                    .semantics {
                                        contentDescription = spoofToggleCd
                                    }.combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = LocalIndication.current,
                                        onClick = onToggleSpoofing,
                                        onLongClick = {
                                            if (!isSpoofing && locationLabel != null) {
                                                Toast.makeText(context, locationLabel, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                    ).minimumInteractiveComponentSize()
                                    .padding(horizontal = LjSpacing.sm, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Crossfade(
                                targetState = isSpoofing,
                                animationSpec = tween(150),
                                label = "spoofToggleIcon",
                            ) { spoofing ->
                                Icon(
                                    imageVector = if (spoofing) LjIcons.Stop else LjIcons.PlayArrow,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.padding(end = 3.dp).size(14.dp),
                                )
                            }
                            Text(
                                text = spoofToggleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Children in order: navigation, title, toggle, actions. Navigation and actions keep their natural width. */
@Composable
internal fun TopBarLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val nav = measurables[0].measure(loose)
        val actions = measurables[3].measure(loose)
        val avail = (constraints.maxWidth - nav.width - actions.width).coerceAtLeast(0)
        val title = measurables[1].measure(loose.copy(maxWidth = (avail * TITLE_MAX_SHARE).toInt()))
        val toggle = measurables[2].measure(loose.copy(maxWidth = avail - title.width))
        val height = maxOf(nav.height, title.height, toggle.height, actions.height)
        val toggleMinX = nav.width + title.width
        val toggleMaxX = constraints.maxWidth - actions.width - toggle.width
        val toggleX = ((constraints.maxWidth - toggle.width) / 2).coerceIn(toggleMinX, maxOf(toggleMinX, toggleMaxX))
        layout(constraints.maxWidth, height) {
            nav.placeRelative(0, (height - nav.height) / 2)
            title.placeRelative(nav.width, (height - title.height) / 2)
            toggle.placeRelative(toggleX, (height - toggle.height) / 2)
            actions.placeRelative(constraints.maxWidth - actions.width, (height - actions.height) / 2)
        }
    }
}

private const val TITLE_MAX_SHARE = 0.4f

@Composable
fun LjOverflowMenu(content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(LjIcons.MoreVert, contentDescription = stringResource(R.string.top_bar_more_actions_cd))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            content { expanded = false }
        }
    }
}

/**
 * Section label + divider for grouping items inside [LjOverflowMenu]'s dropdown content.
 * Renders a divider above the label except for the first group in a menu — pass
 * [showDivider] = false for that one.
 */
@Composable
fun LjOverflowMenuSectionLabel(
    text: String,
    showDivider: Boolean = true,
) {
    if (showDivider) LjOverflowMenuDivider()
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = LjSpacing.md, vertical = LjSpacing.sm),
    )
}

/** Divider that sets a destructive menu row apart. The red row carries the risk, so no label. */
@Composable
fun LjOverflowMenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = LjSpacing.xs),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Preview
@Composable
private fun LjTopBarPreview() {
    LjTopBar(
        title = "Map",
        isSpoofing = false,
        onToggleSpoofing = {},
        onNavigationClick = {},
    )
}

@Preview
@Composable
private fun LjOverflowMenuSectionLabelPreview() {
    Surface {
        Column {
            LjOverflowMenuSectionLabel("Export", showDivider = false)
            LjOverflowMenuSectionLabel("Import")
            LjOverflowMenuDivider()
        }
    }
}
