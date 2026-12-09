package com.locationjoystick.feature.map.impl

import androidx.compose.ui.unit.dp
import com.locationjoystick.core.model.AppFeature
import org.junit.Assert.assertEquals
import org.junit.Test

class MapFabColumnTest {
    private val all =
        listOf(
            AppFeature.FAVORITES,
            AppFeature.ROUTES,
            AppFeature.ROAMING,
            AppFeature.SEARCH,
            AppFeature.PASTE_COORDINATES,
            AppFeature.DRAW_LINE,
        )

    @Test
    fun `nothing folds when every feature fits`() {
        assertEquals(emptySet<AppFeature>(), foldedFabFeatures(all, emptySet(), slots = 6))
    }

    @Test
    fun `last features fold and More takes one slot`() {
        assertEquals(
            setOf(AppFeature.SEARCH, AppFeature.PASTE_COORDINATES, AppFeature.DRAW_LINE),
            foldedFabFeatures(all, emptySet(), slots = 4),
        )
    }

    @Test
    fun `a running feature never folds`() {
        assertEquals(
            setOf(AppFeature.ROUTES, AppFeature.SEARCH, AppFeature.PASTE_COORDINATES),
            foldedFabFeatures(all, pinned = setOf(AppFeature.DRAW_LINE, AppFeature.ROAMING), slots = 4),
        )
    }

    @Test
    fun `no slots left folds every unpinned feature`() {
        assertEquals(
            setOf(AppFeature.FAVORITES, AppFeature.ROUTES, AppFeature.SEARCH, AppFeature.PASTE_COORDINATES, AppFeature.DRAW_LINE),
            foldedFabFeatures(all, pinned = setOf(AppFeature.ROAMING), slots = 0),
        )
    }

    @Test
    fun `slot count follows height`() {
        assertEquals(5, fabSlotCount((5 * 42 + 4 * 10.5f).dp))
        assertEquals(4, fabSlotCount((5 * 42 + 4 * 10.5f - 1).dp))
    }
}
