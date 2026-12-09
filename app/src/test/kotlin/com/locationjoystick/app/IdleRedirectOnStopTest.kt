package com.locationjoystick.app

import com.locationjoystick.feature.favorites.api.FAVORITES_ROUTE
import com.locationjoystick.feature.favorites.api.MAP_PICKER_ROUTE
import com.locationjoystick.feature.map.api.CAPTURE_ROUTE
import com.locationjoystick.feature.map.api.MAP_ROUTE
import com.locationjoystick.feature.onboarding.api.ONBOARDING_ROUTE
import com.locationjoystick.feature.routes.api.ROUTES_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_CREATOR_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_DETAIL_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_PASTE_CREATOR_ROUTE
import com.locationjoystick.feature.settings.api.SETTINGS_CAPTURE_ROUTE
import com.locationjoystick.feature.settings.api.SETTINGS_ROUTE
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleRedirectOnStopTest {
    @Test
    fun `idle onboarding and settings stay put`() {
        assertTrue(shouldSkipIdleRedirect(IDLE_ROUTE))
        assertTrue(shouldSkipIdleRedirect(ONBOARDING_ROUTE))
        assertTrue(shouldSkipIdleRedirect(SETTINGS_ROUTE))
        assertTrue(shouldSkipIdleRedirect(SETTINGS_CAPTURE_ROUTE))
    }

    @Test
    fun `routes stays put so the GPX picker does not cancel the import`() {
        assertTrue(shouldSkipIdleRedirect(ROUTES_ROUTE))
    }

    @Test
    fun `paste coordinates stays put so copying from another app does not dismiss it`() {
        assertTrue(shouldSkipIdleRedirect(ROUTE_PASTE_CREATOR_ROUTE))
        assertTrue(shouldSkipIdleRedirect(FAVORITES_ROUTE))
        assertTrue(shouldSkipIdleRedirect(CAPTURE_ROUTE))
    }

    @Test
    fun `route creator, route detail and map picker stay put so checking another app does not drop the work`() {
        assertTrue(shouldSkipIdleRedirect("$ROUTE_CREATOR_ROUTE/{routeType}?routeId={routeId}"))
        assertTrue(shouldSkipIdleRedirect("$ROUTE_DETAIL_ROUTE/{routeId}"))
        assertTrue(shouldSkipIdleRedirect(MAP_PICKER_ROUTE))
    }

    @Test
    fun `map still returns to idle`() {
        assertFalse(shouldSkipIdleRedirect(MAP_ROUTE))
        assertFalse(shouldSkipIdleRedirect(null))
    }
}
