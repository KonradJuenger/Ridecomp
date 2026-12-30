@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the approved mockup, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareSplits
import com.ridecomp.core.engine.share.SplitGroup
import com.ridecomp.feature.training.R

/** The eight full cards (T34.4). Each lays itself out for the story and the square format. */

private const val EDGE = 28f

/** The logo sits against the right edge, at the height of the big number. */
private fun CardBuilder.logoRight(y: Float, logo: Piece = logo()) =
    put(ShareElement.LOGO, CARD_WIDTH - EDGE - logo.width, y, logo)

private fun CardBuilder.head(top: Float = EDGE) {
    put(ShareElement.TITLE, EDGE, top, title())
    put(ShareElement.DATE, EDGE, top + 26f, date())
}

private fun CardBuilder.foot() = statsRow().let { put(ShareElement.STATS, EDGE, height - EDGE - it.height, it) }

internal fun CardBuilder.trackLine() {
    head(by(EDGE, 22f))
    put(ShareElement.LOGO, EDGE - 2, by(82f, 72f), logo())
    if (isSquare) {
        put(ShareElement.ROUTE, 176f, 66f, route(160f, 196f, 6f))
    } else {
        put(ShareElement.ROUTE, 38f, 124f, route(284f, 290f, 9f))
    }
    put(ShareElement.HERO, 24f, height - by(204f, 168f), hero(by(116f, 88f), by(312f, 162f)))
    foot()
}

internal fun CardBuilder.speedColors() {
    head(by(EDGE, 22f))
    val slow = facts.wholeSpeed(input.line.slowMps ?: 0.0)
    val fast = facts.wholeSpeed(input.line.fastMps ?: 0.0)
    val legend = legend(slow, "$fast ${facts.speedUnit}", by(130f, 70f))
    val (width, height) = if (isSquare) 160f to 196f else 284f to 300f
    val route = route(width, height, by(10f, 7f), isPaced = true)
    if (isSquare) {
        put(ShareElement.ROUTE, 176f, 60f, route)
        put(ShareElement.CHART, EDGE, 118f, legend)
    } else {
        put(ShareElement.ROUTE, 38f, 100f, route)
        put(ShareElement.CHART, EDGE, 438f, legend)
    }
    put(ShareElement.HERO, 25f, this.height - by(170f, 164f), hero(by(76f, 80f), by(195f, 162f)))
    if (isSquare) put(ShareElement.LOGO, EDGE - 2, 76f, logo()) else logoRight(510f)
    foot()
}

/** The summit with two quieter ridges behind it. */
internal fun CardBuilder.peaks() {
    val floor = height - by(130f, 100f)
    val rise = by(270f, 92f)
    val line = hills(CARD_WIDTH, rise).map { it + Offset(0f, floor - rise) }
    val ridges = listOf(Triple(0.8f, 17, 0.4f), Triple(0.62f, -21, 0.65f)).map { (share, shift, tone) ->
        val points = line.indices.map { i ->
            val y = line[(i + shift).coerceIn(0, line.lastIndex)].y
            Offset(line[i].x, floor - (floor - y) * share)
        }
        (points + Offset(CARD_WIDTH, height) + Offset(0f, height)).toPath() to mix(colors.background, colors.fill, tone)
    }
    val front = (line + Offset(CARD_WIDTH, height) + Offset(0f, height)).toPath()
    val summit = line.minBy { it.y }
    backdrop = {
        ridges.forEach { (path, color) -> drawPath(path, color) }
        drawPath(front, colors.fill)
        drawLine(line.toPath(), colors.line, 3f)
        drawCircle(colors.background, 6f, summit)
        drawCircle(colors.line, 6f, summit, style = Stroke(3f))
    }
    head(by(EDGE, 20f))
    put(ShareElement.HERO, 24f, by(96f, 72f), hero(by(104f, 74f), 312f, facts.ascent, facts.ascentUnit))
    // Away from the summit, which can be anywhere along the ride.
    if (summit.x >
        CARD_WIDTH / 2
    ) {
        put(ShareElement.LOGO, EDGE - 2, by(212f, 152f), logo())
    } else {
        logoRight(by(212f, 152f))
    }
    foot()
}

