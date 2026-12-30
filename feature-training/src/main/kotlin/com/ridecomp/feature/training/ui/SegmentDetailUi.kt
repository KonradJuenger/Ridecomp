package com.ridecomp.feature.training.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.segments.Segment
import com.ridecomp.core.engine.segments.SegmentMatch
import com.ridecomp.core.engine.segments.SegmentPoint
import com.ridecomp.core.engine.segments.SegmentSource
import com.ridecomp.core.repository.SegmentEffort
import com.ridecomp.core.repository.SegmentEffortView
import com.ridecomp.core.repository.segmentGapMs
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.training.R
import com.ridecomp.feature.training.viewmodel.SegmentDetailEffect
import com.ridecomp.feature.training.viewmodel.SegmentDetailUiEvent
import com.ridecomp.feature.training.viewmodel.SegmentDetailUiState
import com.ridecomp.feature.training.viewmodel.SegmentDetailViewModel
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.ConfirmDialog
import com.ridecomp.ui.component.EmptyState
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.MenuAction
import com.ridecomp.ui.component.OverflowMenu
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.StatGrid
import com.ridecomp.ui.component.StatItem
import com.ridecomp.ui.component.TrackSketch
import com.ridecomp.ui.component.shortDate
import com.ridecomp.ui.map.MapPoint
import com.ridecomp.ui.map.RouteMap
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.udf.ObserveEffects
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** Segment detail (T4.2, T35.2): the line, record, numbers, trend over time, fastest efforts. */
@Composable
fun SegmentDetailRoute(
    segmentId: Long,
    onBack: () -> Unit,
    onOpenActivity: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SegmentDetailViewModel = koinViewModel(key = "segment-$segmentId") { parametersOf(segmentId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SegmentDetailEffect.Deleted -> onBack()
        }
    }
    SegmentDetailScreen(state, viewModel::onEvent, onBack, onOpenActivity, modifier)
}

@Composable
fun SegmentDetailScreen(
    state: SegmentDetailUiState,
    onEvent: (SegmentDetailUiEvent) -> Unit,
    onBack: () -> Unit,
    onOpenActivity: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val segment = state.segment
    ScreenScaffold(
        modifier = modifier,
        title = segment?.name ?: stringResource(R.string.segment_title),
        onBack = onBack,
        backLabel = stringResource(R.string.segment_back),
        action = segment?.let { { DetailMenu(onDelete = { onEvent(SegmentDetailUiEvent.AskDelete) }) } },
    ) {
        if (segment == null) {
            if (state.isLoaded) EmptyState(message = stringResource(R.string.segment_missing))
            return@ScreenScaffold
        }
        SegmentDetailContent(state, segment, onOpenActivity)
    }
    if (state.isDeleteAsked && segment != null) {
        ConfirmDialog(
            title = stringResource(R.string.segment_delete_title, segment.name),
            message = stringResource(R.string.segment_delete_message),
            confirmLabel = stringResource(R.string.segment_delete),
            dismissLabel = stringResource(R.string.segment_cancel),
            onConfirm = { onEvent(SegmentDetailUiEvent.ConfirmDelete) },
            onDismiss = { onEvent(SegmentDetailUiEvent.DismissDelete) },
        )
    }
}

@Composable
private fun DetailMenu(onDelete: () -> Unit) {
    OverflowMenu(
        persistentListOf(
            MenuAction(
                stringResource(R.string.segment_delete),
                UiR.drawable.ic_trash,
                isDestructive = true,
                onClick = onDelete,
            ),
        ),
    )
}

@Composable
private fun SegmentDetailContent(state: SegmentDetailUiState, segment: Segment, onOpenActivity: (Long) -> Unit) {
    val formatter = remember(state.unitSystem) { UnitFormatter(state.unitSystem) }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(
                start = RideCompDimens.screenPaddingHorizontal,
                end = RideCompDimens.screenPaddingHorizontal,
                bottom = RideCompDimens.screenPaddingBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.blockGap),
    ) {
        SegmentLine(state)
        val best = state.efforts.firstOrNull()
        if (best != null) RecordCard(best, state, formatter)
        SegmentStats(segment, formatter)
        if (best == null) {
            Text(
                text = stringResource(R.string.segment_no_efforts),
                style = RideCompTheme.typography.body,
                color = RideCompTheme.colors.textSecondary,
            )
        } else {
            SegmentTrendCard(state.trend, best, formatter, state.nowMs)
            FastestEfforts(state, formatter, onOpenActivity)
        }
    }
}

/** On the street map when there is one, otherwise the line alone. */
@Composable
private fun SegmentLine(state: SegmentDetailUiState) {
    if (state.points.size < 2) return
    val description = stringResource(R.string.segment_map)
    if (state.hasMap) {
        RouteMap(
            isOnline = state.mapSource.isOnline,
            isCached = state.mapSource.isCached,
            regionPaths = state.mapRegions,
            route = state.points,
            marker = state.points.first(),
            position = state.points.last(),
            description = description,
            modifier = Modifier
                .fillMaxWidth()
                .height(RideCompDimens.routeMapHeight)
                .clip(RoundedCornerShape(RideCompDimens.cornerRadiusCard)),
        )
    } else {
        TrackSketch(
            points = state.points,
            description = description,
            lineColor = RideCompTheme.colors.accent,
            hasEndpoints = true,
        )
    }
}

