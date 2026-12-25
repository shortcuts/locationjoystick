package com.locationjoystick.feature.widget.impl

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.SpeedUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoamingFloatingViewTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `start passes the generated path to onStart`() {
        val path = listOf(LatLng(1.0, 1.0), LatLng(1.1, 1.1))
        var generated = false
        var started: List<LatLng>? = null
        composeRule.setContent {
            RoamingFloatingView(
                draft = RoamingDefaults(),
                speedUnit = SpeedUnit.KMH,
                currentPosition = LatLng(1.0, 1.0),
                tileSource = MapTileSource.DEFAULT,
                hasCurrentPosition = true,
                isSpoofingActive = true,
                onDismiss = {},
                onDraftChange = {},
                onGenerate = {
                    generated = true
                    path
                },
                previewMap = { Text("map") },
                onStart = { _, planned -> started = planned },
            )
        }
        composeRule.onNodeWithText("Generate").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("map").assertIsDisplayed()
        composeRule.onNodeWithText("Start").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(path, started)
    }

    @Test
    fun `clearing the area drops a preview still being planned for it`() {
        val oldPlan = CompletableDeferred<List<LatLng>>()
        val area = RoamArea(listOf(LatLng(1.0, 1.0), LatLng(1.01, 1.0), LatLng(1.01, 1.01)))
        var draft by mutableStateOf(RoamingDefaults(area = area))
        var started: List<LatLng>? = null
        composeRule.setContent {
            RoamingFloatingView(
                draft = draft,
                speedUnit = SpeedUnit.KMH,
                currentPosition = LatLng(1.0, 1.0),
                tileSource = MapTileSource.DEFAULT,
                hasCurrentPosition = true,
                isSpoofingActive = true,
                onDismiss = {},
                onDraftChange = { draft = it },
                // A plan past its last suspension point still returns after a cancel.
                onGenerate = { withContext(NonCancellable) { oldPlan.await() } },
                previewMap = { Text("map") },
                onStart = { _, planned -> started = planned },
            )
        }
        composeRule.onNodeWithText("Generate").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Clear").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        oldPlan.complete(listOf(LatLng(1.0, 1.0), LatLng(1.1, 1.1)))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("map").assertDoesNotExist()
        composeRule.onNodeWithText("Start").performSemanticsAction(SemanticsActions.OnClick)
        assertNull(started)
    }
}
