package com.ridecomp.ui.util

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.ridecomp.ui.theme.RideCompDimens

/** Applies [block] only when [condition] is true, keeping modifier chains readable. */
inline fun Modifier.thenIf(condition: Boolean, block: Modifier.() -> Modifier): Modifier =
    if (condition) this.block() else this

/** Dashed rounded outline around a group (repeat block of a workout). */
fun Modifier.dashedBorder(color: Color, cornerRadius: Dp): Modifier = drawBehind {
    val dash = RideCompDimens.spacingXs.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(cornerRadius.toPx()),
        style = Stroke(
            width = RideCompDimens.borderThin.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        ),
    )
}
