package com.locationjoystick.core.data

import app.cash.turbine.test
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.datastore.AppPreferencesDataSource
import com.locationjoystick.core.datastore.PreferencesDataSource
import com.locationjoystick.core.datastore.SettingsSnapshot
import com.locationjoystick.core.datastore.SpeedProfilePreferences
import com.locationjoystick.core.datastore.toAppFeature
import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.AppSettings
import com.locationjoystick.core.model.FloatingMapRect
import com.locationjoystick.core.model.GroupedListKind
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RealPositionSnapshot
import com.locationjoystick.core.model.RecentSearch
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.SpeedUnit
import com.locationjoystick.core.model.SpoofHistoryEntry
import com.locationjoystick.core.model.StoredGroundCalibration
import com.locationjoystick.core.model.TapToWalkMove
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {
    private lateinit var fakeDataSource: FakeAppPreferencesDataSource
    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() {
        fakeDataSource = FakeAppPreferencesDataSource()
        repository = SettingsRepository(fakeDataSource)
    }

    // adoptNewHotLocations

    @Test
    fun `adoptNewHotLocations selects new ids and keeps an unchecked id unchecked`() =
        runTest {
            fakeDataSource.knownHotLocationIds.value = setOf("a", "b")
            fakeDataSource.selectedHotLocationIds.value = setOf("a")

            repository.adoptNewHotLocations(setOf("a", "b", "c"))

            assertEquals(setOf("a", "c"), fakeDataSource.selectedHotLocationIds.value)
            assertEquals(setOf("a", "b", "c"), fakeDataSource.knownHotLocationIds.value)
        }

    @Test
    fun `adoptNewHotLocations leaves the selection alone when auto-add is off`() =
        runTest {
            fakeDataSource.autoAddHotEntries.value = false
            fakeDataSource.knownHotLocationIds.value = setOf("a")
            fakeDataSource.selectedHotLocationIds.value = setOf("a")

            repository.adoptNewHotLocations(setOf("a", "c"))

            assertEquals(setOf("a"), fakeDataSource.selectedHotLocationIds.value)
            assertEquals(setOf("a", "c"), fakeDataSource.knownHotLocationIds.value)
        }

    @Test
    fun `adoptNewHotLocations only records a baseline when none exists`() =
        runTest {
            fakeDataSource.selectedHotLocationIds.value = setOf("a")

            repository.adoptNewHotLocations(setOf("a", "b"))

            assertEquals(setOf("a"), fakeDataSource.selectedHotLocationIds.value)
            assertEquals(setOf("a", "b"), fakeDataSource.knownHotLocationIds.value)
        }

    // getSpeedProfiles

    @Test
    fun `getSpeedProfiles returns slow_walk, walk, run, bike, drive from preferences`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    slowWalkSpeedMs = 0.3,
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    driveSpeedMs = 15.0,
                    activeProfileId = "walk",
                )

            repository.getSpeedProfiles().test {
                val profiles = awaitItem()
                assertEquals(5, profiles.size)
                assertEquals("slow_walk", profiles[0].id)
                assertEquals(0.3, profiles[0].speedMetersPerSecond, 0.001)
                assertEquals("walk", profiles[1].id)
                assertEquals(1.4, profiles[1].speedMetersPerSecond, 0.001)
                assertEquals("run", profiles[2].id)
                assertEquals(3.0, profiles[2].speedMetersPerSecond, 0.001)
                assertEquals("bike", profiles[3].id)
                assertEquals(5.0, profiles[3].speedMetersPerSecond, 0.001)
                assertEquals("drive", profiles[4].id)
                assertEquals(15.0, profiles[4].speedMetersPerSecond, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getSpeedProfiles emits updated values when preferences change`() =
        runTest {
            repository.getSpeedProfiles().test {
                awaitItem() // initial

                fakeDataSource.speedProfilesFlow.value =
                    SpeedProfilePreferences(
                        walkSpeedMs = 2.0,
                        runSpeedMs = 4.0,
                        bikeSpeedMs = 6.0,
                        activeProfileId = "run",
                    )

                val profiles = awaitItem()
                assertEquals(2.0, profiles[1].speedMetersPerSecond, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getWalkSpeed, getRunSpeed, getBikeSpeed

    @Test
    fun `getWalkSpeed returns walk speed from preferences`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.5,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "walk",
                )

            repository.getWalkSpeed().test {
                assertEquals(1.5, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRunSpeed returns run speed from preferences`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.5,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "walk",
                )

            repository.getRunSpeed().test {
                assertEquals(3.5, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getBikeSpeed returns bike speed from preferences`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.5,
                    activeProfileId = "walk",
                )

            repository.getBikeSpeed().test {
                assertEquals(5.5, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getActiveSpeedProfile

    @Test
    fun `getActiveSpeedProfile returns walk profile when active`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "walk",
                )

            repository.getActiveSpeedProfile().test {
                val profile = awaitItem()
                assertEquals("walk", profile.id)
                assertEquals("Walk", profile.name)
                assertEquals(1.4, profile.speedMetersPerSecond, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getActiveSpeedProfile returns run profile when active`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "run",
                )

            repository.getActiveSpeedProfile().test {
                val profile = awaitItem()
                assertEquals("run", profile.id)
                assertEquals("Run", profile.name)
                assertEquals(3.0, profile.speedMetersPerSecond, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getActiveSpeedProfile returns bike profile when active`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "bike",
                )

            repository.getActiveSpeedProfile().test {
                val profile = awaitItem()
                assertEquals("bike", profile.id)
                assertEquals("Bike", profile.name)
                assertEquals(5.0, profile.speedMetersPerSecond, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getActiveSpeedProfile defaults to walk for unknown profile id`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "unknown",
                )

            repository.getActiveSpeedProfile().test {
                val profile = awaitItem()
                assertEquals("unknown", profile.id)
                assertEquals(1.4, profile.speedMetersPerSecond, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getRouteSpeedMs

    @Test
    fun `getRouteSpeedMs returns active profile speed when speedProfileId is null`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "run",
                )

            repository.getRouteSpeedMs(null).test {
                assertEquals(3.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRouteSpeedMs returns route's own profile speed regardless of active profile`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "run",
                )

            repository.getRouteSpeedMs("bike").test {
                assertEquals(5.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRouteSpeedMs falls back to active profile speed for unrecognized speedProfileId`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "run",
                )

            repository.getRouteSpeedMs("does-not-exist").test {
                assertEquals(3.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `activateSessionSpeed switches active profile and returns that speed`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "walk",
                )

            val speedMs = repository.activateSessionSpeed("bike")

            assertEquals(5.0, speedMs, 0.001)
            repository.getActiveSpeedProfile().test {
                assertEquals("bike", awaitItem().id)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `activateSessionSpeed with null keeps the current active profile`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "run",
                )

            val speedMs = repository.activateSessionSpeed(null)

            assertEquals(3.0, speedMs, 0.001)
            repository.getActiveSpeedProfile().test {
                assertEquals("run", awaitItem().id)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `activateSessionSpeed with unknown id keeps the current active profile`() =
        runTest {
            fakeDataSource.speedProfilesFlow.value =
                SpeedProfilePreferences(
                    walkSpeedMs = 1.4,
                    runSpeedMs = 3.0,
                    bikeSpeedMs = 5.0,
                    activeProfileId = "run",
                )

            val speedMs = repository.activateSessionSpeed("does-not-exist")

            assertEquals(3.0, speedMs, 0.001)
            repository.getActiveSpeedProfile().test {
                assertEquals("run", awaitItem().id)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getWidgetFeatures

    @Test
    fun `getWidgetFeatures returns mapped widget features`() =
        runTest {
            fakeDataSource.widgetItemsFlow.value = setOf("map_floating", "joystick_toggle")

            repository.getWidgetFeatures().test {
                val features = awaitItem()
                assertEquals(2, features.size)
                assertTrue(features.contains(AppFeature.MAP_FLOATING))
                assertTrue(features.contains(AppFeature.JOYSTICK_TOGGLE))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getWidgetFeatures filters out invalid keys`() =
        runTest {
            fakeDataSource.widgetItemsFlow.value = setOf("map_floating", "invalid_key", "joystick_lock")

            repository.getWidgetFeatures().test {
                val features = awaitItem()
                assertEquals(2, features.size)
                assertTrue(features.contains(AppFeature.MAP_FLOATING))
                assertTrue(features.contains(AppFeature.JOYSTICK_LOCK))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getWidgetFeatures returns empty for empty set`() =
        runTest {
            fakeDataSource.widgetItemsFlow.value = emptySet()

            repository.getWidgetFeatures().test {
                assertTrue(awaitItem().isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getOnboardingComplete

    @Test
    fun `getOnboardingComplete returns false initially`() =
        runTest {
            repository.getOnboardingComplete().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getOnboardingComplete returns true after set`() =
        runTest {
            fakeDataSource.onboardingCompleteFlow.value = true

            repository.getOnboardingComplete().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getRoamingDefaults

    @Test
    fun `getRoamingDefaults returns defaults from data source`() =
        runTest {
            val expected =
                RoamingDefaults(
                    radiusMeters = 500.0,
                    distanceMeters = 1000.0,
                    speedProfileId = "walk",
                    followRoads = true,
                    returnToInitialLocation = true,
                )
            fakeDataSource.roamingDefaultsFlow.value = expected

            repository.getRoamingDefaults().test {
                val actual = awaitItem()
                assertEquals(500.0, actual.radiusMeters, 0.001)
                assertEquals(1000.0, actual.distanceMeters, 0.001)
                assertEquals("walk", actual.speedProfileId)
                assertTrue(actual.followRoads)
                assertTrue(actual.returnToInitialLocation)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setWalkSpeed, setRunSpeed, setBikeSpeed

    @Test
    fun `setWalkSpeed updates speed profiles flow`() =
        runTest {
            repository.setWalkSpeed(2.0)

            repository.getWalkSpeed().test {
                assertEquals(2.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRunSpeed updates speed profiles flow`() =
        runTest {
            repository.setRunSpeed(4.0)

            repository.getRunSpeed().test {
                assertEquals(4.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setBikeSpeed updates speed profiles flow`() =
        runTest {
            repository.setBikeSpeed(6.0)

            repository.getBikeSpeed().test {
                assertEquals(6.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setWalkSpeed RunSpeed BikeSpeed allow values above former 15 ms anti-cheat cap`() =
        runTest {
            repository.setWalkSpeed(50.0)
            repository.setRunSpeed(50.0)
            repository.setBikeSpeed(50.0)

            repository.getWalkSpeed().test {
                assertEquals(50.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
            repository.getRunSpeed().test {
                assertEquals(50.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
            repository.getBikeSpeed().test {
                assertEquals(50.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setActiveProfileId

    @Test
    fun `setActiveProfileId updates active profile`() =
        runTest {
            repository.setActiveProfileId("bike")

            repository.getActiveSpeedProfile().test {
                val profile = awaitItem()
                assertEquals("bike", profile.id)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setWidgetFeatures

    @Test
    fun `setWidgetFeatures stores widget feature keys`() =
        runTest {
            repository.setWidgetFeatures(setOf(AppFeature.SPEED_CYCLE, AppFeature.ROUTES))

            repository.getWidgetFeatures().test {
                val features = awaitItem()
                assertEquals(2, features.size)
                assertTrue(features.contains(AppFeature.SPEED_CYCLE))
                assertTrue(features.contains(AppFeature.ROUTES))
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setOnboardingComplete

    @Test
    fun `setOnboardingComplete sets onboarding to true`() =
        runTest {
            repository.setOnboardingComplete(true)

            repository.getOnboardingComplete().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setSpeedUnit / getSpeedUnit

    @Test
    fun `getSpeedUnit returns KMH by default`() =
        runTest {
            repository.getSpeedUnit().test {
                assertEquals(SpeedUnit.KMH, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setSpeedUnit and getSpeedUnit round trip for MPH`() =
        runTest {
            repository.setSpeedUnit(SpeedUnit.MPH)

            repository.getSpeedUnit().test {
                assertEquals(SpeedUnit.MPH, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getSpeedUnit returns KMH for invalid stored value`() =
        runTest {
            fakeDataSource.speedUnitFlow.value = "INVALID_UNIT"

            repository.getSpeedUnit().test {
                assertEquals(SpeedUnit.KMH, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getRememberLastLocation / setRememberLastLocation

    @Test
    fun `getRememberLastLocation returns default false`() =
        runTest {
            repository.getRememberLastLocation().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRememberLastLocation enables remember last location`() =
        runTest {
            repository.setRememberLastLocation(true)

            repository.getRememberLastLocation().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getLastLocation / setLastLocation

    @Test
    fun `getLastLocation returns null when not set`() =
        runTest {
            repository.getLastLocation().test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setLastLocation and getLastLocation round trip`() =
        runTest {
            val location = LatLng(48.8566, 2.3522)
            repository.setLastLocation(location)

            repository.getLastLocation().test {
                val actual = awaitItem()
                assertNotNull(actual)
                assertEquals(48.8566, actual!!.latitude, 0.0001)
                assertEquals(2.3522, actual.longitude, 0.0001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getJitterIdleRadius / setJitterIdleRadius

    @Test
    fun `getJitterIdleRadius returns default value`() =
        runTest {
            val result = repository.getJitterIdleRadius()
            result.test {
                val value = awaitItem()
                assertEquals(AppPreferencesDataSource.DEFAULT_JITTER_IDLE_RADIUS_METERS, value, 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setJitterIdleRadius updates value`() =
        runTest {
            repository.setJitterIdleRadius(15.0)

            repository.getJitterIdleRadius().test {
                assertEquals(15.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getJitterMovingRadius / setJitterMovingRadius

    @Test
    fun `setJitterMovingRadius updates value`() =
        runTest {
            repository.setJitterMovingRadius(25.0)

            repository.getJitterMovingRadius().test {
                assertEquals(25.0, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getJitterMaxStepMeters / setJitterMaxStepMeters

    @Test
    fun `setJitterMaxStepMeters updates value`() =
        runTest {
            repository.setJitterMaxStepMeters(2.5)

            repository.getJitterMaxStepMeters().test {
                assertEquals(2.5, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // updateRoamingDefaults

    @Test
    fun `updateRoamingDefaults updates roaming defaults flow`() =
        runTest {
            val newDefaults =
                RoamingDefaults(
                    radiusMeters = 750.0,
                    distanceMeters = 2000.0,
                    speedProfileId = "bike",
                    followRoads = false,
                    returnToInitialLocation = false,
                    plantingSpeedProfileId = "run",
                )
            repository.updateRoamingDefaults(newDefaults)

            repository.getRoamingDefaults().test {
                val actual = awaitItem()
                assertEquals(750.0, actual.radiusMeters, 0.001)
                assertEquals(2000.0, actual.distanceMeters, 0.001)
                assertEquals("bike", actual.speedProfileId)
                assertEquals("run", actual.plantingSpeedProfileId)
                assertFalse(actual.followRoads)
                assertFalse(actual.returnToInitialLocation)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getJitterSpeedIdleVariationPct returns default`() =
        runTest {
            repository.getJitterSpeedIdleVariationPct().test {
                assertEquals(AppPreferencesDataSource.DEFAULT_JITTER_SPEED_IDLE_VARIATION_PCT, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setJitterSpeedIdleVariationPct persists value`() =
        runTest {
            repository.setJitterSpeedIdleVariationPct(20)
            repository.getJitterSpeedIdleVariationPct().test {
                assertEquals(20, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getJitterSpeedMovingVariationPct returns default`() =
        runTest {
            repository.getJitterSpeedMovingVariationPct().test {
                assertEquals(AppPreferencesDataSource.DEFAULT_JITTER_SPEED_MOVING_VARIATION_PCT, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setJitterSpeedMovingVariationPct persists value`() =
        runTest {
            repository.setJitterSpeedMovingVariationPct(30)
            repository.getJitterSpeedMovingVariationPct().test {
                assertEquals(30, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getJitterSpeedIdleWobbleProbabilityPct returns default`() =
        runTest {
            repository.getJitterSpeedIdleWobbleProbabilityPct().test {
                assertEquals(AppPreferencesDataSource.DEFAULT_JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setJitterSpeedIdleWobbleProbabilityPct persists value`() =
        runTest {
            repository.setJitterSpeedIdleWobbleProbabilityPct(30)
            repository.getJitterSpeedIdleWobbleProbabilityPct().test {
                assertEquals(30, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getJitterMaxStepMeters returns default`() =
        runTest {
            repository.getJitterMaxStepMeters().test {
                assertEquals(AppPreferencesDataSource.DEFAULT_JITTER_MAX_STEP_METERS, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setJitterMaxStepMeters clamps to allowed range`() =
        runTest {
            repository.setJitterMaxStepMeters(100.0)
            repository.getJitterMaxStepMeters().test {
                assertEquals(AppPreferencesDataSource.MAX_JITTER_STEP_METERS, awaitItem(), 0.001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // getLastTeleportTime / setLastTeleportTime

    @Test
    fun `getLastTeleportTime returns 0 initially`() =
        runTest {
            repository.getLastTeleportTime().test {
                assertEquals(0L, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setLastTeleportTime persists value`() =
        runTest {
            repository.setLastTeleportTime(123456789L)
            repository.getLastTeleportTime().test {
                assertEquals(123456789L, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // recordTeleport

    @Test
    fun `recordTeleport stores the clock and the end of the tier for the jump`() =
        runTest {
            val before = System.currentTimeMillis()
            repository.recordTeleport(LatLng(0.0, 0.0), LatLng(0.01, 0.0))
            val after = System.currentTimeMillis()
            val last = repository.getLastTeleportTime().first()
            val end = repository.getLastCooldownEndTime().first()
            assertTrue(last in before..after)
            assertEquals(last + 120_000L, end)
        }

    @Test
    fun `recordTeleport counts from the given time`() =
        runTest {
            repository.recordTeleport(LatLng(0.0, 0.0), LatLng(0.01, 0.0), sinceMs = 1_000L)
            assertEquals(1_000L, repository.getLastTeleportTime().first())
            assertEquals(121_000L, repository.getLastCooldownEndTime().first())
        }

    @Test
    fun `cooldown clock is the later of the last teleport and the last stop`() =
        runTest {
            repository.setLastTeleportTime(1_000L)
            repository.setLastStopTime(5_000L)
            assertEquals(5_000L, repository.getCooldownClock().first())
            repository.setLastTeleportTime(9_000L)
            assertEquals(9_000L, repository.getCooldownClock().first())
            repository.setLastMovedTime(12_000L)
            assertEquals(12_000L, repository.getCooldownClock().first())
        }

    @Test
    fun `recordTeleport stores no end without a previous position`() =
        runTest {
            repository.recordTeleport(null, LatLng(0.01, 0.0))
            assertEquals(0L, repository.getLastCooldownEndTime().first())
        }

    // getMapFollowsLocation / setMapFollowsLocation

    @Test
    fun `getMapFollowsLocation returns true by default`() =
        runTest {
            repository.getMapFollowsLocation().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setMapFollowsLocation persists false`() =
        runTest {
            repository.setMapFollowsLocation(false)
            repository.getMapFollowsLocation().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // realism getters / setters

    @Test
    fun `getRealismBearingHoldIdle returns default true`() =
        runTest {
            repository.getRealismBearingHoldIdle().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRealismBearingHoldIdle persists false`() =
        runTest {
            repository.setRealismBearingHoldIdle(false)
            repository.getRealismBearingHoldIdle().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRealismAltitudeEnabled returns default true`() =
        runTest {
            repository.getRealismAltitudeEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRealismAltitudeEnabled persists false`() =
        runTest {
            repository.setRealismAltitudeEnabled(false)
            repository.getRealismAltitudeEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRealismWarmupEnabled returns default false`() =
        runTest {
            repository.getRealismWarmupEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRealismWarmupEnabled persists true`() =
        runTest {
            repository.setRealismWarmupEnabled(true)
            repository.getRealismWarmupEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRealismSatelliteExtrasEnabled returns default true`() =
        runTest {
            repository.getRealismSatelliteExtrasEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRealismSatelliteExtrasEnabled persists false`() =
        runTest {
            repository.setRealismSatelliteExtrasEnabled(false)
            repository.getRealismSatelliteExtrasEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getRealismSuspendedMockingEnabled returns default false`() =
        runTest {
            repository.getRealismSuspendedMockingEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRealismSuspendedMockingEnabled persists true`() =
        runTest {
            repository.setRealismSuspendedMockingEnabled(true)
            repository.getRealismSuspendedMockingEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // sort prefs

    @Test
    fun `getRoutesSortNewestFirst returns true by default`() =
        runTest {
            repository.getRoutesSortNewestFirst().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getFavoritesSortNewestFirst returns true by default`() =
        runTest {
            repository.getFavoritesSortNewestFirst().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // hot locations

    @Test
    fun `getHotLocationsEnabled returns false by default`() =
        runTest {
            repository.getHotLocationsEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setHotLocationsEnabled persists true`() =
        runTest {
            repository.setHotLocationsEnabled(true)
            repository.getHotLocationsEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // hide teleport features

    @Test
    fun `setGuidedPath stores the name and getGuidedPath maps it back`() =
        runTest {
            repository.setGuidedPath(GuidedPath.POKEMON_GO)
            assertEquals("POKEMON_GO", fakeDataSource.guidedPathFlow.value)
            assertEquals(GuidedPath.POKEMON_GO, repository.getGuidedPath().first())
        }

    @Test
    fun `getGuidedPath defaults then maps stored name and falls back on unknown`() =
        runTest {
            repository.getGuidedPath().test {
                assertEquals(GuidedPath.DEFAULT, awaitItem())
                fakeDataSource.guidedPathFlow.value = "PIKMIN_BLOOM"
                assertEquals(GuidedPath.PIKMIN_BLOOM, awaitItem())
                fakeDataSource.guidedPathFlow.value = "nonsense"
                assertEquals(GuidedPath.DEFAULT, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getHideTeleportFeatures returns false by default`() =
        runTest {
            repository.getHideTeleportFeatures().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setHideTeleportFeatures persists true`() =
        runTest {
            repository.setHideTeleportFeatures(true)
            repository.getHideTeleportFeatures().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // hide foreground notification

    @Test
    fun `getHideForegroundNotification returns false by default`() =
        runTest {
            repository.getHideForegroundNotification().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setHideForegroundNotification persists true`() =
        runTest {
            repository.setHideForegroundNotification(true)
            repository.getHideForegroundNotification().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // route jump buttons

    @Test
    fun `getShowRouteJumpButtons returns false by default`() =
        runTest {
            repository.getShowRouteJumpButtons().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setShowRouteJumpButtons persists true`() =
        runTest {
            repository.setShowRouteJumpButtons(true)
            repository.getShowRouteJumpButtons().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // last known position

    @Test
    fun `getLastKnownPositionEnabled returns false by default`() =
        runTest {
            assertFalse(repository.getLastKnownPositionEnabled().first())
        }

    @Test
    fun `setLastKnownPositionEnabled persists true`() =
        runTest {
            repository.setLastKnownPositionEnabled(true)
            assertTrue(repository.getLastKnownPositionEnabled().first())
        }

    @Test
    fun `getAgpsResetOnStartEnabled returns false by default`() =
        runTest {
            assertFalse(repository.getAgpsResetOnStartEnabled().first())
        }

    @Test
    fun `setAgpsResetOnStartEnabled persists true`() =
        runTest {
            repository.setAgpsResetOnStartEnabled(true)
            assertTrue(repository.getAgpsResetOnStartEnabled().first())
        }

    @Test
    fun `spoof history forwards add and clear to the data source`() =
        runTest {
            repository.addSpoofHistory(1.0, 2.0, 5L)
            assertEquals(listOf(SpoofHistoryEntry(1.0, 2.0, 5L)), repository.getSpoofHistory().first())
            repository.clearSpoofHistory()
            assertEquals(emptyList<SpoofHistoryEntry>(), repository.getSpoofHistory().first())
        }

    @Test
    fun `setRealPositionSnapshot persists the snapshot`() =
        runTest {
            assertNull(repository.getRealPositionSnapshot().first())
            val snapshot = RealPositionSnapshot(LatLng(1.5, 2.5), 42L)
            repository.setRealPositionSnapshot(snapshot)
            assertEquals(snapshot, repository.getRealPositionSnapshot().first())
        }

    // real elevation / altitude override

    @Test
    fun `getRealismRealElevationEnabled defaults to true`() =
        runTest {
            repository.getRealismRealElevationEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRealismRealElevationEnabled persists false`() =
        runTest {
            repository.setRealismRealElevationEnabled(false)
            repository.getRealismRealElevationEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getBaseAltitudeOverride defaults to null`() =
        runTest {
            repository.getBaseAltitudeOverride().test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setBaseAltitudeOverride then getBaseAltitudeOverride round-trips a value`() =
        runTest {
            repository.setBaseAltitudeOverride(500.0)
            repository.getBaseAltitudeOverride().test {
                assertEquals(500.0, awaitItem()!!, 0.0001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `clearBaseAltitudeOverride resets to null`() =
        runTest {
            repository.setBaseAltitudeOverride(500.0)
            repository.clearBaseAltitudeOverride()
            repository.getBaseAltitudeOverride().test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAltitudeOverrideButtonEnabled defaults to false`() =
        runTest {
            repository.getAltitudeOverrideButtonEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setAltitudeOverrideButtonEnabled persists true`() =
        runTest {
            repository.setAltitudeOverrideButtonEnabled(true)
            repository.getAltitudeOverrideButtonEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getPauseResumeButtonEnabled defaults to false`() =
        runTest {
            repository.getPauseResumeButtonEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setPauseResumeButtonEnabled persists true`() =
        runTest {
            repository.setPauseResumeButtonEnabled(true)
            repository.getPauseResumeButtonEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getFloatingMapShareButtonEnabled defaults to true`() =
        runTest {
            repository.getFloatingMapShareButtonEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setFloatingMapShareButtonEnabled persists false`() =
        runTest {
            repository.setFloatingMapShareButtonEnabled(false)
            repository.getFloatingMapShareButtonEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getFloatingMapNorthLockButtonEnabled defaults to true`() =
        runTest {
            repository.getFloatingMapNorthLockButtonEnabled().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setFloatingMapNorthLockButtonEnabled persists false`() =
        runTest {
            repository.setFloatingMapNorthLockButtonEnabled(false)
            repository.getFloatingMapNorthLockButtonEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `getAltitudeJitterRadius defaults to ALTITUDE_SIGMA_METERS`() =
        runTest {
            repository.getAltitudeJitterRadius().test {
                assertEquals(AppConstants.RealismConstants.ALTITUDE_SIGMA_METERS, awaitItem(), 0.0001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setAltitudeJitterRadius clamps at 0 and MAX_RADIUS_METERS`() =
        runTest {
            repository.setAltitudeJitterRadius(-5.0)
            repository.getAltitudeJitterRadius().test {
                assertEquals(0.0, awaitItem(), 0.0001)
                cancelAndIgnoreRemainingEvents()
            }
            repository.setAltitudeJitterRadius(9999.0)
            repository.getAltitudeJitterRadius().test {
                assertEquals(AppConstants.JitterConstants.MAX_RADIUS_METERS, awaitItem(), 0.0001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // recent searches

    @Test
    fun `getRecentSearches returns empty list initially`() =
        runTest {
            repository.getRecentSearches().test {
                assertTrue(awaitItem().isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `addRecentSearch adds an entry`() =
        runTest {
            repository.addRecentSearch("Tokyo", 35.6762, 139.6503)
            repository.getRecentSearches().test {
                val searches = awaitItem()
                assertEquals(1, searches.size)
                assertEquals("Tokyo", searches[0].displayName)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `ground calibration delegates to the data source`() =
        runTest {
            val stored =
                StoredGroundCalibration(
                    com.locationjoystick.core.model
                        .GroundCalibration(1.0, 2.0, 3.0, 0.0, 4.0, 5.0),
                    1080,
                    2340,
                    9L,
                    50,
                    0.5,
                )
            repository.setGroundCalibration(stored)
            assertEquals(stored, fakeDataSource.groundCalibrationFlow.value)
            assertEquals(stored, repository.getGroundCalibration().first())
        }

    // recordAccessibilityDisclosure

    @Test
    fun `recordAccessibilityDisclosure accepted stores DISCLOSURE_ACCEPTED`() =
        runTest {
            repository.recordAccessibilityDisclosure(accepted = true)

            assertEquals(
                AppConstants.AccessibilityConstants.DISCLOSURE_ACCEPTED,
                fakeDataSource.accessibilityDisclosureChoiceFlow.value,
            )
            repository.getAccessibilityDisclosureAccepted().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `recordAccessibilityDisclosure declined stores DISCLOSURE_DECLINED`() =
        runTest {
            repository.recordAccessibilityDisclosure(accepted = false)

            assertEquals(
                AppConstants.AccessibilityConstants.DISCLOSURE_DECLINED,
                fakeDataSource.accessibilityDisclosureChoiceFlow.value,
            )
            repository.getAccessibilityDisclosureAccepted().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `external teleport enabled defaults false and round trips`() =
        runTest {
            assertFalse(repository.getExternalTeleportEnabled().first())

            repository.setExternalTeleportEnabled(true)

            assertTrue(repository.getExternalTeleportEnabled().first())
        }

    // reconnect tap flags

    @Test
    fun `reconnect tap enabled defaults false and round trips`() =
        runTest {
            assertFalse(repository.getReconnectTapEnabled().first())

            repository.setReconnectTapEnabled(true)

            assertTrue(repository.getReconnectTapEnabled().first())
        }

    @Test
    fun `tap to walk moves round trip through the data source`() =
        runTest {
            repository.setTapToWalkMoves(setOf(TapToWalkMove.VIA_ROADS))

            assertEquals(setOf(TapToWalkMove.VIA_ROADS), repository.getTapToWalkMoves().first())
        }

    @Test
    fun `effective flows follow their inputs and the sdk floor`() =
        runTest {
            fakeDataSource.accessibilityDisclosureChoiceFlow.value = AppConstants.AccessibilityConstants.DISCLOSURE_ACCEPTED
            repository.setTapToWalkOverlayEnabled(true)
            repository.setReconnectTapEnabled(true)

            assertFalse(repository.getEffectiveTapToWalk(sdkInt = 29).first())
            assertFalse(repository.getEffectiveReconnect(sdkInt = 29).first())
            assertTrue(repository.getEffectiveTapToWalk(sdkInt = 30).first())
            assertTrue(repository.getEffectiveReconnect(sdkInt = 30).first())

            repository.setGuidedPath(GuidedPath.PIKMIN_BLOOM)
            assertFalse(repository.getEffectiveTapToWalk(sdkInt = 30).first())
            assertFalse(repository.getEffectiveReconnect(sdkInt = 30).first())
        }

    // resetAllData

    @Test
    fun `resetAllData clears preferences but preserves onboarding complete`() =
        runTest {
            fakeDataSource.onboardingCompleteFlow.value = true
            repository.setRememberLastLocation(true)
            repository.setHotLocationsEnabled(true)

            repository.resetAllData()

            assertEquals(1, fakeDataSource.clearAllExceptOnboardingCallCount)
            repository.getOnboardingComplete().test {
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            repository.getRememberLastLocation().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            repository.getHotLocationsEnabled().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
}

class FakeAppPreferencesDataSource : PreferencesDataSource {
    val speedProfilesFlow =
        MutableStateFlow(
            SpeedProfilePreferences(
                walkSpeedMs = AppPreferencesDataSource.DEFAULT_WALK_SPEED_MS,
                runSpeedMs = AppPreferencesDataSource.DEFAULT_RUN_SPEED_MS,
                bikeSpeedMs = AppPreferencesDataSource.DEFAULT_BIKE_SPEED_MS,
                activeProfileId = AppPreferencesDataSource.DEFAULT_ACTIVE_PROFILE_ID,
            ),
        )

    val widgetItemsFlow = MutableStateFlow(AppPreferencesDataSource.DEFAULT_WIDGET_ITEMS)

    val mapItemsFlow = MutableStateFlow(AppPreferencesDataSource.DEFAULT_MAP_FAB_ITEMS)

    val featureOrderFlow = MutableStateFlow(AppFeature.DEFAULT_ORDER)

    val enabledSpeedProfileIdsFlow = MutableStateFlow(AppPreferencesDataSource.DEFAULT_ENABLED_SPEED_PROFILE_IDS)

    val roamingDefaultsFlow =
        MutableStateFlow(
            RoamingDefaults(
                radiusMeters = AppPreferencesDataSource.DEFAULT_ROAMING_RADIUS_METERS,
                distanceMeters = AppPreferencesDataSource.DEFAULT_ROAMING_DISTANCE_METERS,
                speedProfileId = AppPreferencesDataSource.DEFAULT_ROAMING_SPEED_PROFILE_ID,
                followRoads = AppPreferencesDataSource.DEFAULT_ROAMING_FOLLOW_ROADS,
                returnToInitialLocation = AppPreferencesDataSource.DEFAULT_ROAMING_RETURN_TO_START,
            ),
        )

    val onboardingCompleteFlow = MutableStateFlow(false)

    val speedUnitFlow = MutableStateFlow("KMH")

    val themeModeFlow = MutableStateFlow("DARK")

    val whatsNewLastSeenVersionFlow = MutableStateFlow("")
    val updateCheckLastCheckedAtMsFlow = MutableStateFlow(0L)
    val updateCheckCachedLatestVersionFlow = MutableStateFlow("")
    val updateCheckDismissedVersionFlow = MutableStateFlow("")

    val rememberLastLocationFlow = MutableStateFlow(false)

    val lastLocationFlow = MutableStateFlow<LatLng?>(null)

    val jitterIdleRadiusFlow = MutableStateFlow(AppPreferencesDataSource.DEFAULT_JITTER_IDLE_RADIUS_METERS)

    val jitterMovingRadiusFlow = MutableStateFlow(AppPreferencesDataSource.DEFAULT_JITTER_MOVING_RADIUS_METERS)

    val jitterMaxStepMetersFlow = MutableStateFlow(AppPreferencesDataSource.DEFAULT_JITTER_MAX_STEP_METERS)

    val lastTeleportTimeFlow = MutableStateFlow(0L)

    val mapFollowsLocationFlow = MutableStateFlow(true)

    val routeStartConfigFlow = MutableStateFlow<RouteStartConfig?>(null)

    override fun getRouteStartConfig(): Flow<RouteStartConfig?> = routeStartConfigFlow

    override suspend fun setRouteStartConfig(config: RouteStartConfig) {
        routeStartConfigFlow.value = config
    }

    override fun getSpeedProfiles(): Flow<SpeedProfilePreferences> = speedProfilesFlow

    override suspend fun setSlowWalkSpeed(ms: Double) {
        speedProfilesFlow.value =
            speedProfilesFlow.value.copy(
                slowWalkSpeedMs = ms.coerceAtLeast(AppPreferencesDataSource.MIN_SPEED_MS),
            )
    }

    override suspend fun setWalkSpeed(ms: Double) {
        speedProfilesFlow.value =
            speedProfilesFlow.value.copy(
                walkSpeedMs = ms.coerceAtLeast(AppPreferencesDataSource.MIN_SPEED_MS),
            )
    }

    override suspend fun setRunSpeed(ms: Double) {
        speedProfilesFlow.value =
            speedProfilesFlow.value.copy(
                runSpeedMs = ms.coerceAtLeast(AppPreferencesDataSource.MIN_SPEED_MS),
            )
    }

    override suspend fun setBikeSpeed(ms: Double) {
        speedProfilesFlow.value =
            speedProfilesFlow.value.copy(
                bikeSpeedMs = ms.coerceAtLeast(AppPreferencesDataSource.MIN_SPEED_MS),
            )
    }

    override suspend fun setDriveSpeed(ms: Double) {
        speedProfilesFlow.value =
            speedProfilesFlow.value.copy(
                driveSpeedMs = ms.coerceAtLeast(AppPreferencesDataSource.MIN_SPEED_MS),
            )
    }

    override suspend fun setActiveProfileId(profileId: String) {
        speedProfilesFlow.value = speedProfilesFlow.value.copy(activeProfileId = profileId)
    }

    override fun getWidgetItems(): Flow<Set<String>> = widgetItemsFlow

    override suspend fun setWidgetItems(items: Set<String>) {
        widgetItemsFlow.value = items
    }

    override fun getMapItems(): Flow<Set<String>> = mapItemsFlow

    override suspend fun setMapItems(items: Set<String>) {
        mapItemsFlow.value = items
    }

    override fun getFeatureOrder(): Flow<List<AppFeature>> = featureOrderFlow

    override suspend fun setFeatureOrder(order: List<AppFeature>) {
        featureOrderFlow.value = order
    }

    override fun getEnabledSpeedProfileIds(): Flow<Set<String>> = enabledSpeedProfileIdsFlow

    override suspend fun setEnabledSpeedProfileIds(ids: Set<String>) {
        enabledSpeedProfileIdsFlow.value = ids
    }

    override fun getRoamingDefaults(): Flow<RoamingDefaults> = roamingDefaultsFlow

    override suspend fun updateRoamingDefaults(defaults: RoamingDefaults) {
        roamingDefaultsFlow.value = defaults
    }

    override fun getOnboardingComplete(): Flow<Boolean> = onboardingCompleteFlow

    override suspend fun setOnboardingComplete(complete: Boolean) {
        onboardingCompleteFlow.value = complete
    }

    override fun getSpeedUnit(): Flow<String> = speedUnitFlow

    override suspend fun setSpeedUnit(unit: String) {
        speedUnitFlow.value = unit
    }

    override fun getThemeMode(): Flow<String> = themeModeFlow

    override suspend fun setThemeMode(mode: String) {
        themeModeFlow.value = mode
    }

    override fun getWhatsNewLastSeenVersion(): Flow<String> = whatsNewLastSeenVersionFlow

    override suspend fun setWhatsNewLastSeenVersion(version: String) {
        whatsNewLastSeenVersionFlow.value = version
    }

    override fun getUpdateCheckLastCheckedAtMs(): Flow<Long> = updateCheckLastCheckedAtMsFlow

    override suspend fun setUpdateCheckLastCheckedAtMs(timestampMs: Long) {
        updateCheckLastCheckedAtMsFlow.value = timestampMs
    }

    override fun getUpdateCheckCachedLatestVersion(): Flow<String> = updateCheckCachedLatestVersionFlow

    override suspend fun setUpdateCheckCachedLatestVersion(version: String) {
        updateCheckCachedLatestVersionFlow.value = version
    }

    override fun getUpdateCheckDismissedVersion(): Flow<String> = updateCheckDismissedVersionFlow

    override suspend fun setUpdateCheckDismissedVersion(version: String) {
        updateCheckDismissedVersionFlow.value = version
    }

    override fun getRememberLastLocation(): Flow<Boolean> = rememberLastLocationFlow

    override suspend fun setRememberLastLocation(enabled: Boolean) {
        rememberLastLocationFlow.value = enabled
    }

    override fun getLastLocation(): Flow<LatLng?> = lastLocationFlow

    override suspend fun setLastLocation(location: LatLng) {
        lastLocationFlow.value = location
    }

    private val homeFavoriteIdFlow = MutableStateFlow<String?>(null)

    override fun getHomeFavoriteId(): Flow<String?> = homeFavoriteIdFlow

    override suspend fun setHomeFavoriteId(id: String?) {
        homeFavoriteIdFlow.value = id
    }

    override fun getJitterIdleRadius(): Flow<Double> = jitterIdleRadiusFlow

    override fun getJitterMovingRadius(): Flow<Double> = jitterMovingRadiusFlow

    override fun getJitterMaxStepMeters(): Flow<Double> = jitterMaxStepMetersFlow

    override suspend fun setJitterIdleRadius(meters: Double) {
        jitterIdleRadiusFlow.value = meters.coerceIn(0.0, AppPreferencesDataSource.MAX_JITTER_RADIUS_METERS)
    }

    override suspend fun setJitterMovingRadius(meters: Double) {
        jitterMovingRadiusFlow.value = meters.coerceIn(0.0, AppPreferencesDataSource.MAX_JITTER_RADIUS_METERS)
    }

    override suspend fun setJitterMaxStepMeters(meters: Double) {
        jitterMaxStepMetersFlow.value =
            meters.coerceIn(AppPreferencesDataSource.MIN_JITTER_STEP_METERS, AppPreferencesDataSource.MAX_JITTER_STEP_METERS)
    }

    override fun getLastTeleportTime(): Flow<Long> = lastTeleportTimeFlow

    override suspend fun setLastTeleportTime(ms: Long) {
        lastTeleportTimeFlow.value = ms
    }

    private val lastCooldownEndFlow = MutableStateFlow(0L)

    override fun getLastCooldownEndTime(): Flow<Long> = lastCooldownEndFlow

    override suspend fun setLastCooldownEndTime(ms: Long) {
        lastCooldownEndFlow.value = ms
    }

    private val lastMovedFlow = MutableStateFlow(0L)

    override fun getLastMovedTime(): Flow<Long> = lastMovedFlow

    override suspend fun setLastMovedTime(ms: Long) {
        lastMovedFlow.value = ms
    }

    private val lastStopFlow = MutableStateFlow(0L)

    override fun getLastStopTime(): Flow<Long> = lastStopFlow

    override suspend fun setLastStopTime(ms: Long) {
        lastStopFlow.value = ms
    }

    override fun getMapFollowsLocation(): Flow<Boolean> = mapFollowsLocationFlow

    override suspend fun setMapFollowsLocation(enabled: Boolean) {
        mapFollowsLocationFlow.value = enabled
    }

    private val disabledGeocodingProvidersFlow = MutableStateFlow<Set<String>>(emptySet())

    override fun getDisabledGeocodingProviders(): Flow<Set<String>> = disabledGeocodingProvidersFlow

    override suspend fun setDisabledGeocodingProviders(names: Set<String>) {
        disabledGeocodingProvidersFlow.value = names
    }

    val guidedPathFlow = MutableStateFlow(GuidedPath.DEFAULT.name)

    override fun getGuidedPath(): Flow<String> = guidedPathFlow

    override suspend fun setGuidedPath(name: String) {
        guidedPathFlow.value = name
    }

    private val mapTileSourceFlow = MutableStateFlow(MapTileSource.DEFAULT.name)

    override fun getMapTileSource(): Flow<String> = mapTileSourceFlow

    override suspend fun setMapTileSource(name: String) {
        mapTileSourceFlow.value = name
    }

    private val realismBearingHoldIdleFlow =
        MutableStateFlow(AppConstants.RealismConstants.BEARING_HOLD_ON_IDLE_DEFAULT)
    private val realismAltitudeEnabledFlow = MutableStateFlow(AppConstants.RealismConstants.ALTITUDE_ENABLED_DEFAULT)
    private val realismWarmupEnabledFlow = MutableStateFlow(AppConstants.RealismConstants.WARMUP_ENABLED_DEFAULT)
    private val realismSatelliteExtrasEnabledFlow =
        MutableStateFlow(AppConstants.RealismConstants.SATELLITE_EXTRAS_ENABLED_DEFAULT)
    private val realismSuspendedMockingEnabledFlow =
        MutableStateFlow(AppConstants.RealismConstants.SUSPENDED_MOCKING_ENABLED_DEFAULT)

    override fun getRealismBearingHoldIdle(): Flow<Boolean> = realismBearingHoldIdleFlow

    override fun getRealismAltitudeEnabled(): Flow<Boolean> = realismAltitudeEnabledFlow

    override fun getRealismWarmupEnabled(): Flow<Boolean> = realismWarmupEnabledFlow

    override fun getRealismSatelliteExtrasEnabled(): Flow<Boolean> = realismSatelliteExtrasEnabledFlow

    override fun getRealismSuspendedMockingEnabled(): Flow<Boolean> = realismSuspendedMockingEnabledFlow

    override suspend fun setRealismBearingHoldIdle(enabled: Boolean) {
        realismBearingHoldIdleFlow.value = enabled
    }

    override suspend fun setRealismAltitudeEnabled(enabled: Boolean) {
        realismAltitudeEnabledFlow.value = enabled
    }

    override suspend fun setRealismWarmupEnabled(enabled: Boolean) {
        realismWarmupEnabledFlow.value = enabled
    }

    override suspend fun setRealismSatelliteExtrasEnabled(enabled: Boolean) {
        realismSatelliteExtrasEnabledFlow.value = enabled
    }

    override suspend fun setRealismSuspendedMockingEnabled(enabled: Boolean) {
        realismSuspendedMockingEnabledFlow.value = enabled
    }

    private val fusedMockEnabledFlow = MutableStateFlow(AppConstants.RealismConstants.FUSED_MOCK_ENABLED_DEFAULT)

    override fun getFusedMockEnabled(): Flow<Boolean> = fusedMockEnabledFlow

    override suspend fun setFusedMockEnabled(enabled: Boolean) {
        fusedMockEnabledFlow.value = enabled
    }

    private val routesSortNewestFirstFlow = MutableStateFlow(true)
    private val favoritesSortNewestFirstFlow = MutableStateFlow(true)
    private val routesManualOrderFlow = MutableStateFlow<List<String>>(emptyList())
    private val favoritesManualOrderFlow = MutableStateFlow<List<String>>(emptyList())

    override fun getRoutesManualOrder(): Flow<List<String>> = routesManualOrderFlow

    override suspend fun setRoutesManualOrder(ids: List<String>) {
        routesManualOrderFlow.value = ids
    }

    override fun getFavoritesManualOrder(): Flow<List<String>> = favoritesManualOrderFlow

    override suspend fun setFavoritesManualOrder(ids: List<String>) {
        favoritesManualOrderFlow.value = ids
    }

    override fun getRoutesSortNewestFirst(): Flow<Boolean> = routesSortNewestFirstFlow

    override suspend fun setRoutesSortNewestFirst(newestFirst: Boolean) {
        routesSortNewestFirstFlow.value = newestFirst
    }

    override fun getFavoritesSortNewestFirst(): Flow<Boolean> = favoritesSortNewestFirstFlow

    override suspend fun setFavoritesSortNewestFirst(newestFirst: Boolean) {
        favoritesSortNewestFirstFlow.value = newestFirst
    }

    private val jitterSpeedIdleVariationPctFlow =
        MutableStateFlow(AppPreferencesDataSource.DEFAULT_JITTER_SPEED_IDLE_VARIATION_PCT)
    private val jitterSpeedMovingVariationPctFlow =
        MutableStateFlow(AppPreferencesDataSource.DEFAULT_JITTER_SPEED_MOVING_VARIATION_PCT)

    override fun getJitterSpeedIdleVariationPct(): Flow<Int> = jitterSpeedIdleVariationPctFlow

    override fun getJitterSpeedMovingVariationPct(): Flow<Int> = jitterSpeedMovingVariationPctFlow

    override suspend fun setJitterSpeedIdleVariationPct(pct: Int) {
        jitterSpeedIdleVariationPctFlow.value =
            pct.coerceIn(
                AppConstants.JitterConstants.SPEED_VARIATION_PCT_MIN,
                AppConstants.JitterConstants.SPEED_VARIATION_PCT_MAX,
            )
    }

    override suspend fun setJitterSpeedMovingVariationPct(pct: Int) {
        jitterSpeedMovingVariationPctFlow.value =
            pct.coerceIn(
                AppConstants.JitterConstants.SPEED_VARIATION_PCT_MIN,
                AppConstants.JitterConstants.SPEED_VARIATION_PCT_MAX,
            )
    }

    private val jitterSpeedIdleWobbleProbabilityPctFlow =
        MutableStateFlow(AppPreferencesDataSource.DEFAULT_JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT)

    override fun getJitterSpeedIdleWobbleProbabilityPct(): Flow<Int> = jitterSpeedIdleWobbleProbabilityPctFlow

    override suspend fun setJitterSpeedIdleWobbleProbabilityPct(pct: Int) {
        jitterSpeedIdleWobbleProbabilityPctFlow.value =
            pct.coerceIn(
                AppConstants.JitterConstants.SPEED_VARIATION_PCT_MIN,
                AppConstants.JitterConstants.SPEED_VARIATION_PCT_MAX,
            )
    }

    private val hotLocationsEnabledFlow = MutableStateFlow(false)

    override fun getHotLocationsEnabled(): Flow<Boolean> = hotLocationsEnabledFlow

    override suspend fun setHotLocationsEnabled(enabled: Boolean) {
        hotLocationsEnabledFlow.value = enabled
    }

    private val hideCooldownHintsFlow = MutableStateFlow(false)

    override fun getHideCooldownHints(): Flow<Boolean> = hideCooldownHintsFlow

    override suspend fun setHideCooldownHints(enabled: Boolean) {
        hideCooldownHintsFlow.value = enabled
    }

    private val hideTeleportFeaturesFlow = MutableStateFlow(false)

    override fun getHideTeleportFeatures(): Flow<Boolean> = hideTeleportFeaturesFlow

    override suspend fun setHideTeleportFeatures(enabled: Boolean) {
        hideTeleportFeaturesFlow.value = enabled
    }

    private val hideWidgetOverlayFlow = MutableStateFlow(false)

    override fun getHideWidgetOverlay(): Flow<Boolean> = hideWidgetOverlayFlow

    override suspend fun setHideWidgetOverlay(enabled: Boolean) {
        hideWidgetOverlayFlow.value = enabled
    }

    private val keepWidgetOnIdleFlow = MutableStateFlow(false)

    override fun getKeepWidgetOnIdle(): Flow<Boolean> = keepWidgetOnIdleFlow

    override suspend fun setKeepWidgetOnIdle(enabled: Boolean) {
        keepWidgetOnIdleFlow.value = enabled
    }

    private val hideForegroundNotificationFlow = MutableStateFlow(false)

    override fun getHideForegroundNotification(): Flow<Boolean> = hideForegroundNotificationFlow

    override suspend fun setHideForegroundNotification(enabled: Boolean) {
        hideForegroundNotificationFlow.value = enabled
    }

    private val showRouteJumpButtonsFlow =
        MutableStateFlow(AppConstants.ProfileConstants.SHOW_ROUTE_JUMP_BUTTONS_DEFAULT)

    override fun getShowRouteJumpButtons(): Flow<Boolean> = showRouteJumpButtonsFlow

    override suspend fun setShowRouteJumpButtons(enabled: Boolean) {
        showRouteJumpButtonsFlow.value = enabled
    }

    override fun getShowSavedOnMap(): Flow<Boolean> = flowOf(true)

    override suspend fun setShowSavedOnMap(enabled: Boolean) = Unit

    private val lastKnownPositionEnabledFlow =
        MutableStateFlow(AppConstants.ProfileConstants.LAST_KNOWN_POSITION_ENABLED_DEFAULT)

    override fun getLastKnownPositionEnabled(): Flow<Boolean> = lastKnownPositionEnabledFlow

    override suspend fun setLastKnownPositionEnabled(enabled: Boolean) {
        lastKnownPositionEnabledFlow.value = enabled
    }

    private val agpsResetOnStartEnabledFlow =
        MutableStateFlow(AppConstants.ProfileConstants.AGPS_RESET_ON_START_ENABLED_DEFAULT)

    override fun getAgpsResetOnStartEnabled(): Flow<Boolean> = agpsResetOnStartEnabledFlow

    override suspend fun setAgpsResetOnStartEnabled(enabled: Boolean) {
        agpsResetOnStartEnabledFlow.value = enabled
    }

    private val realPositionSnapshotFlow = MutableStateFlow<RealPositionSnapshot?>(null)

    override fun getRealPositionSnapshot(): Flow<RealPositionSnapshot?> = realPositionSnapshotFlow

    override suspend fun setRealPositionSnapshot(snapshot: RealPositionSnapshot) {
        realPositionSnapshotFlow.value = snapshot
    }

    private val spoofHistoryFlow = MutableStateFlow<List<SpoofHistoryEntry>>(emptyList())

    override fun getSpoofHistory(): Flow<List<SpoofHistoryEntry>> = spoofHistoryFlow

    override suspend fun addSpoofHistory(
        lat: Double,
        lon: Double,
        atMs: Long,
    ) {
        spoofHistoryFlow.value = listOf(SpoofHistoryEntry(lat, lon, atMs)) + spoofHistoryFlow.value
    }

    override suspend fun clearSpoofHistory() {
        spoofHistoryFlow.value = emptyList()
    }

    private val bypassMockLocationCheckFlow = MutableStateFlow(false)

    private val overlayOfferShownFlow = MutableStateFlow(false)

    override fun getOverlayOfferShown(): Flow<Boolean> = overlayOfferShownFlow

    override suspend fun setOverlayOfferShown() {
        overlayOfferShownFlow.value = true
    }

    override fun getBypassMockLocationCheck(): Flow<Boolean> = bypassMockLocationCheckFlow

    override suspend fun setBypassMockLocationCheck(enabled: Boolean) {
        bypassMockLocationCheckFlow.value = enabled
    }

    private val realismRealElevationEnabledFlow = MutableStateFlow(true)

    override fun getRealismRealElevationEnabled(): Flow<Boolean> = realismRealElevationEnabledFlow

    override suspend fun setRealismRealElevationEnabled(enabled: Boolean) {
        realismRealElevationEnabledFlow.value = enabled
    }

    val baseAltitudeOverrideFlow = MutableStateFlow<Double?>(null)

    override fun getBaseAltitudeOverride(): Flow<Double?> = baseAltitudeOverrideFlow

    override suspend fun setBaseAltitudeOverride(meters: Double) {
        baseAltitudeOverrideFlow.value = meters
    }

    override suspend fun clearBaseAltitudeOverride() {
        baseAltitudeOverrideFlow.value = null
    }

    private val altitudeOverrideButtonEnabledFlow = MutableStateFlow(false)

    override fun getAltitudeOverrideButtonEnabled(): Flow<Boolean> = altitudeOverrideButtonEnabledFlow

    override suspend fun setAltitudeOverrideButtonEnabled(enabled: Boolean) {
        altitudeOverrideButtonEnabledFlow.value = enabled
    }

    private val pauseResumeButtonEnabledFlow = MutableStateFlow(false)

    override fun getPauseResumeButtonEnabled(): Flow<Boolean> = pauseResumeButtonEnabledFlow

    override suspend fun setPauseResumeButtonEnabled(enabled: Boolean) {
        pauseResumeButtonEnabledFlow.value = enabled
    }

    private val resumeSpoofingOnTeleportFlow = MutableStateFlow(true)

    override fun getResumeSpoofingOnTeleport(): Flow<Boolean> = resumeSpoofingOnTeleportFlow

    override suspend fun setResumeSpoofingOnTeleport(enabled: Boolean) {
        resumeSpoofingOnTeleportFlow.value = enabled
    }

    private val floatingMapShareButtonEnabledFlow = MutableStateFlow(true)

    override fun getFloatingMapShareButtonEnabled(): Flow<Boolean> = floatingMapShareButtonEnabledFlow

    override suspend fun setFloatingMapShareButtonEnabled(enabled: Boolean) {
        floatingMapShareButtonEnabledFlow.value = enabled
    }

    private val floatingMapNorthLockButtonEnabledFlow = MutableStateFlow(true)

    override fun getFloatingMapNorthLockButtonEnabled(): Flow<Boolean> = floatingMapNorthLockButtonEnabledFlow

    override suspend fun setFloatingMapNorthLockButtonEnabled(enabled: Boolean) {
        floatingMapNorthLockButtonEnabledFlow.value = enabled
    }

    private val debugStatsEnabledFlow = MutableStateFlow(false)

    override fun getDebugStatsEnabled(): Flow<Boolean> = debugStatsEnabledFlow

    override suspend fun setDebugStatsEnabled(enabled: Boolean) {
        debugStatsEnabledFlow.value = enabled
    }

    private val altitudeJitterRadiusFlow = MutableStateFlow(AppConstants.RealismConstants.ALTITUDE_SIGMA_METERS)

    override fun getAltitudeJitterRadius(): Flow<Double> = altitudeJitterRadiusFlow

    override suspend fun setAltitudeJitterRadius(meters: Double) {
        altitudeJitterRadiusFlow.value = meters.coerceIn(0.0, AppConstants.JitterConstants.MAX_RADIUS_METERS)
    }

    private val plantingRadiusFlow = MutableStateFlow(AppConstants.RouteConstants.PLANTING_DEFAULT_RADIUS_METERS)

    override fun getPlantingRadius(): Flow<Double> = plantingRadiusFlow

    override suspend fun setPlantingRadius(meters: Double) {
        plantingRadiusFlow.value = meters
    }

    override fun getSelectedHotLocationIds(): Flow<Set<String>> = selectedHotLocationIds

    override suspend fun setSelectedHotLocationIds(ids: Set<String>) {
        selectedHotLocationIds.value = ids
    }

    override fun getHotRoutesEnabled(): Flow<Boolean> = flowOf(false)

    override suspend fun setHotRoutesEnabled(enabled: Boolean) = Unit

    val autoAddHotEntries = MutableStateFlow(true)
    val knownHotLocationIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedHotLocationIds = MutableStateFlow<Set<String>>(emptySet())

    override fun getAutoAddHotEntries(): Flow<Boolean> = autoAddHotEntries

    override suspend fun setAutoAddHotEntries(enabled: Boolean) {
        autoAddHotEntries.value = enabled
    }

    override fun getKnownHotLocationIds(): Flow<Set<String>> = knownHotLocationIds

    override suspend fun setKnownHotLocationIds(ids: Set<String>) {
        knownHotLocationIds.value = ids
    }

    override fun getKnownHotRouteIds(): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun setKnownHotRouteIds(ids: Set<String>) = Unit

    override fun getSelectedHotRouteIds(): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun setSelectedHotRouteIds(ids: Set<String>) = Unit

    val floatingMapQuickWalkFlow = MutableStateFlow(false)

    override fun getFloatingMapQuickWalk(): Flow<Boolean> = floatingMapQuickWalkFlow

    override suspend fun setFloatingMapQuickWalk(enabled: Boolean) {
        floatingMapQuickWalkFlow.value = enabled
    }

    val floatingMapRectFlow = MutableStateFlow<FloatingMapRect?>(null)

    override fun getFloatingMapRect(): Flow<FloatingMapRect?> = floatingMapRectFlow

    override suspend fun setFloatingMapRect(rect: FloatingMapRect?) {
        floatingMapRectFlow.value = rect
    }

    val tapToWalkOverlayEnabledFlow = MutableStateFlow(false)

    override fun getTapToWalkOverlayEnabled(): Flow<Boolean> = tapToWalkOverlayEnabledFlow

    override suspend fun setTapToWalkOverlayEnabled(enabled: Boolean) {
        tapToWalkOverlayEnabledFlow.value = enabled
    }

    val tapToWalkMovesFlow = MutableStateFlow(TapToWalkMove.DEFAULT)

    override fun getTapToWalkMoves(): Flow<Set<TapToWalkMove>> = tapToWalkMovesFlow

    override suspend fun setTapToWalkMoves(moves: Set<TapToWalkMove>) {
        tapToWalkMovesFlow.value = moves
    }

    val groundCalibrationFlow = MutableStateFlow<StoredGroundCalibration?>(null)

    override fun getGroundCalibration(): Flow<StoredGroundCalibration?> = groundCalibrationFlow

    override suspend fun setGroundCalibration(value: StoredGroundCalibration?) {
        groundCalibrationFlow.value = value
    }

    val accessibilityDisclosureChoiceFlow = MutableStateFlow("")

    override fun getAccessibilityDisclosureChoice(): Flow<String> = accessibilityDisclosureChoiceFlow

    override suspend fun setAccessibilityDisclosureChoice(choice: String) {
        accessibilityDisclosureChoiceFlow.value = choice
    }

    val reconnectTapEnabledFlow = MutableStateFlow(false)

    override fun getReconnectTapEnabled(): Flow<Boolean> = reconnectTapEnabledFlow

    override suspend fun setReconnectTapEnabled(enabled: Boolean) {
        reconnectTapEnabledFlow.value = enabled
    }

    val externalTeleportEnabledFlow = MutableStateFlow(false)

    override fun getExternalTeleportEnabled(): Flow<Boolean> = externalTeleportEnabledFlow

    override suspend fun setExternalTeleportEnabled(enabled: Boolean) {
        externalTeleportEnabledFlow.value = enabled
    }

    private val launchAfterStartPackageFlow = MutableStateFlow<String?>(null)

    override fun getLaunchAfterStartPackage(): Flow<String?> = launchAfterStartPackageFlow

    override suspend fun setLaunchAfterStartPackage(packageName: String?) {
        launchAfterStartPackageFlow.value = packageName
    }

    override fun getCollapsedGroups(kind: GroupedListKind): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun setCollapsedGroups(
        kind: GroupedListKind,
        keys: Set<String>,
    ) = Unit

    val recentSearchesFlow = MutableStateFlow<List<RecentSearch>>(emptyList())

    override fun getRecentSearches(): Flow<List<RecentSearch>> = recentSearchesFlow

    override suspend fun addRecentSearch(
        displayName: String,
        lat: Double,
        lon: Double,
    ) {
        val updated =
            (listOf(RecentSearch(displayName, lat, lon)) + recentSearchesFlow.value)
                .distinctBy { it.displayName }
                .take(AppConstants.NominatimConstants.RECENT_SEARCHES_MAX_COUNT)
        recentSearchesFlow.value = updated
    }

    override fun getSettingsSnapshot(): Flow<SettingsSnapshot> =
        flowOf(
            SettingsSnapshot(
                settings =
                    AppSettings(
                        featureOrder = featureOrderFlow.value,
                        enabledWidgetFeatures = AppPreferencesDataSource.DEFAULT_WIDGET_ITEMS.mapNotNull { it.toAppFeature() }.toSet(),
                        enabledMapFeatures = AppPreferencesDataSource.DEFAULT_MAP_FAB_ITEMS.mapNotNull { it.toAppFeature() }.toSet(),
                        rememberLastLocation = false,
                        roamingDefaults = roamingDefaultsFlow.value,
                    ),
                slowWalkSpeedMs = AppPreferencesDataSource.DEFAULT_SLOW_WALK_SPEED_MS,
                walkSpeedMs = AppPreferencesDataSource.DEFAULT_WALK_SPEED_MS,
                runSpeedMs = AppPreferencesDataSource.DEFAULT_RUN_SPEED_MS,
                bikeSpeedMs = AppPreferencesDataSource.DEFAULT_BIKE_SPEED_MS,
                driveSpeedMs = AppPreferencesDataSource.DEFAULT_DRIVE_SPEED_MS,
                jitterIdleRadius = AppPreferencesDataSource.DEFAULT_JITTER_IDLE_RADIUS_METERS,
                jitterMovingRadius = AppPreferencesDataSource.DEFAULT_JITTER_MOVING_RADIUS_METERS,
                jitterMaxStepMeters = AppPreferencesDataSource.DEFAULT_JITTER_MAX_STEP_METERS,
                jitterSpeedIdleVariationPct = AppPreferencesDataSource.DEFAULT_JITTER_SPEED_IDLE_VARIATION_PCT,
                jitterSpeedMovingVariationPct = AppPreferencesDataSource.DEFAULT_JITTER_SPEED_MOVING_VARIATION_PCT,
                jitterSpeedIdleWobbleProbabilityPct = AppPreferencesDataSource.DEFAULT_JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT,
                hotLocationsEnabled = false,
                selectedHotLocationIds = emptySet(),
                hotRoutesEnabled = false,
                selectedHotRouteIds = emptySet(),
            ),
        )

    override suspend fun applySnapshot(snapshot: SettingsSnapshot) {
        speedProfilesFlow.value =
            speedProfilesFlow.value.copy(
                slowWalkSpeedMs = snapshot.slowWalkSpeedMs,
                walkSpeedMs = snapshot.walkSpeedMs,
                runSpeedMs = snapshot.runSpeedMs,
                bikeSpeedMs = snapshot.bikeSpeedMs,
                driveSpeedMs = snapshot.driveSpeedMs,
            )
        widgetItemsFlow.value =
            snapshot.settings.enabledWidgetFeatures
                .map { it.name.lowercase() }
                .toSet()
        mapItemsFlow.value =
            snapshot.settings.enabledMapFeatures
                .map { it.name.lowercase() }
                .toSet()
        featureOrderFlow.value = snapshot.settings.featureOrder
    }

    var clearAllExceptOnboardingCallCount = 0

    override suspend fun clearAllExceptOnboarding() {
        clearAllExceptOnboardingCallCount++
        val onboardingComplete = onboardingCompleteFlow.value
        speedProfilesFlow.value =
            SpeedProfilePreferences(
                walkSpeedMs = AppPreferencesDataSource.DEFAULT_WALK_SPEED_MS,
                runSpeedMs = AppPreferencesDataSource.DEFAULT_RUN_SPEED_MS,
                bikeSpeedMs = AppPreferencesDataSource.DEFAULT_BIKE_SPEED_MS,
                activeProfileId = AppPreferencesDataSource.DEFAULT_ACTIVE_PROFILE_ID,
            )
        widgetItemsFlow.value = AppPreferencesDataSource.DEFAULT_WIDGET_ITEMS
        mapItemsFlow.value = AppPreferencesDataSource.DEFAULT_MAP_FAB_ITEMS
        featureOrderFlow.value = AppFeature.DEFAULT_ORDER
        rememberLastLocationFlow.value = false
        hotLocationsEnabledFlow.value = false
        hideTeleportFeaturesFlow.value = false
        hideWidgetOverlayFlow.value = false
        hideForegroundNotificationFlow.value = false
        showRouteJumpButtonsFlow.value = false
        lastKnownPositionEnabledFlow.value = false
        agpsResetOnStartEnabledFlow.value = false
        realPositionSnapshotFlow.value = null
        bypassMockLocationCheckFlow.value = false
        onboardingCompleteFlow.value = onboardingComplete
    }
}
