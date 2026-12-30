package com.ridecomp.core.engine.share

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MixedColorTest {
    private fun channels(argb: Int) = listOf(argb shr 16 and 0xFF, argb shr 8 and 0xFF, argb and 0xFF)

    @Test
    fun `the hue goes round the wheel and the shade from dark to white`() {
        val (red, green, blue) = listOf(0f, 1f / 3, 2f / 3).map { channels(MixedColor(it, 0.7f).argb) }
        assertEquals(255, red[0])
        assertEquals(255, green[1])
        assertEquals(255, blue[2])
        assertEquals(red[1], red[2])

        assertTrue(channels(MixedColor(0.3f, 0f).argb).all { it < 30 })
        assertEquals(ShareColors.WHITE, MixedColor(0.3f, 1f).argb)
    }

    @Test
    fun `the sliders find a colour they mixed`() {
        for (hue in listOf(0f, 0.2f, 0.45f, 0.6f, 0.95f)) {
            for (shade in listOf(0.1f, 0.5f, 0.9f)) {
                val found = MixedColor.of(MixedColor(hue, shade).argb)
                assertTrue(abs(found.hue - hue) < 0.03f, "$hue $shade gave $found")
                assertTrue(abs(found.shade - shade) < 0.02f, "$hue $shade gave $found")
            }
        }
    }
}
