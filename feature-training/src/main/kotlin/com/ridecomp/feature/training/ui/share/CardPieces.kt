@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the approved mockup, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/** A share card is laid out on this many units across, whatever its pixel size. */
internal const val CARD_WIDTH = 360f

/** Text is laid out at the exported size (1080 px) and scaled, so every size breaks and fits the same. */
private const val TEXT_SCALE = 3f

/** Something with a size that draws itself from its own top left corner, in card units. */
internal class Piece(
    val width: Float,
    val height: Float,
    /** From the top to the text's baseline, for numbers next to their unit. */
    val baseline: Float = height,
    val paint: DrawScope.() -> Unit,
)

internal fun DrawScope.draw(piece: Piece, x: Float, y: Float) = translate(x, y) { piece.paint(this) }

/** Where pieces of different width line up in a [column], or of different height in a [row]: 0 start, 1 end. */
internal const val START = 0f
internal const val CENTER = 0.5f
internal const val END = 1f

internal fun column(pieces: List<Piece>, gap: Float = 0f, align: Float = START): Piece {
    val width = pieces.maxOfOrNull { it.width } ?: 0f
    return Piece(width, pieces.sumOf { it.height.toDouble() }.toFloat() + gap * (pieces.size - 1).coerceAtLeast(0)) {
        var y = 0f
        pieces.forEach { piece ->
            draw(piece, (width - piece.width) * align, y)
            y += piece.height + gap
        }
    }
}

internal fun row(pieces: List<Piece>, gap: Float = 0f, align: Float = CENTER): Piece {
    val height = pieces.maxOfOrNull { it.height } ?: 0f
    return Piece(pieces.sumOf { it.width.toDouble() }.toFloat() + gap * (pieces.size - 1).coerceAtLeast(0), height) {
        var x = 0f
        pieces.forEach { piece ->
            draw(piece, x, (height - piece.height) * align)
            x += piece.width + gap
        }
    }
}

/** [piece] with empty room around it. */
internal fun padded(piece: Piece, horizontal: Float, vertical: Float, under: DrawScope.(Size) -> Unit = {}): Piece {
    val size = Size(piece.width + horizontal * 2, piece.height + vertical * 2)
    return Piece(size.width, size.height) {
        under(size)
        draw(piece, horizontal, vertical)
    }
}

/** [piece] turned a quarter clockwise. */
internal fun turned(piece: Piece): Piece = Piece(piece.height, piece.width) {
    translate(piece.height, 0f) { rotate(90f, Offset.Zero) { piece.paint(this) } }
}

/** [piece] made smaller when it is wider than [maxWidth]. */
internal fun fitted(piece: Piece, maxWidth: Float): Piece {
    if (piece.width <= maxWidth) return piece
    val share = maxWidth / piece.width
    return Piece(maxWidth, piece.height * share, piece.baseline * share) {
        scale(share, Offset.Zero) { piece.paint(this) }
    }
}

/** Text of a card in one font. */
internal class CardType(private val measurer: TextMeasurer, private val family: FontFamily) {
    @Suppress("LongParameterList") // One call per text: what it says and how it looks.
    fun text(
        value: String,
        size: Float,
        color: Color,
        weight: Int = 400,
        maxWidth: Float = Float.POSITIVE_INFINITY,
        tracking: Float = 0f,
        maxLines: Int = 1,
        shadow: Color? = null,
    ): Piece {
        val layout = measurer.measure(
            text = value,
            style = TextStyle(
                color = color,
                fontSize = size.sp,
                fontWeight = FontWeight(weight),
                fontFamily = family,
                letterSpacing = tracking.em,
                shadow = shadow?.let { Shadow(it, blurRadius = size * TEXT_SCALE * 0.3f) },
            ),
            overflow = TextOverflow.Ellipsis,
            softWrap = maxLines > 1,
            maxLines = maxLines,
            constraints = Constraints(
                maxWidth = if (maxWidth.isFinite()) {
                    ceil(
                        maxWidth.coerceAtLeast(1f) * TEXT_SCALE,
                    ).toInt()
                } else {
                    Constraints.Infinity
                },
            ),
            density = Density(TEXT_SCALE, 1f),
        )
        // Compose never sets a line lower than its font, so the room above and below is cut off here: a piece
        // is exactly as high as its letters are large, in every font.
        val line = (layout.getLineBottom(0) - layout.getLineTop(0)) / TEXT_SCALE
        val trim = (line - size) / 2
        return Piece(
            layout.size.width / TEXT_SCALE,
            layout.size.height / TEXT_SCALE - trim * 2,
            layout.firstBaseline / TEXT_SCALE - trim,
        ) { translate(0f, -trim) { scale(1 / TEXT_SCALE, Offset.Zero) { drawText(layout) } } }
    }
}

internal fun List<Offset>.toPath(): Path = Path().also { path ->
    forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
}

internal fun DrawScope.drawLine(path: Path, color: Color, width: Float) =
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

internal fun roundRect(rect: Rect, radius: Float): Path =
    Path().apply { addRoundRect(RoundRect(rect, CornerRadius(radius))) }

/**
 * Draws [content] cut to [mask] with smooth edges. `clipPath` leaves stairs on the software canvas a picture
 * is exported with, so the mask is blended in a layer instead.
 */
internal fun DrawScope.masked(mask: Path, content: DrawScope.() -> Unit) = drawIntoCanvas { canvas ->
    val bounds = mask.getBounds()
    canvas.saveLayer(bounds, Paint())
    content()
    canvas.saveLayer(bounds, Paint().apply { blendMode = BlendMode.DstIn })
    drawPath(mask, Color.Black)
    canvas.restore()
    canvas.restore()
}
