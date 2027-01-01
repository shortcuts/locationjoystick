package com.locationjoystick.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjPillShape
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.LjTheme
import com.locationjoystick.core.designsystem.R
import com.locationjoystick.core.designsystem.ljSuccessColor
import com.locationjoystick.core.designsystem.tabular
import com.locationjoystick.core.model.GuidedPath

/** Space that the app-level status banner and navigation bar cover at the top and bottom of a main screen. */
val LocalMainChromePadding = compositionLocalOf { PaddingValues() }

private val CHROME_MAX_WIDTH = 560.dp
private val NAV_ITEM_SIZE = 52.dp

/**
 * State, place and the one Start/Stop action, floating above every main screen.
 * The advised wait until [waitEndMs] is only a hint, so Start stays enabled during it.
 */
@Composable
fun LjStatusBanner(
    isSpoofing: Boolean,
    place: String?,
    onToggleSpoofing: () -> Unit,
    modifier: Modifier = Modifier,
    waitEndMs: Long = 0L,
) {
    val state = stringResource(if (isSpoofing) R.string.status_banner_on else R.string.status_banner_off)
    val toggleCd =
        stringResource(if (isSpoofing) R.string.top_bar_stop_simulation_cd else R.string.top_bar_start_simulation_cd)
    Surface(
        modifier = modifier.widthIn(max = CHROME_MAX_WIDTH).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = chromeBorder(),
    ) {
        Column {
            Row(
                modifier = Modifier.heightIn(min = 60.dp).padding(start = LjSpacing.md, end = LjSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(LjSpacing.smMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dot = Modifier.size(10.dp)
                if (isSpoofing) {
                    Box(dot.background(ljSuccessColor(), CircleShape))
                } else {
                    Box(dot.border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
                }
                Column(modifier = Modifier.weight(1f).padding(vertical = LjSpacing.xs)) {
                    if (place != null) {
                        Text(state, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = place ?: state,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val buttonModifier = Modifier.semantics { contentDescription = toggleCd }
                if (isSpoofing) {
                    LjOutlinedButton(onClick = onToggleSpoofing, modifier = buttonModifier) { Text(stringResource(R.string.top_bar_stop)) }
                } else {
                    LjButton(onClick = onToggleSpoofing, modifier = buttonModifier) { Text(stringResource(R.string.common_start)) }
                }
            }
            rememberStandingWaitLabel(waitEndMs)?.let { wait ->
                Text(
                    text = wait,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = LjSpacing.md, end = LjSpacing.md, bottom = LjSpacing.smMd),
                )
            }
        }
    }
}

/** One round button of [LjFloatingNavBar]. The label is read out, not drawn. */
data class LjNavItem(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** Two round buttons on each side of a search pill. [searchLabel] is read out: the pill is too narrow to draw it. */
@Composable
fun LjFloatingNavBar(
    leading: List<LjNavItem>,
    trailing: List<LjNavItem>,
    searchLabel: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.widthIn(max = CHROME_MAX_WIDTH).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading.forEach { NavCircle(it) }
        Surface(
            onClick = onSearch,
            modifier =
                Modifier.weight(1f).height(NAV_ITEM_SIZE).semantics {
                    role = Role.Button
                    contentDescription = searchLabel
                },
            shape = LjPillShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            border = chromeBorder(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = LjSpacing.smMd),
                horizontalArrangement = Arrangement.spacedBy(LjSpacing.sm, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(LjIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.nav_bar_search),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing.forEach { NavCircle(it) }
    }
}

@Composable
private fun NavCircle(item: LjNavItem) {
    Surface(
        selected = item.selected,
        onClick = item.onClick,
        modifier =
            Modifier.size(NAV_ITEM_SIZE).semantics {
                role = Role.Tab
                contentDescription = item.label
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (item.selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else chromeBorder(),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(item.icon, contentDescription = null) }
    }
}

@Composable
private fun chromeBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

/**
 * Scaffold for a screen that the navigation bar opens. It leaves room for the app-level banner and bar.
 * Content scrolls under the bar, so a list puts the bottom padding inside its own content padding.
 */
@Composable
fun LjMainScaffold(
    title: String?,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val chrome = LocalMainChromePadding.current
    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                Spacer(Modifier.height(chrome.calculateTopPadding()))
                if (title != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 20.dp, end = LjSpacing.smMd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        actions()
                    }
                }
            }
        },
        bottomBar = { Spacer(Modifier.height(chrome.calculateBottomPadding())) },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        content = content,
    )
}

@Preview
@Composable
private fun LjMainChromePreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT) {
        Column(verticalArrangement = Arrangement.spacedBy(LjSpacing.md)) {
            LjStatusBanner(isSpoofing = false, place = "Tokyo, Japan", onToggleSpoofing = {})
            LjStatusBanner(isSpoofing = true, place = "Tokyo, Japan", onToggleSpoofing = {})
            LjFloatingNavBar(
                leading = listOf(LjNavItem(LjIcons.Map, "Map", true) {}, LjNavItem(LjIcons.Route, "Routes", false) {}),
                trailing = listOf(LjNavItem(LjIcons.Favorite, "Favorites", false) {}, LjNavItem(LjIcons.Menu, "More", false) {}),
                searchLabel = "Search a place",
                onSearch = {},
            )
        }
    }
}
