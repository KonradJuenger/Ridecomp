package com.ridecomp.core.engine.share

/**
 * Blurs a small opaque picture for the glass cards (T34.1). `RenderEffect` needs Android 12, so the photo is
 * scaled down, blurred here and stretched back; the stretching hides the low resolution.
 */
public object PixelBlur {
    /** Three box passes are close to a Gaussian blur and cost the same for any radius. */
    private const val PASSES = 3
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL_MASK = 0xFF
    private const val OPAQUE = 0xFF shl 24

    /** Blurs [pixels] (ARGB rows of [width], alpha ignored) in place and returns them; edges repeat outwards. */
    public fun blur(pixels: IntArray, width: Int, height: Int, radiusPx: Int): IntArray {
        if (radiusPx <= 0 || width <= 0 || height <= 0) return pixels
        val line = IntArray(maxOf(width, height))
        repeat(PASSES) {
            for (y in 0 until height) blurLine(pixels, y * width, 1, width, radiusPx, line)
            for (x in 0 until width) blurLine(pixels, x, width, height, radiusPx, line)
        }
        return pixels
    }

    /** One box pass over [count] pixels from [start], [step] apart, with a running sum. */
    @Suppress("LongParameterList") // Plain numbers on purpose: called for every row and column.
    private fun blurLine(pixels: IntArray, start: Int, step: Int, count: Int, radius: Int, line: IntArray) {
        for (i in 0 until count) line[i] = pixels[start + i * step]
        val last = count - 1
        val window = radius * 2 + 1
        var red = 0
        var green = 0
        var blue = 0
        for (i in -radius..radius) {
            val p = line[i.coerceIn(0, last)]
            red += p shr RED_SHIFT and CHANNEL_MASK
            green += p shr GREEN_SHIFT and CHANNEL_MASK
            blue += p and CHANNEL_MASK
        }
        for (i in 0 until count) {
            pixels[start + i * step] =
                OPAQUE or (red / window shl RED_SHIFT) or (green / window shl GREEN_SHIFT) or (blue / window)
            val gone = line[(i - radius).coerceAtLeast(0)]
            val next = line[(i + radius + 1).coerceAtMost(last)]
            red += (next shr RED_SHIFT and CHANNEL_MASK) - (gone shr RED_SHIFT and CHANNEL_MASK)
            green += (next shr GREEN_SHIFT and CHANNEL_MASK) - (gone shr GREEN_SHIFT and CHANNEL_MASK)
            blue += (next and CHANNEL_MASK) - (gone and CHANNEL_MASK)
        }
    }
}
