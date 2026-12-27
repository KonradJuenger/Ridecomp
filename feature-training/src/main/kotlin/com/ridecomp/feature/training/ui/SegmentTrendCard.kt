package com.ridecomp.feature.training.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.ridecomp.core.repository.SegmentEffortView
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.training.R
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.shortDate
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList

/** Time of each pass in ride order with a dashed line at the [record] (T35.2); from two passes on. */
@Composable
internal fun SegmentTrendCard(
    trend: ImmutableList<SegmentEffortView>,
    record: SegmentEffortView,
    formatter: UnitFormatter,
    nowMs: Long,
) {
    if (trend.size < 2) return
    val colors = RideCompTheme.colors
    val recordTime = formatter.duration(record.effort.match.elapsedS.toMs())
    val summary = pluralStringResource(R.plurals.segment_trend_summary, trend.size, trend.size, recordTime)
    RideCompCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
        ) {
            Text(
                text = stringResource(R.string.segment_trend),
                style = RideCompTheme.typography.cardTitle,
                color = colors.textPrimary,
            )
            Text(
                text = stringResource(R.string.segment_trend_hint),
                style = RideCompTheme.typography.caption,
                color = colors.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
        TrendLine(trend, summary)
        Row(horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
            listOf(
                shortDate(trend.first().startedAtMs, nowMs) to TextAlign.Start,
                stringResource(R.string.segment_trend_record, recordTime) to TextAlign.Center,
                shortDate(trend.last().startedAtMs, nowMs) to TextAlign.End,
            ).forEach { (label, align) ->
                Text(
                    text = label,
                    style = RideCompTheme.typography.caption,
                    color = colors.textSecondary,
                    textAlign = align,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TrendLine(trend: ImmutableList<SegmentEffortView>, summary: String) {
    val colors = RideCompTheme.colors
    val times = remember(trend) { trend.map { it.effort.match.elapsedS } }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(RideCompDimens.chartHeight)
            .semantics { contentDescription = summary },
    ) {
        // Room for the record's dot at the edges.
        val inset = RideCompDimens.markerDotRadius.toPx()
        val fastest = times.min()
        // The same time every ride still needs a range.
        val range = (times.max() - fastest).takeIf { it > 0 } ?: 1.0
        val points = times.mapIndexed { index, time ->
            Offset(
                x = inset + (size.width - 2 * inset) * index / times.lastIndex,
                y = size.height - inset - ((time - fastest) / range * (size.height - 2 * inset)).toFloat(),
            )
        }
        val stroke = RideCompDimens.chartStroke.toPx()
        val recordPoint = points[times.indexOf(fastest)]
        drawLine(
            color = colors.textSecondary,
            start = Offset(0f, recordPoint.y),
            end = Offset(size.width, recordPoint.y),
            strokeWidth = stroke / 2,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke * DASH, stroke * DASH)),
        )
        val path = Path().apply {
            points.forEachIndexed { index, point ->
                if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
        }
        drawPath(path, color = colors.accent, style = Stroke(width = stroke))
        if (points.size <= MAX_DOTS) points.forEach { drawCircle(colors.accent, radius = stroke * DOT, center = it) }
        drawCircle(colors.surface, radius = inset, center = recordPoint)
        drawCircle(colors.accent, radius = inset - stroke / 2, center = recordPoint)
    }
}

/** With more passes the small dots would run together; the record keeps its dot. */
private const val MAX_DOTS = 30

/** Dash length and dot radius in line widths. */
private const val DASH = 2f
private const val DOT = 1.5f
