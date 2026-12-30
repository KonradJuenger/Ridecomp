package com.ridecomp.feature.routes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.ridecomp.core.config.Units
import com.ridecomp.core.engine.elevation.ProfileSection
import com.ridecomp.core.engine.elevation.RouteProfile
import com.ridecomp.core.engine.planner.LegChoice
import com.ridecomp.core.engine.planner.LegKind
import com.ridecomp.core.engine.planner.PlannerConfig
import com.ridecomp.core.engine.planner.RouteStyle
import com.ridecomp.core.engine.route.ClimbConfig
import com.ridecomp.core.model.UnitSystem
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.routes.R
import com.ridecomp.feature.routes.viewmodel.RoutePlannerUiEvent
import com.ridecomp.feature.routes.viewmodel.RoutePlannerUiState
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.ChartValue
import com.ridecomp.ui.component.ClimbChart
import com.ridecomp.ui.component.ClimbChartBracket
import com.ridecomp.ui.component.ClimbChartData
import com.ridecomp.ui.component.ClimbChartSection
import com.ridecomp.ui.component.RadioTab
import com.ridecomp.ui.component.RadioTabs
import com.ridecomp.ui.component.climbChartHeight
import com.ridecomp.ui.theme.RideCompColors
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.theme.WindowWidthClass
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.collections.immutable.toImmutableList

/** The place touched in the climb chart, in meters from the start. */
internal class ChartTouch(val distanceM: Double?, val onTouch: (Double?) -> Unit)

/** Distance, climb, time and hills of the whole route (T31.4). */
@Composable
internal fun SummaryPanel(
    state: RoutePlannerUiState,
    format: UnitFormatter,
    touch: ChartTouch,
    onEvent: (RoutePlannerUiEvent) -> Unit,
    onOpenOfflineMaps: () -> Unit,
) {
    if (state.choices.isNotEmpty()) RouteChoices(state, format, onEvent)
    RouteNumbers(state, format, touch, onOpenOfflineMaps)
    state.note?.let { note ->
        LegNoteCard(note, state.endOfLeg(note.leg)) { onEvent(RoutePlannerUiEvent.ShowLeg(note.leg)) }
    }
    // Three buttons do not fit at 320 dp.
    val isNarrow = RideCompTheme.widthClass == WindowWidthClass.COMPACT
    Row(horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm)) {
        UndoButton(state.canUndo, onEvent)
        if (!isNarrow) LoopButton(state, onEvent, Modifier.weight(1f))
        BigButton(
            text = stringResource(R.string.planner_save),
            onClick = { onEvent(RoutePlannerUiEvent.OpenSave) },
            isEnabled = state.points.size > 1 && !state.isTooLong,
            size = BigButtonSize.TERTIARY,
            modifier = Modifier.weight(1f),
        )
    }
    if (isNarrow) LoopButton(state, onEvent, Modifier)
    if (state.straight?.kind == LegKind.NO_MAP) {
        BigButton(
            text = stringResource(R.string.planner_download),
            onClick = onOpenOfflineMaps,
            style = BigButtonStyle.TEXT,
        )
    }
}

/** Other ways between the same points (T41.4). */
@Composable
private fun RouteChoices(state: RoutePlannerUiState, format: UnitFormatter, onEvent: (RoutePlannerUiEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingXs)) {
        Text(
            text = stringResource(R.string.planner_styles),
            style = RideCompTheme.typography.navLabel,
            color = RideCompTheme.colors.textSecondary,
            modifier = Modifier.semantics { heading() },
        )
        RadioTabs(
            tabs = state.choices.map { choice ->
                val isChosen = choice.style == state.style
                val distanceM = if (isChosen) state.distanceM else choice.distanceM
                RadioTab(
                    title = stringResource(choice.style.nameRes),
                    value = distanceM?.let { "${format.distance(it)} ${format.distanceUnit}" } ?: SEARCHING,
                )
            }.toImmutableList(),
            selectedIndex = state.choices.indexOfFirst { it.style == state.style },
            onSelect = { onEvent(RoutePlannerUiEvent.ChooseStyle(state.choices[it].style)) },
        )
    }
}

