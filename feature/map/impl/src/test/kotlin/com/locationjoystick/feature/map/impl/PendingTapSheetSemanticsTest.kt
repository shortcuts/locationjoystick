package com.locationjoystick.feature.map.impl

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.locationjoystick.core.data.CooldownState
import com.locationjoystick.core.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PendingTapSheetSemanticsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setSheet(inFlight: Boolean) {
        composeRule.setContent {
            PendingTapSheet(
                position = LatLng(1.0, 2.0),
                isRouteReplay = false,
                isWalkActive = true,
                cooldownState = CooldownState.Ready,
                onAction = {},
                isRoadRouteFetchInFlight = inFlight,
            )
        }
    }

    @Test
    fun `road buttons keep their label and announce loading while a route fetch runs`() {
        setSheet(inFlight = true)
        listOf("Walk via roads", "Add next point via roads").forEach { label ->
            val button = composeRule.onNodeWithText(label)
            button.assertIsNotEnabled()
            assertEquals("Finding a road route", button.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        }
    }

    @Test
    fun `road buttons announce no loading state when idle`() {
        setSheet(inFlight = false)
        assertTrue(
            composeRule
                .onAllNodes(
                    SemanticsMatcher("has loading state") { it.config.getOrNull(SemanticsProperties.StateDescription) != null },
                ).fetchSemanticsNodes()
                .isEmpty(),
        )
    }
}
