package com.ridecomp.ui.map

import android.annotation.SuppressLint
import android.graphics.PointF
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ridecomp.ui.R
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** Where the planner's map looks. */
@Immutable
sealed interface PlannerCamera {
    /** Higher = asked for later: the map goes there, also when it was there before or the rider moved it. */
    val request: Int

    data class Place(val at: MapPoint, override val request: Int = 0) : PlannerCamera

    data class Area(val southWest: MapPoint, val northEast: MapPoint, override val request: Int = 0) : PlannerCamera

    /** No known position or downloaded area yet. Show the world. */
    data object Country : PlannerCamera {
        override val request = 0
    }
}

/**
 * From one point to the next; empty while the way is still searched, then drawn straight. Without [isRoad] it is
 * dashed: a straight line, or a way against one-way roads.
 */
@Immutable
data class PlannerLine(val points: ImmutableList<MapPoint>, val isRoad: Boolean)

/** A way not taken. A tap on its [name], at [nameAt], takes it. */
@Immutable
data class PlannerWay(val points: ImmutableList<MapPoint>, val name: String? = null, val nameAt: MapPoint? = null)

/** What the planner's map draws. [selected] can be dragged. */
@Immutable
data class PlannerDrawing(
    val points: ImmutableList<MapPoint>,
    /** Line i leads from point i to the next, on a loop the last one back to the first. */
    val lines: ImmutableList<PlannerLine>,
    val selected: Int? = null,
    /** Where a point may be inserted. */
    val candidate: MapPoint? = null,
    val position: MapPoint? = null,
    /** Thin below the lines. */
    val others: ImmutableList<PlannerWay> = persistentListOf(),
)

/** What the rider does on the planner's map; radii are what a finger covers there, in meters. */
@Immutable
class PlannerMapActions(
    val onTap: (at: MapPoint, radiusM: Double) -> Unit,
    val onMove: (index: Int, to: MapPoint, radiusM: Double) -> Unit,
    val onDragging: (Boolean) -> Unit,
    val onLocate: () -> Unit,
    /** The name of number [index] of [PlannerDrawing.others] was tapped. */
    val onWay: (index: Int) -> Unit = {},
)

/**
 * The map to draw a route on (T31.3): numbered points, roads in accent, straight parts dashed. GPS is not used here.
 * The MapView follows the screen lifecycle and is destroyed with the composable (09 §1).
 */
