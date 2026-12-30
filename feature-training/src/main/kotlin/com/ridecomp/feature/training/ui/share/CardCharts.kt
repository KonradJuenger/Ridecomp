@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the approved mockup, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import com.ridecomp.core.engine.share.ShareColors
import com.ridecomp.core.engine.share.ShareSplits
import com.ridecomp.core.engine.share.SplitGroup
import com.ridecomp.feature.training.R

/** Room above a chart for the summit and below it for the distances. */
internal const val CHART_TOP = 28f
internal const val CHART_AXIS = 24f
private const val MAX_COLUMNS = 50
private const val COLUMN_GAP_SHARE = 0.35f

/** Speed 0..1 of every group between the slowest and the fastest. */
private fun paces(groups: List<SplitGroup>): List<Float> {
    val speeds = groups.map { it.split.speedMps }
    val slow = speeds.min()
    val range = (speeds.max() - slow).takeIf { it > 0 } ?: 1.0
    return speeds.map { ((it - slow) / range).toFloat() }
}

/** The chart that fits the ride: columns, or altitude over speed when the route is flat. */
internal fun CardBuilder.chart(width: Float, height: Float): Piece =
    if (facts.isFlat) mirror(width, height) else columns(width, height)

/** One column per split: its height is the altitude, its colour the speed. */
internal fun CardBuilder.columns(width: Float, height: Float): Piece {
    val groups = ShareSplits.grouped(facts.splits, MAX_COLUMNS)
    val line = hills(1f, 1f)
    if (groups.isEmpty() || line.isEmpty()) return CardBuilder.NOTHING
    val paces = paces(groups)
    val step = width / groups.size
    val column = step / (1 + COLUMN_GAP_SHARE)
    val tops = groups.indices.map { i ->
        val at = ((i + 0.5f) / groups.size * line.lastIndex).toInt()
        CHART_TOP + height * (0.1f + 0.9f * line[at].y).let { if (it > 0.9f) 0.9f else it }
    }
    val summit = tops.indices.minBy { tops[it] }
    val fastest = paces.indices.maxBy { paces[it] }
    val highest = text(facts.highest, 17f, weight = 600)
    val highestAt = Offset(
        (summit * step + column / 2 - highest.width / 2).coerceIn(0f, width - highest.width),
        tops[summit] - 23f,
    )
    val chip = chip(groups, fastest)
    val chipX = (fastest * step + column / 2 - chip.width / 2).coerceIn(0f, width - chip.width)
    // Above its column; below the summit's own label when the two would touch.
    val isTouching = Rect(Offset(chipX, tops[fastest] - 36f), Size(chip.width, chip.height))
        .overlaps(Rect(highestAt, Size(highest.width, highest.height)))
    val chipY = if (isTouching) tops[summit] + 10f else tops[fastest] - 36f
    val axis = axis(width)
    return Piece(width, CHART_TOP + height + CHART_AXIS) {
        tops.forEachIndexed { i, top ->
            bar(i * step, top, column, CHART_TOP + height - top, colors.pace(paces[i]))
        }
        draw(highest, highestAt.x, highestAt.y)
        draw(chip, chipX, chipY)
        draw(axis, 0f, CHART_TOP + height + 8f)
    }
}

/** For flat routes: the altitude line above, one bar per split hanging below, the fastest marked. */
internal fun CardBuilder.mirror(width: Float, height: Float): Piece {
    val groups = ShareSplits.grouped(facts.splits, MAX_COLUMNS)
    if (groups.isEmpty()) return CardBuilder.NOTHING
    val paces = paces(groups)
    val hillHeight = height * 0.48f
    val line = hills(width, hillHeight * 0.85f).map { it + Offset(0f, CHART_TOP) }
    val floor = CHART_TOP + hillHeight
    val barsTop = floor + CHART_AXIS
    val barsHeight = height - hillHeight - CHART_AXIS
    val step = width / groups.size
    val column = step / (1 + COLUMN_GAP_SHARE)
    val fastest = paces.indices.maxBy { paces[it] }
    val summit = line.minByOrNull { it.y }
    val highest = text(facts.highest, 17f, weight = 600)
    val best = text(splitLabel(groups, fastest), 15f, weight = 600)
    val axis = axis(width)
    return Piece(width, CHART_TOP + height + CHART_AXIS) {
        if (summit != null) {
            val area = (line + Offset(width, floor) + Offset(0f, floor)).toPath()
            drawPath(area, colors.fill)
            drawLine(line.toPath(), colors.line, 3f)
            draw(highest, (summit.x - highest.width / 2).coerceIn(0f, width - highest.width), summit.y - 25f)
        }
        draw(axis, 0f, floor + 7f)
        paces.forEachIndexed { i, pace ->
            val color = if (i == fastest) colors.ink else colors.line.copy(alpha = 0.55f)
            bar(i * step, barsTop, column, barsHeight * (0.16f + 0.84f * pace), color)
        }
        val at = fastest * step + column / 2 - best.width / 2
        draw(best, at.coerceIn(0f, width - best.width), CHART_TOP + height + 7f)
    }
}

private fun CardBuilder.splitLabel(groups: List<SplitGroup>, index: Int): String {
    val group = groups[index]
    val first = (groups.getOrNull(index - 1)?.endIndex ?: 0) + 1
    val range = if (first == group.endIndex) "$first" else "$first–${group.endIndex}"
    return "${facts.distanceUnit} $range · ${facts.duration(group.split.movingS)}"
}

