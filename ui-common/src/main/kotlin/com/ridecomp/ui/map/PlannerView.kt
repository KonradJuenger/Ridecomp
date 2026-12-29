package com.ridecomp.ui.map

import android.graphics.PointF
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap

/**
 * Where the planner's map looks (T41.8). A panel covers the lower [coveredPx] of the map without resizing it, so the
 * map stays in place when the panel moves. The middle of the view is that of the part above the panel.
 */
internal class PlannerView(
    private val map: MapLibreMap,
    private val coveredPx: () -> Int,
    /** In the corner right above the panel. */
    private val buttonsPx: () -> IntSize,
) {
    fun show(camera: PlannerCamera, tiltDeg: Double) {
        when (camera) {
            is PlannerCamera.Place -> show(camera.at, START_ZOOM, tiltDeg)
            is PlannerCamera.Area -> show(camera, tiltDeg)
            PlannerCamera.Country -> show(INDONESIA, COUNTRY_ZOOM, tiltDeg)
        }
    }

    fun show(at: MapPoint, zoom: Double, tiltDeg: Double) =
        map.moveCamera(CameraUpdateFactory.newCameraPosition(from(at.toLatLng()).zoom(zoom).tilt(tiltDeg).build()))

    private fun show(area: PlannerCamera.Area, tiltDeg: Double) {
        val bounds = LatLngBounds.Builder()
            .include(area.southWest.toLatLng())
            .include(area.northEast.toLatLng())
            .build()
        val heightPx = map.height - coveredPx()
        // Clear of the header above and the buttons at the right.
        val side = (map.width * AREA_SIDE).toInt()
        val margins = intArrayOf(
            side,
            (heightPx * AREA_TOP).toInt(),
            buttonsPx().width + side / 2,
            (heightPx * AREA_SIDE).toInt() + coveredPx(),
        )
        map.getCameraForLatLngBounds(bounds, margins, NORTH_DEG, tiltDeg)?.let {
            map.moveCamera(CameraUpdateFactory.newCameraPosition(it))
        }
        settle()
    }

    fun tilt(tiltDeg: Double) {
        val target = map.cameraPosition.target ?: return
        map.animateCamera(CameraUpdateFactory.newCameraPosition(from(target).tilt(tiltDeg).build()))
    }

    /** The panel has moved: a new middle, the same picture. Tilted there is no such middle; the next move sets it. */
    fun settle() {
        val now = map.cameraPosition
        val target = now.target ?: return
        val old = now.padding ?: DoubleArray(SIDES)
        val new = margins()
        if (now.tilt > 0 || new.indices.all { abs(new[it] - old[it]) < 1 }) return
        // From the middle MapLibre has now: it rounds the size of the map, which would move it a bit each time.
        val middle = map.projection.toScreenLocation(target)
        fun moved(before: Int, after: Int) = ((new[before] - new[after] - old[before] + old[after]) / 2).toFloat()
        middle.offset(moved(LEFT, RIGHT), moved(TOP, BOTTOM))
        val same = map.projection.fromScreenLocation(middle)
        map.moveCamera(CameraUpdateFactory.newCameraPosition(from(same).build()))
    }

    /** Moves the map when [at] lies outside it, or under what covers its top or bottom or the buttons. */
    fun keepInView(at: MapPoint, coveredTopPx: Float, edgePx: Float) {
        val point = map.projection.toScreenLocation(at.toLatLng())
        val bottomPx = map.height - coveredPx()
        val isInside = point.x in edgePx..map.width - edgePx && point.y in coveredTopPx + edgePx..bottomPx - edgePx
        val buttons = buttonsPx()
        val isUnderButtons =
            point.x > map.width - buttons.width - edgePx && point.y > bottomPx - buttons.height - edgePx
        if (isInside && !isUnderButtons) return
        val target = map.projection.fromScreenLocation(PointF(point.x, point.y - coveredTopPx / 2))
        map.animateCamera(CameraUpdateFactory.newCameraPosition(from(target).build()))
    }

    private fun from(target: LatLng) = CameraPosition.Builder(map.cameraPosition).target(target).padding(margins())

    private fun margins() = doubleArrayOf(0.0, 0.0, 0.0, coveredPx().toDouble())

    private companion object {
        const val START_ZOOM = 14.0
        const val COUNTRY_ZOOM = 4.0
        const val NORTH_DEG = 0.0
        const val AREA_SIDE = 0.12f
        const val AREA_TOP = 0.28f

        /** Places in the margins. */
        const val LEFT = 0
        const val TOP = 1
        const val RIGHT = 2
        const val BOTTOM = 3
        const val SIDES = 4
        val INDONESIA = MapPoint(-2.5, 118.0)
    }
}