@Composable
fun RoutePlannerMap(
    drawing: PlannerDrawing,
    camera: PlannerCamera,
    mapSource: MapSource,
    regionPaths: ImmutableList<String>,
    description: String,
    actions: PlannerMapActions,
    modifier: Modifier = Modifier,
    isLocating: Boolean = false,
    /** The place touched in the climb chart. */
    touched: MapPoint? = null,
    /** Height of what covers the lower part; read while laying out. */
    coveredPx: () -> Int = { 0 },
) {
    val ready = rememberPreparedMap()
    if (ready == null) {
        // Replaced as a whole: a MapView added to a box that is already there may stay empty (see RouteMap).
        Box(modifier = modifier.semantics { contentDescription = description })
        return
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val covered by rememberUpdatedState(coveredPx)
    var buttons by remember { mutableStateOf(IntSize.Zero) }
    val view = remember(map) { map?.let { PlannerView(it, { covered() }, { buttons }) } }
    var isTilted by rememberSaveable { mutableStateOf(false) }
    var heightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val perRow by remember(density) {
        derivedStateOf { buttonsPerRow(with(density) { (heightPx - covered()).toDp() }) }
    }
    val box = modifier.onSizeChanged { heightPx = it.height }
    Box(modifier = box.semantics { contentDescription = description }) {
        PreparedPlannerMap(
            prepared = ready,
            drawing = drawing,
            camera = camera,
            mapSource = mapSource,
            regionPaths = regionPaths,
            actions = actions,
            touched = touched,
            map = map,
            view = view,
            onMap = { map = it },
            isTilted = isTilted,
            coveredPx = { covered() },
            modifier = Modifier.matchParentSize(),
        )
        // Moved, not measured again, with every frame of a moving panel.
        Box(modifier = Modifier.matchParentSize().offset { IntOffset(0, -covered()) }) {
            MapCredits(
                mapSource,
                regionPaths.isNotEmpty(),
                ready.labels,
                // Clear of the buttons, which would cover a second line.
                Modifier.align(Alignment.BottomStart).padding(
                    end = (RideCompDimens.touchTargetMin + RideCompDimens.spacingSm) * perRow.coerceAtLeast(1),
                ),
            )
            val corner = Modifier.align(Alignment.BottomEnd)
                .onSizeChanged { buttons = it }
                .padding(RideCompDimens.spacingS)
            if (perRow == 0) {
                Box(modifier = corner) { LocateButton(isLocating, actions.onLocate) }
            } else {
                MapControls(
                    isTilted = isTilted,
                    onToggleTilt = {
                        isTilted = !isTilted
                        view?.tilt(tiltDeg(isTilted))
                    },
                    onZoom = { map?.zoom(it) },
                    perRow = perRow,
                    modifier = corner,
                ) { LocateButton(isLocating, actions.onLocate) }
            }
        }
    }
}

/** How the map's buttons fit in [free], below the header and a tip; 0 = only the one for the position. */
internal fun buttonsPerRow(free: Dp): Int {
    fun height(rows: Int) = RideCompDimens.touchTargetMin * rows + RideCompDimens.spacingSm * (rows - 1)
    val left = free - COVERED_TOP - RideCompDimens.spacingS * 2
    return when {
        left >= height(MAP_CONTROLS) -> 1
        left >= height(MAP_CONTROLS / 2) -> 2
        else -> 0
    }
}

@Composable
private fun LocateButton(isLocating: Boolean, onLocate: () -> Unit) {
    MapControlButton(stringResource(R.string.planner_map_locate), onLocate) {
        if (isLocating) {
            CircularProgressIndicator(
                color = RideCompTheme.colors.accent,
                modifier = Modifier.padding(PROGRESS_INSET),
            )
        } else {
            MapControlIcon(R.drawable.ic_my_location)
        }
    }
}

@Composable
@Suppress("LongParameterList") // The inputs of RoutePlannerMap plus the prepared options.
private fun PreparedPlannerMap(
    prepared: PreparedMap,
    drawing: PlannerDrawing,
    camera: PlannerCamera,
    mapSource: MapSource,
    regionPaths: ImmutableList<String>,
    actions: PlannerMapActions,
    touched: MapPoint?,
    map: MapLibreMap?,
    view: PlannerView?,
    onMap: (MapLibreMap?) -> Unit,
    isTilted: Boolean,
    coveredPx: () -> Int,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val colors = RideCompTheme.colors
    val io = LocalMapIoContext.current
    val labels = prepared.labels
    val styleJson = remember(mapSource, regionPaths, colors, labels) {
        OfflineMapStyle.json(mapSource.isOnline, mapSource.isCached, regionPaths, colors, MapUse.PLANNER, labels)
    }
    val pins = remember(colors, density) { PlannerPins(colors, density) }
    val currentActions by rememberUpdatedState(actions)
    val currentDrawing by rememberUpdatedState(drawing)
    var style by remember { mutableStateOf<Style?>(null) }
    // Where the finger holds the chosen point; null when nothing is dragged.
    var dragged by remember { mutableStateOf<MapPoint?>(null) }
    var savedView by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    var savedRequest by rememberSaveable { mutableIntStateOf(0) }
    // Read before the new MapView reports its own first position. A newer request wins, e.g. a map just downloaded.
    val leftAt = remember { savedView.takeIf { camera.request <= savedRequest } }
    var isRestored by remember { mutableStateOf(leftAt == null) }
    val mapView = remember { MapView(context, prepared.options).apply { onCreate(null) } }
    DisposableEffect(lifecycle, mapView) {
        val observer = mapView.lifecycleObserver()
        lifecycle.addObserver(observer)
        mapView.getMapAsync { loaded ->
            loaded.configureForPlanner()
            mapView.listen(
                map = loaded,
                radiusPx = with(density) { FINGER_RADIUS.toPx() },
                wayAt = { pins.wayAt(loaded, it) },
                drawing = { currentDrawing },
                actions = { currentActions },
                onDrag = { dragged = it },
                onView = { savedView = it },
            )
            onMap(loaded)
        }
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.release(lifecycle.currentState)
            onMap(null)
            style = null
        }
    }
    LaunchedEffect(map, styleJson) {
        val loaded = map ?: return@LaunchedEffect
        MapLibre.setConnected(mapSource.isOnline)
        style = null
        loaded.setStyle(pins.addTo(mapStyle(styleJson, labels, colors.map, density, io))) { style = it }
    }
    WatchMapMotion(mapView, map, style, labels?.level)
    LaunchedEffect(style, isTilted) { style?.showBuildings3d(isTilted) }
    LaunchedEffect(view, camera) {
        val ready = view ?: return@LaunchedEffect
        savedRequest = camera.request
        if (leftAt != null && !isRestored) {
            // Back from another screen, turned, or closed by Android: the map stays where the rider left it.
            isRestored = true
            ready.show(MapPoint(leftAt[0], leftAt[1]), leftAt[2], tiltDeg(isTilted))
        } else {
            mapView.afterLayout { ready.show(camera, tiltDeg(isTilted)) }
        }
    }
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(view, drawing.selected, drawing.candidate) {
        snapshotFlow { coveredPx() to size }.collectLatest {
            // Once the panel and the map have found their size.
            delay(RESIZE_MS)
            view?.settle()
            val at = currentDrawing.run { selected?.let(points::getOrNull) ?: candidate }
            if (at != null) with(density) { view?.keepInView(at, COVERED_TOP.toPx(), FINGER_RADIUS.toPx()) }
        }
    }
    val hold = dragged?.let { at -> drawing.selected?.let { it to at } }
    DrawPlan(style, pins, drawing, hold, touched)
    AndroidView(factory = { mapView }, modifier = modifier.onSizeChanged { size = it })
}

