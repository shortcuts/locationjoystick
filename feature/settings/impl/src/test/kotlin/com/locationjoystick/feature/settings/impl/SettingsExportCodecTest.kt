package com.locationjoystick.feature.settings.impl

import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.AppSettings
import com.locationjoystick.core.model.ExportData
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.GeocodingProviderId
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.SavedItemSortMode
import com.locationjoystick.core.model.SpeedProfile
import com.locationjoystick.core.model.TapToWalkMove
import com.locationjoystick.core.model.ThemeMode
import com.locationjoystick.core.model.Waypoint
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// ---------------------------------------------------------------------------
// Test helpers
// ---------------------------------------------------------------------------

private fun route(
    id: String = "r1",
    name: String = "test",
    routeType: RouteType = RouteType.STRAIGHT,
    waypoints: List<Waypoint> = emptyList(),
    isLooping: Boolean = false,
    createdAt: Long = 0L,
    speedProfileId: String? = null,
    plantingRadiusMeters: Double? = null,
    category: String? = null,
): Route =
    Route(
        id = id,
        name = name,
        waypoints = waypoints,
        isLooping = isLooping,
        routeType = routeType,
        speedProfileId = speedProfileId,
        plantingRadiusMeters = plantingRadiusMeters,
        createdAt = createdAt,
        category = category,
    )

private fun waypoint(
    id: String = "wp1",
    lat: Double = 1.0,
    lon: Double = 2.0,
    orderIndex: Int = 0,
    waitSeconds: Int = 0,
): Waypoint = Waypoint(id = id, position = LatLng(latitude = lat, longitude = lon), orderIndex = orderIndex, waitSeconds = waitSeconds)

private fun favorite(
    id: String = "fav1",
    name: String = "Home",
    lat: Double = 48.8566,
    lon: Double = 2.3522,
    createdAt: Long = 1000L,
): FavoriteLocation = FavoriteLocation(id = id, name = name, position = LatLng(lat, lon), createdAt = createdAt)

private fun fullExportData(): ExportData =
    minimalExportData().copy(
        routes = listOf(route(routeType = RouteType.GUIDED, waypoints = listOf(waypoint()))),
        favoriteLocations = listOf(favorite()),
        speedProfiles = listOf(SpeedProfile(id = "walk", name = "Walk", speedMetersPerSecond = 1.4)),
    )

