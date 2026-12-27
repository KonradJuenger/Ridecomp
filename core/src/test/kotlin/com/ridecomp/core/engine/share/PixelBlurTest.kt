package com.ridecomp.core.engine.share

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PixelBlurTest {
    private fun red(pixel: Int) = pixel shr 16 and 0xFF

    @Test
    fun `a plain picture stays the same up to its edges`() {
        val pixels = IntArray(20 * 10) { 0xFF336699.toInt() }

        assertContentEquals(pixels.copyOf(), PixelBlur.blur(pixels, width = 20, height = 10, radiusPx = 4))
    }

    @Test
    fun `a hard edge becomes a smooth step in both directions`() {
        val size = 40
        val vertical = IntArray(size * size) { if (it % size < size / 2) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        val horizontal = IntArray(size * size) { if (it / size < size / 2) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }

        val row = PixelBlur.blur(vertical, size, size, radiusPx = 4).slice(size * 20 until size * 21).map(::red)
        val column = PixelBlur.blur(horizontal, size, size, radiusPx = 4)
            .filterIndexed { i, _ -> i % size == 20 }.map(::red)

        assertEquals(row, column)
        assertEquals(row, row.sorted())
        assertEquals(0, row.first())
        assertEquals(255, row.last())
        assertTrue(row[size / 2 - 1] in 90..127, "middle was ${row[size / 2 - 1]}")
    }

    @Test
    fun `radius zero or a radius larger than the picture is safe`() {
        val pixels = intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt())

        assertContentEquals(pixels.copyOf(), PixelBlur.blur(pixels.copyOf(), 2, 1, radiusPx = 0))
        assertEquals(2, PixelBlur.blur(pixels.copyOf(), 2, 1, radiusPx = 50).size)
        assertEquals(0, PixelBlur.blur(IntArray(0), 0, 0, radiusPx = 3).size)
    }
}