/** Keeps the sources of [style] in step with the plan. */
@Composable
private fun DrawPlan(
    style: Style?,
    pins: PlannerPins,
    drawing: PlannerDrawing,
    hold: Pair<Int, MapPoint>?,
    touched: MapPoint?,
) {
    LaunchedEffect(style, drawing.lines, hold?.first) {
        val roads = drawing.lines.filterIndexed { i, line -> line.isRoad && !drawing.touches(i, hold?.first) }
        style?.geoJson(MapSourceIds.ROUTE)?.setGeoJson(roads.map { it.points }.toLines())
    }
    LaunchedEffect(style, drawing, hold) {
        val ready = style ?: return@LaunchedEffect
        ready.geoJson(MapSourceIds.ROUTE_GAPS)?.setGeoJson(drawing.straightLines(hold).toLines())
        pins.show(ready, drawing, hold)
        ready.geoJson(MapSourceIds.MARKER)?.setGeoJson(drawing.position.toPointCollection())
    }
    LaunchedEffect(style, drawing.others) { style?.let { pins.showOthers(it, drawing.others) } }
    LaunchedEffect(style, touched) { style?.let { pins.showTouched(it, touched) } }
}

/** Taps, drags of the chosen point, and where the rider leaves the map. */
@SuppressLint("ClickableViewAccessibility") // Drags of the chosen point; every point can also be edited in the list.
@Suppress("LongParameterList") // What the map reads and reports.
private fun MapView.listen(
    map: MapLibreMap,
    radiusPx: Float,
    wayAt: (PointF) -> Int?,
    drawing: () -> PlannerDrawing,
    actions: () -> PlannerMapActions,
    onDrag: (MapPoint?) -> Unit,
    onView: (DoubleArray) -> Unit,
) {
    val drag = PointDrag(
        map = map,
        radiusPx = radiusPx,
        chosen = { drawing().run { selected?.let(points::getOrNull) } },
        onDrag = { at ->
            actions().onDragging(at != null)
            onDrag(at)
        },
        onDrop = { at -> drawing().selected?.let { actions().onMove(it, at, map.meters(at, radiusPx)) } },
        onTap = { at -> actions().onTap(at, map.meters(at, radiusPx)) },
    )
    setOnTouchListener { _, event -> drag.onTouch(event) }
    map.addOnMapClickListener { at ->
        val place = MapPoint(at.latitude, at.longitude)
        wayAt(map.projection.toScreenLocation(at))?.let { actions().onWay(it) }
            ?: actions().onTap(place, map.meters(place, radiusPx))
        true
    }
    map.addOnCameraIdleListener {
        val view = map.cameraPosition
        view.target?.let { onView(doubleArrayOf(it.latitude, it.longitude, view.zoom)) }
    }
}

/** True when line [index] starts or ends at point [point]. */
private fun PlannerDrawing.touches(index: Int, point: Int?): Boolean =
    point != null && (index == point || (index + 1) % points.size == point)

/** The dashed lines, and those of the point being dragged ([hold]); without a way (yet) straight between the points. */
internal fun PlannerDrawing.straightLines(hold: Pair<Int, MapPoint>?): List<List<MapPoint>> {
    fun place(index: Int) = if (index == hold?.first) hold.second else points[index]
    return lines.indices.filter { !lines[it].isRoad || touches(it, hold?.first) }.map { i ->
        val way = lines[i].points.takeUnless { it.isEmpty() || touches(i, hold?.first) }
        way ?: listOf(place(i), place((i + 1) % points.size))
    }
}

internal fun MapLibreMap.configureForPlanner() {
    uiSettings.apply {
        isRotateGesturesEnabled = false
        isTiltGesturesEnabled = false
        isCompassEnabled = false
        isLogoEnabled = false
        isAttributionEnabled = false
    }
    setMinZoomPreference(WORLD_ZOOM)
    setMaxZoomPreference(OfflineMapZoom.MAX)
}

/** Length on the ground of [px] on the screen, at [at]. */
private fun MapLibreMap.meters(at: MapPoint, px: Float): Double {
    val screen = projection.toScreenLocation(at.toLatLng())
    val beside = projection.fromScreenLocation(PointF(screen.x + px, screen.y))
    return at.toLatLng().distanceTo(beside)
}

internal const val WORLD_ZOOM = 1.0
private const val RESIZE_MS = 150L

/** The title and one line of text lie over the map. */
private val COVERED_TOP = 116.dp

/** Half a fingertip. */
private val FINGER_RADIUS = 24.dp
private val PROGRESS_INSET = 12.dp