private fun CardBuilder.chip(groups: List<SplitGroup>, index: Int): Piece {
    val back = colors.pace(1f)
    val ink = inkOn(back)
    val label = type.text(splitLabel(groups, index), 14f, ink, 600)
    return padded(label, 11f, 7f) { size -> drawPath(roundRect(Rect(Offset.Zero, size), radius(14f)), back) }
}

private fun DrawScope.bar(x: Float, y: Float, width: Float, height: Float, color: Color) =
    drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(width / 2))

/** "0 km  10  20  30  40" at the true distances. */
private fun CardBuilder.axis(width: Float): Piece {
    val total = facts.splits.size
    val step = AXIS_STEPS.firstOrNull { total / it <= 4 } ?: total
    val labels = (0..total step step.coerceAtLeast(1)).map { at ->
        at to text(if (at == 0) "0 ${facts.distanceUnit}" else "$at", 12f, colors.soft)
    }
    return Piece(width, 12f) {
        labels.forEach { (at, label) ->
            val x = at * width / total - if (at == 0) 0f else label.width / 2
            draw(label, x.coerceIn(0f, width - label.width), 0f)
        }
    }
}

/** "slow ▬▬▬ fast". */
internal fun CardBuilder.legend(from: String, to: String, width: Float): Piece {
    val line = Piece(width, 6f) {
        val brush = Brush.horizontalGradient(listOf(colors.pace(0f), colors.pace(0.5f), colors.pace(1f)), 0f, width)
        drawRoundRect(brush, Offset.Zero, Size(width, 6f), CornerRadius(3f))
    }
    return row(listOf(text(from, 13f, colors.soft), line, text(to, 13f, colors.soft)), gap = 8f)
}

/** Speed, time and height difference of at most [maxRows] groups of splits, the fastest marked. */
internal fun CardBuilder.board(width: Float, maxRows: Int, rowHeight: Float): Piece {
    val groups = ShareSplits.grouped(facts.splits, maxRows)
    if (groups.isEmpty()) return CardBuilder.NOTHING
    val paces = paces(groups)
    val fastest = paces.indices.maxBy { paces[it] }
    val climbWidth = if (groups.all { it.split.climbM != null }) 58f else 0f
    val indexes = groups.map { text("${it.endIndex}", 15f, weight = 500) }
    val times = groups.map { text(facts.duration(it.split.movingS), 15f, weight = 500) }
    val barsLeft = maxOf(32f, indexes.maxOf { it.width } + 8f)
    val timeEdge = width - climbWidth
    val barsWidth = timeEdge - times.maxOf { it.width } - 14f - barsLeft
    val climbs = if (climbWidth > 0) groups.map { text(facts.climb(it), 13f, colors.soft) } else emptyList()
    val rows = groups.mapIndexed { i, group ->
        val bar = speedBar(group, barsWidth * (0.34f + 0.66f * paces[i]), isBest = i == fastest)
        Piece(width, rowHeight) {
            fun middle(piece: Piece, x: Float) = draw(piece, x, (rowHeight - piece.height) / 2)
            middle(indexes[i], 0f)
            middle(bar, barsLeft)
            middle(times[i], timeEdge - times[i].width)
            climbs.getOrNull(i)?.let { middle(it, width - it.width) }
        }
    }
    val table = column(rows)
    val heads = boardHeads(width, barsLeft, timeEdge)
    return Piece(width, 17f + table.height) {
        draw(heads, 0f, 0f)
        draw(table, 0f, 17f)
    }
}

/** The speed in a bar as long as the split was fast, never shorter than its number. */
private fun CardBuilder.speedBar(group: SplitGroup, length: Float, isBest: Boolean): Piece {
    val back = if (isBest) colors.line else colors.fill
    val speed = type.text(facts.speed(group.split.speedMps), 14f, if (isBest) inkOn(back) else colors.ink, 600)
    val size = Size(maxOf(length, speed.width + 20f), 26f)
    return Piece(size.width, size.height) {
        drawPath(roundRect(Rect(Offset.Zero, size), radius(size.height / 2)), back)
        draw(speed, size.width - speed.width - 10f, (size.height - speed.height) / 2)
    }
}

private fun CardBuilder.boardHeads(width: Float, barsLeft: Float, timeEdge: Float): Piece {
    val distance = text(facts.distanceUnit, 12f, colors.soft)
    val speed = text(facts.speedUnit, 12f, colors.soft)
    val time = text(facts.word(R.string.share_card_board_time), 12f, colors.soft)
    val climb = text(facts.word(R.string.share_card_board_climb), 12f, colors.soft)
    return Piece(width, distance.height) {
        draw(distance, 0f, 0f)
        draw(speed, barsLeft, 0f)
        draw(time, timeEdge - time.width, 0f)
        if (timeEdge < width) draw(climb, width - climb.width, 0f)
    }
}

private val AXIS_STEPS = listOf(1, 2, 5, 10, 20, 50, 100, 200, 500)

/** Black or white text for a coloured label. */
internal fun inkOn(back: Color): Color = Color(ShareColors(back.toArgb(), 0).ink)

internal val DARK_INK = Color(0xFF14171A)
