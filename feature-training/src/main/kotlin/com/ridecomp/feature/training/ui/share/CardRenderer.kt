package com.ridecomp.feature.training.ui.share

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.ridecomp.core.engine.share.PixelBlur
import com.ridecomp.core.engine.share.ShareCategory
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.engine.share.ShareStyle
import com.ridecomp.ui.R as UiR
import kotlin.math.roundToInt

/**
 * Turns a card into a picture without the screen (D-302): thumbnails, the pile and the exported PNG all come
 * from here, on any thread. Every call has its own measurer because its cache is not thread-safe.
 */
internal class CardRenderer(context: Context) {
    private val app = context.applicationContext
    private val fonts = createFontFamilyResolver(app)

    val icons: CardIcons by lazy {
        CardIcons(
            bike = picture(UiR.drawable.ic_nav_ride),
            trophy = picture(UiR.drawable.ic_trophy),
            picture = picture(UiR.drawable.ic_picture),
        )
    }

    fun measurer(cacheSize: Int = 0): TextMeasurer = TextMeasurer(fonts, Density(1f), LayoutDirection.Ltr, cacheSize)

    fun layout(input: CardInput): CardScene = layoutCard(input, measurer())

    /** The card [widthPx] wide with its rounded corners left transparent. */
    fun render(input: CardInput, widthPx: Int): ImageBitmap {
        val scene = blurredScene(input)
        val size = Size(widthPx.toFloat(), (widthPx * scene.height / CARD_WIDTH).roundToInt().toFloat())
        return bitmap(size) {
            scene.drawOn(this)
            cutCorners(CardScene.cardRadius(input.style) * widthPx / CARD_WIDTH)
        }
    }

    /** For the gallery: a sticker without a photo is cut to the rows it uses. */
    fun thumbnail(input: CardInput, widthPx: Int): ImageBitmap {
        val scene = blurredScene(input)
        val rows = if (input.design.isTransparent && input.photo == null) scene.usedRows() else 0f..scene.height
        val scale = widthPx / CARD_WIDTH
        val size = Size(widthPx.toFloat(), ((rows.endInclusive - rows.start) * scale).roundToInt().toFloat())
        return bitmap(size) { translate(top = -rows.start * scale) { scene.drawOn(this) } }
    }

    private fun blurredScene(input: CardInput): CardScene =
        layout(if (input.design.needsBlur) input.copy(blurred = blur(input)) else input)

    private fun CardScene.usedRows(): ClosedFloatingPointRange<Float> {
        val top = items.minOfOrNull { it.placed(input.style).top } ?: 0f
        val bottom = items.maxOfOrNull { it.placed(input.style).bottom } ?: height
        return maxOf(0f, top - ROW_MARGIN)..minOf(height, bottom + ROW_MARGIN)
    }

    /** What the glass sees: the card's base in a small picture, blurred (T34.1). */
    fun blur(input: CardInput): ImageBitmap {
        val scene = layout(input)
        val size = Size(BLUR_WIDTH_PX.toFloat(), (BLUR_WIDTH_PX * scene.height / CARD_WIDTH).roundToInt().toFloat())
        val picture = bitmap(size) {
            scale(size.width / CARD_WIDTH, Offset.Zero) { scene.drawBase(this) }
        }.asAndroidBitmap()
        val (width, height) = picture.width to picture.height
        val pixels = IntArray(width * height).also { picture.getPixels(it, 0, width, 0, 0, width, height) }
        val radius = MAX_BLUR_PX * input.style.blurPercent / ShareStyle.PERCENT_MAX
        picture.setPixels(PixelBlur.blur(pixels, width, height, radius), 0, width, 0, 0, width, height)
        return picture.asImageBitmap()
    }

    private fun bitmap(size: Size, draw: DrawScope.() -> Unit): ImageBitmap {
        val image = ImageBitmap(size.width.toInt(), size.height.toInt())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size, draw)
        return image
    }

    private fun DrawScope.cutCorners(radius: Float) {
        if (radius <= 0) return
        val all = Path().apply { addRect(Rect(Offset.Zero, size)) }
        val outside = Path().apply { op(all, roundRect(Rect(Offset.Zero, size), radius), PathOperation.Difference) }
        drawPath(outside, Color.Black, blendMode = BlendMode.Clear)
    }

    private fun picture(@DrawableRes id: Int): ImageBitmap =
        requireNotNull(ContextCompat.getDrawable(app, id)) { "Missing icon" }.toBitmap(ICON_PX, ICON_PX).asImageBitmap()

    private companion object {
        const val ICON_PX = 192
        const val ROW_MARGIN = 28f
        const val BLUR_WIDTH_PX = 270
        const val MAX_BLUR_PX = 24
    }
}

internal val ShareDesign.needsBlur: Boolean
    get() = category == ShareCategory.GLASS
