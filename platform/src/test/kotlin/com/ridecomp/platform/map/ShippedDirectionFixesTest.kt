package com.ridecomp.platform.map

import com.ridecomp.core.engine.wayback.DirectionFixes
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse

/** The list in the APK, read by the app's own reader (T32.3). */
class ShippedDirectionFixesTest {
    @Test
    fun `the list of wrong directions can be read`() {
        val file = File("../app/src/main/assets/${AndroidRoadTileSource.FIXES_ASSET}")

        assertFalse(DirectionFixes.parse(file.readBytes()).isEmpty)
    }
}
