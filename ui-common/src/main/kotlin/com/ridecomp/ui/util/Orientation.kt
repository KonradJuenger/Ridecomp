package com.ridecomp.ui.util

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/** A phone on its side: too low for buttons that stay under a list. */
@Composable
fun isLandscape(): Boolean = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/** Below this width, measured in normal-size text, texts beside each other break mid-word ("BERGERA K"). */
private const val NARROW_WIDTH_DP = 300

/** A small phone or large text: put things under each other instead of side by side. */
@Composable
fun isNarrow(): Boolean {
    val density = LocalDensity.current
    return LocalWindowInfo.current.containerSize.width / (density.density * density.fontScale) < NARROW_WIDTH_DP
}
