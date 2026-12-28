package com.ridecomp.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import com.ridecomp.ui.R
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.util.isLandscape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

/** Picks a time of day on two wheels, minutes in steps of five (T36.9). */
@Composable
fun TimePickerSheet(
    title: String,
    subtitle: String,
    initialHour: Int,
    initialMinute: Int,
    confirmLabel: String,
    onPick: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val minutes = remember(initialMinute) { minuteChoices(initialMinute).toImmutableList() }
    val hourState = rememberLazyListState(HOURS.indexOf(initialHour).coerceAtLeast(0))
    val minuteState = rememberLazyListState(minutes.indexOf(initialMinute).coerceAtLeast(0))
    RideCompDialog(
        title = title,
        subtitle = subtitle,
        confirmLabel = confirmLabel,
        onConfirm = { onPick(HOURS[hourState.centeredIndex()], minutes[minuteState.centeredIndex()]) },
        onDismiss = onDismiss,
        dismissLabel = stringResource(R.string.sheet_cancel),
    ) {
        TimeWheels(minutes, hourState, minuteState)
    }
}

@Composable
private fun TimeWheels(minutes: ImmutableList<Int>, hourState: LazyListState, minuteState: LazyListState) {
    val colors = RideCompTheme.colors
    val shape = RoundedCornerShape(RideCompDimens.cornerRadiusSmall)
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(RideCompDimens.touchTargetMin)
                .background(colors.accentTint, shape)
                .border(RideCompDimens.borderSelected, colors.accent, shape),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Wheel(HOURS, hourState, stringResource(R.string.time_picker_hour), Modifier.weight(1f))
            Text(text = ":", style = RideCompTheme.typography.screenTitle, color = colors.textPrimary)
            Wheel(minutes, minuteState, stringResource(R.string.time_picker_minute), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Wheel(values: ImmutableList<Int>, state: LazyListState, label: String, modifier: Modifier) {
    val colors = RideCompTheme.colors
    val scope = rememberCoroutineScope()
    val selected by remember(state) { derivedStateOf { state.centeredIndex() } }
    // A phone on its side has room for one neighbour on each side only.
    val neighbours = if (isLandscape()) 1 else 2
    LazyColumn(
        modifier = modifier
            .height(RideCompDimens.touchTargetMin * (2 * neighbours + 1))
            .nestedScroll(KeepScrollInWheel)
            .selectableGroup()
            .semantics { contentDescription = label },
        state = state,
        contentPadding = PaddingValues(vertical = RideCompDimens.touchTargetMin * neighbours),
        flingBehavior = rememberSnapFlingBehavior(state),
    ) {
        itemsIndexed(values, key = { _, value -> value }) { index, value ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RideCompDimens.touchTargetMin)
                    .selectable(isSelected, role = Role.RadioButton) {
                        scope.launch { state.animateScrollToItem(index) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = value.toString().padStart(TIME_DIGITS, '0'),
                    style = RideCompTheme.typography.run { if (isSelected) screenTitle else cardTitle },
                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                )
            }
        }
    }
}

/** The item in the middle: the wheel rests with a whole row at its top padding, or is on its way to one. */
private fun LazyListState.centeredIndex(): Int {
    val rowPx = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return firstVisibleItemIndex
    val isPastHalf = firstVisibleItemScrollOffset > rowPx / 2
    return (firstVisibleItemIndex + if (isPastHalf) 1 else 0).coerceAtMost(layoutInfo.totalItemsCount - 1)
}

/** Takes what the wheel leaves at its ends: without this, pulling past 00 closes the sheet. */
private object KeepScrollInWheel : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/** Every five minutes, and [current] too: a time set before must not change by opening the sheet. */
internal fun minuteChoices(current: Int): List<Int> =
    ((0 until MINUTES_PER_HOUR step MINUTE_STEP) + current).distinct().sorted()

private const val HOURS_PER_DAY = 24
private val HOURS = (0 until HOURS_PER_DAY).toImmutableList()
private const val MINUTES_PER_HOUR = 60
private const val MINUTE_STEP = 5
private const val TIME_DIGITS = 2

@ThemePreviews
@Composable
private fun TimeWheelsPreview() {
    RideCompPreview {
        TimeWheels(minuteChoices(0).toImmutableList(), rememberLazyListState(7), rememberLazyListState())
    }
}
