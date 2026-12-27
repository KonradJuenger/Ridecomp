@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the approved mockup, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.engine.share.ShareElement

/** The two photo and the two map designs (T34.5). */

private fun CardBuilder.badge(back: Color, ink: Color): Piece = padded(logo(15f, ink, shadow = null), 9f, 5f) { size ->
    drawPath(roundRect(Rect(Offset.Zero, size), size.height / 2), back)
}

/** The photo's place; an empty frame with a picture icon until the rider picks one. */
private fun CardBuilder.frame(area: Rect) {
    photoArea = area
    val empty = icon(input.icons.picture, 52f, colors.soft)
    val corner = radius(CardScene.FRAME_RADIUS)
    base = {
        drawPath(roundRect(area, corner), colors.fill)
        draw(empty, area.center.x - 26f, area.center.y - 26f)
    }
}

internal fun CardBuilder.photoFrame() {
    val area = if (isSquare) Rect(14f, 14f, 346f, 200f) else Rect(16f, 16f, 344f, 400f)
    frame(area)
    val route = route(58f, 72f, 4.5f, Color.White, casing = Color(0x40000000))
    put(ShareElement.ROUTE, area.right - 50f - route.width, area.bottom - by(28f, 16f) - route.height, route)
    put(ShareElement.HERO, 25f, by(418f, 214f), hero(by(84f, 50f)))
    put(ShareElement.TITLE, 28f, by(524f, 270f), title(by(18f, 14f)))
    val stats = statsRow(size = by(24f, 20f))
    put(ShareElement.STATS, 28f, height - by(28f, 22f) - stats.height, stats)
    put(ShareElement.LOGO, area.left + 16f, area.top + 14f, badge(SMOKE, Color.White))
}

internal fun CardBuilder.photoChart() {
    val area = if (isSquare) Rect(14f, 14f, 164f, 154f) else Rect(16f, 16f, 344f, 266f)
    frame(area)
    if (isSquare) {
        put(ShareElement.HERO, 180f, 62f, hero(52f, 152f))
    } else {
        put(ShareElement.HERO, 25f, 284f, hero(66f))
    }
    val stats = statsRow(size = by(24f, 20f))
    put(ShareElement.CHART, 28f, by(368f, 158f), chart(CardBuilder.CONTENT_WIDTH, by(122f, 76f)))
    put(ShareElement.STATS, 28f, height - by(28f, 22f) - stats.height, stats)
    put(ShareElement.LOGO, area.left + by(16f, 10f), area.top + by(14f, 10f), badge(SMOKE, Color.White))
}

/** The map over the whole card with a panel on it. The map's source always shows and cannot be moved. */
internal fun CardBuilder.map() {
    val map = input.map
    val line = map?.snapshot?.line.orEmpty().map { Offset(it.x * CARD_WIDTH, it.y * height) }
    val path = line.toPath()
    base = { drawRect(colors.fill, size = Size(CARD_WIDTH, height)) }
    backdrop = {
        if (map != null) {
            val whole = IntSize(CARD_WIDTH.toInt(), height.toInt())
            drawImage(map.snapshot.image, dstSize = whole, filterQuality = FilterQuality.Medium)
            drawLine(path, Color.White, 10f)
            drawLine(path, colors.line, 5.5f)
            listOf(line.first() to Color.White, line.last() to colors.line).forEach { (at, inside) ->
                drawCircle(inside, 5.5f, at)
                drawCircle(if (inside == Color.White) colors.line else Color.White, 5.5f, at, style = Stroke(2.5f))
            }
        }
    }
    val panel = mapPanel()
    val top = height - 12f - panel.height
    put(ShareElement.PANEL, 12f, top, panel)
    val isDark = input.design == ShareDesign.MAP_DARK
    put(
        ShareElement.LOGO,
        16f,
        18f,
        badge(if (isDark) DARK_INK else Color.White, if (isDark) Color.White else DARK_INK),
    )
    if (map != null) {
        val (piece, at) = credit(map.credit, top)
        credit = Rect(at, Size(piece.width, piece.height))
        front = { draw(piece, at.x, at.y) }
    }
}

private fun CardBuilder.mapPanel(): Piece {
    val size = Size(336f, by(MAP_PANEL_STORY, MAP_PANEL_SQUARE))
    val name = text("${input.style.title ?: facts.name} · ${facts.dateShort}", 14f, colors.soft, 500, 304f)
    val stats = statsRow(size = by(24f, 20f))
    val words = group(size.width, size.height) {
        part(ShareElement.HERO, 14f, by(18f, 13f), hero(by(68f, 44f), 300f))
        part(ShareElement.TITLE, 16f, by(100f, 62f), name)
        part(ShareElement.STATS, 16f, size.height - 18f - stats.height, stats)
    }
    val corner = radius(24f)
    return Piece(size.width, size.height) {
        drawPath(roundRect(Rect(Offset.Zero, size), corner), colors.background)
        words.paint(this)
    }
}

/** On its own plate, so it stays readable when the panel is moved under it. */
private fun CardBuilder.credit(value: String, panelTop: Float): Pair<Piece, Offset> {
    val words = fitted(type.text(value, 8.5f, Color(0xFF26323B)), 316f)
    val plate = padded(words, 5f, 3f) { size ->
        drawPath(roundRect(Rect(Offset.Zero, size), 4f), Color(0xD9FFFFFF))
    }
    return plate to Offset(CARD_WIDTH - 12f - plate.width, panelTop - 6f - plate.height)
}

/** What the panel covers of a map card, so the route is framed in the part above it. */
internal const val MAP_PANEL_STORY = 200f
internal const val MAP_PANEL_SQUARE = 140f
private val SMOKE = Color(0x8C1E242C)
