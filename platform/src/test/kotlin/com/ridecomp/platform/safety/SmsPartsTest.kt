package com.ridecomp.platform.safety

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Emergency SMS cut by the app itself, when the system refuses to do it (T33.5 bug 5). */
class SmsPartsTest {
    @Test
    fun `a short text stays in one message`() {
        assertEquals(listOf("a".repeat(70)), smsParts("a".repeat(70)))
    }

    @Test
    fun `a longer text is cut into parts that fit, with nothing lost`() {
        val text = (0 until 200).joinToString("") { (it % 10).toString() }
        val parts = smsParts(text)
        assertEquals(listOf(67, 67, 66), parts.map { it.length })
        assertEquals(text, parts.joinToString(""))
    }

    @Test
    fun `an emoji is never cut in half`() {
        val text = "a".repeat(66) + "\uD83D\uDEB4" + "b".repeat(80)
        val parts = smsParts(text)
        assertEquals(text, parts.joinToString(""))
        assertTrue(parts.none { it.last().isHighSurrogate() || it.first().isLowSurrogate() })
        assertTrue(parts.all { it.length <= 67 })
    }
}