internal val RouteStyle.nameRes: Int
    get() = when (this) {
        RouteStyle.BALANCED -> R.string.planner_style_balanced
        RouteStyle.SHORTEST -> R.string.planner_style_shortest
        RouteStyle.GENTLE -> R.string.planner_style_gentle
        RouteStyle.MAIN_ROADS -> R.string.planner_style_main_roads
        RouteStyle.SMALL_ROADS -> R.string.planner_style_small_roads
    }

@Composable
private fun LoopButton(state: RoutePlannerUiState, onEvent: (RoutePlannerUiEvent) -> Unit, modifier: Modifier) {
    BigButton(
        text = stringResource(if (state.isLoop) R.string.planner_open_loop else R.string.planner_close_loop),
        onClick = { onEvent(RoutePlannerUiEvent.ToggleLoop) },
        isEnabled = state.points.size > 1,
        style = BigButtonStyle.SECONDARY,
        size = BigButtonSize.TERTIARY,
        modifier = modifier,
    )
}

/** Numbers and chart, also on the save page. */
@Composable
internal fun RouteNumbers(
    state: RoutePlannerUiState,
    format: UnitFormatter,
    touch: ChartTouch,
    onOpenOfflineMaps: () -> Unit,
) {
    val profile = state.profile?.takeIf { state.points.size > 1 }
    val sections = remember(profile) { profile?.sections(MAX_SECTIONS).orEmpty() }
    val touchedM = touch.distanceM
    if (profile != null && touchedM != null) {
        TouchedStats(profile, sections, touchedM, format)
    } else {
        RouteStats(state, format)
    }
    Column(
        modifier = Modifier.heightIn(min = climbChartHeight()),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm, Alignment.CenterVertically),
    ) {
        when {
            state.points.size < 2 -> PanelText(stringResource(R.string.planner_chart_empty))
            profile == null -> PanelText(stringResource(R.string.planner_chart_loading))
            profile.ascentM == null -> NoHeights(state, onOpenOfflineMaps)
            else -> Hills(state, profile, sections, format, touch)
        }
    }
}

private class RouteNumber(val value: String, val unit: String, val label: String)

/** Distance, climb and time. */
@Composable
private fun RoutePlannerUiState.numbers(format: UnitFormatter): List<RouteNumber> {
    val shown = profile?.takeIf { points.size > 1 }
    val minutes = minutes()
    val isLong = minutes != null && minutes >= MINUTES_PER_HOUR
    return listOf(
        RouteNumber(
            value = distanceM?.let(format::distance) ?: SEARCHING,
            unit = format.distanceUnit,
            label = stringResource(R.string.planner_distance),
        ),
        RouteNumber(
            value = if (isMeasuring && points.size > 1) SEARCHING else format.elevation(shown?.ascentM),
            unit = format.elevationUnit,
            label = stringResource(
                if (shown?.isPartial == true) R.string.planner_ascent_partial else R.string.planner_ascent,
            ),
        ),
        RouteNumber(
            value = when {
                minutes == null -> SEARCHING
                isLong -> String.format(Locale.ROOT, "%d:%02d", minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
                else -> "$minutes"
            },
            unit = stringResource(if (isLong) R.string.planner_hours else R.string.planner_minutes),
            label = stringResource(R.string.planner_time),
        ),
    )
}

private fun RoutePlannerUiState.minutes(): Long? {
    val speedMps = usualSpeedMps ?: return null
    return distanceM?.let {
        val seconds = (it - walkedM) / speedMps + walkedM / PlannerConfig.WALK_SPEED_MPS
        (seconds / Units.SECONDS_PER_MINUTE).roundToLong()
    }
}

@Composable
private fun RouteStats(state: RoutePlannerUiState, format: UnitFormatter) {
    StatRow { state.numbers(format).forEach { Stat(it.value, it.unit, it.label, Modifier.weight(1f)) } }
}

/** All that is left of the panel while it is small (T41.8): the numbers on one line. */
@Composable
internal fun SmallSummary(state: RoutePlannerUiState, onOpen: () -> Unit) {
    val format = remember(state.unitSystem) { UnitFormatter(state.unitSystem) }
    val colors = RideCompTheme.colors
    // A large font takes a second line.
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.planner_sheet_open), onClick = onOpen)
            .padding(RideCompDimens.spacingM),
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingM),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        state.numbers(format).forEach { number ->
            Text(
                text = number.text(),
                style = RideCompTheme.typography.title,
                color = colors.textPrimary,
                modifier = Modifier.semantics {
                    contentDescription = "${number.label} ${number.value} ${number.unit}"
                },
            )
        }
        if (state.note?.choice == LegChoice.ROADS) {
            Text(
                text = stringResource(R.string.planner_choice_round),
                style = RideCompTheme.typography.bodyStrong,
                color = colors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .wrapContentWidth(Alignment.End)
                    .clip(RoundedCornerShape(RideCompDimens.cornerRadiusSmall))
                    .background(colors.surfaceRaised)
                    .padding(horizontal = RideCompDimens.spacingSm, vertical = RideCompDimens.spacingXs),
            )
        }
    }
}

