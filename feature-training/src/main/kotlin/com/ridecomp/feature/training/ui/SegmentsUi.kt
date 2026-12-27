package com.ridecomp.feature.training.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.config.Units
import com.ridecomp.core.engine.segments.SegmentError
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.training.R
import com.ridecomp.feature.training.viewmodel.SegmentDraft
import com.ridecomp.feature.training.viewmodel.SegmentEditorEffect
import com.ridecomp.feature.training.viewmodel.SegmentEditorViewModel
import com.ridecomp.feature.training.viewmodel.SegmentsUiState
import com.ridecomp.feature.training.viewmodel.SegmentsViewModel
import com.ridecomp.ui.component.EmptyState
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.udf.ObserveEffects
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** Segments tab of History (T4.2): the rider's segments with their records, or how to make one. */
@Composable
fun SegmentsRoute(
    onOpenSegment: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SegmentsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SegmentsContent(state, onOpenSegment, modifier)
}

@Composable
fun SegmentsContent(state: SegmentsUiState, onOpenSegment: (Long) -> Unit, modifier: Modifier = Modifier) {
    if (state.isLoaded && state.segments.isEmpty()) {
        EmptyState(message = stringResource(R.string.segments_empty), modifier = modifier)
        return
    }
    val formatter = remember(state.unitSystem) { UnitFormatter(state.unitSystem) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = RideCompDimens.screenPaddingHorizontal,
            end = RideCompDimens.screenPaddingHorizontal,
            bottom = RideCompDimens.screenPaddingBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.cardGap),
    ) {
        items(state.segments, key = { it.segment.id }) { summary ->
            SegmentCard(
                summary = summary,
                formatter = formatter,
                nowMs = state.nowMs,
                shape = { SegmentShape(summary.segment.id) },
                onClick = { onOpenSegment(summary.segment.id) },
            )
        }
    }
}

/**
 * New segment from a ride (T4.2, D-68), or from a best effort's [windowMs] named "Sprint 20 Nov" after its
 * day (T11.8).
 */
@Composable
fun SegmentEditorRoute(
    activityId: Long,
    windowMs: LongRange?,
    onCreated: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft = windowMs?.let { SegmentDraft(it, sprintName(it.first)) }
    val viewModel: SegmentEditorViewModel = koinViewModel(key = "segment-new-$activityId-${windowMs?.first}") {
        parametersOf(activityId, draft)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is SegmentEditorEffect.Created -> onCreated(effect.segmentId)
        }
    }
    SegmentEditorScreen(state, viewModel::onEvent, onBack, modifier)
}

/** "Sprint 20 Nov": the day the effort was ridden, in the phone's language and time zone. */
@Composable
private fun sprintName(startedAtMs: Long): String {
    val locale: Locale = LocalConfiguration.current.locales[0]
    val day = remember(startedAtMs, locale) {
        Instant.ofEpochMilli(startedAtMs).atZone(ZoneId.systemDefault()).toLocalDate()
            .format(DateTimeFormatter.ofPattern(SPRINT_DAY_PATTERN, locale))
    }
    return stringResource(R.string.segment_sprint_name, day)
}

private const val SPRINT_DAY_PATTERN = "d MMM"

@StringRes
internal fun SegmentError.messageRes(): Int = when (this) {
    SegmentError.TOO_SHORT, SegmentError.TOO_LONG -> R.string.segment_error_length
    SegmentError.NO_POSITION -> R.string.segment_error_position
}

internal fun Double.toMs(): Long = (this * Units.MS_PER_SECOND).roundToLong()
