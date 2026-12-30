package com.ridecomp.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** One step of a [StepList]: what to do, and where or why when that helps. */
@Immutable
data class Step(val title: String, val detail: String? = null)

/** Numbered steps in one card, for help pages (T36.4). */
@Composable
fun StepList(steps: ImmutableList<Step>, modifier: Modifier = Modifier) {
    ListCard(modifier = modifier) {
        steps.forEachIndexed { index, step ->
            ListCardRow(
                title = step.title,
                subtitle = step.detail,
                leading = { StepBadge(index + 1) },
                hasDivider = index != steps.lastIndex,
            )
        }
    }
}

@Composable
private fun StepBadge(number: Int) {
    val colors = RideCompTheme.colors
    Box(
        modifier = Modifier
            .sizeIn(minWidth = RideCompDimens.stepBadgeSize, minHeight = RideCompDimens.stepBadgeSize)
            .clip(CircleShape)
            .background(colors.accentTint),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = number.toString(), style = RideCompTheme.typography.chipCompact, color = colors.accent)
    }
}

@ThemePreviews
@Composable
private fun StepListPreview() {
    RideCompPreview {
        StepList(
            persistentListOf(Step("Buka setelan RideComp", "Setelan → Aplikasi → RideComp"), Step("Ketuk Baterai")),
        )
    }
}