/** A paper race number, a little askew. */
internal fun CardBuilder.raceNumber() {
    val size = Size(CONTENT, by(436f, 292f))
    val band = by(70f, 52f)
    val sheet = paper(size, band)
    val print = raceNumberPrint(size, band)
    val top = by(82f, 16f)
    backdrop = {
        translate(EDGE, top) {
            rotate(-2f, size.center) {
                draw(sheet, 0f, 0f)
                draw(print, 0f, 0f)
            }
        }
    }
    put(ShareElement.DATE, EDGE, height - by(52f, 30f), date(maxWidth = 190f))
    logoRight(height - by(56f, 34f), logo(15f))
}

/** White paper with a coloured band, four holes and a soft shadow. */
private fun CardBuilder.paper(size: Size, band: Float): Piece {
    val header = if (colors.isLight) DARK_INK else mix(colors.background, Color.Black, 0.22f)
    val shade = if (colors.isLight) 0.015f else 0.04f
    val corner = radius(20f)
    val sheet = Rect(Offset.Zero, size)
    return Piece(size.width, size.height) {
        repeat(5) { i ->
            val spread = 4f + i * 4f
            drawPath(roundRect(sheet.inflate(spread).translate(0f, 8f), corner + spread), Color.Black, shade)
        }
        masked(roundRect(sheet, corner)) {
            drawRect(Color.White, size = size)
            drawRect(header, size = Size(size.width, band))
            listOf(20f, size.width - 20f).forEach { x ->
                listOf(20f, size.height - 20f).forEach { y -> drawCircle(colors.background, 5.5f, Offset(x, y)) }
            }
        }
    }
}

private fun CardBuilder.raceNumberPrint(size: Size, band: Float): Piece {
    val width = size.width
    val grey = Color(0xFF555C63)
    val title = title(maxWidth = width - 80f, color = Color.White)
    val number = hero(by(132f, 104f), width - 40f, unit = "", ink = DARK_INK)
    val unit = type.text(facts.word(facts.longUnitRes), 17f, grey, 500, tracking = 0.06f)
    val rows = column(
        stats.map { stat ->
            val value = type.text(stat.value, by(24f, 18f), DARK_INK, 500)
            val label = type.text(stat.label, 13f, grey)
            Piece(value.width + 7f + label.width, value.height) {
                value.paint(this)
                draw(label, value.width + 7f, value.baseline - label.baseline)
            }
        },
        gap = by(14f, 5f),
    )
    val route = route(by(80f, 66f), by(104f, 68f), 4f, RED)
    val floor = size.height - by(26f, 18f)
    return group(width, size.height) {
        part(ShareElement.TITLE, (width - title.width) / 2, (band - title.height) / 2, title)
        part(ShareElement.HERO, (width - number.width) / 2, by(112f, 66f), number)
        part(ShareElement.HERO, (width - unit.width) / 2, by(258f, 176f), unit)
        part(ShareElement.STATS, by(30f, 38f), floor - rows.height, rows)
        part(ShareElement.ROUTE, width - route.width - 24f, floor - route.height, route)
    }
}

/** Moving time stamped at every few kilometres. */
internal fun CardBuilder.travelCard() {
    val stamps = ShareSplits.stamps(facts.splits, max = 4)
    val across = if (isSquare) 4 else 2
    val cellWidth = (CONTENT - 10f * (across - 1)) / across
    val cellHeight = by(104f, 92f)
    val cells = stamps.chunked(across).map { line ->
        row(line.map { stamp(it, stamps.indexOf(it), cellWidth, cellHeight) }, gap = 10f)
    }
    val label = text(facts.word(R.string.share_card_travel), 14f, colors.soft, 500)
    val top = by(30f, 18f)
    backdrop = { draw(label, EDGE, top) }
    logoRight(top - 4f)
    val name = input.style.title ?: facts.name
    val title = type.text(name, by(38f, 24f), colors.ink, 500, CONTENT, -0.04f, if (isSquare) 1 else 2, colors.shadow)
    put(ShareElement.TITLE, EDGE, by(62f, 44f), title)
    put(ShareElement.DATE, EDGE, by(166f, 76f), date())
    put(ShareElement.CHART, EDGE, by(204f, 102f), column(cells, gap = 10f))
    val done = facts.word(R.string.share_card_done, facts.distanceUnit)
    put(ShareElement.HERO, 25f, by(452f, 208f), hero(by(80f, 64f), 310f, unit = done))
    foot()
}

