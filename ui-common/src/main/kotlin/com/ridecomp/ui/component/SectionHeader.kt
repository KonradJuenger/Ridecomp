package com.ridecomp.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme

/** Group title above list rows (e.g. "Saved", "Found"); marked as a heading for TalkBack (UI-08). */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = RideCompDimens.screenPaddingHorizontal,
) {
    Text(
        text = text.uppercase(),
        style = RideCompTheme.typography.dataLabel,
        color = RideCompTheme.colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = RideCompDimens.spacingS)
            .semantics { heading() },
    )
}

@ThemePreviews
@Composable
private fun SectionHeaderPreview() {
    RideCompPreview { SectionHeader(text = "Saved") }
}
