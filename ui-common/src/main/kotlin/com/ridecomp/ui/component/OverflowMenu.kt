package com.ridecomp.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ridecomp.ui.R
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** One line of an [OverflowMenu]. */
@Immutable
data class MenuAction(val label: String, val isDestructive: Boolean = false, val onClick: () -> Unit)

/** Three-dot button with the rarely used actions of a page (T35.2). */
@Composable
fun OverflowMenu(actions: ImmutableList<MenuAction>, modifier: Modifier = Modifier) {
    val colors = RideCompTheme.colors
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconSquareButton(
            iconRes = R.drawable.ic_more,
            contentDescription = stringResource(R.string.menu_more),
            onClick = { isOpen = true },
            tint = colors.textPrimary,
        )
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            shape = RoundedCornerShape(RideCompDimens.cornerRadiusSmall),
            containerColor = colors.surfaceRaised,
        ) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = action.label,
                            style = RideCompTheme.typography.bodyStrong,
                            color = if (action.isDestructive) colors.danger else colors.textPrimary,
                        )
                    },
                    onClick = {
                        isOpen = false
                        action.onClick()
                    },
                    modifier = Modifier.heightIn(min = RideCompDimens.touchTargetMin),
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun OverflowMenuPreview() {
    RideCompPreview { OverflowMenu(persistentListOf(MenuAction("Hapus", isDestructive = true) {})) }
}
