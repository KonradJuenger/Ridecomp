@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the owner's references, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareSplits
import com.ridecomp.feature.training.R

/**
 * The 16 transparent layouts after the owner's Strava references (T4.5b, T10.6), kept by D-299 with the same
 * arrangement: white type with a soft shadow and the route in the line colour.
 */

private const val EDGE = 24f
private const val WIDTH = CARD_WIDTH - 2 * EDGE
private const val BIG_LOGO = 22f

private fun CardBuilder.block(stat: CardStat, align: Float = CENTER, label: Float = 10f, value: Float = 18f): Piece =
    column(
        listOf(text(stat.title, label, colors.soft), text(stat.full, value, weight = 600)),
        gap = maxOf(4f, label * 0.45f),
        align = align,
    )

private fun CardBuilder.bike(size: Float): Piece = icon(input.icons.bike, size, colors.ink)

/** The bike in front of the brand, as one part. */
private fun CardBuilder.bikeAndLogo(): Piece = row(listOf(bike(20f), logo()), gap = 6f)

/** Up to three statistics next to each other in the middle. */
private fun CardBuilder.middleRow(): Piece = fitted(row(stats.map { block(it) }, gap = 18f), WIDTH)

/** Route (optional) on the left, the statistics written down the right edge, right column first. */
internal fun CardBuilder.sideStats(hasRoute: Boolean) {
    val top = EDGE + 34f
    val room = height - EDGE - top
    val lines = stats.map { stat ->
        turned(row(listOf(text(stat.title, 10f, colors.soft), text(stat.full, 13f, weight = 600)), 6f, END))
    }
    val columns = mutableListOf(mutableListOf<Piece>())
    lines.forEach { line ->
        val used = columns.last().sumOf { it.height + 10.0 }
        if (columns.last().isNotEmpty() && used + line.height > room) columns += mutableListOf<Piece>()
        columns.last() += line
    }
    val spread = columns.asReversed().map { column ->
        val gap = (room - column.sumOf { it.height.toDouble() }.toFloat()) / (column.size + 1)
        Piece(column.maxOfOrNull { it.width } ?: 0f, room) {
            var y = gap
            column.forEach { piece ->
                draw(piece, 0f, y)
                y += piece.height + gap
            }
        }
    }
    val side = row(spread, gap = 10f)
    if (hasRoute) put(ShareElement.ROUTE, EDGE, top, route(WIDTH - side.width - 12f, room, 5f))
    put(ShareElement.STATS, CARD_WIDTH - EDGE - side.width, top, side)
    put(ShareElement.LOGO, EDGE, EDGE, logo())
}

/** Logo and "Distance ····· 42.6 km" at the bottom; with the route above it. */
internal fun CardBuilder.dottedList(hasRoute: Boolean) {
    val list = column(stats.map { dottedRow(it) }, gap = 6f)
    val listTop = height - EDGE - list.height
    val logo = logo()
    val logoTop = listTop - 10f - logo.height
    if (hasRoute) put(ShareElement.ROUTE, EDGE, EDGE, route(WIDTH, logoTop - 12f - EDGE, 5f))
    put(ShareElement.LOGO, EDGE, logoTop, logo)
    put(ShareElement.STATS, EDGE, listTop, list)
}

private fun CardBuilder.dottedRow(stat: CardStat): Piece {
    val label = text(stat.title, 11f)
    val value = text(stat.full, 11f, weight = 600)
    val dots = PathEffect.dashPathEffect(floatArrayOf(0f, 4f))
    return Piece(WIDTH, 11f) {
        draw(label, 0f, 0f)
        val from = Offset(label.width + 4f, label.baseline)
        val to = Offset(WIDTH - value.width - 4f, label.baseline)
        drawLine(colors.soft, from, to, 1.4f, StrokeCap.Round, dots)
        draw(value, WIDTH - value.width, 0f)
    }
}

/** Logo and the statistics stacked in the middle, optionally over the route. */
internal fun CardBuilder.centerStack(hasRoute: Boolean) {
    if (hasRoute) put(ShareElement.ROUTE, EDGE, EDGE, route(WIDTH, height - 2 * EDGE, 8f))
    val blocks = column(stats.map { block(it) }, gap = 9f, align = CENTER)
    middle(listOf(ShareElement.LOGO to logo(), ShareElement.STATS to blocks), gap = 10f)
}

/** Puts [parts] under each other in the middle of the card. */
private fun CardBuilder.middle(parts: List<Pair<ShareElement, Piece>>, gap: Float) {
    var y = (height - parts.sumOf { it.second.height.toDouble() }.toFloat() - gap * (parts.size - 1)) / 2
    parts.forEach { (element, piece) ->
        put(element, centerX(piece), y, piece)
        y += piece.height + gap
    }
}

