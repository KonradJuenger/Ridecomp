package com.ridecomp.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ridecomp.ui.R
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory

/** 2D/3D, [position], zoom in and out, [perRow] side by side. */
@Composable
internal fun MapControls(
    isTilted: Boolean,
    onToggleTilt: () -> Unit,
    onZoom: (isIn: Boolean) -> Unit,
    perRow: Int,
    modifier: Modifier = Modifier,
    position: @Composable () -> Unit,
) {
    val gap = Arrangement.spacedBy(RideCompDimens.spacingSm)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = gap,
        verticalArrangement = gap,
        maxItemsInEachRow = perRow,
    ) {
        MapControlButton(
            label = stringResource(if (isTilted) R.string.map_detail_to_2d else R.string.map_detail_to_3d),
            onClick = onToggleTilt,
        ) {
            Text(
                text = stringResource(if (isTilted) R.string.map_detail_mode_3d else R.string.map_detail_mode_2d),
                style = RideCompTheme.typography.bodyStrong,
                color = RideCompTheme.colors.textPrimary,
            )
        }
        position()
        MapControlButton(stringResource(R.string.map_detail_zoom_in), { onZoom(true) }) {
            MapControlIcon(R.drawable.ic_plus)
        }
        MapControlButton(stringResource(R.string.map_detail_zoom_out), { onZoom(false) }) {
            MapControlIcon(R.drawable.ic_minus)
        }
    }
}

/** Buttons in [MapControls]. */
internal const val MAP_CONTROLS = 4

@Composable
internal fun MapControlIcon(drawable: Int) {
    Icon(painter = painterResource(drawable), contentDescription = null, tint = RideCompTheme.colors.textPrimary)
}

@Composable
internal fun MapControlButton(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(RideCompDimens.touchTargetMin)
            .clip(CircleShape)
            .background(RideCompTheme.colors.surface)
            .border(RideCompDimens.borderThin, RideCompTheme.colors.divider, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Only as high as the part above what covers the lower [coveredPx], which is read while laying out. */
fun Modifier.above(coveredPx: () -> Int): Modifier = layout { measurable, constraints ->
    val height = (constraints.maxHeight - coveredPx()).coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
    layout(placeable.width, constraints.maxHeight) { placeable.place(0, 0) }
}

private const val TILT_3D_DEG = 60.0

internal fun tiltDeg(isTilted: Boolean): Double = if (isTilted) TILT_3D_DEG else 0.0

internal fun MapLibreMap.zoom(isIn: Boolean) =
    animateCamera(if (isIn) CameraUpdateFactory.zoomIn() else CameraUpdateFactory.zoomOut())

/** 3D buildings replace the flat ones while tilted. */
internal fun Style.showBuildings3d(isTilted: Boolean) {
    layers.forEach { layer ->
        when {
            layer.id.endsWith(MapLayerIds.BUILDINGS_3D_SUFFIX) ->
                layer.setProperties(PropertyFactory.visibility(if (isTilted) Property.VISIBLE else Property.NONE))
            layer.id.endsWith(MapLayerIds.BUILDINGS_FLAT_SUFFIX) ->
                layer.setProperties(PropertyFactory.visibility(if (isTilted) Property.NONE else Property.VISIBLE))
        }
    }
}
