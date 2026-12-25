package com.locationjoystick.feature.settings.impl

import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.RoamingKind
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.SpeedUnit
import com.locationjoystick.core.model.Waypoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SettingsExportCodecEdgeCaseTest {
    private fun baseData() = minimalExportData()

    // -------------------------------------------------------------------------
    // Unicode in names
    // -------------------------------------------------------------------------

    @Test
    fun `round-trip preserves unicode characters in route name`() {
        val data =
            baseData().copy(
                routes =
                    listOf(
                        Route(
                            id = "r1",
                            name = "東京ルート 🗺️",
                            waypoints = emptyList(),
                            routeType = RouteType.STRAIGHT,
                        ),
                    ),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals("東京ルート 🗺️", restored.routes[0].name)
    }

    @Test
    fun `round-trip preserves unicode characters in favorite name`() {
        val data =
            baseData().copy(
                favoriteLocations =
                    listOf(
                        FavoriteLocation(
                            id = "f1",
                            name = "Café ☕ — Montmartre",
                            position = LatLng(48.8867, 2.3431),
                        ),
                    ),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals("Café ☕ — Montmartre", restored.favoriteLocations[0].name)
    }

    @Test
    fun `round-trip preserves CJK characters in favorite name`() {
        val data =
            baseData().copy(
                favoriteLocations =
                    listOf(
                        FavoriteLocation(id = "f1", name = "新宿駅", position = LatLng(35.6896, 139.7006)),
                    ),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals("新宿駅", restored.favoriteLocations[0].name)
    }

    // -------------------------------------------------------------------------
    // Extreme coordinate values
    // -------------------------------------------------------------------------

    @Test
    fun `round-trip preserves north pole coordinates`() {
        val data =
            baseData().copy(
                favoriteLocations =
                    listOf(FavoriteLocation(id = "f1", name = "North Pole", position = LatLng(90.0, 0.0))),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(90.0, restored.favoriteLocations[0].position.latitude, 1e-9)
        assertEquals(0.0, restored.favoriteLocations[0].position.longitude, 1e-9)
    }

    @Test
    fun `round-trip preserves south pole coordinates`() {
        val data =
            baseData().copy(
                favoriteLocations =
                    listOf(FavoriteLocation(id = "f1", name = "South Pole", position = LatLng(-90.0, 0.0))),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(-90.0, restored.favoriteLocations[0].position.latitude, 1e-9)
    }

    @Test
    fun `round-trip preserves international date line coordinates`() {
        val data =
            baseData().copy(
                favoriteLocations =
                    listOf(
                        FavoriteLocation(id = "f1", name = "Date Line W", position = LatLng(0.0, -180.0)),
                        FavoriteLocation(id = "f2", name = "Date Line E", position = LatLng(0.0, 180.0)),
                    ),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(-180.0, restored.favoriteLocations[0].position.longitude, 1e-9)
        assertEquals(180.0, restored.favoriteLocations[1].position.longitude, 1e-9)
    }

    @Test
    fun `round-trip preserves high-precision waypoint coordinates`() {
        val data =
            baseData().copy(
                routes =
                    listOf(
                        Route(
                            id = "r1",
                            name = "Precise",
                            waypoints =
                                listOf(
                                    Waypoint(
                                        id = "wp1",
                                        position = LatLng(48.856613786471934, 2.352183073759177),
                                        orderIndex = 0,
                                    ),
                                ),
                            routeType = RouteType.STRAIGHT,
                        ),
                    ),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(
            48.856613786471934,
            restored.routes[0]
                .waypoints[0]
                .position.latitude,
            1e-9,
        )
        assertEquals(
            2.352183073759177,
            restored.routes[0]
                .waypoints[0]
                .position.longitude,
            1e-9,
        )
    }

    // -------------------------------------------------------------------------
    // Missing optional fields fall back to AppConstants (not hardcoded literals)
    // -------------------------------------------------------------------------

    @Test
    fun `missing jitterMovingRadius defaults to AppConstants value`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.5,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(
            "Missing jitterMovingRadius must default to AppConstants.JitterConstants.DEFAULT_MOVING_RADIUS_METERS",
            AppConstants.JitterConstants.DEFAULT_MOVING_RADIUS_METERS,
            parsed.jitterMovingRadius,
            1e-9,
        )
    }

    @Test
    fun `missing jitterIdleRadius defaults to AppConstants value`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterMovingRadius":1.0,"jitterIntervalSeconds":3}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(
            "Missing jitterIdleRadius must default to AppConstants.JitterConstants.DEFAULT_IDLE_RADIUS_METERS",
            AppConstants.JitterConstants.DEFAULT_IDLE_RADIUS_METERS,
            parsed.jitterIdleRadius,
            1e-9,
        )
    }

    @Test
    fun `missing jitterMaxStepMeters defaults to AppConstants value`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.5,"jitterMovingRadius":1.0}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(
            "Missing jitterMaxStepMeters must default to AppConstants.JitterConstants.DEFAULT_STEP_METERS_PER_TICK",
            AppConstants.JitterConstants.DEFAULT_STEP_METERS_PER_TICK,
            parsed.jitterMaxStepMeters,
            1e-9,
        )
    }

    @Test
    fun `old exports carrying removed jitterIntervalSeconds fields still decode using new field default`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[],"jitterIdleRadius":0.5,"jitterMovingRadius":1.0,""" +
                """"jitterIntervalSeconds":3,"jitterIdleIntervalSeconds":30}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(
            "Old exports carrying only the removed interval fields must fall back to the new field's default",
            AppConstants.JitterConstants.DEFAULT_STEP_METERS_PER_TICK,
            parsed.jitterMaxStepMeters,
            1e-9,
        )
    }

    // -------------------------------------------------------------------------
    // Schema version validation uses constant (not hardcoded literal)
    // -------------------------------------------------------------------------

    @Test
    fun `schemaVersion matching SCHEMA_VERSION constant is accepted`() {
        val data = baseData().copy(schemaVersion = AppConstants.ExportConstants.SCHEMA_VERSION)
        val json = SettingsExportCodec.serializeExportData(data)

        // Must not throw
        val parsed = SettingsExportCodec.parseExportData(json)
        assertEquals(AppConstants.ExportConstants.SCHEMA_VERSION, parsed.schemaVersion)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `schemaVersion above SCHEMA_VERSION constant is rejected`() {
        val json =
            """{"schemaVersion":${AppConstants.ExportConstants.SCHEMA_VERSION + 1},"exportedAt":0,""" +
                """"settings":{},"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""
        SettingsExportCodec.parseExportData(json)
    }

    @Test
    fun `favorite with lat 200 is rejected`() {
        val json =
            """{"schemaVersion":${AppConstants.ExportConstants.SCHEMA_VERSION},"settings":{},""" +
                """"favoriteLocations":[{"id":"f","name":"x","lat":200,"lon":2.3}]}"""
        assertThrows(IllegalArgumentException::class.java) { SettingsExportCodec.parseExportData(json) }
    }

    @Test
    fun `waypoint with NaN coordinate is rejected`() {
        val json =
            """{"schemaVersion":${AppConstants.ExportConstants.SCHEMA_VERSION},"settings":{},""" +
                """"routes":[{"id":"r","name":"x","waypoints":[{"id":"w","lat":"NaN","lon":2.3,"orderIndex":0}]}]}"""
        assertThrows(IllegalArgumentException::class.java) { SettingsExportCodec.parseExportData(json) }
    }

    // -------------------------------------------------------------------------
    // Resilient parsing — unknown enum values fall back gracefully
    // -------------------------------------------------------------------------

    @Test
    fun `invalid speedUnit falls back to KMH`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"INVALID_UNIT","enabledWidgetFeatures":[]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(SpeedUnit.KMH, parsed.settings.speedUnit)
    }

    @Test
    fun `guidedPath round-trips and missing or unknown falls back to DEFAULT`() {
        val base =
            SettingsExportCodec.parseExportData(
                """{"schemaVersion":1,"exportedAt":0,"settings":{"guidedPath":"POKEMON_GO"},""" +
                    """"speedProfiles":[],"routes":[],"favoriteLocations":[]}""",
            )
        assertEquals(GuidedPath.POKEMON_GO, base.settings.guidedPath)
        val reparsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(base))
        assertEquals(GuidedPath.POKEMON_GO, reparsed.settings.guidedPath)
        for (v in listOf("""{}""", """{"guidedPath":"bogus"}""")) {
            val json =
                """{"schemaVersion":1,"exportedAt":0,"settings":$v,""" +
                    """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""
            assertEquals(GuidedPath.DEFAULT, SettingsExportCodec.parseExportData(json).settings.guidedPath)
        }
    }

    @Test
    fun `missing mapTileSource falls back to OSM`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH"},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(MapTileSource.OSM, parsed.settings.mapTileSource)
    }

    @Test
    fun `missing enabledWidgetFeatures defaults to AppFeature DEFAULT_WIDGET_ENABLED`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH"},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(AppFeature.DEFAULT_WIDGET_ENABLED, parsed.settings.enabledWidgetFeatures)
    }

    @Test
    fun `empty enabledWidgetFeatures array is preserved, not defaulted`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","enabledWidgetFeatures":[]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(emptySet<AppFeature>(), parsed.settings.enabledWidgetFeatures)
    }

    @Test
    fun `unknown widget feature is skipped, known feature is preserved`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,""" +
                """"settings":{"speedUnit":"KMH","enabledWidgetFeatures":["UNKNOWN_FEATURE","JOYSTICK_TOGGLE"]},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""

        val parsed = SettingsExportCodec.parseExportData(json)

        assertEquals(1, parsed.settings.enabledWidgetFeatures.size)
        assertTrue(parsed.settings.enabledWidgetFeatures.contains(AppFeature.JOYSTICK_TOGGLE))
    }

    @Test
    fun `missing planting roaming fields default cleanly`() {
        val json =
            """{"schemaVersion":1,"exportedAt":0,""" +
                """"settings":{"speedUnit":"KMH","roamingDefaults":{"radiusMeters":2000,"distanceMeters":1000,""" +
                """"speedProfileId":"walk","followRoads":true,"returnToInitialLocation":true}},""" +
                """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""

        val parsed = SettingsExportCodec.parseExportData(json)
        val roaming = parsed.settings.roamingDefaults
        assertEquals(RoamingKind.WALK_AROUND, roaming.kind)
        assertEquals(5.0, roaming.plantingStartRadiusMeters, 0.001)
        assertEquals(39.0, roaming.plantingEndRadiusMeters, 0.001)
        assertTrue(roaming.plantingInfiniteLoops)
        assertEquals(1, roaming.plantingLoopCount)
        assertEquals(5, roaming.plantingSpacingMeters)
        assertFalse(roaming.plantingExpandOnly)
        assertEquals("bike", roaming.plantingSpeedProfileId)
        assertNull(roaming.area)
    }

    @Test
    fun `roam area round trips point for point`() {
        val area = RoamArea(listOf(LatLng(48.85, 2.0 + 1.0 / 3), LatLng(48.86, 2.35), LatLng(48.855, 2.37)))
        val data = baseData().copy(settings = baseData().settings.copy(roamingDefaults = RoamingDefaults(area = area)))
        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))
        assertEquals(area, parsed.settings.roamingDefaults.area)
    }

    @Test
    fun `roam area with a missing coordinate or too few points imports as no area`() {
        listOf(
            """[{"lat":48.85,"lon":2.35},{"lat":48.86},{"lat":48.86,"lon":2.37}]""",
            """[{"lat":48.85,"lon":2.35},{"lat":48.86,"lon":2.37}]""",
            """[1,2,3]""",
        ).forEach { area ->
            val json =
                """{"schemaVersion":1,"exportedAt":0,"settings":{"speedUnit":"KMH","roamingDefaults":{"area":$area}},""" +
                    """"speedProfiles":[],"routes":[],"favoriteLocations":[]}"""
            assertNull(
                area,
                SettingsExportCodec
                    .parseExportData(json)
                    .settings.roamingDefaults.area,
            )
        }
    }

    @Test
    fun `planting roaming fields round trip`() {
        val data =
            baseData().copy(
                settings =
                    baseData().settings.copy(
                        roamingDefaults =
                            RoamingDefaults(
                                kind = RoamingKind.PLANTING,
                                plantingStartRadiusMeters = 7.0,
                                plantingEndRadiusMeters = 42.0,
                                plantingInfiniteLoops = false,
                                plantingLoopCount = 4,
                                plantingSpacingMeters = 12,
                                plantingExpandOnly = true,
                                plantingSpeedProfileId = "run",
                            ),
                    ),
            )
        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))
        val roaming = parsed.settings.roamingDefaults
        assertEquals(RoamingKind.PLANTING, roaming.kind)
        assertEquals(7.0, roaming.plantingStartRadiusMeters, 0.001)
        assertEquals(42.0, roaming.plantingEndRadiusMeters, 0.001)
        assertFalse(roaming.plantingInfiniteLoops)
        assertEquals(4, roaming.plantingLoopCount)
        assertEquals(12, roaming.plantingSpacingMeters)
        assertTrue(roaming.plantingExpandOnly)
        assertEquals("run", roaming.plantingSpeedProfileId)
    }

    @Test
    fun `round-trip preserves MPH speedUnit`() {
        val data =
            baseData().copy(
                settings = baseData().settings.copy(speedUnit = SpeedUnit.MPH),
            )

        val restored = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(data))

        assertEquals(SpeedUnit.MPH, restored.settings.speedUnit)
    }

    @Test
    fun `json without schemaVersion is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SettingsExportCodec.parseExportData("{}") }
        assertThrows(IllegalArgumentException::class.java) {
            SettingsExportCodec.parseExportData("""{"version":1,"favorites":[],"routes":[]}""")
        }
    }
}
