package com.locationjoystick.core.map.maplibre

import android.graphics.PointF
import android.graphics.RectF
import androidx.compose.ui.graphics.toArgb
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.designsystem.LjMapColors
import com.locationjoystick.core.map.geojson.SAVED_PLACE_ID_PROPERTY
import com.locationjoystick.core.map.geojson.buildSavedFavoritesGeoJson
import com.locationjoystick.core.map.geojson.buildSavedRoutesGeoJson
import com.locationjoystick.core.map.geojson.emptyGeoJson
import com.locationjoystick.core.map.projection.MapProjection
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.Route
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/** Sources added by [Style.addSavedPlacesLayers]. */
data class SavedPlacesLayerSources(
    val favoritesSource: GeoJsonSource,
    val routesSource: GeoJsonSource,
) {
    /** Draws [favorites] and [routes]; empty lists clear the layer. */
    fun show(
        favorites: List<FavoriteLocation>,
        routes: List<Route>,
        projection: MapProjection,
    ) {
        favoritesSource.setGeoJson(if (favorites.isEmpty()) emptyGeoJson() else buildSavedFavoritesGeoJson(favorites, projection))
        routesSource.setGeoJson(if (routes.isEmpty()) emptyGeoJson() else buildSavedRoutesGeoJson(routes, projection))
    }
}

/**
 * Adds the saved favorites and routes under every live overlay, right above the base tiles, so
 * the jitter circle, the live route and the position dot always draw on top. Call after
 * [addLocationLayers]. A white casing keeps the grey route line readable on satellite tiles.
 */
fun Style.addSavedPlacesLayers(): SavedPlacesLayerSources {
    val routesSrc = GeoJsonSource(MapLibreSourceIds.SAVED_ROUTES, emptyGeoJson())
    addSource(routesSrc)
    val favoritesSrc = GeoJsonSource(MapLibreSourceIds.SAVED_FAVORITES, emptyGeoJson())
    addSource(favoritesSrc)

    val below = MapLibreLayerIds.JITTER_RADIUS_FILL
    addLayerBelow(
        LineLayer(MapLibreLayerIds.SAVED_ROUTES_CASING, MapLibreSourceIds.SAVED_ROUTES).withProperties(
            PropertyFactory.lineColor(LjMapColors.PointStroke.toArgb()),
            PropertyFactory.lineWidth(AppConstants.MapConstants.SAVED_ROUTE_CASING_WIDTH),
            PropertyFactory.lineOpacity(AppConstants.MapConstants.SAVED_ROUTE_CASING_OPACITY),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
        below,
    )
    addLayerBelow(
        LineLayer(MapLibreLayerIds.SAVED_ROUTES_LINE, MapLibreSourceIds.SAVED_ROUTES).withProperties(
            PropertyFactory.lineColor(LjMapColors.SavedRoute.toArgb()),
            PropertyFactory.lineWidth(AppConstants.MapConstants.SAVED_ROUTE_WIDTH),
            PropertyFactory.lineDasharray(arrayOf(2f, 1.5f)),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
        below,
    )
    addLayerBelow(
        // A circle layer also draws every vertex of a line, so only the start points pass.
        CircleLayer(MapLibreLayerIds.SAVED_ROUTES_START, MapLibreSourceIds.SAVED_ROUTES)
            .withFilter(
                Expression.eq(Expression.geometryType(), Expression.literal("Point")),
            ).withProperties(
                PropertyFactory.circleRadius(AppConstants.MapConstants.SAVED_ROUTE_START_RADIUS),
                PropertyFactory.circleColor(LjMapColors.SavedRoute.toArgb()),
                PropertyFactory.circleStrokeColor(LjMapColors.PointStroke.toArgb()),
                PropertyFactory.circleStrokeWidth(AppConstants.MapConstants.POINT_STROKE_WIDTH),
            ),
        below,
    )
    addLayerBelow(
        CircleLayer(MapLibreLayerIds.SAVED_FAVORITES, MapLibreSourceIds.SAVED_FAVORITES).withProperties(
            PropertyFactory.circleRadius(AppConstants.MapConstants.SAVED_FAVORITE_RADIUS),
            PropertyFactory.circleColor(LjMapColors.SavedFavorite.toArgb()),
            PropertyFactory.circleStrokeColor(LjMapColors.PointStroke.toArgb()),
            PropertyFactory.circleStrokeWidth(AppConstants.MapConstants.POINT_STROKE_WIDTH),
        ),
        below,
    )
    return SavedPlacesLayerSources(favoritesSource = favoritesSrc, routesSource = routesSrc)
}

/** A saved place found under a map tap. */
sealed interface SavedPlaceHit {
    val id: String

    data class Favorite(
        override val id: String,
    ) : SavedPlaceHit

    data class Route(
        override val id: String,
    ) : SavedPlaceHit
}

/**
 * The saved place drawn within [slopPx] of [screen], favorites first because a dot is a smaller
 * target than a line. Null when the layers are empty or nothing is near.
 */
fun MapLibreMap.savedPlaceAt(
    screen: PointF,
    slopPx: Float,
): SavedPlaceHit? {
    val box = RectF(screen.x - slopPx, screen.y - slopPx, screen.x + slopPx, screen.y + slopPx)

    fun idIn(vararg layerIds: String): String? =
        queryRenderedFeatures(box, *layerIds).firstNotNullOfOrNull { it.getStringProperty(SAVED_PLACE_ID_PROPERTY) }

    idIn(MapLibreLayerIds.SAVED_FAVORITES)?.let { return SavedPlaceHit.Favorite(it) }
    return idIn(MapLibreLayerIds.SAVED_ROUTES_LINE, MapLibreLayerIds.SAVED_ROUTES_START)?.let { SavedPlaceHit.Route(it) }
}
