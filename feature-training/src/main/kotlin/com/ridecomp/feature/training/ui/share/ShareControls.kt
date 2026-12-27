package com.ridecomp.feature.training.ui.share

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.ridecomp.core.engine.share.ShareStyle
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.theme.SharePageColors
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Round icon button on the coloured page; the touch area is larger than the circle (UI-07). */
@Composable
internal fun RoundButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    background: Color = SharePageColors.Overlay,
) {
    Box(
        modifier = modifier
            .size(RideCompDimens.touchTargetMin)
            .clip(CircleShape)
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(RideCompDimens.shareRoundButton).background(background, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = label,
                tint = RideCompTheme.colors.textPrimary.copy(alpha = if (isEnabled) 1f else DIMMED),
                modifier = Modifier.size(RideCompDimens.iconSize),
            )
        }
    }
}

/** White when chosen. With [isToggle] several can be on at once. */
@Composable
internal fun PillChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isToggle: Boolean = false,
) {
    val colors = RideCompTheme.colors
    val action = if (isToggle) {
        Modifier.toggleable(isSelected, role = Role.Checkbox, onValueChange = { onClick() })
    } else {
        Modifier.selectable(isSelected, role = Role.RadioButton, onClick = onClick)
    }
    Box(
        modifier = modifier
            .heightIn(min = RideCompDimens.chipHeight)
            .clip(CircleShape)
            .background(if (isSelected) colors.textPrimary else colors.surfaceRaised)
            .then(action)
            .padding(horizontal = RideCompDimens.spacingM),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RideCompTheme.typography.bodyStrong,
            color = if (isSelected) colors.bg else colors.textPrimary,
        )
    }
}

/** A button as wide as its place, with rounded ends. */
@Composable
internal fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    isMain: Boolean = false,
    isEnabled: Boolean = true,
) {
    val colors = RideCompTheme.colors
    val ink = if (isMain) colors.onAccent else colors.textPrimary
    Row(
        modifier = modifier
            .heightIn(min = RideCompDimens.touchTargetMin)
            .clip(CircleShape)
            .background(
                (if (isMain) colors.accent else colors.surfaceRaised).copy(alpha = if (isEnabled) 1f else DIMMED),
            )
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = RideCompDimens.spacingM),
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconRes?.let { Icon(painterResource(it), null, Modifier.size(RideCompDimens.iconSize), tint = ink) }
        Text(
            text = text,
            style = if (isMain) RideCompTheme.typography.button else RideCompTheme.typography.bodyStrong,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "Sudut kartu 25%" with its slider; one drag is one undo step. */
@Composable
internal fun PercentSlider(
    label: String,
    percent: Int,
    onChange: (Int) -> Unit,
    onDone: () -> Unit,
    range: IntRange = 0..ShareStyle.PERCENT_MAX,
    isEnabled: Boolean = true,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = RideCompTheme.typography.bodyStrong, color = RideCompTheme.colors.textPrimary)
            if (isEnabled) {
                Text(
                    "$percent%",
                    style = RideCompTheme.typography.bodyStrong,
                    color = RideCompTheme.colors.textPrimary,
                )
            }
        }
        CardSlider(
            label = label,
            value = (percent - range.first).toFloat() / (range.last - range.first),
            onChange = { onChange(range.first + (it * (range.last - range.first)).roundToInt()) },
            onDone = onDone,
            isEnabled = isEnabled,
        )
    }
}

/** A slider from 0 to 1; [track] shows the colours to pick from instead of the filled part. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardSlider(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    track: Brush? = null,
    isEnabled: Boolean = true,
) {
    val colors = RideCompTheme.colors
    Slider(
        value = value,
        onValueChange = onChange,
        onValueChangeFinished = onDone,
        enabled = isEnabled,
        modifier = Modifier.alpha(if (isEnabled) 1f else DIMMED).semantics { contentDescription = label },
        thumb = { Box(Modifier.size(RideCompDimens.sliderThumb).background(Color.White, CircleShape)) },
        track = {
            Box(
                Modifier.fillMaxWidth().size(RideCompDimens.sliderThumb).drawBehind {
                    val height = (if (track == null) RideCompDimens.sliderTrack else RideCompDimens.spacingSm).toPx()
                    val top = Offset(0f, (size.height - height) / 2)
                    val round = CornerRadius(height / 2)
                    drawRoundRect(track ?: SolidColor(colors.divider), top, Size(size.width, height), round)
                    if (track == null) {
                        drawRoundRect(colors.accent, top, Size(size.width * value, height), round)
                    }
                },
            )
        },
    )
}

/** What shows through a transparent card; never part of the picture. */
@Composable
internal fun Modifier.checkerboard(): Modifier = background(SharePageColors.CheckerDark).drawBehind {
    val cell = RideCompDimens.checkerCell.toPx()
    for (row in 0 until ceil(size.height / cell).toInt()) {
        for (column in 0 until ceil(size.width / cell).toInt()) {
            if ((row + column) % 2 == 0) continue
            val at = Offset(column * cell, row * cell)
            // The last row and column end at the edge.
            drawRect(
                SharePageColors.CheckerLight,
                at,
                Size(minOf(cell, size.width - at.x), minOf(cell, size.height - at.y)),
            )
        }
    }
}

/** The ring of a chosen swatch or tile. */
@Composable
internal fun Modifier.chosenBorder(isChosen: Boolean, shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (isChosen) border(RideCompDimens.borderSelected, RideCompTheme.colors.textPrimary, shape) else this

private const val DIMMED = 0.4f
