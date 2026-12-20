package com.locationjoystick.feature.map.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.component.LjButton
import com.locationjoystick.core.designsystem.component.LjTextButton

/** Hint and buttons shown above the map while the roam-area editor is open. */
@Composable
internal fun RoamAreaEditBar(
    isDrawing: Boolean,
    onAction: (MapAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), MaterialTheme.shapes.medium)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                .padding(horizontal = LjSpacing.md, vertical = LjSpacing.xs),
    ) {
        Text(
            stringResource(if (isDrawing) R.string.map_roam_area_hint_draw else R.string.map_roam_area_hint_edit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(LjSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
            LjTextButton(onClick = { onAction(MapAction.CancelRoamArea) }) { Text(stringResource(R.string.map_sheet_cancel)) }
            if (!isDrawing) {
                LjTextButton(onClick = { onAction(MapAction.RedrawRoamArea) }) { Text(stringResource(R.string.map_roam_area_redraw)) }
                LjButton(onClick = { onAction(MapAction.FinishRoamArea) }) { Text(stringResource(R.string.map_roam_area_done)) }
            }
        }
    }
}
