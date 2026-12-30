@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the approved mockup, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareStat
import com.ridecomp.feature.training.R

/** The four glass designs (T34.6): panels that show the photo or the coloured shapes behind them blurred. */

/** Three large circles behind the glass, so it has something to blur when there is no photo. */
private fun CardBuilder.shapes() {
    val own = input.style.colors != null
    val tones = if (own) {
        val line = Color(input.style.colors?.line ?: 0)
        listOf(
            mix(colors.background, line, 0.5f),
            mix(colors.background, Color.White, 0.22f),
            mix(line, colors.background, 0.7f),
        )
    } else {
        listOf(Color(0xFFA34E45), Color(0xFF2F66A3), Color(0xFF1F7568))
    }
    val spots = listOf(Triple(300f, 0.234f, 130f), Triple(50f, 0.547f, 120f), Triple(290f, 0.875f, 110f))
    base = {
        spots.zip(tones).forEach { (spot, tone) ->
            drawCircle(tone, spot.third * by(1f, 0.75f), Offset(spot.first, spot.second * height))
        }
    }
}

/** One panel with everything on it. */
private fun CardBuilder.panel(place: Rect, content: CardBuilder.PartScope.() -> Unit) = put(
    ShareElement.PANEL,
    place.left,
    place.top,
    group(place.width, place.height, content),
    glass = listOf(Rect(Offset.Zero, place.size)),
)

internal fun CardBuilder.glassPhoto() {
    shapes()
    val place = if (isSquare) Rect(14f, 166f, 346f, 346f) else Rect(18f, 352f, 342f, 622f)
    val route = route(by(58f, 50f), by(74f, 60f), 4f)
    val stats = statsRow(width = place.width - 42f, size = by(24f, 20f))
    val hero = hero(by(88f, 52f), 205f)
    panel(place) {
        part(ShareElement.TITLE, 20f, by(20f, 16f), title(by(18f, 17f), place.width - 40f))
        part(ShareElement.DATE, 20f, by(46f, 39f), date(maxWidth = place.width - 40f))
        part(ShareElement.HERO, 17f, by(80f, 64f), hero)
        part(ShareElement.ROUTE, place.width - 30f - route.width, by(76f, 54f), route)
        part(ShareElement.STATS, 21f, place.height - by(24f, 17f) - stats.height, stats)
    }
    put(ShareElement.LOGO, 24f, by(26f, 20f), logo())
}

internal fun CardBuilder.glassRoute() {
    shapes()
    val place = if (isSquare) Rect(14f, 14f, 346f, 310f) else Rect(26f, 64f, 334f, 576f)
    val inside = place.width - 44f
    val route = if (isSquare) route(124f, 108f, 5f) else route(200f, 224f, 6f)
    val stats = statsRow(width = inside, size = by(24f, 22f))
    val hero = hero(by(88f, 62f), by(inside, 180f))
    panel(place) {
        part(ShareElement.TITLE, 22f, 22f, title(18f, inside))
        part(ShareElement.DATE, 22f, 48f, date(maxWidth = inside))
        part(
            ShareElement.ROUTE,
            by((place.width - route.width) / 2, place.width - 18f - route.width),
            by(86f, 48f),
            route,
        )
        part(ShareElement.HERO, 19f, by(334f, 154f), hero)
        part(ShareElement.STATS, 22f, place.height - 24f - stats.height, stats)
    }
    val logo = logo(by(16f, 14f))
    put(ShareElement.LOGO, centerX(logo), by(597f, 325f), logo)
}

internal fun CardBuilder.glassTiles() {
    shapes()
    put(ShareElement.TITLE, 24f, by(26f, 18f), title(maxWidth = 312f))
    put(ShareElement.LOGO, 24f, by(54f, 44f), logo(15f))
    val width = by(324f, 332f)
    val tiles = tileRow(topTiles(width, by(150f, 84f)), 0f).toMutableList()
    if (isShown(ShareElement.CHART)) {
        val size = Size(width, by(150f, 84f))
        tiles += tileRow(listOf(climbTile(size)), tiles.bottom())
    }
    if (isShown(ShareElement.STATS)) tiles += tileRow(numberTiles(width, by(122f, 74f)), tiles.bottom())
    val whole = Piece(width, tiles.lastOrNull()?.first?.bottom ?: 0f) {
        tiles.forEach { (place, piece) -> draw(piece, place.left, place.top) }
    }
    if (tiles.isNotEmpty()) {
        put(ShareElement.PANEL, by(18f, 14f), height - by(18f, 14f) - whole.height, whole, tiles.map { it.first })
    }
}

