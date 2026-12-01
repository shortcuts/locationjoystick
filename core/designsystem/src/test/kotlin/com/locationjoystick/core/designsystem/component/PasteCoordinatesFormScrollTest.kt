package com.locationjoystick.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PasteCoordinatesFormScrollTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** Stands in for the modal sheet: any scroll that reaches it drags or dismisses the sheet. */
    private val sheet =
        object : NestedScrollConnection {
            var leftoverScroll = 0f
            var leftoverFling = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                leftoverScroll += kotlin.math.abs(available.y)
                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                leftoverFling += kotlin.math.abs(available.y)
                return Velocity.Zero
            }
        }

    @Test
    fun `scrolling a long coordinate list past its edge never reaches the sheet`() {
        val longGpx = (0 until 30).joinToString("\n") { "40.${100000 + it}, -73.900000" }
        composeRule.setContent {
            Box(Modifier.height(2000.dp).nestedScroll(sheet)) {
                PasteCoordinatesForm(
                    onDismiss = {},
                    onTeleport = {},
                    onWalk = {},
                    onWalkViaRoads = {},
                    onSaveFavorite = { _, _ -> },
                    onSaveRoute = { _, _ -> },
                    onStartRoute = { _, _ -> },
                    initialText = longGpx,
                )
            }
        }
        val field = composeRule.onNode(hasSetTextAction())

        field.performTouchInput { swipeDown() }
        field.performTouchInput { repeat(4) { swipeUp() } }
        composeRule.waitForIdle()

        assertEquals(0f, sheet.leftoverScroll, 0f)
        assertEquals(0f, sheet.leftoverFling, 0f)
    }
}