/** Logo, date, bike and the statistics as outlined pills at the bottom. */
internal fun CardBuilder.pills() {
    fun outlined(piece: Piece) = Piece(piece.width + 16f, 20f) {
        val rect = Rect(Offset.Zero, Size(piece.width + 16f, 20f))
        drawPath(roundRect(rect, radius(10f)), colors.ink, style = Stroke(1.2f))
        draw(piece, 8f, (20f - piece.height) / 2)
    }
    fun words(value: String) = outlined(text(value.uppercase(), 9f, weight = 600))
    val all = buildList {
        add(ShareElement.LOGO to outlined(logo(9f)))
        if (isShown(ShareElement.DATE)) add(ShareElement.DATE to words(facts.dateShort))
        if (isShown(ShareElement.STATS)) {
            add(ShareElement.STATS to outlined(bike(12f)))
            stats.forEach { add(ShareElement.STATS to words("${it.title} ${it.full}")) }
        }
    }
    var at = Offset.Zero
    val spots = all.map { (_, pill) ->
        if (at.x > 0 && at.x + pill.width > WIDTH) at = Offset(0f, at.y + 25f)
        at.also { at += Offset(pill.width + 5f, 0f) }
    }
    val origin = Offset(EDGE, height - EDGE - spots.last().y - 20f)
    // The statistics move as one part, whatever lines they are on.
    all.indices.groupBy { all[it].first }.forEach { (element, own) ->
        val left = own.minOf { spots[it].x }
        val top = own.minOf { spots[it].y }
        val right = own.maxOf { spots[it].x + all[it].second.width }
        val bottom = own.maxOf { spots[it].y } + 20f
        val piece = Piece(right - left, bottom - top) {
            own.forEach { draw(all[it].second, spots[it].x - left, spots[it].y - top) }
        }
        put(element, origin.x + left, origin.y + top, piece)
    }
}

/** Bike and logo, then rows of three statistics, in the middle. */
internal fun CardBuilder.statGrid() {
    val rows = stats.chunked(3).map { line ->
        val cells = line.map { stat -> fitted(block(stat, START), WIDTH / 3 - 6f) }
        Piece(WIDTH, cells.maxOf { it.height }) { cells.forEachIndexed { i, cell -> draw(cell, i * WIDTH / 3, 0f) } }
    }
    val head = bikeAndLogo()
    val grid = column(rows, gap = 10f)
    val top = (height - head.height - 10f - grid.height) / 2
    put(ShareElement.LOGO, EDGE, top, head)
    put(ShareElement.STATS, EDGE, top + head.height + 10f, grid)
}

/** Large route on the left, logo and three statistics on the right. */
internal fun CardBuilder.routeBesideStats() {
    val side = 176f
    val room = WIDTH - side - 6f
    val logo = logo()
    val list = fitted(column(stats.map { block(it, END) }, gap = 10f, align = END), room)
    val top = (height - logo.height - 12f - list.height) / 2
    put(ShareElement.ROUTE, EDGE, (height - side) / 2, route(side, side, 5f))
    put(ShareElement.LOGO, CARD_WIDTH - EDGE - logo.width, top, logo)
    put(ShareElement.STATS, CARD_WIDTH - EDGE - list.width, top + logo.height + 12f, list)
}

/** Route on top, then logo, three statistics in a row and the bike. */
internal fun CardBuilder.routeOverRow() {
    val foot = column(listOf(middleRow(), bike(20f)), gap = 8f, align = CENTER)
    val logo = logo(BIG_LOGO)
    val footTop = height - EDGE - foot.height
    val logoTop = footTop - 10f - logo.height
    put(ShareElement.ROUTE, EDGE, EDGE, route(WIDTH, logoTop - 12f - EDGE, 5f))
    put(ShareElement.LOGO, centerX(logo), logoTop, logo)
    put(ShareElement.STATS, centerX(foot), footTop, foot)
}

/** Three statistics in very large type; the logo is new here (D-299). */
internal fun CardBuilder.bigStats() {
    val blocks = column(stats.map { block(it, label = 14f, value = 38f) }, gap = 18f, align = CENTER)
    middle(listOf(ShareElement.STATS to fitted(blocks, WIDTH), ShareElement.LOGO to logo()), gap = 22f)
}

/** The route and the logo only. */
internal fun CardBuilder.routeLogo() {
    val logo = logo(BIG_LOGO)
    val logoTop = height - EDGE - logo.height
    put(ShareElement.ROUTE, EDGE, EDGE, route(WIDTH, logoTop - 14f - EDGE, 8f))
    put(ShareElement.LOGO, centerX(logo), logoTop, logo)
}

/** Three statistics, a small route and the logo, centred. */
internal fun CardBuilder.statsSmallRoute() {
    val blocks = fitted(column(stats.map { block(it, value = 26f) }, gap = 9f, align = CENTER), WIDTH)
    val parts = listOf(
        ShareElement.STATS to blocks,
        ShareElement.ROUTE to route(96f, 96f, 5f),
        ShareElement.LOGO to logo(BIG_LOGO),
    )
    middle(parts, gap = 10f)
}

