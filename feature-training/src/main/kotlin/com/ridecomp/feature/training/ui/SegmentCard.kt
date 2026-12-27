package com.ridecomp.feature.training.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.segments.Segment
import com.ridecomp.core.engine.segments.SegmentPoint
import com.ridecomp.core.engine.segments.SegmentSource
import com.ridecomp.core.model.UnitSystem
import com.ridecomp.core.repository.SegmentSummary
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.training.R
import com.ridecomp.feature.training.viewmodel.SegmentShapeViewModel
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.TrackSketch
import com.ridecomp.ui.component.relativeDay
import com.ridecomp.ui.map.MapPoint
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** One segment of the list (T35.1): its line, numbers and record, and below them the last pass against it. */
@Composable
internal fun SegmentCard(
    summary: SegmentSummary,
    formatter: UnitFormatter,
    nowMs: Long,
    shape: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    RideCompCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
        ) {
            shape()
            SegmentFacts(summary, formatter, modifier = Modifier.weight(1f))
            summary.bestElapsedS?.let { SegmentRecord(formatter.duration(it.toMs())) }
        }
        LastPass(summary, formatter, nowMs)
    }
}

@Composable
private fun SegmentFacts(summary: SegmentSummary, formatter: UnitFormatter, modifier: Modifier = Modifier) {
    val segment = summary.segment
    val colors = RideCompTheme.colors
    Column(modifier = modifier) {
        Text(
            text = segment.name,
            style = RideCompTheme.typography.cardTitle,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(
                R.string.segment_facts,
                "${formatter.distance(segment.lengthM)} ${formatter.distanceUnit}",
                formatter.grade(segment.avgGradePercent),
            ),
            style = RideCompTheme.typography.caption,
            color = colors.textSecondary,
        )
        Text(
            text = if (summary.effortCount == 0) {
                stringResource(R.string.segment_never_ridden)
            } else {
                stringResource(R.string.segment_ridden_times, summary.effortCount)
            },
            style = RideCompTheme.typography.caption,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun SegmentRecord(time: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = stringResource(R.string.segment_record_short).uppercase(),
            style = RideCompTheme.typography.dataLabel,
            color = RideCompTheme.colors.accent,
        )
        Text(
            text = time,
            style = RideCompTheme.typography.statValue,
            color = RideCompTheme.colors.textPrimary,
            maxLines = 1,
        )
    }
}

/** The last pass under a divider; nothing for a segment never ridden. */
@Composable
private fun LastPass(summary: SegmentSummary, formatter: UnitFormatter, nowMs: Long) {
    val lastElapsedS = summary.lastElapsedS ?: return
    val riddenAtMs = summary.lastRiddenAtMs ?: return
    HorizontalDivider(thickness = RideCompDimens.dividerThickness, color = RideCompTheme.colors.divider)
    LastPassRow(
        day = relativeDay(riddenAtMs, nowMs),
        time = formatter.duration(lastElapsedS.toMs()),
        gap = summary.lastGapMs?.let { formatter.signedDuration(it) },
        isNewRecord = summary.isNewRecord,
    )
}

/** "Terakhir · Kemarin    8:55  +0:13", or "Rekor baru" in place of the gap; no gap for a first pass. */
@Composable
internal fun LastPassRow(day: String, time: String, gap: String?, isNewRecord: Boolean) {
    val colors = RideCompTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
    ) {
        Text(
            text = stringResource(R.string.segment_last, day),
            style = RideCompTheme.typography.caption,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(text = time, style = RideCompTheme.typography.caption, color = colors.textPrimary)
        if (gap != null) {
            Text(
                text = if (isNewRecord) stringResource(R.string.segment_new_record) else gap,
                style = RideCompTheme.typography.caption,
                color = if (isNewRecord) colors.ok else colors.textSecondary,
            )
        }
    }
}

/** Read only for cards on the screen; an empty box of the same size meanwhile. */
@Composable
internal fun SegmentShape(segmentId: Long) {
    val viewModel: SegmentShapeViewModel = koinViewModel(key = "segmentShape$segmentId") { parametersOf(segmentId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SegmentSketch(state.points)
}

@Composable
private fun SegmentSketch(points: ImmutableList<MapPoint>) {
    TrackSketch(
        points = points,
        description = "",
        modifier = Modifier.size(RideCompDimens.touchTargetMin),
        lineColor = RideCompTheme.colors.accent,
        contentPadding = RideCompDimens.spacingS,
        backgroundColor = RideCompTheme.colors.surfaceRaised,
    )
}

@ThemePreviews
@Composable
private fun SegmentCardPreview() {
    val line = listOf(0.0 to 0.0, 1.0 to 1.0, 2.0 to 0.6, 3.0 to 2.0)
    val segment = Segment(
        id = 1,
        name = "Tanjakan Dago",
        lengthM = 2_100.0,
        gainM = 130.0,
        avgGradePercent = 6.2,
        points = line.map { (lat, lon) -> SegmentPoint(lat, lon, 0.0) },
        bounds = MapBounds(0.0, 0.0, 2.0, 3.0),
        source = SegmentSource.ACTIVITY,
        createdAtMs = 0,
    )
    val sketch = line.map { (lat, lon) -> MapPoint(lat, lon) }.toImmutableList()
    RideCompPreview {
        Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.cardGap)) {
            listOf(
                SegmentSummary(segment, 522.0, 12, lastElapsedS = 535.0, lastRiddenAtMs = 0),
                SegmentSummary(segment, 118.0, 7, lastElapsedS = 118.0, lastRiddenAtMs = 0, isLastPr = true),
                SegmentSummary(segment, null, 0),
            ).forEach { summary ->
                SegmentCard(
                    summary = summary,
                    formatter = UnitFormatter(UnitSystem.METRIC),
                    nowMs = 0,
                    shape = { SegmentSketch(sketch) },
                    onClick = {},
                )
            }
        }
    }
}
