package com.locationjoystick.app.smoke

import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.Waypoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.maplibre.android.maps.MapView
import javax.inject.Inject

/**
 * Taps a saved place at the centre of the real map. The drawing and the hit test both run inside
 * MapLibre, so no unit test can catch a layer that is not drawn or a tap that misses it.
 */
@HiltAndroidTest
class SavedPlacesMapSmokeTest : BaseSmokeTest() {
    @Inject lateinit var favoriteRepository: FavoriteRepository

    @Inject lateinit var routeRepository: RouteRepository

    @Inject lateinit var settingsRepository: SettingsRepository

    @Inject lateinit var locationRepository: LocationRepository

    // Off the default centre: a late real GPS fix replaces a position that still equals the default.
    private val center = offset(ORIGIN, 90.0, 1_000.0)

    // The map opens on the current position, and earlier classes in the run leave theirs behind.
    @Before
    override fun setup() {
        super.setup()
        composeRule.waitUntil(10_000) { locationRepository.currentPosition.value != null }
        locationRepository.setPositionInternal(center)
    }

    /** Opens the map, taps its centre once, and reports whether [text] shows within [timeoutMs]. */
    private fun openMapAndTapCenter(
        text: String,
        timeoutMs: Long = 5_000,
    ): Boolean {
        composeRule.waitForIdleScreen()
        composeRule.navigateFromIdle("Map")
        // The saved layer fills in after the map style loads; a tap before that would miss it.
        Thread.sleep(STYLE_LOAD_MS)
        onView(isAssignableFrom(MapView::class.java)).perform(click())
        return runCatching {
            composeRule.waitUntil(timeoutMs) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        }.isSuccess
    }

    @Test
    fun tapping_a_saved_favorite_on_the_map_opens_its_sheet() {
        runBlocking { favoriteRepository.addFavorite(id = "smoke-map-fav", name = "Smoke Map Favorite", position = center) }
        assertTrue(openMapAndTapCenter("Smoke Map Favorite"))
    }

    @Test
    fun tapping_a_saved_route_on_the_map_opens_its_start_options() {
        runBlocking {
            routeRepository
                .insertRoute(
                    Route(
                        id = "smoke-map-route",
                        name = "Smoke Map Route",
                        waypoints =
                            listOf(
                                Waypoint(id = "w1", position = LatLng(center.latitude - 0.002, center.longitude), orderIndex = 0),
                                Waypoint(id = "w2", position = LatLng(center.latitude + 0.002, center.longitude), orderIndex = 1),
                            ),
                    ),
                ).getOrThrow()
            routeRepository.getRoutes().first { routes -> routes.any { it.id == "smoke-map-route" } }
        }
        assertTrue(openMapAndTapCenter("Smoke Map Route"))
    }

    // Settings outlive a test within one run, so the off switch must not leak into the next test.
    @After
    fun restoreSavedPlacesSetting() {
        runBlocking { settingsRepository.setShowSavedOnMap(true) }
    }

    @Test
    fun saved_places_are_not_tappable_when_the_setting_is_off() {
        runBlocking {
            settingsRepository.setShowSavedOnMap(false)
            favoriteRepository.addFavorite(id = "smoke-map-hidden", name = "Smoke Hidden Favorite", position = center)
        }
        assertFalse(openMapAndTapCenter("Smoke Hidden Favorite"))
    }

    private companion object {
        const val STYLE_LOAD_MS = 3_000L
    }
}
