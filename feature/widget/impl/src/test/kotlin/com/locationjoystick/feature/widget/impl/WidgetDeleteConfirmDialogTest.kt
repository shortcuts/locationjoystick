package com.locationjoystick.feature.widget.impl

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.locationjoystick.core.designsystem.component.DeleteItemType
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
class WidgetDeleteConfirmDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `delete confirm opens no android Dialog and confirms on Delete`() {
        var confirmed = 0
        composeRule.setContent {
            WidgetDeleteConfirmDialog(
                name = "Home base",
                itemType = DeleteItemType.FAVORITE,
                onConfirm = { confirmed++ },
                onDismiss = {},
            )
        }

        // A Dialog throws BadTokenException in the service overlay, which has no activity token.
        assertNull(ShadowDialog.getLatestDialog())
        composeRule.onNodeWithText("Delete").performClick()
        assertEquals(1, confirmed)
    }
}
