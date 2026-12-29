package com.ridecomp.feature.routes.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.ridecomp.feature.routes.R
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlin.math.roundToInt

/** How far the panel over the map is pulled down (T41.8). The map's buttons follow [heightPx]. */
@Stable
internal class SheetPull(isSmall: Boolean) {
    /** 0 = open, 1 = small. */
    var part by mutableFloatStateOf(target(isSmall))
        private set

    /** By a finger. */
    var isHeld by mutableStateOf(false)
        private set

    /** Counted, so a touch that begins and ends within one frame is noticed too. */
    var releases by mutableIntStateOf(0)
        private set
    private var openPx by mutableIntStateOf(0)
    private var smallPx by mutableIntStateOf(0)

    val heightPx: Int get() = openPx - (range * part).roundToInt()
    private val range: Int get() = (openPx - smallPx).coerceAtLeast(0)

    fun measured(openPx: Int, smallPx: Int) {
        this.openPx = openPx
        this.smallPx = smallPx
    }

    /** Down is positive. Returns how much of [px] moved the panel. */
    fun pull(px: Float): Float {
        isHeld = true
        val before = part
        if (range > 0) part = (part + px / range).coerceIn(0f, 1f)
        return (part - before) * range
    }

    fun release() {
        isHeld = false
        releases++
    }

    suspend fun settle(isSmall: Boolean) = animate(part, target(isSmall)) { value, _ -> part = value }

    private fun target(isSmall: Boolean) = if (isSmall) 1f else 0f
}

/** Whether the panel ends up small when the finger lets go at [part] with [velocity] (down is positive). */
internal fun isSmallAfter(part: Float, velocity: Float, minFling: Float, wasSmall: Boolean): Boolean = when {
    velocity > minFling -> true
    velocity < -minFling -> false
    wasSmall -> part > 1 - MOVED_PART
    else -> part > MOVED_PART
}

/** The panel under the text that scrolls: up first opens it, down moves it once the text is at its top. */
private class SheetScroll(private val pull: SheetPull, private val onRelease: (Float) -> Unit) :
    NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput &&
            available.y < 0 &&
            pull.part > 0
        ) {
            moved(available)
        } else {
            Offset.Zero
        }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y > 0) moved(available) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!pull.isHeld) return Velocity.Zero
        onRelease(available.y)
        return available
    }

    private fun moved(by: Offset) = Offset(0f, pull.pull(by.y))
}

/**
 * The panel over the lower part of the map: [open], or only [small]. The rider drags it or taps the handle; [onSmall]
 * tells what they want. One [pull] for the panel and for what lies above it.
 */
@Composable
internal fun PlannerSheet(
    isSmall: Boolean,
    pull: SheetPull,
    onSmall: (Boolean) -> Unit,
    small: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    /** False while there is nothing to make small, e.g. a question the rider must answer. */
    canShrink: Boolean = true,
    open: @Composable () -> Unit,
) {
    val minFling = with(LocalDensity.current) { MIN_FLING.toPx() }
    val release by rememberUpdatedState { velocity: Float ->
        onSmall(isSmallAfter(pull.part, velocity, minFling, isSmall))
        pull.release()
    }
    LaunchedEffect(isSmall, pull.isHeld, pull.releases) { if (!pull.isHeld) pull.settle(isSmall) }
    val scroll = remember(pull) { SheetScroll(pull) { release(it) } }
    val gestures = Modifier
        .nestedScroll(scroll)
        .draggable(
            state = rememberDraggableState { pull.pull(it) },
            orientation = Orientation.Vertical,
            onDragStopped = { release(it) },
        )
    Layout(
        contents = listOf(open, small, { SheetHandle(isSmall) { onSmall(!isSmall) } }),
        modifier = modifier
            .clip(RoundedCornerShape(topStart = CORNER, topEnd = CORNER))
            .background(RideCompTheme.colors.bg)
            .then(if (canShrink) gestures else Modifier),
    ) { (opens, smalls, handles), constraints ->
        // The handle lies over the empty edge of what is below it.
        val top = if (canShrink) HANDLE_SPACE.roundToPx() else 0
        val loose = constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight - top)
        val openPart = opens.map { it.measure(loose) }
        val smallPart = smalls.map { it.measure(loose) }
        val handle = handles.map { it.measure(loose) }
        pull.measured(top + openPart.maxOf { it.height }, top + smallPart.maxOf { it.height })
        // Not under a finger: what is taken away there never hears that the finger lets go.
        val isSmallShown = canShrink && pull.part == 1f && !pull.isHeld
        layout(constraints.maxWidth, if (canShrink) pull.heightPx else openPart.maxOf { it.height }) {
            (if (isSmallShown) smallPart else openPart).forEach { it.place(0, top) }
            if (canShrink) handle.forEach { it.place(0, 0) }
        }
    }
}

@Composable
private fun SheetHandle(isSmall: Boolean, onClick: () -> Unit) {
    val label = stringResource(if (isSmall) R.string.planner_sheet_open else R.string.planner_sheet_shrink)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HANDLE_SPACE + RideCompDimens.spacingM)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(HANDLE_SIZE).clip(CircleShape).background(RideCompTheme.colors.textTertiary))
    }
}

private val CORNER = RideCompDimens.cornerRadiusHero
private val HANDLE_SPACE = RideCompDimens.spacingL
private val HANDLE_SIZE = DpSize(44.dp, 5.dp)

/** Per second. */
private val MIN_FLING = 300.dp

/** A slow drag counts from here. */
private const val MOVED_PART = 0.3f