@Composable
private fun SegmentStats(segment: Segment, formatter: UnitFormatter) {
    StatGrid(
        persistentListOf(
            StatItem(
                stringResource(R.string.segment_length),
                formatter.distance(segment.lengthM),
                unit = formatter.distanceUnit,
            ),
            StatItem(
                stringResource(R.string.segment_gain),
                formatter.elevation(segment.gainM),
                unit = formatter.elevationUnit,
            ),
            StatItem(
                stringResource(R.string.segment_grade),
                formatter.grade(segment.avgGradePercent),
                unit = PERCENT,
            ),
        ),
    )
}

/** The record, and under it the last pass against it. */
@Composable
private fun RecordCard(best: SegmentEffortView, state: SegmentDetailUiState, formatter: UnitFormatter) {
    val colors = RideCompTheme.colors
    val match = best.effort.match
    RideCompCard {
        Text(
            text = stringResource(R.string.segment_record).uppercase(),
            style = RideCompTheme.typography.dataLabel,
            color = colors.accent,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatter.duration(match.elapsedS.toMs()),
                style = RideCompTheme.typography.display,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = shortDate(best.startedAtMs, state.nowMs),
                    style = RideCompTheme.typography.caption,
                    color = colors.textSecondary,
                )
                Text(
                    text = "${formatter.speed(match.avgSpeedMps)} ${formatter.speedUnit}",
                    style = RideCompTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
        val last = state.lastEffort
        val gapMs = state.lastGapMs
        if (last != null && gapMs != null) {
            HorizontalDivider(thickness = RideCompDimens.dividerThickness, color = colors.divider)
            LastPassRow(
                day = shortDate(last.startedAtMs, state.nowMs),
                time = formatter.duration(last.effort.match.elapsedS.toMs()),
                gap = formatter.signedDuration(gapMs),
                isNewRecord = state.isNewRecord,
            )
        }
    }
}

@Composable
private fun FastestEfforts(state: SegmentDetailUiState, formatter: UnitFormatter, onOpenActivity: (Long) -> Unit) {
    val top = state.efforts.take(TOP_EFFORTS)
    val recordS = top.first().effort.match.elapsedS
    Column {
        SectionHeader(stringResource(R.string.segment_best_efforts), horizontalPadding = RideCompDimens.none)
        ListCard {
            top.forEachIndexed { index, view ->
                val match = view.effort.match
                val day = shortDate(view.startedAtMs, state.nowMs)
                ListCardRow(
                    title = formatter.duration(match.elapsedS.toMs()),
                    subtitle = stringResource(R.string.segment_effort_ride, view.activityName, day),
                    leading = { RankBadge(index + 1) },
                    trailing = {
                        EffortResult(
                            gap = formatter.signedDuration(segmentGapMs(match.elapsedS, recordS)).takeIf { index > 0 },
                            speed = "${formatter.speed(match.avgSpeedMps)} ${formatter.speedUnit}",
                        )
                    },
                    hasDivider = index < top.lastIndex,
                    onClick = { onOpenActivity(view.effort.activityId) },
                )
            }
        }
    }
}

/** "+0:07" over the speed; "Rekor" for the record itself ([gap] null). */
@Composable
private fun EffortResult(gap: String?, speed: String) {
    val colors = RideCompTheme.colors
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = gap ?: stringResource(R.string.segment_record_short),
            style = RideCompTheme.typography.bodyStrong,
            color = if (gap == null) colors.accent else colors.textPrimary,
        )
        Text(text = speed, style = RideCompTheme.typography.caption, color = colors.textSecondary)
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val colors = RideCompTheme.colors
    val isFirst = rank == 1
    Box(
        modifier = Modifier
            .sizeIn(minWidth = RideCompDimens.rankBadgeSize, minHeight = RideCompDimens.rankBadgeSize)
            .clip(CircleShape)
            .background(if (isFirst) colors.accent else colors.surfaceRaised),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rank.toString(),
            style = RideCompTheme.typography.chipCompact,
            color = if (isFirst) colors.onAccent else colors.textPrimary,
        )
    }
}

private const val TOP_EFFORTS = 5
private const val PERCENT = "%"

@ThemePreviews
@Composable
private fun SegmentDetailPreview() {
    val line = listOf(0.0 to 0.0, 1.0 to 1.0, 2.0 to 0.6, 3.0 to 2.0)
    val efforts = listOf(522.0, 529.0, 535.0).mapIndexed { index, elapsedS ->
        val match = SegmentMatch(0, 0, elapsedS, avgSpeedMps = 4.0, avgHeartRateBpm = null, avgPowerW = null)
        SegmentEffortView(SegmentEffort(1, index.toLong(), match, isPr = false), "Gowes Pagi", index.toLong())
    }
    RideCompPreview {
        SegmentDetailScreen(
            state = SegmentDetailUiState(
                segment = Segment(
                    id = 1,
                    name = "Tanjakan Dago",
                    lengthM = 2_100.0,
                    gainM = 130.0,
                    avgGradePercent = 6.2,
                    points = line.map { (lat, lon) -> SegmentPoint(lat, lon, 0.0) },
                    bounds = MapBounds(0.0, 0.0, 2.0, 3.0),
                    source = SegmentSource.ACTIVITY,
                    createdAtMs = 0,
                ),
                efforts = efforts.toImmutableList(),
                trend = efforts.toImmutableList(),
                points = line.map { (lat, lon) -> MapPoint(lat, lon) }.toImmutableList(),
                isLoaded = true,
            ),
            onEvent = {},
            onBack = {},
            onOpenActivity = {},
        )
    }
}