private fun CardBuilder.stamp(group: SplitGroup, index: Int, width: Float, height: Float): Piece {
    val tile = if (colors.isLight) Color.White else colors.fill
    val ring = colors.line
    val distance = text("${group.endIndex} ${facts.distanceUnit}", 14f, colors.soft, 500)
    val side = minOf(74f, width - 6f)
    val time =
        fitted(
            type.text(
                facts.duration(group.elapsedS),
                16f,
                if (colors.isLight) mix(ring, DARK_INK, 0.2f) else ring,
                600,
            ),
            side - 10f,
        )
    val stamp = column(listOf(time, icon(input.icons.bike, 17f, ring)), gap = 5f, align = CENTER)
    val center = if (isSquare) {
        Offset(width / 2, height - side / 2 - 4f)
    } else {
        Offset(
            width - 12f - side / 2,
            18f + side / 2,
        )
    }
    return Piece(width, height) {
        drawPath(roundRect(Rect(Offset.Zero, size = Size(width, height)), radius(18f)), tile)
        draw(distance, if (isSquare) (width - distance.width) / 2 else 14f, if (isSquare) 4f else 13f)
        rotate(STAMP_TILTS[index % STAMP_TILTS.size], center) {
            drawCircle(ring, side / 2, center, style = Stroke(2f))
            draw(stamp, center.x - stamp.width / 2, center.y - stamp.height / 2)
        }
    }
}

internal fun CardBuilder.chartCard() {
    head(by(EDGE, 18f))
    put(ShareElement.HERO, 24f, by(84f, 66f), hero(by(92f, 56f), 186f))
    logoRight(by(140f, 92f))
    put(ShareElement.CHART, EDGE, by(206f, 118f), chart(CONTENT, by(272f, 112f)))
    val note = if (facts.isFlat) {
        text(facts.word(R.string.share_card_speed_per_split, facts.distanceUnit), 13f, colors.soft)
    } else {
        legend(facts.word(R.string.share_card_slow), facts.word(R.string.share_card_fast), 84f)
    }
    if (!isSquare) put(ShareElement.CHART, EDGE, 536f, note)
    foot()
}

internal fun CardBuilder.splitBoard() {
    head(by(EDGE, 18f))
    put(ShareElement.HERO, 25f, by(86f, 64f), hero(by(76f, 50f), 195f))
    logoRight(by(130f, 86f))
    put(ShareElement.CHART, EDGE, by(190f, 126f), board(CONTENT, if (isSquare) 5 else 10, by(35f, 29f)))
    foot()
}

internal fun CardBuilder.record() {
    val record = facts.record ?: return
    val glow = mix(colors.background, colors.ink, 0.05f)
    val trophy = icon(input.icons.trophy, by(50f, 40f), colors.line)
    val words = facts.word(R.string.share_card_new_record).split('\n')
    val headline = column(
        (if (isSquare) listOf(words.joinToString(" ")) else words).map {
            type.text(it, by(74f, 38f), colors.ink, 500, CONTENT, -0.05f, shadow = colors.shadow)
        },
        gap = 5f,
    )
    backdrop = {
        if (input.photo == null) drawCircle(glow, 150f, Offset(300f, by(120f, 60f)))
        draw(trophy, 26f, by(104f, 52f))
        draw(headline, by(26f, 76f), by(178f, 54f))
    }
    val top = by(30f, 18f)
    put(ShareElement.LOGO, EDGE - 2, top - 4f, logo())
    val day = text(facts.dateShort, 13f, colors.soft)
    put(ShareElement.DATE, CARD_WIDTH - EDGE - day.width, top, day)
    val gain = text(record.gain, 18f, weight = 600, maxWidth = 200f)
    val since = text(facts.word(R.string.share_card_than_before), 16f, colors.soft)
    val number = hero(by(72f, 58f), 194f, record.value, "")
    val block = column(listOf(text(record.title, by(20f, 17f), colors.soft, 500, CONTENT), number), gap = 12f)
    put(
        ShareElement.HERO,
        EDGE - 2,
        by(358f, 112f),
        column(listOf(block, column(listOf(gain, since), 6f)), by(20f, 10f)),
    )
    put(ShareElement.ROUTE, 236f, by(400f, 150f), route(96f, by(120f, 104f), 4.5f))
    foot()
}

private const val CONTENT = CardBuilder.CONTENT_WIDTH
private val RED = Color(0xFFE2592B)
private val STAMP_TILTS = listOf(-7f, 5f, -4f, 8f)
