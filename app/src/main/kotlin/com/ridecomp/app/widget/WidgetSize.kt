package com.ridecomp.app.widget

/**
 * The three shapes of the widget (T33.6). [minWidthDp] and [minHeightDp] are the least space each one needs;
 * the other numbers are sizes in dp. Text grows with the phone's font size up to [MAX_FONT_SCALE], so it is never cut.
 */
enum class WidgetSize(
    val minWidthDp: Int,
    val minHeightDp: Int,
    val text: TextSizes,
    /** Rings and route shapes. */
    val artDp: Int,
    /** Plain round icons. */
    val iconDp: Int,
) {
    SQUARE(100, 100, TextSizes(bigDp = 24f, titleDp = 16f, timeDp = 14f, textDp = 12f), artDp = 76, iconDp = 60),
    FLAT(250, 100, TextSizes(bigDp = 30f, titleDp = 18f, timeDp = 14f, textDp = 13f), artDp = 82, iconDp = 54),
    WIDE(300, 150, TextSizes(bigDp = 38f, titleDp = 22f, timeDp = 20f, textDp = 14f), artDp = 112, iconDp = 76),
    ;

    /** The large number, a heading, the clock and the small lines. */
    class TextSizes(val bigDp: Float, val titleDp: Float, val timeDp: Float, val textDp: Float)

    companion object {
        const val MAX_FONT_SCALE = 1.2f

        /** A launcher that reports nothing (0) gets the size of the first placement, 4×2. */
        fun of(widthDp: Int, heightDp: Int): WidgetSize = when {
            widthDp in 1 until FLAT.minWidthDp -> SQUARE
            widthDp < WIDE.minWidthDp || heightDp < WIDE.minHeightDp -> FLAT
            else -> WIDE
        }
    }
}
