package com.ridecomp.platform.map

import com.ridecomp.core.engine.wayback.DirectionFixes
import com.ridecomp.core.engine.wayback.RoadLinks
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse

/** The lists in the APK, read by the app's own readers (T32.3, T32.6). */
class ShippedRoadListsTest {
    private fun asset(name: String) = File("../app/src/main/assets/$name").readBytes()

    @Test
    fun `the list of wrong directions can be read`() {
        assertFalse(DirectionFixes.parse(asset(AndroidRoadTileSource.FIXES_ASSET)).isEmpty)
    }

    @Test
    fun `the list of missing roads can be read`() {
        assertFalse(RoadLinks.parse(asset(AndroidRoadTileSource.LINKS_ASSET)).isEmpty)
    }
}
