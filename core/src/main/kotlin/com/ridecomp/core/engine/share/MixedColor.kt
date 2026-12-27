package com.ridecomp.core.engine.share

import kotlin.math.abs
import kotlin.math.roundToInt

/** A colour as the rider mixes it with two sliders: [hue] 0..1 around the wheel, [shade] 0 dark to 1 white. */
public data class MixedColor(val hue: Float, val shade: Float) {
    /** Opaque ARGB: first brighter, then paler, so every shade in between is a usable jersey colour. */
    val argb: Int
        get() {
            val value = (DARKEST + (1 - DARKEST) * shade / FULL_AT).coerceAtMost(1f)
            val saturation = SATURATION * (1 - ((shade - FULL_AT) / (1 - FULL_AT)).coerceIn(0f, 1f))
            return CHANNELS.fold(OPAQUE) { color, (offset, shift) ->
                val away = abs((hue * SEXTANTS + offset) % SEXTANTS - SEXTANTS / 2) - 1
                val channel = value * (1 - saturation * (1 - away.coerceIn(0f, 1f)))
                color or ((channel * MAX).roundToInt() shl shift)
            }
        }

    public companion object {
        private const val DARKEST = 0.1f
        private const val FULL_AT = 0.7f
        private const val SATURATION = 0.78f
        private const val SEXTANTS = 6f
        private const val MAX = 255f
        private const val MASK = 0xFF
        private const val OPAQUE = MASK shl 24
        private const val RED = 16
        private const val GREEN = 8

        /** Place on the wheel and bit position of red, green and blue. */
        private val CHANNELS = listOf(0f to RED, 4f to GREEN, 2f to 0)

        /** The slider positions nearest to [argb]. */
        public fun of(argb: Int): MixedColor {
            val (red, green, blue) = CHANNELS.map { (_, shift) -> (argb shr shift and MASK) / MAX }
            val value = maxOf(red, green, blue)
            val range = value - minOf(red, green, blue)
            val turn = when {
                range == 0f -> 0f
                value == red -> (green - blue) / range
                value == green -> (blue - red) / range + 2
                else -> (red - green) / range + 2 * 2
            }
            val saturation = if (value == 0f) 0f else range / value
            val shade = if (value < 1f) {
                (value - DARKEST) / (1 - DARKEST) * FULL_AT
            } else {
                1 - (1 - FULL_AT) * saturation / SATURATION
            }
            return MixedColor(((turn + SEXTANTS) % SEXTANTS) / SEXTANTS, shade.coerceIn(0f, 1f))
        }
    }
}