private const val TILE_GAP = 10f

private fun List<Pair<Rect, Piece>>.bottom(): Float = lastOrNull()?.let { it.first.bottom + TILE_GAP } ?: 0f

/** Tiles next to each other from the left, [top] down from the first row. */
private fun tileRow(pieces: List<Piece>, top: Float): List<Pair<Rect, Piece>> {
    var x = 0f
    return pieces.map { piece ->
        (Rect(Offset(x, top), Size(piece.width, piece.height)) to piece).also { x += piece.width + TILE_GAP }
    }
}

/** The distance and the route; one of them alone takes the whole row. */
private fun CardBuilder.topTiles(width: Float, height: Float): List<Piece> {
    val route = route(66f, height - by(54f, 24f), 4f)
    val hasRoute = isShown(ShareElement.ROUTE) && route.width > 0
    val hasHero = isShown(ShareElement.HERO)
    val heroWidth = if (hasRoute) width - 118f else width
    val routeWidth = if (hasHero) width - heroWidth - TILE_GAP else width
    return buildList {
        if (hasHero) add(tile(ShareStat.DISTANCE, hero(by(66f, 46f), heroWidth - 30f), Size(heroWidth, height)))
        if (hasRoute) {
            add(Piece(routeWidth, height) { draw(route, (routeWidth - route.width) / 2, (height - route.height) / 2) })
        }
    }
}

/** Two of the chosen statistics; the ascent already has its own tile. */
private fun CardBuilder.numberTiles(width: Float, height: Float): List<Piece> {
    val shown = stats.filter { it.stat != ShareStat.ASCENT }.take(2)
    val each = (width - TILE_GAP * (shown.size - 1)) / shown.size.coerceAtLeast(1)
    return shown.map { stat ->
        val value = fitted(text(stat.full, by(26f, 22f), weight = 600), each - 32f)
        tile(stat.stat, value, Size(each, height))
    }
}

/** The name above, the number at the bottom. */
private fun CardBuilder.tile(stat: ShareStat, value: Piece, size: Size): Piece {
    val label = text(facts.word(stat.titleRes()), 14f, colors.soft, 500)
    val edge = by(16f, 12f)
    return Piece(size.width, size.height) {
        draw(label, 16f, edge)
        draw(value, 16f, size.height - edge - value.height)
    }
}

private fun CardBuilder.climbTile(size: Size): Piece {
    val label = text(facts.word(R.string.share_stat_ascent), 14f, colors.soft, 500)
    val value = text(facts.stat(ShareStat.ASCENT).full, by(26f, 22f), weight = 600)
    val rise = size.height * by(0.52f, 0.6f)
    val line = hills(size.width, rise).map { it + Offset(0f, size.height - rise - 2f) }
    val area = (line + Offset(size.width, size.height) + Offset(0f, size.height)).toPath()
    val corner = radius(CardScene.GLASS_RADIUS)
    val edge = by(16f, 12f)
    return Piece(size.width, size.height) {
        masked(roundRect(Rect(Offset.Zero, size), corner)) {
            drawPath(area, colors.fill)
            drawLine(line.toPath(), colors.line, 2.5f)
        }
        draw(label, 16f, edge)
        draw(value, 16f, edge + 20f)
    }
}

internal fun CardBuilder.glassChart() {
    shapes()
    put(ShareElement.TITLE, 24f, by(28f, 18f), title(maxWidth = 312f))
    put(ShareElement.DATE, 24f, by(54f, 42f), date())
    put(ShareElement.HERO, 22f, by(88f, 64f), hero(by(88f, 50f), 192f))
    val logo = logo()
    put(ShareElement.LOGO, CARD_WIDTH - 24f - logo.width, by(134f, 86f), logo)
    val place = if (isSquare) Rect(14f, 122f, 346f, 292f) else Rect(18f, 206f, 342f, 522f)
    val chart = chart(place.width - 36f, place.height - CHART_TOP - CHART_AXIS - by(44f, 24f))
    val plate = Piece(place.width, place.height) { draw(chart, 18f, by(24f, 12f)) }
    put(ShareElement.PANEL, place.left, place.top, plate, listOf(Rect(Offset.Zero, place.size)))
    val stats = statsRow(width = 312f, size = by(24f, 20f))
    put(ShareElement.STATS, 24f, height - by(36f, 16f) - stats.height, stats)
}
