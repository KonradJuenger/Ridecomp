package com.ridecomp.feature.training.ui.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ridecomp.core.engine.share.ShareCategory
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.util.runCatchingCancellable
import com.ridecomp.feature.training.R
import com.ridecomp.feature.training.viewmodel.ShareCardUiEvent
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.coroutines.withContext

/** "Pilih gayamu": every design with the ride's own data, filtered by category. */
@Composable
internal fun ShareGallery(source: CardSource, actions: ShareCardActions, modifier: Modifier = Modifier) {
    val state = source.state
    // Kept while scrolling, so a card that comes back does not move the others.
    val ratios = remember { mutableStateMapOf<ShareDesign, Float>() }
    Column(modifier = modifier.fillMaxSize().pageColor(RideCompTheme.colors.bg)) {
        RoundButton(
            iconRes = UiR.drawable.ic_arrow_back,
            label = stringResource(R.string.segment_back),
            onClick = actions.onBack,
            modifier = Modifier.padding(horizontal = RideCompDimens.spacingS),
            background = Color.Transparent,
        )
        Column(modifier = Modifier.padding(horizontal = RideCompDimens.screenPaddingHorizontal)) {
            Text(
                text = stringResource(R.string.share_gallery_title),
                style = RideCompTheme.typography.screenTitle,
                color = RideCompTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "${source.facts.name}, ${source.facts.distance} ${source.facts.distanceUnit}",
                style = RideCompTheme.typography.body,
                color = RideCompTheme.colors.textSecondary,
                maxLines = 1,
            )
        }
        Categories(source, actions.onEvent)
        // A new list position for every filter.
        val grid = key(state.category) { rememberLazyStaggeredGridState() }
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(RideCompDimens.shareTileMinWidth),
            state = grid,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = RideCompDimens.screenPaddingHorizontal,
                end = RideCompDimens.screenPaddingHorizontal,
                bottom = RideCompDimens.spacingL,
            ),
            horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
            verticalItemSpacing = RideCompDimens.spacingM,
        ) {
            items(state.designs, key = { it.name }) { design ->
                Tile(source, design, ratios) { actions.onEvent(ShareCardUiEvent.Open(design)) }
            }
        }
    }
}

@Composable
private fun Categories(source: CardSource, onEvent: (ShareCardUiEvent) -> Unit) {
    val state = source.state
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = RideCompDimens.screenPaddingHorizontal, vertical = RideCompDimens.spacingSm)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
    ) {
        val offered = listOf(null) + ShareCategory.entries.filter { category ->
            state.available.any { it.category == category }
        }
        offered.forEach { category ->
            PillChip(
                text = stringResource(category.labelRes()),
                isSelected = category == state.category,
                onClick = { onEvent(ShareCardUiEvent.SetCategory(category)) },
            )
        }
    }
}

@Composable
private fun Tile(
    source: CardSource,
    design: ShareDesign,
    ratios: MutableMap<ShareDesign, Float>,
    onClick: () -> Unit,
) {
    val input = source.input(design)
    val isCut = design.isTransparent && input.photo == null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val picture = rememberThumbnail(source, input, constraints.maxWidth)
            picture?.let { ratios[design] = it.width.toFloat() / it.height }
            val format = input.style.format
            val ratio = if (isCut) ratios[design] ?: 1f else format.widthPx.toFloat() / format.heightPx
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .clip(RoundedCornerShape(RideCompDimens.shareTileRadius))
                    .then(if (isCut) Modifier.checkerboard() else Modifier.background(input.background())),
            ) {
                picture?.let {
                    Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
        }
        Text(
            text = stringResource(design.labelRes()),
            style = RideCompTheme.typography.bodyStrong,
            color = RideCompTheme.colors.textPrimary,
            modifier = Modifier.padding(bottom = RideCompDimens.spacingXs),
        )
    }
}

/** Drawn off the main thread and dropped when the tile scrolls away; the old one stays until the new is ready. */
@Composable
internal fun rememberThumbnail(source: CardSource, input: CardInput, widthPx: Int): ImageBitmap? {
    val picture by produceState<ImageBitmap?>(null, input, widthPx) {
        value = runCatchingCancellable {
            withContext(source.background) { source.renderer.thumbnail(input, widthPx) }
        }.getOrNull()
    }
    return picture
}
