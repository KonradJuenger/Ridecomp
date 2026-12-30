package com.ridecomp.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** One choice of [RadioTabs]: its name and a short value. */
@Immutable
data class RadioTab(val title: String, val value: String)

/** Tabs with a circle, so everybody sees that one can be chosen; below each other where they do not fit in a row. */
@Composable
fun RadioTabs(
    tabs: ImmutableList<RadioTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = RideCompDimens.spacingXs
    val titleStyle = RideCompTheme.typography.chipCompact
    val valueStyle = RideCompTheme.typography.caption
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(RideCompDimens.cornerRadiusCard))
            .background(RideCompTheme.colors.surfaceRaised)
            .padding(gap)
            .selectableGroup(),
    ) {
        val isRow = remember(tabs, maxWidth, density, titleStyle, valueStyle) {
            val widestPx = tabs.flatMap { listOf(it.title to titleStyle, it.value to valueStyle) }
                .maxOfOrNull { (text, style) -> measurer.measure(text, style, softWrap = false).size.width } ?: 0
            val tabWidth = (maxWidth - gap * (tabs.size - 1)) / tabs.size
            with(density) { widestPx.toDp() } + CIRCLE + CIRCLE_GAP + TAB_PADDING * 2 <= tabWidth
        }
        if (isRow) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                tabs.forEachIndexed { i, tab ->
                    Tab(i == selectedIndex, { onSelect(i) }, Modifier.weight(1f)) { titleColor, valueColor ->
                        Column {
                            Text(tab.title, style = titleStyle, color = titleColor, maxLines = 1)
                            Text(tab.value, style = valueStyle, color = valueColor, maxLines = 1)
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                tabs.forEachIndexed { i, tab ->
                    Tab(i == selectedIndex, { onSelect(i) }, Modifier.fillMaxWidth()) { titleColor, valueColor ->
                        Text(tab.title, style = titleStyle, color = titleColor, modifier = Modifier.weight(1f))
                        Text(tab.value, style = valueStyle, color = valueColor, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun Tab(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable RowScope.(title: Color, value: Color) -> Unit,
) {
    val colors = RideCompTheme.colors
    Row(
        modifier = modifier
            .heightIn(min = RideCompDimens.chipHeight)
            .clip(RoundedCornerShape(RideCompDimens.cornerRadiusSmall))
            .background(if (isSelected) colors.textPrimary else colors.surfaceRaised)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = TAB_PADDING, vertical = RideCompDimens.spacingXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CIRCLE_GAP),
    ) {
        Canvas(Modifier.size(CIRCLE)) {
            val color = if (isSelected) colors.accent else colors.textSecondary
            val edge = CIRCLE_EDGE.toPx()
            drawCircle(color, radius = (size.minDimension - edge) / 2, style = Stroke(edge))
            if (isSelected) drawCircle(color, radius = CIRCLE_DOT.toPx())
        }
        if (isSelected) content(colors.bg, colors.bg) else content(colors.textPrimary, colors.textSecondary)
    }
}

private val TAB_PADDING = 6.dp
private val CIRCLE = 16.dp
private val CIRCLE_GAP = 6.dp
private val CIRCLE_EDGE = 2.dp
private val CIRCLE_DOT = 4.dp

private val PreviewTabs = persistentListOf(
    RadioTab("Balanced", "3.35 km"),
    RadioTab("Shortest", "3.20 km"),
    RadioTab("Small roads", "3.32 km"),
)

@ThemePreviews
@Composable
private fun RadioTabsPreview() {
    RideCompPreview { RadioTabs(PreviewTabs, selectedIndex = 0, onSelect = {}) }
}

@Preview(widthDp = 320, fontScale = 2f)
@Composable
private fun RadioTabsSmallPreview() {
    RideCompPreview { RadioTabs(PreviewTabs, selectedIndex = 1, onSelect = {}) }
}
