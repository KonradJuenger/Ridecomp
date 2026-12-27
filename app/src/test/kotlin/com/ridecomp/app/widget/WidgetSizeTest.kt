package com.ridecomp.app.widget

import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetSizeTest {
    @Test
    fun `the size follows the space the launcher gives`() {
        assertEquals(WidgetSize.WIDE, WidgetSize.of(widthDp = 330, heightDp = 190))
        assertEquals(WidgetSize.FLAT, WidgetSize.of(widthDp = 330, heightDp = 110))
        assertEquals(WidgetSize.FLAT, WidgetSize.of(widthDp = 270, heightDp = 190), "too narrow for the big numbers")
        assertEquals(WidgetSize.SQUARE, WidgetSize.of(widthDp = 160, heightDp = 190))
    }

    @Test
    fun `a launcher that tells nothing gets the size of the first placement`() {
        assertEquals(WidgetSize.FLAT, WidgetSize.of(widthDp = 0, heightDp = 0))
    }
}
