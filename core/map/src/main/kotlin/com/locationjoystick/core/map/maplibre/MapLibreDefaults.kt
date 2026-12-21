package com.locationjoystick.core.map.maplibre

import com.locationjoystick.core.common.constants.AppConstants

/**
 * Canonical MapLibre source ID constants. Single source of truth — replaces the
 * 4 sets of `private const val` scattered across screen files.
 */
object MapLibreSourceIds {
    val OSM: String = AppConstants.MapConstants.OSM_SOURCE_ID
    val OSM_PREVIEW: String = AppConstants.MapConstants.OSM_PREVIEW_SOURCE_ID
    val PANEL_OSM: String = AppConstants.MapConstants.PANEL_OSM_SOURCE_ID
    val PANEL_OSM_PREVIEW: String = AppConstants.MapConstants.PANEL_OSM_PREVIEW_SOURCE_ID
    const val POSITION = "position-source"
    const val TRACE_TRACED = "traced-source"
    const val TRACE_REMAINING = "remaining-source"
    const val ENDPOINTS = "walk-endpoints-source"
    const val ROUTE_SEGMENTS = "segments-source"
    const val ROUTE_WAYPOINTS = "waypoints-source"
    const val MARKER = "marker-source"
    const val CURRENT_POS = "current-pos-source"
    const val SEARCH_MARKER = "search-marker-source"
    val EPHEMERAL_ROUTE: String = AppConstants.MapConstants.EPHEMERAL_ROUTE_SOURCE_ID
    val EPHEMERAL_ENDPOINTS: String = AppConstants.MapConstants.EPHEMERAL_ENDPOINTS_SOURCE_ID
    const val PENDING_TAP = "pending-tap-source"
    const val ROAM_AREA = "roam-area-source"
    const val JITTER_RADIUS = "jitter-radius-source"
    const val SAVED_FAVORITES = "saved-favorites-source"
    const val SAVED_ROUTES = "saved-routes-source"
}

/**
 * Canonical MapLibre layer ID constants. Mirrors [MapLibreSourceIds].
 */
object MapLibreLayerIds {
    val OSM: String = AppConstants.MapConstants.OSM_LAYER_ID
    val OSM_PREVIEW: String = AppConstants.MapConstants.OSM_PREVIEW_LAYER_ID
    val PANEL_OSM: String = AppConstants.MapConstants.PANEL_OSM_LAYER_ID
    val PANEL_OSM_PREVIEW: String = AppConstants.MapConstants.PANEL_OSM_PREVIEW_LAYER_ID
    const val POSITION = "position-layer"
    const val TRACE_TRACED = "traced-layer"
    const val TRACE_REMAINING = "remaining-layer"
    const val ENDPOINTS = "walk-endpoints-layer"
    const val ROUTE_SEGMENTS = "segments-layer"
    const val ROUTE_WAYPOINTS = "waypoints-layer"
    const val MARKER = "marker-layer"
    const val CURRENT_POS = "current-pos-layer"
    const val SEARCH_MARKER = "search-marker-layer"
    val EPHEMERAL_ROUTE: String = AppConstants.MapConstants.EPHEMERAL_ROUTE_LAYER_ID
    val EPHEMERAL_ENDPOINTS: String = AppConstants.MapConstants.EPHEMERAL_ENDPOINTS_LAYER_ID
    const val PENDING_TAP = "pending-tap-layer"
    const val ROAM_AREA = "roam-area-layer"
    const val JITTER_RADIUS_FILL = "jitter-radius-fill-layer"
    const val JITTER_RADIUS_OUTLINE = "jitter-radius-outline-layer"
    const val SAVED_ROUTES_CASING = "saved-routes-casing-layer"
    const val SAVED_ROUTES_LINE = "saved-routes-line-layer"
    const val SAVED_ROUTES_START = "saved-routes-start-layer"
    const val SAVED_FAVORITES = "saved-favorites-layer"
}