/** A ticket with a torn bottom edge: logo, bike, weekday and date. */
internal fun CardBuilder.dateTicket() {
    val size = Size(210f, 170f)
    val outline = ticketOutline(size, tooth = 6f)
    val words = column(
        listOf(
            icon(input.icons.bike, 30f, colors.line),
            fitted(text(facts.weekday, 40f, weight = 600), size.width - 28f),
            text(facts.dayMonth, 13f, colors.soft),
        ),
        gap = 8f,
        align = CENTER,
    )
    val ticket = Piece(size.width, size.height) {
        drawPath(outline, colors.ink, style = Stroke(1.4f))
        draw(words, (size.width - words.width) / 2, 46f)
    }
    val top = (height - size.height) / 2
    val logo = logo(13f)
    put(ShareElement.DATE, centerX(ticket), top, ticket)
    put(ShareElement.LOGO, centerX(logo), top + 16f, logo)
}

/** The first sticker of the app (T4.5b): date, name, distance, route, altitude, statistics and records. */
internal fun CardBuilder.fullSticker() {
    put(ShareElement.DATE, EDGE, EDGE, date(11f))
    put(ShareElement.TITLE, EDGE, EDGE + 17f, title(maxWidth = WIDTH))
    val heroSize = by(64f, 44f)
    put(ShareElement.HERO, EDGE - 2f, EDGE + 46f, hero(heroSize))

    val badges = text(facts.badges, 12f, weight = 600)
    val foot = fitted(if (facts.badges.isEmpty()) logo(14f) else row(listOf(logo(14f), badges), gap = 12f), WIDTH)
    var y = height - EDGE - foot.height
    put(ShareElement.LOGO, EDGE, y, foot)

    val rows = stats.chunked(by(2f, 4f).toInt()).map { line ->
        val cell = WIDTH / by(2f, 4f)
        val cells = line.map { fitted(block(it, START), cell - 6f) }
        Piece(WIDTH, cells.maxOf { it.height }) { cells.forEachIndexed { i, piece -> draw(piece, i * cell, 0f) } }
    }
    val grid = column(rows, gap = 10f)
    if (isShown(ShareElement.STATS) && rows.isNotEmpty()) y -= grid.height + 14f
    put(ShareElement.STATS, EDGE, y, grid)

    val chart = details()
    if (isShown(ShareElement.CHART) && chart.height > 0) y -= chart.height + 14f
    put(ShareElement.CHART, EDGE, y, chart)

    val routeTop = EDGE + 46f + heroSize + 14f
    put(ShareElement.ROUTE, EDGE, routeTop, route(WIDTH, (y - 14f - routeTop).coerceAtLeast(40f), 5f))
}

/** Altitude, and in the story format also the splits and the heart rate zones. */
private fun CardBuilder.details(): Piece {
    fun labelled(label: Int, piece: Piece) =
        column(listOf(text(facts.word(label).uppercase(), 9f, colors.soft), piece), 5f)
    val strip = 34f
    return column(
        buildList {
            if (facts.elevation.isNotEmpty()) add(labelled(R.string.share_detail_elevation, elevationStrip(strip)))
            if (!isSquare && facts.splits.size >= 3) add(labelled(R.string.share_detail_splits, splitStrip(strip)))
            if (!isSquare && facts.zones.any { it > 0 }) add(labelled(R.string.share_detail_zones, zoneBar()))
        },
        gap = 10f,
    )
}

private fun CardBuilder.elevationStrip(height: Float): Piece {
    val area = (hills(WIDTH, height) + Offset(WIDTH, height) + Offset(0f, height)).toPath()
    return Piece(WIDTH, height) { drawPath(area, colors.line.copy(alpha = 0.8f)) }
}

private fun CardBuilder.splitStrip(height: Float): Piece {
    val groups = ShareSplits.grouped(facts.splits, 50)
    val best = groups.maxOf { it.split.speedMps }
    val step = WIDTH / groups.size
    return Piece(WIDTH, height) {
        groups.forEachIndexed { i, group ->
            val tall = (group.split.speedMps / best).toFloat() * height
            val color = if (group.split.speedMps == best) colors.line else colors.soft.copy(alpha = 0.7f)
            drawRect(color, Offset(i * step, height - tall), Size(step * 0.8f, tall))
        }
    }
}

/** Time in the zones Z1..Z5 as one bar. */
private fun CardBuilder.zoneBar(): Piece {
    val total = facts.zones.sum().toFloat()
    val size = Size(WIDTH, 8f)
    return Piece(size.width, size.height) {
        masked(roundRect(Rect(Offset.Zero, size), 4f)) {
            var x = 0f
            facts.zones.forEachIndexed { i, seconds ->
                val width = seconds / total * WIDTH
                drawRect(ZONE_COLORS[i.coerceAtMost(ZONE_COLORS.lastIndex)], Offset(x, 0f), Size(width, 8f))
                x += width
            }
        }
    }
}

/** Easy to maximum: green, lime, yellow, orange, red. */
private val ZONE_COLORS =
    listOf(Color(0xFF4CAF7A), Color(0xFFA6D45C), Color(0xFFF2C94C), Color(0xFFF2994A), Color(0xFFE5484D))
