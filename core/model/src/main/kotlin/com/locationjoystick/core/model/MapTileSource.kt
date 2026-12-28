package com.locationjoystick.core.model

/** Geodetic datum a raster tile provider renders its map in. */
enum class MapCoordinateSystem {
    /** Standard GPS datum — what the app stores and what `LocationManager` receives. */
    WGS84,

    /** Chinese obfuscated datum used by Amap/Gaode and every mainland-China provider. */
    GCJ02,
}

/**
 * Raster base-map provider. Shared by every map view (main map, floating widget, favorites
 * picker, route creator) so a single Settings choice switches all of them together.
 *
 * [tileUrlTemplates] are XYZ templates in MapLibre `{z}/{x}/{y}` syntax; several entries mean
 * the provider shards across subdomains and MapLibre should round-robin between them.
 *
 * [minZoom]/[maxZoom] bound the zoom range the provider actually serves. The camera is clamped to
 * it only when [clampCamera] is true (providers that return blank tiles outside their range);
 * otherwise the camera keeps MapLibre's default range and tiles overzoom. [defaultCenter] is where a map opens when there
 * is no position yet; it should sit inside the provider's coverage area.
 */
enum class MapTileSource(
    val tileUrlTemplates: List<String>,
    /** When set, the base map is this MapLibre vector style URL instead of raster XYZ tiles. */
    val styleUrl: String? = null,
    val minZoom: Float,
    val maxZoom: Float,
    val clampCamera: Boolean,
    val coordinateSystem: MapCoordinateSystem,
    val defaultCenter: LatLng,
) {
    OSM(
        tileUrlTemplates = listOf("https://tile.openstreetmap.org/{z}/{x}/{y}.png"),
        minZoom = 0f,
        maxZoom = 19f,
        clampCamera = false,
        coordinateSystem = MapCoordinateSystem.WGS84,
        // Paris — the app's historical default.
        defaultCenter = LatLng(latitude = 48.8566, longitude = 2.3522),
    ),

    /**
     * Amap/Gaode road map (style 8 — Chinese labels). Community-known unofficial raster endpoint,
     * no API key; fast and reliable from mainland China where OSM tiles are throttled.
     *
     * Coverage is mainland China (plus coarse surroundings) at zoom 3–18 only — outside that the
     * server returns empty tiles, which is why the range is clamped and the default center is Beijing.
     */
    AMAP(
        tileUrlTemplates =
            (1..4).map { shard ->
                "https://webrd0$shard.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}"
            },
        minZoom = 3f,
        maxZoom = 18f,
        clampCamera = true,
        coordinateSystem = MapCoordinateSystem.GCJ02,
        // Beijing, centre of Tian'anmen Square (Monument to the People's Heroes), WGS-84.
        defaultCenter = LatLng(latitude = 39.9033, longitude = 116.3915),
    ),

    /**
     * EOX Sentinel-2 cloudless mosaic. The unsuffixed layer is the 2016 one, the only year under
     * CC BY 4.0; later years are non-commercial. Sentinel-2 is 10 m per pixel, so z14 is the
     * finest real detail and the camera overzooms past it.
     */
    SATELLITE(
        tileUrlTemplates = listOf("https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/g/{z}/{y}/{x}.jpg"),
        minZoom = 0f,
        maxZoom = 14f,
        clampCamera = false,
        coordinateSystem = MapCoordinateSystem.WGS84,
        defaultCenter = LatLng(latitude = 48.8566, longitude = 2.3522),
    ),

    /**
     * OpenFreeMap vector street maps (openfreemap.org): open-source, worldwide, keyless, served
     * over MapLibre vector styles rather than raster tiles. Sharp street-level labels where the
     * Sentinel-2 imagery is coarse, and reachable from mainland China where OSM is throttled.
     * [tileUrlTemplates] is empty: the base map comes entirely from [styleUrl].
     */
    OPENFREEMAP_LIBERTY(
        tileUrlTemplates = emptyList(),
        styleUrl = "https://tiles.openfreemap.org/styles/liberty",
        minZoom = 0f,
        maxZoom = 20f,
        clampCamera = false,
        coordinateSystem = MapCoordinateSystem.WGS84,
        defaultCenter = LatLng(latitude = 48.8566, longitude = 2.3522),
    ),

    /** OpenFreeMap "Bright" vector style — see [OPENFREEMAP_LIBERTY]. */
    OPENFREEMAP_BRIGHT(
        tileUrlTemplates = emptyList(),
        styleUrl = "https://tiles.openfreemap.org/styles/bright",
        minZoom = 0f,
        maxZoom = 20f,
        clampCamera = false,
        coordinateSystem = MapCoordinateSystem.WGS84,
        defaultCenter = LatLng(latitude = 48.8566, longitude = 2.3522),
    ),

    /** OpenFreeMap "Positron" (light, minimal) vector style — see [OPENFREEMAP_LIBERTY]. */
    OPENFREEMAP_POSITRON(
        tileUrlTemplates = emptyList(),
        styleUrl = "https://tiles.openfreemap.org/styles/positron",
        minZoom = 0f,
        maxZoom = 20f,
        clampCamera = false,
        coordinateSystem = MapCoordinateSystem.WGS84,
        defaultCenter = LatLng(latitude = 48.8566, longitude = 2.3522),
    ),
    ;

    companion object {
        val DEFAULT = OSM

        /** Lenient parse for persisted/imported values — unknown names fall back to [DEFAULT]. */
        fun fromName(name: String?): MapTileSource = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
