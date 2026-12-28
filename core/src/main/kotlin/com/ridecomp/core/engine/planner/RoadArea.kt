package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.RideCosts
import com.ridecomp.core.engine.wayback.RoadJoiner
import com.ridecomp.core.engine.wayback.RoadNetwork
import com.ridecomp.core.engine.wayback.RoadPiece
import com.ridecomp.core.engine.wayback.RoadTiles
import com.ridecomp.core.engine.wayback.RoadTrip
import com.ridecomp.core.engine.wayback.RoadWay
import com.ridecomp.core.engine.wayback.Spot
import com.ridecomp.core.engine.wayback.TilePlane
import com.ridecomp.core.engine.wayback.pieces
import kotlin.math.hypot
import kotlin.math.max

/** What was read for a stretch: its roads, or why there are none. */
internal sealed interface RoadLoad {
    class Loaded(val area: RoadArea) : RoadLoad

    data object NoRoads : RoadLoad

    /** More than a small phone can hold. */
    data object TooMany : RoadLoad
}

/** The roads around one stretch of a planned route (T31.1); kept for the next stretch when it is nearby. */
internal class RoadArea private constructor(
    private val plane: TilePlane,
    private val tiles: Set<Pair<Int, Int>>,
    private val network: RoadNetwork,
) {
    /** True when the roads between these places are here. */
    fun covers(from: TrailPoint, to: TrailPoint, minMarginM: Double): Boolean =
        tiles.containsAll(plane.tilesFor(from, to, minMarginM))

    /** The place on the nearest road; null when no road is close. */
    fun placeNear(point: TrailPoint, maxM: Double): TrailPoint? =
        network.placeNear(plane.x(point.lonDeg), plane.y(point.latDeg), maxM)
            ?.let { plane.point(it.x, it.y) }

    fun isOnRoad(point: TrailPoint): Boolean = network.isOnRoad(plane.spot(point))

    /** Along the roads, from and to places from [placeNear]; null when no road leads there. */
    fun way(from: TrailPoint, to: TrailPoint, style: RouteStyle): List<TrailPoint>? =
        way(RoadTrip(network, plane.spot(from), plane.spot(to)), style)?.spots?.let { way ->
            // The ends as they came, not rounded: the next leg starts at the same place.
            listOf(from) + way.subList(1, way.lastIndex).map { plane.point(it.x, it.y) } + to
        }

    /** The best way for the [style] that is not much longer than the shortest one. */
    private fun way(trip: RoadTrip, style: RouteStyle): RoadWay? {
        val shortest = trip.way(RideCosts.SHORTEST)
        if (shortest == null || style == RouteStyle.SHORTEST) return shortest
        val maxM = shortest.lengthM * PlannerConfig.MAX_LONGER + PlannerConfig.MAX_LONGER_M
        return sequenceOf(style.costs, style.costs.halved()).map(trip::way).firstOrNull {
            it != null &&
                it.lengthM <= maxM
        }
            ?: shortest
    }

    companion object {
        /** CPU work and file reads. */
        fun load(from: TrailPoint, to: TrailPoint, minMarginM: Double, source: RoadTiles): RoadLoad {
            val plane = TilePlane(from.latDeg, from.lonDeg)
            val tiles = plane.tilesFor(from, to, minMarginM)
            val pieces = ArrayList<RoadPiece>()
            for ((x, y) in tiles) {
                pieces += plane.pieces(x, y, source)
                if (pieces.size > PlannerConfig.MAX_PIECES) return RoadLoad.TooMany
            }
            return if (pieces.isEmpty()) {
                RoadLoad.NoRoads
            } else {
                RoadLoad.Loaded(RoadArea(plane, tiles.toSet(), RoadJoiner(pieces).join()))
            }
        }

        private fun TilePlane.spot(point: TrailPoint) = Spot(x(point.lonDeg), y(point.latDeg))

        private fun TilePlane.tilesFor(from: TrailPoint, to: TrailPoint, minMarginM: Double): List<Pair<Int, Int>> {
            val a = spot(from)
            val b = spot(to)
            val marginM = max(minMarginM, hypot(b.x - a.x, b.y - a.y) * PlannerConfig.MARGIN_PART)
            return tilesAlong(a.x, a.y, b.x, b.y, marginM)
        }
    }
}
