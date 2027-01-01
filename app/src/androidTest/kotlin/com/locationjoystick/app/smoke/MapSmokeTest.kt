package com.locationjoystick.app.smoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Test

@HiltAndroidTest
class MapSmokeTest : BaseSmokeTest() {
    @Before
    override fun setup() {
        super.setup()
        composeRule.waitForApp()
        composeRule.openScreen("Map")
    }

    @Test
    fun map_screen_loads() {
        composeRule.onNodeWithContentDescription("Start location simulation").assertIsDisplayed()
    }

    @Test
    fun search_in_the_navigation_bar_opens_the_place_search() {
        composeRule.onNodeWithContentDescription("Search a place").performClick()
        composeRule.onNodeWithText("Search location…").assertIsDisplayed()
    }

    @Test
    fun map_open_favorites_fab_is_displayed() {
        composeRule.onNodeWithContentDescription("Open favorites").assertIsDisplayed()
    }

    @Test
    fun map_open_routes_fab_is_displayed() {
        composeRule.onNodeWithContentDescription("Open routes").assertIsDisplayed()
    }

    @Test
    fun map_start_roaming_fab_is_displayed() {
        composeRule.onNodeWithContentDescription("Start roaming").assertIsDisplayed()
    }

    @Test
    fun map_roaming_sheet_shows_planting_spiral_section() {
        composeRule.onNodeWithContentDescription("Start roaming").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Walk around the block").assertIsDisplayed()
        composeRule.onNodeWithText("Planting mode").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Planting").assertIsDisplayed()
    }

    @Test
    fun map_search_location_fab_is_displayed() {
        composeRule.onNodeWithContentDescription("Search location").assertIsDisplayed()
    }

    @Test
    fun map_paste_coordinates_fab_is_hidden_by_default() {
        composeRule.onNodeWithContentDescription("Paste coordinates").assertDoesNotExist()
    }
}
