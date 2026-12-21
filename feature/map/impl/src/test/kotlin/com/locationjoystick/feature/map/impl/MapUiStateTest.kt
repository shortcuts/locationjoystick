package com.locationjoystick.feature.map.impl

import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapUiStateTest {
    private val position = LatLng(latitude = 1.0, longitude = 2.0)

    @Test
    fun `hasModalSheetOpen is false by default`() {
        assertFalse(MapUiState().hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is true while the routes sheet is open`() {
        assertTrue(MapUiState(activeSheet = ActiveSheet.Routes()).hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is true while the favorites sheet is open`() {
        assertTrue(MapUiState(activeSheet = ActiveSheet.Favorites()).hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is true while the paste coordinates sheet is open`() {
        assertTrue(MapUiState(activeSheet = ActiveSheet.Paste(PasteSheetTitle.DEFAULT, "", "")).hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is true while the tap sheet is open with a position`() {
        assertTrue(MapUiState(activeSheet = ActiveSheet.PendingTap, pendingTapPosition = position).hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is false when the tap sheet is open without a position`() {
        assertFalse(MapUiState(activeSheet = ActiveSheet.PendingTap).hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is true while the roaming sheet is open and expanded`() {
        val state = MapUiState(activeSheet = ActiveSheet.Roaming(RoamingDefaults()))
        assertTrue(state.hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is false when the roaming sheet is minimized`() {
        val state =
            MapUiState(activeSheet = ActiveSheet.Roaming(RoamingDefaults(), minimized = true))
        assertFalse(state.hasModalSheetOpen)
    }

    @Test
    fun `hasModalSheetOpen is false for the capture coordinates sheet`() {
        assertFalse(MapUiState(showCaptureCoordinatesSheet = true).hasModalSheetOpen)
    }

    @Test
    fun `showMapHint is false while idle when teleport is enabled`() {
        val state = MapUiState(mockLocationState = MockLocationState.IDLE, hideTeleportFeatures = false)

        assertFalse(state.showMapHint)
    }

    @Test
    fun `showMapHint is true while running when teleport is enabled`() {
        val state = MapUiState(mockLocationState = MockLocationState.RUNNING, hideTeleportFeatures = false)

        assertTrue(state.showMapHint)
    }

    @Test
    fun `showMapHint is true while idle when teleport is hidden`() {
        val state = MapUiState(mockLocationState = MockLocationState.IDLE, hideTeleportFeatures = true)

        assertTrue(state.showMapHint)
    }

    @Test
    fun `saved places reach the map only while the setting is on`() {
        val favorite = FavoriteLocation(id = "f", name = "f", position = LatLng(1.0, 2.0))
        val route = Route(id = "r", name = "r")
        val on = MapUiState(favorites = listOf(favorite), routes = listOf(route), showSavedOnMap = true)
        assertEquals(listOf(favorite), on.favoritesOnMap)
        assertEquals(listOf(route), on.routesOnMap)
        val off = on.copy(showSavedOnMap = false)
        assertEquals(emptyList<FavoriteLocation>(), off.favoritesOnMap)
        assertEquals(emptyList<Route>(), off.routesOnMap)
    }
}