@Composable
private fun RouteNumber.text(): AnnotatedString {
    val unitStyle = SpanStyle(
        fontSize = RideCompTheme.typography.caption.fontSize,
        color = RideCompTheme.colors.textSecondary,
    )
    return buildAnnotatedString {
        append(value)
        withStyle(unitStyle) { append(" $unit") }
    }
}

@Composable
private fun TouchedStats(
    profile: RouteProfile,
    sections: List<ProfileSection>,
    distanceM: Double,
    format: UnitFormatter,
) {
    StatRow {
        Stat(
            format.distance(distanceM),
            format.distanceUnit,
            stringResource(R.string.planner_touched_distance),
            Modifier.weight(1f),
        )
        Stat(
            format.elevation(profile.at(distanceM)?.elevationM),
            format.elevationUnit,
            stringResource(R.string.planner_touched_height),
            Modifier.weight(1f),
        )
        Stat(
            format.grade(sections.lastOrNull { it.startM <= distanceM }?.gradePercent),
            UnitFormatter.PERCENT_SIGN,
            stringResource(R.string.planner_touched_grade),
            Modifier.weight(1f),
        )
    }
}

/** From this font size on. */
private const val LARGE_FONT = 1.5f
private const val TIGHT_COLUMNS = 2

@Composable
private fun StatRow(content: @Composable FlowRowScope.() -> Unit) {
    // At 320 dp with a large font a third of the width breaks words: the last one goes below.
    val isTight = RideCompTheme.widthClass == WindowWidthClass.COMPACT && LocalDensity.current.fontScale >= LARGE_FONT
    FlowRow(
        maxItemsInEachRow = if (isTight) TIGHT_COLUMNS else Int.MAX_VALUE,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
        content = content,
    )
}

@Composable
private fun Stat(value: String, unit: String, label: String, modifier: Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = RouteNumber(value, unit, label).text(),
            style = RideCompTheme.typography.statValue,
            color = RideCompTheme.colors.textPrimary,
        )
        Text(text = label, style = RideCompTheme.typography.caption, color = RideCompTheme.colors.textSecondary)
    }
}

/** No climb data here; without a map the button for the map leads to the same page. */
@Composable
private fun NoHeights(state: RoutePlannerUiState, onOpenOfflineMaps: () -> Unit) {
    PanelText(stringResource(R.string.planner_chart_no_data))
    if (state.straight?.kind != LegKind.NO_MAP) {
        BigButton(
            text = stringResource(R.string.planner_chart_download),
            onClick = onOpenOfflineMaps,
            style = BigButtonStyle.SECONDARY,
            size = BigButtonSize.TERTIARY,
            iconRes = com.ridecomp.ui.R.drawable.ic_download,
        )
    }
}

