package com.ridecomp.ui.map

import kotlin.test.Test
import kotlin.test.assertEquals

class AreaPickerMapTest {
    @Test
    fun `highlight follows the clipped download bounds and closes the ring`() {
        val area = PlannerCamera.Area(MapPoint(51.5, 179.1), MapPoint(53.5, 180.0))
        val ring = area.polygon().coordinates().single()
        assertEquals(
            listOf(179.1 to 51.5, 180.0 to 51.5, 180.0 to 53.5, 179.1 to 53.5, 179.1 to 51.5),
            ring.map { it.longitude() to it.latitude() },
        )
    }
}
