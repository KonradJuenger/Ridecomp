@file:Suppress("MagicNumber") // RULE-EXCEPTION (KT-06, D-303): sizes of the approved mockup, in card units.

package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.ridecomp.core.engine.share.ShareColors
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareStat

/** The four new transparent designs (T34.5); the older ones are in ReferenceStickers. */

/** A white logo that stays readable on whatever the sticker is pasted on. */
internal fun CardBuilder.looseLogo(size: Float = 15f): Piece = logo(size, Color.White, shadow = PHOTO_SHADOW)

internal fun centerX(piece: Piece): Float = (CARD_WIDTH - piece.width) / 2

internal fun CardBuilder.routeSticker() {
    val route = if (isSquare) route(180f, 180f, 5f) else route(200f, 250f, 5.5f)
    put(ShareElement.ROUTE, centerX(route), by(150f, 20f), route)
    val hero = hero(by(84f, 64f))
    put(ShareElement.HERO, centerX(hero), by(432f, 222f), hero)
    val logo = logo()
    put(ShareElement.LOGO, centerX(logo), by(528f, 306f), logo)
}

/** Three coloured labels under each other, each one movable. */
internal fun CardBuilder.labels() {
    val chosen = input.style.colors
    var y = height - 268f + by(0f, 50f)
    val slots = listOf(ShareElement.STAT_1, ShareElement.STAT_2, ShareElement.STAT_3)
    val own = listOf(ShareColors.NAVY, ShareColors.PAPER, ShareColors.FOREST)
    slots.zip(stats).forEachIndexed { i, (slot, stat) ->
        val tone = CardColors.of(chosen ?: own[i])
        val isDistance = stat.stat == ShareStat.DISTANCE
        val value = type.text(if (isDistance) facts.distance else stat.value, 30f, tone.ink, 600, tracking = -0.045f)
        val label = type.text(if (isDistance) facts.distanceUnit else stat.label, 15f, tone.soft)
        val words = Piece(value.width + 7f + label.width, value.height) {
            value.paint(this)
            draw(label, value.width + 7f, value.baseline - label.baseline)
        }
        val pill = padded(fitted(words, 264f), 20f, 10f) { size ->
            drawPath(roundRect(Rect(Offset.Zero, size), radius(size.height / 2)), tone.background)
        }
        put(slot, 28f, y, pill)
        y += pill.height + 8f
    }
    put(ShareElement.LOGO, 34f, y + 4f, looseLogo())
}

/** The altitude as a solid hill with the numbers in its foot. */
internal fun CardBuilder.hill() {
    val width = 312f
    val rise = 110f
    val foot = 60f
    val line = hills(width, rise)
    val corner = radius(20f).coerceAtMost(foot / 2)
    val shape = line.toPath().apply {
        lineTo(width, rise + foot - corner)
        quadraticTo(width, rise + foot, width - corner, rise + foot)
        lineTo(corner, rise + foot)
        quadraticTo(0f, rise + foot, 0f, rise + foot - corner)
        close()
    }
    val words = stats.map {
        text(
            if (it.stat ==
                ShareStat.ASCENT
            ) {
                "${it.value} ${it.label}"
            } else {
                it.full
            },
            18f,
            weight = 500,
        )
    }
    val used = words.sumOf { it.width.toDouble() }.toFloat()
    val room = 276f
    val gap = if (words.size < 2) 0f else ((room - used) / (words.size - 1)).coerceAtLeast(14f)
    val numbers = fitted(row(words, gap), room)
    val hill = Piece(width, rise + foot) {
        drawPath(shape, colors.background)
        drawLine(line.toPath(), colors.line, 3.5f)
        draw(numbers, 18f, rise + 18f + (18f - numbers.height) / 2)
    }
    val top = height - 230f + by(0f, 6f)
    put(ShareElement.CHART, 24f, top, hill)
    put(ShareElement.LOGO, 30f, top + hill.height + 12f, looseLogo())
}

internal fun CardBuilder.chartSticker() {
    val width = 332f
    val distance = text("${facts.distance} ${facts.distanceUnit}", 22f, weight = 500)
    val chart = chart(300f, 144f)
    val panel = Piece(width, 254f) {
        drawPath(roundRect(Rect(Offset.Zero, Size(width, 254f)), radius(24f)), colors.background)
        draw(distance, 18f, 18f)
        draw(chart, 16f, 50f)
    }
    val top = by(326f, 53f)
    put(ShareElement.CHART, 14f, top, panel)
    val logo = logo(15f)
    put(ShareElement.LOGO, 14f + width - 14f - logo.width, top + 18f, logo)
}

/** Outline of a ticket whose bottom edge is a row of teeth. */
internal fun ticketOutline(size: Size, tooth: Float): Path {
    val bottom = size.height - tooth
    val teeth = (size.width / (tooth * 2)).toInt().coerceAtLeast(1)
    val step = size.width / teeth
    return Path().apply {
        moveTo(0f, bottom)
        lineTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, bottom)
        for (i in teeth downTo 1) {
            lineTo(i * step - step / 2, size.height)
            lineTo((i - 1) * step, bottom)
        }
        close()
    }
}

internal val PHOTO_SHADOW = Color(0x80000000)
