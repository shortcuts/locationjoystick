package com.locationjoystick.feature.routes.impl

import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RouteCreatorDiscardTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var backs = 0

    private fun show(hasWaypoints: Boolean) =
        composeRule.setContent {
            val requestBack = rememberDiscardGuardedBack(hasWaypoints = hasWaypoints, onBack = { backs++ })
            Button(onClick = requestBack) { Text("arrow") }
        }

    private fun systemBack() = composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun `arrow with waypoints asks first and keep editing stays`() {
        show(hasWaypoints = true)

        composeRule.onNodeWithText("arrow").performClick()
        composeRule.onNodeWithText("Discard this route?").assertIsDisplayed()
        composeRule.onNodeWithText("Keep editing").performClick()

        assertEquals(0, backs)
    }

    @Test
    fun `system back with waypoints asks and discard leaves`() {
        show(hasWaypoints = true)

        systemBack()
        composeRule.onNodeWithText("Discard this route?").assertIsDisplayed()
        composeRule.onNodeWithText("Discard").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `arrow without waypoints leaves at once`() {
        show(hasWaypoints = false)

        composeRule.onNodeWithText("arrow").performClick()

        assertEquals(1, backs)
    }
}
