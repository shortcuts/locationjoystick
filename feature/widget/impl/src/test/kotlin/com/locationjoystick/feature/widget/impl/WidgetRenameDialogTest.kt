package com.locationjoystick.feature.widget.impl

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class WidgetRenameDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `rename dialog opens no android Dialog and confirms the trimmed name`() {
        var confirmed: String? = null
        composeRule.setContent {
            WidgetRenameDialog(
                title = "Rename favorite",
                text = "  Home base ",
                onTextChange = {},
                onConfirm = { confirmed = it },
                onDismiss = {},
            )
        }

        // A Dialog throws BadTokenException in the service overlay, which has no activity token.
        assertNull(ShadowDialog.getLatestDialog())
        composeRule.onNodeWithText("Save").performClick()
        assertEquals("Home base", confirmed)
    }
}
