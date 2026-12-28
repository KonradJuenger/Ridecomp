package com.ridecomp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import com.ridecomp.ui.R
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * One setting of a [ListCard] with its value on the right (T36.3); a tap opens the choices in a bottom
 * sheet. [onSelect] runs at the tap, before the sheet slides away.
 */
@Composable
fun <T> ChoiceRow(
    title: String,
    choices: ImmutableList<Choice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hasDivider: Boolean = true,
    /** What the setting does, shown above the choices. */
    description: String? = null,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    ListCardRow(
        title = title,
        modifier = modifier,
        value = choices.firstOrNull { it.value == selected }?.label,
        onClick = { isOpen = true },
        hasDivider = hasDivider,
    )
    if (isOpen) ChoiceSheet(title, description, choices, selected, onSelect, onDismiss = { isOpen = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceSheet(
    title: String,
    description: String?,
    choices: ImmutableList<Choice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val close = rememberSheetClose(sheetState)
    SheetShell(sheetState, onDismissRequest = { close(onDismiss) }) {
        SheetTitle(title)
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            description?.let {
                Text(
                    text = it,
                    style = RideCompTheme.typography.caption,
                    color = RideCompTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = RideCompDimens.spacingS),
                )
            }
            ChoiceList(choices, selected) {
                onSelect(it)
                close(onDismiss)
            }
        }
    }
}

@Composable
private fun <T> ChoiceList(choices: ImmutableList<Choice<T>>, selected: T, onSelect: (T) -> Unit) {
    val colors = RideCompTheme.colors
    Column(modifier = Modifier.selectableGroup().padding(top = RideCompDimens.spacingS)) {
        choices.forEachIndexed { index, choice ->
            val isSelected = choice.value == selected
            if (index > 0) HorizontalDivider(thickness = RideCompDimens.dividerThickness, color = colors.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = RideCompDimens.touchTargetMin)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(choice.value) }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
            ) {
                Text(
                    text = choice.label,
                    style = RideCompTheme.typography.bodyStrong,
                    color = if (isSelected) colors.accent else colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        // Decorative: the row itself says it is selected.
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(RideCompDimens.iconSize),
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun ChoiceRowPreview() {
    val choices = persistentListOf(Choice(0, "Mati"), Choice(1, "1 km"), Choice(2, "5 km"))
    RideCompPreview {
        Column {
            ListCard { ChoiceRow("Lap otomatis", choices, selected = 0, onSelect = {}, hasDivider = false) }
            ChoiceList(choices, selected = 0, onSelect = {})
        }
    }
}
