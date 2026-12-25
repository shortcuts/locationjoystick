package com.locationjoystick.core.map.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.map.projection.MapProjection
import com.locationjoystick.core.model.RoamArea
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/**
 * Shows a finished [area] above a map. It is drawn in screen space, so the layer also takes every
 * touch: a panned map would slide away under the shape. The fill uses the even-odd rule of [RoamArea].
 */
@Composable
fun RoamAreaLayer(
    map: MapLibreMap?,
    projection: MapProjection,
    area: RoamArea,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier.fillMaxSize().pointerInput(Unit) {}) {
        val toScreen = map?.projection ?: return@Canvas
        val outline =
            Path().apply {
                fillType = PathFillType.EvenOdd
                projection.toMap(area.points).forEachIndexed { i, point ->
                    val at = toScreen.toScreenLocation(LatLng(point.latitude, point.longitude))
                    if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
                }
                close()
            }
        drawPath(outline, color.copy(alpha = 0.15f))
        drawPath(outline, color, style = Stroke(3.dp.toPx()))
    }
}
