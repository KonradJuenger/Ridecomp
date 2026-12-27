package com.ridecomp.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.ridecomp.ui.R
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme

/** The app's mark, decorative: white needle on the dark theme, black on the light one (T11.10). */
@Composable
fun RideCompMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(
            if (RideCompTheme.colors.isDark) R.drawable.ic_ridecomp_mark else R.drawable.ic_ridecomp_mark_light,
        ),
        contentDescription = null,
        modifier = modifier.size(RideCompDimens.iconTileSize),
    )
}
