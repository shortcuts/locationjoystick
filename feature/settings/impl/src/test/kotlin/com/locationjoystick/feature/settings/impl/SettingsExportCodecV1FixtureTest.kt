package com.locationjoystick.feature.settings.impl

import com.locationjoystick.core.common.constants.AppConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsExportCodecV1FixtureTest {
    private val v1Fixture =
        """
        {
          "schemaVersion": 1,
          "exportedAt": 1700000000000,
          "settings": {
            "speedUnit": "KMH",
            "enabledWidgetFeatures": ["JOYSTICK_TOGGLE", "SPEED_CYCLE"]
          },
          "speedProfiles": [],
          "routes": [],
          "favoriteLocations": [],
          "jitterIdleRadius": 0.5,
          "jitterMovingRadius": 1.5,
          "jitterIntervalSeconds": 3
        }
        """.trimIndent()

    @Test
    fun `v1 fixture parses successfully`() {
        val result = SettingsExportCodec.parseExportData(v1Fixture)
        assertEquals(1, result.schemaVersion)
    }

    @Test
    fun `v1 round-trip preserves all realism fields`() {
        val original =
            SettingsExportCodec.parseExportData(v1Fixture).copy(
                settings =
                    SettingsExportCodec.parseExportData(v1Fixture).settings.copy(
                        bearingHoldOnIdle = false,
                        altitudeEnabled = false,
                        warmupEnabled = true,
                        satelliteExtrasEnabled = false,
                        suspendedMockingEnabled = true,
                    ),
            )
        val serialized = SettingsExportCodec.serializeExportData(original)
        val parsed = SettingsExportCodec.parseExportData(serialized)
        assertEquals(false, parsed.settings.bearingHoldOnIdle)
        assertEquals(false, parsed.settings.altitudeEnabled)
        assertEquals(true, parsed.settings.warmupEnabled)
        assertEquals(false, parsed.settings.satelliteExtrasEnabled)
        assertEquals(true, parsed.settings.suspendedMockingEnabled)
    }

    @Test
    fun `v1 fixture without altitude fields falls back to defaults`() {
        val result = SettingsExportCodec.parseExportData(v1Fixture)
        assertEquals(AppConstants.RealismConstants.REAL_ELEVATION_ENABLED_DEFAULT, result.settings.realElevationEnabled)
        assertEquals(AppConstants.RealismConstants.ALTITUDE_SIGMA_METERS, result.settings.altitudeJitterRadiusMeters, 0.0001)
        assertEquals(false, result.settings.altitudeOverrideButtonEnabled)
        assertEquals(false, result.settings.pauseResumeButtonEnabled)
        assertEquals(true, result.settings.resumeSpoofingOnTeleport)
        assertEquals(true, result.settings.floatingMapShareButtonEnabled)
        assertEquals(true, result.settings.floatingMapNorthLockButtonEnabled)
    }

    @Test
    fun `planting radius defaults to 35 when absent and round-trips when set`() {
        val base = SettingsExportCodec.parseExportData(v1Fixture)
        assertEquals(35.0, base.settings.plantingRadiusMeters, 0.0001)
        val original = base.copy(settings = base.settings.copy(plantingRadiusMeters = 80.0))
        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(original))
        assertEquals(80.0, parsed.settings.plantingRadiusMeters, 0.0001)
    }

    @Test
    fun `altitude fields round-trip through serialize and parse`() {
        val original =
            SettingsExportCodec.parseExportData(v1Fixture).copy(
                settings =
                    SettingsExportCodec.parseExportData(v1Fixture).settings.copy(
                        realElevationEnabled = false,
                        altitudeJitterRadiusMeters = 1.5,
                        altitudeOverrideButtonEnabled = true,
                        pauseResumeButtonEnabled = true,
                        resumeSpoofingOnTeleport = false,
                        floatingMapShareButtonEnabled = false,
                        floatingMapNorthLockButtonEnabled = false,
                    ),
            )
        val parsed = SettingsExportCodec.parseExportData(SettingsExportCodec.serializeExportData(original))
        assertEquals(false, parsed.settings.realElevationEnabled)
        assertEquals(1.5, parsed.settings.altitudeJitterRadiusMeters, 0.0001)
        assertEquals(true, parsed.settings.altitudeOverrideButtonEnabled)
        assertEquals(true, parsed.settings.pauseResumeButtonEnabled)
        assertEquals(false, parsed.settings.resumeSpoofingOnTeleport)
        assertEquals(false, parsed.settings.floatingMapShareButtonEnabled)
        assertEquals(false, parsed.settings.floatingMapNorthLockButtonEnabled)
    }

    @Test
    fun `version 0 throws`() {
        val v0Json = v1Fixture.replace(""""schemaVersion": 1""", """"schemaVersion": 0""")
        try {
            SettingsExportCodec.parseExportData(v0Json)
            assertTrue("Should have thrown", false)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Unsupported") == true)
        }
    }

    @Test
    fun `version 3 throws`() {
        val v3Json = v1Fixture.replace(""""schemaVersion": 1""", """"schemaVersion": 3""")
        try {
            SettingsExportCodec.parseExportData(v3Json)
            assertTrue("Should have thrown", false)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Unsupported") == true)
        }
    }
}
