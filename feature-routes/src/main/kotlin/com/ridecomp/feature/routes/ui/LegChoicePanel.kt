package com.ridecomp.feature.routes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.ridecomp.core.engine.planner.LegChoice
import com.ridecomp.core.engine.planner.LegNote
import com.ridecomp.core.engine.planner.LegOptions
import com.ridecomp.core.engine.planner.isAgainst
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.routes.R
import com.ridecomp.feature.routes.viewmodel.RoutePlannerUiEvent
import com.ridecomp.feature.routes.viewmodel.RoutePlannerUiState
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.CardTone
import com.ridecomp.ui.component.RadioCard
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme

/** The number of the point where leg [leg] ends. */
internal fun RoutePlannerUiState.endOfLeg(leg: Int): Int = (leg + 1) % points.size + 1

/** Why a leg goes round, or what to mind on the way the rider chose (T41.7). */
@Composable
internal fun LegNoteCard(note: LegNote, toNumber: Int, onChange: () -> Unit) {
    val colors = RideCompTheme.colors
    val isChosen = note.choice != LegChoice.ROADS
    RideCompCard(tone = if (isChosen) CardTone.WARNING else CardTone.NORMAL, onClick = onChange) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(note.titleRes(), note.leg + 1, toNumber),
                    style = RideCompTheme.typography.bodyStrong,
                    color = if (isChosen) colors.warnText else colors.textPrimary,
                )
                PanelText(stringResource(note.textRes()))
            }
            // The whole card can be tapped; this only says so.
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(RideCompDimens.cornerRadiusSmall))
                    .background(colors.surfaceRaised)
                    .heightIn(min = RideCompDimens.buttonHeightCompact)
                    .padding(horizontal = RideCompDimens.spacingM),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.planner_leg_change),
                    style = RideCompTheme.typography.bodyStrong,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

private fun LegNote.titleRes(): Int = when (choice) {
    LegChoice.ROADS -> R.string.planner_leg_round
    LegChoice.DIRECT -> R.string.planner_leg_direct
    LegChoice.STRAIGHT -> R.string.planner_leg_straight
}

private fun LegNote.textRes(): Int = when (choice) {
    LegChoice.ROADS -> when {
        isAgainst -> R.string.planner_round_one_way
        hasShorter -> R.string.planner_round_shorter
        else -> R.string.planner_round_no_road
    }
    LegChoice.DIRECT -> R.string.planner_direct_one_way
    LegChoice.STRAIGHT -> R.string.planner_straight_chosen
}

/** The ways from one point to the next; the map follows each tap. */
@Composable
internal fun LegPanel(
    options: LegOptions,
    state: RoutePlannerUiState,
    format: UnitFormatter,
    onEvent: (RoutePlannerUiEvent) -> Unit,
) {
    fun choose(choice: LegChoice) = onEvent(RoutePlannerUiEvent.Choose(choice))

    @Composable
    fun length(meters: Double?) = meters?.let { "${format.distance(it)} ${format.distanceUnit}" }
    PanelTitle(stringResource(R.string.planner_leg_title, options.leg + 1, state.endOfLeg(options.leg)))
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
    ) {
        RadioCard(
            title = stringResource(R.string.planner_choice_roads),
            hint = stringResource(options.roadsHint()),
            isSelected = options.chosen == LegChoice.ROADS,
            onClick = { choose(LegChoice.ROADS) },
            value = length(options.roads?.distanceM),
        )
        // Always there: a card that comes in later would move the next one under the finger.
        RadioCard(
            title = stringResource(R.string.planner_choice_direct),
            hint = stringResource(options.directHint()),
            isSelected = options.chosen == LegChoice.DIRECT,
            onClick = { choose(LegChoice.DIRECT) },
            value = length(options.direct?.distanceM),
            isEnabled = options.direct != null,
        )
        RadioCard(
            title = stringResource(R.string.planner_choice_straight),
            hint = stringResource(R.string.planner_choice_straight_hint),
            isSelected = options.chosen == LegChoice.STRAIGHT,
            onClick = { choose(LegChoice.STRAIGHT) },
            value = length(options.straightM),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm)) {
        UndoButton(state.canUndo, onEvent)
        BigButton(
            text = stringResource(R.string.planner_done),
            onClick = { onEvent(RoutePlannerUiEvent.ClosePanel) },
            size = BigButtonSize.TERTIARY,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun LegOptions.roadsHint(): Int {
    val roads = roads
    return when {
        roads == null -> R.string.planner_searching
        roads.kind.isStraight -> R.string.planner_choice_no_road
        isRound -> R.string.planner_choice_round
        else -> R.string.planner_choice_usual
    }
}

private fun LegOptions.directHint(): Int {
    val way = direct
    return when {
        way == null -> if (isSearching) R.string.planner_searching else R.string.planner_choice_no_direct
        way.isAgainst -> R.string.planner_choice_one_way
        else -> R.string.planner_choice_shorter
    }
}

@ThemePreviews
@Composable
private fun LegNoteCardPreview() {
    RideCompPreview {
        Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
            LegNoteCard(LegNote(leg = 0, choice = LegChoice.ROADS, isAgainst = true), toNumber = 2, onChange = {})
            LegNoteCard(LegNote(leg = 0, choice = LegChoice.STRAIGHT), toNumber = 2, onChange = {})
        }
    }
}
