package com.locationjoystick.app.smoke

import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import com.locationjoystick.app.MainActivity

typealias SmokeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

fun SmokeRule.waitForApp() {
    val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
    uiAutomation.executeShellCommand("input keyevent KEYCODE_WAKEUP").close()
    uiAutomation.executeShellCommand("wm dismiss-keyguard").close()
    activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    waitForIdle()
    waitForIdle()
}

fun SmokeRule.completeOnboarding() {
    // Skip only shows while mock location is not yet granted; a device that already selected the app skips straight on.
    waitUntil(10_000) {
        onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() || onAllNodesWithText("Continue").fetchSemanticsNodes().isNotEmpty()
    }
    if (onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
        onAllNodesWithText("Skip").filterToOne(hasAnyAncestor(isDialog())).performClick()
        waitForIdle()
    }
    onNodeWithText("Continue").performClick()
    waitForIdle()
    onNodeWithText("Start using locationjoystick").performClick()
}

/** Opens a main screen from the navigation bar, or any other one through More. */
fun SmokeRule.openScreen(label: String) {
    if (label in BAR_SCREENS) {
        onNodeWithContentDescription(label).performClick()
    } else {
        onNodeWithContentDescription("More").performClick()
        waitForIdle()
        onNodeWithText(label).performClick()
    }
    waitForIdle()
}

private val BAR_SCREENS = setOf("Map", "Routes", "Favorites")
