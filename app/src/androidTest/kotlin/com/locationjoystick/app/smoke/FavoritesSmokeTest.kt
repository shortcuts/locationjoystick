package com.locationjoystick.app.smoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.model.LatLng
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class FavoritesSmokeTest : BaseSmokeTest() {
    @Inject lateinit var favoriteRepository: FavoriteRepository

    @Before
    override fun setup() {
        super.setup()
        runBlocking {
            favoriteRepository.addFavorite(
                id = "smoke-fav-1",
                name = "Smoke Favorite",
                position = LatLng(48.8566, 2.3522),
            )
        }
        composeRule.waitForApp()
        composeRule.openScreen("Favorites")
    }

    @Test
    fun favorites_screen_loads() {
        composeRule.onNodeWithContentDescription("Add favorite").assertIsDisplayed()
    }

    @Test
    fun history_sheet_opens_with_empty_message() {
        composeRule.onNodeWithContentDescription("More actions").performClick()
        composeRule.onNodeWithText("History").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No teleports yet").assertIsDisplayed()
    }

    @Test
    fun seeded_favorite_is_visible() {
        composeRule.onNodeWithText("Smoke Favorite").assertIsDisplayed()
    }

    @Test
    fun navigate_to_map_picker() {
        composeRule.onNodeWithContentDescription("Add favorite").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("From map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Search location").assertIsDisplayed()
    }

    @Test
    fun add_sheet_shows_all_options() {
        composeRule.onNodeWithContentDescription("Add favorite").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("From map").assertIsDisplayed()
        composeRule.onNodeWithText("From coordinates").assertIsDisplayed()
        composeRule.onNodeWithText("Paste coordinates").assertIsDisplayed()
        composeRule.onNodeWithText("Use current location").assertIsDisplayed()
    }

    @Test
    fun add_sheet_name_survives_recreation() {
        composeRule.onNodeWithContentDescription("Add favorite").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("From coordinates").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Name") and hasSetTextAction()).performTextInput("Keep me")
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Keep me").assertIsDisplayed()
    }

    @Test
    fun favorite_item_menu_shows_edit_and_delete() {
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Edit").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
    }

    @Test
    fun move_to_group_dialog_scrolls_to_last_group() {
        runBlocking {
            repeat(30) { i ->
                favoriteRepository.addFavorite("smoke-grp-$i", "Grouped $i", LatLng(48.0, 2.0), category = "Zone $i")
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Search favorites").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).performTextInput("Smoke Favorite")
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Move to group").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New group").assertIsDisplayed()
        composeRule.onNodeWithText("Zone 29").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New group").assertDoesNotExist()
    }

    @Test
    fun navigate_back_from_map_picker() {
        composeRule.onNodeWithContentDescription("Add favorite").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("From map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Search location").assertIsDisplayed()
        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Add favorite").assertIsDisplayed()
    }

    @Test
    fun from_coordinates_dialog_opens() {
        composeRule.onNodeWithContentDescription("Add favorite").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("From coordinates").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Latitude", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Longitude", substring = true).assertIsDisplayed()
    }

    @Test
    fun paste_coordinates_sheet_opens_with_name_and_coordinates() {
        composeRule.onNodeWithContentDescription("Add favorite").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Paste coordinates").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Name", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Coordinates", substring = true).assertIsDisplayed()
    }
}
