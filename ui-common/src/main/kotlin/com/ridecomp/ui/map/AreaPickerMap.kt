package com.ridecomp.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Polygon

/** A tap picks a new center. Panning and zooming only change the view, never the download. */
@Composable
fun AreaPickerMap(
    area: PlannerCamera.Area?,
    source: MapSource,
    paths: ImmutableList<String>,
    description: String,
    onTap: (MapPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = rememberPreparedMap()
    if (ready == null) {
        Box(modifier)
        return
    }
    val context = LocalContext.current
    val density = LocalDensity.current
    val io = LocalMapIoContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val colors = RideCompTheme.colors
    val tap by rememberUpdatedState(onTap)
    val view = remember { MapView(context, ready.options).apply { onCreate(null) } }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    DisposableEffect(lifecycle, view) {
        val observer = view.lifecycleObserver()
        lifecycle.addObserver(observer)
        view.getMapAsync { loaded ->
            loaded.configureForPlanner()
            loaded.addOnMapClickListener {
                tap(MapPoint(it.latitude, it.longitude))
                true
            }
            map = loaded
        }
        onDispose {
            lifecycle.removeObserver(observer)
            view.release(lifecycle.currentState)
            style = null
            map = null
        }
    }
    val limit = LocalMapCacheLimitBytes.current
    LaunchedEffect(limit) { if (limit != null) MapTileCache.applyLimit(context, limit) }
    // The first tap reveals size controls, which can change the map height.
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(map, area, size) {
        val loaded = map ?: return@LaunchedEffect
        if (area != null && size != IntSize.Zero) view.afterLayout { loaded.fitSelection(area) }
    }
    LaunchedEffect(map, source, paths, colors, ready.labels) {
        val loaded = map ?: return@LaunchedEffect
        MapLibre.setConnected(source.isOnline)
        style = null
        val json = OfflineMapStyle.json(source.isOnline, source.isCached, paths, colors, labels = ready.labels)
        val builder = mapStyle(json, ready.labels, colors.map, density, io)
        loaded.setStyle(builder.withSelection(colors.accent.toArgb())) { style = it }
    }
    LaunchedEffect(style, area) {
        if (area != null) style?.geoJson(SELECTION)?.setGeoJson(area.polygon())
    }
    Box(modifier.semantics { contentDescription = description }) {
        AndroidView(factory = { view }, modifier = Modifier.matchParentSize().onSizeChanged { size = it })
        MapCredits(source, paths.isNotEmpty(), ready.labels, Modifier.align(Alignment.BottomStart))
    }
}

private const val SELECTION = "download_area"
private const val BORDER_WIDTH = 3f
private const val FILL_OPACITY = 0.16f
private const val PADDING_FRACTION = 0.12

private fun Style.Builder.withSelection(color: Int) = withSource(GeoJsonSource(SELECTION))
    .withLayer(
        FillLayer(SELECTION, SELECTION).withProperties(
            PropertyFactory.fillColor(color),
            PropertyFactory.fillOpacity(FILL_OPACITY),
        ),
    )
    .withLayer(
        LineLayer("download_border", SELECTION).withProperties(
            PropertyFactory.lineColor(color),
            PropertyFactory.lineWidth(BORDER_WIDTH),
        ),
    )

private fun MapLibreMap.fitSelection(area: PlannerCamera.Area) {
    val bounds = LatLngBounds.Builder().include(area.southWest.toLatLng()).include(area.northEast.toLatLng()).build()
    moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, (minOf(width, height) * PADDING_FRACTION).toInt()))
}

internal fun PlannerCamera.Area.polygon(): Polygon {
    val ring = listOf(
        southWest,
        MapPoint(southWest.latDeg, northEast.lonDeg),
        northEast,
        MapPoint(northEast.latDeg, southWest.lonDeg),
        southWest,
    )
    return Polygon.fromLngLats(listOf(ring.map { it.toPoint() }))
}
