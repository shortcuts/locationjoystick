package com.locationjoystick.app

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.core.net.toUri
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.UiConstants
import com.locationjoystick.core.designsystem.component.DestinationCard
import com.locationjoystick.core.designsystem.component.LjMainScaffold
import com.locationjoystick.core.designsystem.component.WideContentClamp
import com.locationjoystick.feature.group.api.GROUP_ROUTE
import com.locationjoystick.feature.map.api.CAPTURE_ROUTE
import com.locationjoystick.feature.settings.api.SETTINGS_ROUTE

internal const val MORE_ROUTE = "more"

/** Everything the navigation bar has no button for. */
@Composable
internal fun MoreScreen(onNavigate: (route: String) -> Unit) {
    LjMainScaffold(title = stringResource(R.string.nav_more)) { padding ->
        WideContentClamp(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentModifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = LjSpacing.smMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(LjSpacing.sm)) {
                DestinationCard(
                    LjIcons.AddLocationAlt,
                    stringResource(R.string.nav_capture),
                    stringResource(R.string.more_capture_description),
                    { onNavigate(CAPTURE_ROUTE) },
                )
                DestinationCard(
                    LjIcons.Share,
                    stringResource(R.string.nav_group_sync),
                    stringResource(R.string.more_group_sync_description),
                    { onNavigate(GROUP_ROUTE) },
                )
                DestinationCard(
                    LjIcons.Settings,
                    stringResource(R.string.nav_settings),
                    stringResource(R.string.more_settings_description),
                    { onNavigate(SETTINGS_ROUTE) },
                )
                Spacer(Modifier.height(LjSpacing.xs))
                ExternalLinkRow(LjIcons.Explore, stringResource(R.string.nav_website), AppConstants.AppInfo.DOCS_URL)
                ExternalLinkRow(LjIcons.Forum, stringResource(R.string.nav_discord), "https://discord.gg/r9DRnkwbMf")
                ExternalLinkRow(
                    LjIcons.Info,
                    stringResource(R.string.nav_acknowledgements),
                    AppConstants.AppInfo.ACKNOWLEDGEMENTS_URL,
                )
                Spacer(Modifier.height(padding.calculateBottomPadding() + LjSpacing.smMd))
            }
        }
    }
}

@Composable
private fun ExternalLinkRow(
    icon: ImageVector,
    label: String,
    url: String,
) {
    val context = LocalContext.current
    val hint = stringResource(R.string.nav_external_link_hint)
    Surface(
        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) },
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = hint },
        color = MaterialTheme.colorScheme.background,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = LjSpacing.md, vertical = LjSpacing.smMd),
            horizontalArrangement = Arrangement.spacedBy(LjSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Icon(
                LjIcons.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(UiConstants.SMALL_ICON_SIZE),
            )
        }
    }
}
