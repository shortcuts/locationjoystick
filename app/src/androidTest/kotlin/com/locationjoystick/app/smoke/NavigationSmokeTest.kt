package com.locationjoystick.app.smoke

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Test

@HiltAndroidTest
class NavigationSmokeTest : BaseSmokeTest() {
    @Before
    override fun setup() {
        super.setup()
        composeRule.waitForApp()
    }

    @Test
    fun app_opens_on_the_map() {
        composeRule.onNodeWithContentDescription("Map").assertIsSelected()
    }

    @Test
    fun routes_opens_from_the_bar_and_back_returns_to_the_map() {
        composeRule.openScreen("Routes")
        composeRule.onNodeWithContentDescription("Add route").assertIsDisplayed()
        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Map").assertIsSelected()
    }

    @Test
    fun leaving_the_app_from_the_map_returns_to_the_map() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Map").assertIsSelected()
    }

    @Test
    fun search_on_more_opens_the_place_search_on_the_map() {
        composeRule.onNodeWithContentDescription("More").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Search a place").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search location…").assertIsDisplayed()
    }

    @Test
    fun capture_opens_from_more() {
        composeRule.openScreen("Capture")
        composeRule.onNodeWithText("Setup needed").assertIsDisplayed()
        composeRule.onNodeWithText("Open Capture setup").assertIsDisplayed()
        composeRule.onNodeWithText("Capture mode").assertDoesNotExist()
    }

    @Test
    fun external_links_announce_that_they_leave_the_app() {
        composeRule.onNodeWithContentDescription("More").performClick()
        composeRule.waitForIdle()
        listOf("Website", "Discord", "Acknowledgements").forEach { label ->
            val node = composeRule.onNodeWithText(label)
            node.assertIsDisplayed()
            assert(node.fetchSemanticsNode().config[SemanticsProperties.StateDescription] == "Opens in browser")
        }
    }
}