// ---------------------------------------------------------------------------
// Tests
// ---------------------------------------------------------------------------

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SettingsExportCodecTest {
    @Test
    fun `round-trip preserves tap to walk, reconnect, theme and other app-wide settings`() {
        val original =
            minimalExportData().copy(
                settings =
                    AppSettings(
                        activeSpeedProfileId = "bike",
                        mapFollowsLocation = false,
                        rememberLastLocation = false,
                        floatingMapQuickWalk = true,
                        tapToWalkOverlayEnabled = true,
                        reconnectTapEnabled = true,
                        keepWidgetOnIdle = true,
                        themeMode = ThemeMode.LIGHT,
                    ),
            )

        val settings = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(original)).settings

        assertEquals("bike", settings.activeSpeedProfileId)
        assertFalse(settings.mapFollowsLocation)
        assertFalse(settings.rememberLastLocation)
        assertEquals(true, settings.floatingMapQuickWalk)
        assertEquals(true, settings.tapToWalkOverlayEnabled)
        assertEquals(true, settings.reconnectTapEnabled)
        assertEquals(true, settings.keepWidgetOnIdle)
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
    }

    @Test
    fun `tap to walk moves round-trip, default when absent, unknown names dropped`() {
        val original =
            minimalExportData().copy(
                settings = AppSettings(tapToWalkMoves = setOf(TapToWalkMove.VIA_ROADS, TapToWalkMove.TELEPORT)),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(original)).settings

        assertEquals(setOf(TapToWalkMove.VIA_ROADS, TapToWalkMove.TELEPORT), restored.tapToWalkMoves)
        assertEquals(
            setOf(TapToWalkMove.WALK),
            SettingsExportCodec.parseExportData("""{"schemaVersion":2,"settings":{}}""").settings.tapToWalkMoves,
        )
        val unknown = """{"schemaVersion":2,"settings":{"tapToWalkMoves":["FLY","TELEPORT"]}}"""
        assertEquals(setOf(TapToWalkMove.TELEPORT), SettingsExportCodec.parseExportData(unknown).settings.tapToWalkMoves)
        val onlyUnknown = """{"schemaVersion":2,"settings":{"tapToWalkMoves":["FLY"]}}"""
        assertEquals(setOf(TapToWalkMove.WALK), SettingsExportCodec.parseExportData(onlyUnknown).settings.tapToWalkMoves)
    }

    @Test
    fun `manual order round-trips`() {
        val original = minimalExportData().copy(favoritesManualOrder = listOf("b", "a"), routesManualOrder = listOf("r2", "r1"))

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(original))

        assertEquals(listOf("b", "a"), restored.favoritesManualOrder)
        assertEquals(listOf("r2", "r1"), restored.routesManualOrder)
    }

    @Test
    fun `old export that still carries the removed map scale imports`() {
        val json = """{"schemaVersion":2,"settings":{"tapToWalkScaleMpx":0.42,"tapToWalkOverlayEnabled":true}}"""
        val settings = SettingsExportCodec.parseExportData(json).settings

        assertEquals(true, settings.tapToWalkOverlayEnabled)
    }

    @Test
    fun `old export without the app-wide settings imports with defaults`() {
        val settings = SettingsExportCodec.parseExportData("""{"schemaVersion":2,"settings":{}}""").settings

        val d = AppSettings()
        assertEquals(d.activeSpeedProfileId, settings.activeSpeedProfileId)
        assertEquals(d.mapFollowsLocation, settings.mapFollowsLocation)
        assertEquals(d.rememberLastLocation, settings.rememberLastLocation)
        assertEquals(d.tapToWalkOverlayEnabled, settings.tapToWalkOverlayEnabled)
        assertEquals(d.reconnectTapEnabled, settings.reconnectTapEnabled)
        assertEquals(d.themeMode, settings.themeMode)
    }

    @Test
    fun `round-trip preserves route and favorite sort modes`() {
        val original =
            minimalExportData().copy(
                routesSortMode = SavedItemSortMode.NAME_DESCENDING,
                favoritesSortMode = SavedItemSortMode.OLDEST_FIRST,
            )

        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(original))

        assertEquals(SavedItemSortMode.NAME_DESCENDING, parsed.routesSortMode)
        assertEquals(SavedItemSortMode.OLDEST_FIRST, parsed.favoritesSortMode)
    }

    @Test
    fun `round-trip preserves home favorite id and old exports have none`() {
        val json = SettingsExportCodec.serializeExportData(minimalExportData().copy(homeFavoriteId = "fav1"))
        assertEquals("fav1", SettingsExportCodec.parseExportData(json).homeFavoriteId)

        val legacy = JSONObject(json).apply { remove("homeFavoriteId") }.toString()
        assertEquals(null, SettingsExportCodec.parseExportData(legacy).homeFavoriteId)
    }

    @Test
    fun `legacy sort booleans migrate to saved-time modes`() {
        val json =
            JSONObject(SettingsExportCodec.serializeExportData(minimalExportData()))
                .apply {
                    remove("routesSortMode")
                    remove("favoritesSortMode")
                    put("routesSortNewestFirst", false)
                }.toString()

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(SavedItemSortMode.OLDEST_FIRST, parsed.routesSortMode)
        assertEquals(SavedItemSortMode.NEWEST_FIRST, parsed.favoritesSortMode)
    }

    @Test
    fun `serialize produces compact JSON with no newlines or indentation`() {
        val json = SettingsExportCodec.serializeExportData(minimalExportData())

        assertFalse("JSON must not contain newlines", json.contains('\n'))
        assertFalse("JSON must not contain leading spaces (indentation)", json.contains("  "))
    }

    @Test
    fun `serialize includes routeType field in route objects`() {
        val data =
            minimalExportData().copy(
                routes = listOf(route(routeType = RouteType.GUIDED)),
            )

        val json = SettingsExportCodec.serializeExportData(data)

        assert(json.contains("\"routeType\"")) { "Expected routeType key in JSON" }
        assert(json.contains("GUIDED")) { "Expected GUIDED value in JSON" }
    }

    @Test
    fun `parse restores GUIDED routeType`() {
        val data =
            minimalExportData().copy(
                routes = listOf(route(routeType = RouteType.GUIDED)),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(1, parsed.routes.size)
        assertEquals(RouteType.GUIDED, parsed.routes[0].routeType)
    }

    @Test
    fun `parse defaults missing routeType to STRAIGHT`() {
        // Manually craft JSON without routeType field
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[{"id":"r1","name":"test","isLooping":false,"createdAt":0,"waypoints":[]}],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(1, parsed.routes.size)
        assertEquals(RouteType.STRAIGHT, parsed.routes[0].routeType)
    }

    @Test
    fun `parse preserves explicit empty enabledWidgetFeatures instead of defaulting`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(emptySet<AppFeature>(), parsed.settings.enabledWidgetFeatures)
    }

    @Test
    fun `round-trip preserves all fields`() {
        val original = fullExportData()
        val json = SettingsExportCodec.serializeExportData(original)
        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(original.schemaVersion, parsed.schemaVersion)
        assertEquals(original.exportedAt, parsed.exportedAt)
        assertEquals(original.settings.speedUnit, parsed.settings.speedUnit)
        assertEquals(original.speedProfiles.size, parsed.speedProfiles.size)
        assertEquals(original.speedProfiles[0].id, parsed.speedProfiles[0].id)
        assertEquals(original.speedProfiles[0].speedMetersPerSecond, parsed.speedProfiles[0].speedMetersPerSecond, 0.001)
        assertEquals(original.routes.size, parsed.routes.size)
        assertEquals(original.routes[0].id, parsed.routes[0].id)
        assertEquals(original.routes[0].name, parsed.routes[0].name)
        assertEquals(original.routes[0].routeType, parsed.routes[0].routeType)
        assertEquals(original.routes[0].waypoints.size, parsed.routes[0].waypoints.size)
        assertEquals(original.routes[0].waypoints[0].id, parsed.routes[0].waypoints[0].id)
        assertEquals(
            original.routes[0]
                .waypoints[0]
                .position.latitude,
            parsed.routes[0]
                .waypoints[0]
                .position.latitude,
            0.0001,
        )
        assertEquals(original.favoriteLocations.size, parsed.favoriteLocations.size)
        assertEquals(original.favoriteLocations[0].id, parsed.favoriteLocations[0].id)
        assertEquals(original.favoriteLocations[0].name, parsed.favoriteLocations[0].name)
        assertEquals(original.favoriteLocations[0].position.latitude, parsed.favoriteLocations[0].position.latitude, 0.0001)
        assertEquals(original.jitterIdleRadius, parsed.jitterIdleRadius, 0.001)
        assertEquals(original.jitterMovingRadius, parsed.jitterMovingRadius, 0.001)
        assertEquals(original.jitterMaxStepMeters, parsed.jitterMaxStepMeters, 0.001)
    }

    @Test
    fun `round-trip preserves route speedProfileId`() {
        val data =
            minimalExportData().copy(
                routes = listOf(route(speedProfileId = "bike")),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals("bike", parsed.routes[0].speedProfileId)
    }

    @Test
    fun `parse defaults missing speedProfileId to null`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[{"id":"r1","name":"test","isLooping":false,"createdAt":0,"waypoints":[]}],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(null, parsed.routes[0].speedProfileId)
    }

    @Test
    fun `round-trip preserves route category and plantingRadiusMeters`() {
        val data =
            minimalExportData().copy(
                routes = listOf(route(category = "Morning", plantingRadiusMeters = 20.0)),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals("Morning", parsed.routes[0].category)
        assertEquals(20.0, parsed.routes[0].plantingRadiusMeters!!, 0.001)
    }

    @Test
    fun `round-trip keeps ungrouped route category null`() {
        val data = minimalExportData().copy(routes = listOf(route(category = null)))
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(null, parsed.routes[0].category)
    }

    @Test
    fun `parse defaults missing route category to null`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[{"id":"r1","name":"test","isLooping":false,"createdAt":0,"waypoints":[]}],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(null, parsed.routes[0].category)
    }

    @Test
    fun `parse clamps out-of-range route plantingRadiusMeters`() {
        val data =
            minimalExportData().copy(
                routes =
                    listOf(
                        route(id = "small", plantingRadiusMeters = 0.5),
                        route(id = "large", plantingRadiusMeters = 9999.0),
                    ),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(5.0, parsed.routes[0].plantingRadiusMeters!!, 0.001)
        assertEquals(200.0, parsed.routes[1].plantingRadiusMeters!!, 0.001)
    }

    @Test
    fun `round-trip preserves hideTeleportFeatures`() {
        val data =
            minimalExportData().copy(
                settings = minimalExportData().settings.copy(hideTeleportFeatures = true),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(true, parsed.settings.hideTeleportFeatures)
    }

    @Test
    fun `round-trip preserves disabledGeocodingProviders`() {
        val data =
            minimalExportData().copy(
                settings = minimalExportData().settings.copy(disabledGeocodingProviders = setOf(GeocodingProviderId.NOMINATIM)),
            )

        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(setOf(GeocodingProviderId.NOMINATIM), parsed.settings.disabledGeocodingProviders)
    }

    @Test
    fun `parse defaults missing disabledGeocodingProviders to none and ignores unknown names`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val old = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""
        assertEquals(emptySet<GeocodingProviderId>(), SettingsExportCodec.parseExportData(old).settings.disabledGeocodingProviders)

        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val unknown = old.replace("\"speedUnit\"", "\"disabledGeocodingProviders\":[\"PHOTON\",\"FUTURE\"],\"speedUnit\"")
        assertEquals(setOf(GeocodingProviderId.PHOTON), SettingsExportCodec.parseExportData(unknown).settings.disabledGeocodingProviders)
    }

    @Test
    fun `parse defaults missing hideTeleportFeatures to false`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(false, parsed.settings.hideTeleportFeatures)
    }

    @Test
    fun `round-trip preserves showRouteJumpButtons`() {
        val data =
            minimalExportData().copy(
                settings = minimalExportData().settings.copy(showRouteJumpButtons = true),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(true, parsed.settings.showRouteJumpButtons)
    }

    @Test
    fun `round-trip preserves lastKnownPositionEnabled`() {
        val data =
            minimalExportData().copy(
                settings = minimalExportData().settings.copy(lastKnownPositionEnabled = true),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(true, parsed.settings.lastKnownPositionEnabled)
    }

    @Test
    fun `round-trip preserves agpsResetOnStartEnabled`() {
        val data =
            minimalExportData().copy(
                settings = minimalExportData().settings.copy(agpsResetOnStartEnabled = true),
            )

        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(true, parsed.settings.agpsResetOnStartEnabled)
    }

    @Test
    fun `parse defaults missing agpsResetOnStartEnabled to false`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        assertEquals(false, SettingsExportCodec.parseExportData(json).settings.agpsResetOnStartEnabled)
    }

    @Test
    fun `parse defaults missing lastKnownPositionEnabled to false`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(false, parsed.settings.lastKnownPositionEnabled)
    }

    @Test
    fun `parse defaults missing showRouteJumpButtons to false`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(false, parsed.settings.showRouteJumpButtons)
    }

    @Test
    fun `parse keeps saved places on the map when an older backup lacks the key`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        assertEquals(true, SettingsExportCodec.parseExportData(json).settings.showSavedOnMap)
    }

    @Test
    fun `round-trip preserves hideForegroundNotification`() {
        val data =
            minimalExportData().copy(
                settings = minimalExportData().settings.copy(hideForegroundNotification = true),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(true, parsed.settings.hideForegroundNotification)
    }

    @Test
    fun `parse defaults missing hideForegroundNotification to false`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json = """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(false, parsed.settings.hideForegroundNotification)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parse throws on unsupported schemaVersion`() {
        val json = """{"schemaVersion":99,"exportedAt":0,"settings":{},"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""
        SettingsExportCodec.parseExportData(json)
    }

    @Test
    fun `round-trip preserves TELEPORT routeType and per-waypoint waitSeconds`() {
        val data =
            minimalExportData().copy(
                routes =
                    listOf(
                        route(
                            routeType = RouteType.TELEPORT,
                            waypoints =
                                listOf(
                                    waypoint(id = "wp1", waitSeconds = 3),
                                    waypoint(id = "wp2", waitSeconds = 7),
                                ),
                        ),
                    ),
            )
        val json = SettingsExportCodec.serializeExportData(data)

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(RouteType.TELEPORT, parsed.routes[0].routeType)
        assertEquals(3, parsed.routes[0].waypoints[0].waitSeconds)
        assertEquals(7, parsed.routes[0].waypoints[1].waitSeconds)
    }

    @Test
    fun `parse defaults missing waypoint waitSeconds to 0`() {
        @Suppress("ktlint:standard:max-line-length") // JSON string literal cannot be split without changing its value
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},"speedProfiles":[],"routes":[{"id":"r1","name":"test","isLooping":false,"createdAt":0,"waypoints":[{"id":"wp1","lat":1.0,"lon":2.0,"orderIndex":0}]}],"favoriteLocations":[],"jitterIdleRadius":0.0,"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(0, parsed.routes[0].waypoints[0].waitSeconds)
    }
}
