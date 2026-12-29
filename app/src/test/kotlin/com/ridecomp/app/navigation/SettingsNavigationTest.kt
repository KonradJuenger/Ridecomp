package com.ridecomp.app.navigation

import com.ridecomp.feature.settings.ui.SettingsSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsNavigationTest {
    @Test
    fun `Komoot opens the tour picker and Strava keeps its own settings screen`() {
        assertTrue(SettingsSection.KOMOOT.isAvailable)
        assertEquals(AppRoutes.KOMOOT, SettingsSection.KOMOOT.route())
        assertEquals(AppRoutes.STRAVA, SettingsSection.STRAVA.route())
    }
}
