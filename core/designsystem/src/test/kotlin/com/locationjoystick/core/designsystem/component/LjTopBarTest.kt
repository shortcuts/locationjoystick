package com.locationjoystick.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class LjTopBarTest {
    @Test
    fun `back arrow announces navigate up`() {
        assertEquals(R.string.top_bar_navigate_up_cd, navigationIconDescriptionRes(LjIcons.ArrowBack))
    }

    @Test
    fun `menu icon announces open navigation menu`() {
        assertEquals(R.string.top_bar_open_navigation_menu_cd, navigationIconDescriptionRes(LjIcons.Menu))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h640dp")
class LjTopBarLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setBar(label: String?) =
        composeRule.setContent {
            LjTopBar(
                title = "Favorites",
                isSpoofing = false,
                onToggleSpoofing = {},
                onNavigationClick = {},
                locationLabel = label,
                actions = {
                    for (n in 1..3) {
                        IconButton(onClick = {}, modifier = Modifier.testTag("action$n")) {
                            Icon(LjIcons.Share, contentDescription = null)
                        }
                    }
                },
            )
        }

    @Test
    fun `three actions keep the full icon button width on a narrow phone with a location label`() {
        setBar("A very long place name that cannot fit")
        for (n in 1..3) {
            composeRule.onNodeWithTag("action$n").assertWidthIsEqualTo(40.dp)
        }
    }

    @Test
    fun `start toggle has a 48dp touch target`() {
        setBar(null)
        composeRule.onNodeWithContentDescription("Start location simulation").assertHeightIsAtLeast(48.dp)
    }
}
