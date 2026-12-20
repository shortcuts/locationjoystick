package com.locationjoystick.core.map.ui

import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.map.projection.MapProjection
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RoamArea
import org.maplibre.android.maps.MapLibreMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private enum class Grab { Rotate, Move }

private sealed interface Drag {
    data class Draw(
        val start: LatLng,
    ) : Drag

    data class Corner(
        val corner: RoamArea.Corner,
    ) : Drag

    data class Body(
        val grab: Grab,
        val last: LatLng,
    ) : Drag
}

/**
 * Transparent editor above a map for one [RoamArea]. Like [DrawLineLayer] it sits above the map
 * view, so the map never sees the touches. With no [area] a drag draws a box; with one, a corner
 * handle resizes, the body moves and the handle above the top edge rotates. All geometry stays in
 * [RoamArea]; this layer only turns touches into WGS-84 points.
 */
@Composable
fun RoamAreaLayer(
    map: MapLibreMap?,
    projection: MapProjection,
    area: RoamArea?,
    onDrawn: (RoamArea) -> Unit,
    onChange: (RoamArea) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val currentArea by rememberUpdatedState(area)
    val currentProjection by rememberUpdatedState(projection)
    val currentOnDrawn by rememberUpdatedState(onDrawn)
    val currentOnChange by rememberUpdatedState(onChange)
    var drag: Drag? by remember { mutableStateOf(null) }
    var draft: RoamArea? by remember { mutableStateOf(null) }
    var handleOffsetPx by remember { mutableStateOf(0f) }

    fun wgs(at: Offset): LatLng? {
        val latLng = map?.projection?.fromScreenLocation(PointF(at.x, at.y)) ?: return null
        return currentProjection.fromMap(LatLng(latLng.latitude, latLng.longitude))
    }

    fun screen(point: LatLng): Offset? {
        val mapped = currentProjection.toMap(point)
        val p =
            map?.projection?.toScreenLocation(
                org.maplibre.android.geometry
                    .LatLng(mapped.latitude, mapped.longitude),
            ) ?: return null
        return Offset(p.x, p.y)
    }

    fun rotateHandle(shown: RoamArea): Offset? {
        val corners = shown.corners()
        val top = screen(LatLng((corners[1].latitude + corners[2].latitude) / 2, (corners[1].longitude + corners[2].longitude) / 2))
        val centre = screen(shown.center)
        if (top == null || centre == null) return null
        val away = top - centre
        val length = sqrt(away.x * away.x + away.y * away.y)
        return if (length == 0f) top else top + away * (handleOffsetPx / length)
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .pointerInput(map) {
                    val hitPx = 28.dp.toPx()
                    handleOffsetPx = 36.dp.toPx()
                    detectDragGestures(
                        onDragStart = { at ->
                            val point = wgs(at) ?: return@detectDragGestures
                            val shown = currentArea
                            drag =
                                if (shown == null) {
                                    Drag.Draw(point)
                                } else {
                                    val rotate = rotateHandle(shown)
                                    val corner =
                                        shown.corners().withIndex().firstOrNull { (_, c) ->
                                            screen(c)?.let { (it - at).getDistance() <= hitPx } == true
                                        }
                                    when {
                                        rotate != null && (rotate - at).getDistance() <= hitPx -> Drag.Body(Grab.Rotate, point)
                                        corner != null -> Drag.Corner(RoamArea.Corner.entries[corner.index])
                                        shown.contains(point) -> Drag.Body(Grab.Move, point)
                                        else -> null
                                    }
                                }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val active = drag ?: return@detectDragGestures
                            val point = wgs(change.position) ?: return@detectDragGestures
                            when (active) {
                                is Drag.Draw -> draft = boxBetween(active.start, point)
                                is Drag.Corner -> currentArea?.let { currentOnChange(it.dragCorner(active.corner, point)) }
                                is Drag.Body ->
                                    currentArea?.let { shown ->
                                        when (active.grab) {
                                            Grab.Rotate -> currentOnChange(shown.rotateTo(point))
                                            Grab.Move -> {
                                                currentOnChange(
                                                    shown.moveBy(
                                                        point.latitude - active.last.latitude,
                                                        point.longitude - active.last.longitude,
                                                    ),
                                                )
                                                drag = active.copy(last = point)
                                            }
                                        }
                                    }
                            }
                        },
                        onDragEnd = {
                            draft?.takeIf { it.isValid() }?.let(currentOnDrawn)
                            draft = null
                            drag = null
                        },
                        onDragCancel = {
                            draft = null
                            drag = null
                        },
                    )
                },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val shown = draft ?: area ?: return@Canvas
            val corners = shown.corners().map { screen(it) ?: return@Canvas }
            val outline =
                Path().apply {
                    moveTo(corners[0].x, corners[0].y)
                    corners.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
            drawPath(outline, color.copy(alpha = 0.15f))
            drawPath(outline, color, style = Stroke(3.dp.toPx()))
            if (area == null) return@Canvas
            val rotate = rotateHandle(shown)
            if (rotate != null) {
                val top = (corners[1] + corners[2]) / 2f
                drawLine(color, top, rotate, strokeWidth = 2.dp.toPx())
                drawCircle(color, 9.dp.toPx(), rotate)
            }
            corners.forEach {
                drawCircle(Color.White, 9.dp.toPx(), it)
                drawCircle(color, 9.dp.toPx(), it, style = Stroke(3.dp.toPx()))
            }
        }
    }
}

private fun boxBetween(
    a: LatLng,
    b: LatLng,
): RoamArea =
    RoamArea(
        sw = LatLng(min(a.latitude, b.latitude), min(a.longitude, b.longitude)),
        ne = LatLng(max(a.latitude, b.latitude), max(a.longitude, b.longitude)),
    )
