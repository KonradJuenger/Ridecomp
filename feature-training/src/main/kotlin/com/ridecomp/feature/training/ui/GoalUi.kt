package com.ridecomp.feature.training.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ridecomp.core.model.TrainingGoalType
import com.ridecomp.feature.training.R
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.IconTile
import com.ridecomp.ui.component.RideCompBottomSheet
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme

private data class GoalOption(val goal: TrainingGoalType, @DrawableRes val iconRes: Int)

private val GOAL_OPTIONS = listOf(
    GoalOption(TrainingGoalType.ENDURANCE, UiR.drawable.ic_heart),
    GoalOption(TrainingGoalType.PERFORMANCE, UiR.drawable.ic_power),
    GoalOption(TrainingGoalType.WEIGHT_LOSS, UiR.drawable.ic_download),
    GoalOption(TrainingGoalType.EVENT_PREP, UiR.drawable.ic_flag),
)

/** No goal yet: the four goals themselves, one tap away (T36.2). */
@Composable
internal fun GoalTiles(onPick: (TrainingGoalType) -> Unit) {
    val colors = RideCompTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
        Text(
            text = stringResource(R.string.training_goal_question),
            style = RideCompTheme.typography.cardTitle,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.training_goal_question_body),
            style = RideCompTheme.typography.caption,
            color = colors.textSecondary,
        )
        GOAL_OPTIONS.chunked(TILE_COLUMNS).forEach { options ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
            ) {
                options.forEach { option ->
                    GoalTile(option, Modifier.weight(1f).fillMaxHeight()) { onPick(option.goal) }
                }
            }
        }
    }
}

@Composable
private fun GoalTile(option: GoalOption, modifier: Modifier, onClick: () -> Unit) {
    RideCompCard(modifier = modifier, onClick = onClick) {
        Icon(
            painter = painterResource(option.iconRes),
            contentDescription = null,
            tint = RideCompTheme.colors.accent,
            modifier = Modifier.size(RideCompDimens.iconSize),
        )
        Column {
            Text(
                text = stringResource(goalTitleRes(option.goal)),
                style = RideCompTheme.typography.bodyStrong,
                color = RideCompTheme.colors.textPrimary,
            )
            Text(
                text = stringResource(goalHintRes(option.goal)),
                style = RideCompTheme.typography.caption,
                color = RideCompTheme.colors.textSecondary,
            )
        }
    }
}

private const val TILE_COLUMNS = 2

/** Changes the goal; the page asks for the date of an event. */
@Composable
internal fun GoalSheet(current: TrainingGoalType, onPick: (TrainingGoalType) -> Unit, onDismiss: () -> Unit) {
    RideCompBottomSheet(onDismissRequest = onDismiss, title = stringResource(R.string.training_goal_change)) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
        ) {
            GOAL_OPTIONS.forEach { GoalOptionRow(it, isSelected = it.goal == current, onSelect = onPick) }
        }
    }
}

@Composable
private fun GoalOptionRow(option: GoalOption, isSelected: Boolean, onSelect: (TrainingGoalType) -> Unit) {
    val colors = RideCompTheme.colors
    val shape = RoundedCornerShape(RideCompDimens.cornerRadiusCard)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RideCompDimens.touchTargetMin)
            .clip(shape)
            .background(if (isSelected) colors.accentTint else colors.surface)
            .border(RideCompDimens.borderSelected, if (isSelected) colors.accent else colors.surface, shape)
            .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(option.goal) }
            .padding(RideCompDimens.spacingSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
    ) {
        IconTile(option.iconRes, tint = if (isSelected) colors.accent else colors.textSecondary)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(goalTitleRes(option.goal)),
                style = RideCompTheme.typography.bodyStrong,
                color = colors.textPrimary,
            )
            Text(
                text = stringResource(goalHintRes(option.goal)),
                style = RideCompTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
        if (isSelected) {
            Icon(painterResource(UiR.drawable.ic_check), contentDescription = null, tint = colors.accent)
        }
    }
}

@StringRes
private fun goalTitleRes(goal: TrainingGoalType): Int = when (goal) {
    TrainingGoalType.ENDURANCE -> R.string.training_goal_endurance
    TrainingGoalType.PERFORMANCE -> R.string.training_goal_performance
    TrainingGoalType.WEIGHT_LOSS -> R.string.training_goal_weight_loss
    TrainingGoalType.EVENT_PREP -> R.string.training_goal_event_prep
}

@StringRes
private fun goalHintRes(goal: TrainingGoalType): Int = when (goal) {
    TrainingGoalType.ENDURANCE -> R.string.training_goal_endurance_hint
    TrainingGoalType.PERFORMANCE -> R.string.training_goal_performance_hint
    TrainingGoalType.WEIGHT_LOSS -> R.string.training_goal_weight_loss_hint
    TrainingGoalType.EVENT_PREP -> R.string.training_goal_event_prep_hint
}

@ThemePreviews
@Composable
private fun GoalTilesPreview() {
    RideCompPreview { GoalTiles(onPick = {}) }
}