@Composable
private fun Hills(
    state: RoutePlannerUiState,
    profile: RouteProfile,
    sections: List<ProfileSection>,
    format: UnitFormatter,
    touch: ChartTouch,
) {
    val colors = RideCompTheme.colors
    val units = ChartUnits(state.unitSystem)
    val climbLabel = profile.climbs.maxByOrNull { it.gainM }?.let {
        stringResource(
            R.string.planner_climb,
            format.elevation(it.gainM),
            format.elevationUnit,
            format.grade(it.avgGradePercent),
        )
    }
    val data = remember(profile, state.distancesM, climbLabel, colors, state.unitSystem) {
        profile.toChart(sections, state.distancesM.filterNotNull(), climbLabel, colors, units)
    }
    ClimbChart(
        data = data,
        description = listOfNotNull(stringResource(R.string.planner_chart), climbLabel).joinToString(". "),
        touched = touch.distanceM?.let(units::distance),
        onTouch = { touch.onTouch(it?.times(units.distanceM)) },
    )
    Legend(colors)
}

@Composable
private fun Legend(colors: RideCompColors) {
    val (easy, moderate, hard) = ClimbConfig.GRADE_BANDS_PERCENT.map { it.toInt() }
    val flat = FLAT_PERCENT.toInt()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
    ) {
        LegendItem(colors.gradeColor(0.0), stringResource(R.string.planner_grade_flat))
        LegendItem(colors.gradeBands[0], "$flat–$easy%")
        LegendItem(colors.gradeBands[1], "$easy–$moderate%")
        LegendItem(colors.gradeBands[2], "$moderate–$hard%")
        LegendItem(colors.gradeBands[STEEP_BAND], ">$hard%")
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingXs),
    ) {
        Box(
            Modifier.size(
                RideCompDimens.spacingSm,
            ).clip(RoundedCornerShape(RideCompDimens.chartBarRadius)).background(color),
        )
        Text(text = text, style = RideCompTheme.typography.navLabel, color = RideCompTheme.colors.textSecondary)
    }
}

/** From meters to what the axes show. */
private class ChartUnits(system: UnitSystem) {
    private val isMetric = system == UnitSystem.METRIC
    val distanceM: Double = if (isMetric) Units.METERS_PER_KM else Units.METERS_PER_MILE
    private val heightM = if (isMetric) 1.0 else Units.METERS_PER_FOOT
    val label: String = if (isMetric) UnitFormatter.KM else UnitFormatter.MI

    fun distance(meters: Double): Double = meters / distanceM

    fun height(meters: Double): Double = meters / heightM
}

private fun RouteProfile.toChart(
    sections: List<ProfileSection>,
    stopsM: List<Double>,
    climbLabel: String?,
    colors: RideCompColors,
    units: ChartUnits,
): ClimbChartData {
    val every = points.size / MAX_CHART_POINTS + 1
    val biggest = climbs.maxByOrNull { it.gainM }
    return ClimbChartData(
        heights = points.filterIndexed { i, _ -> i % every == 0 || i == points.lastIndex }
            .map { ChartValue(units.distance(it.cumDistanceM), it.elevationM?.let(units::height)) }
            .toImmutableList(),
        sections = sections.mapNotNull { section ->
            section.gradePercent?.let {
                ClimbChartSection(units.distance(section.startM), units.distance(section.endM), colors.gradeColor(it))
            }
        }.toImmutableList(),
        brackets = climbs.map {
            ClimbChartBracket(
                units.distance(it.startDistanceM),
                units.distance(it.endDistanceM),
                climbLabel.takeIf { _ -> it == biggest },
            )
        }.toImmutableList(),
        stops = stopsM.map(units::distance).toImmutableList(),
        xUnit = units.label,
        minSpan = units.height(MIN_SPAN_M),
    )
}

/** Grey for flat and down, then the bands of the climb page; the two steepest are one here. */
private fun RideCompColors.gradeColor(gradePercent: Double): Color {
    val band = ClimbConfig.GRADE_BANDS_PERCENT.indexOfFirst { gradePercent < it }
    return when {
        gradePercent < FLAT_PERCENT -> indicatorInactive
        band < 0 -> gradeBands[STEEP_BAND]
        else -> gradeBands[band]
    }
}

private const val FLAT_PERCENT = 1.0
private const val STEEP_BAND = 3
private const val MAX_SECTIONS = 40
private const val MAX_CHART_POINTS = 300

/** Case 27: a flat road must not look like a mountain. */
private const val MIN_SPAN_M = 20.0
private const val MINUTES_PER_HOUR = 60
private const val SEARCHING = "…"
