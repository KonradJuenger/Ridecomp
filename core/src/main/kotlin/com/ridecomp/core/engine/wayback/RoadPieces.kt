package com.ridecomp.core.engine.wayback

import kotlin.math.max
import kotlin.math.min

/**
 * A straight piece of road in one [tile], in meters on the [TilePlane]. [isLink]: from [RoadLinks], a few meters of a
 * [kind] that is not known.
 */
internal class RoadPiece(
    val from: Spot,
    val to: Spot,
    val level: Int,
    val direction: RoadDirection,
    val tile: Pair<Int, Int>,
    val kind: RoadKind = RoadKind.MIDDLE,
    val isLink: Boolean = false,
) {
    /** End [index] (0 = [from], 1 = [to]) of this piece. */
    fun end(index: Int): Spot = if (index == 0) from else to
}

/** A position on the plane; [isLineEnd]: its road starts or stops here, [isAtEdge]: its tile cuts the road off here. */
internal class Spot(val x: Double, val y: Double, val isLineEnd: Boolean = false, val isAtEdge: Boolean = false)

/** The rideable roads of a tile with what the map lacks; empty when there is no such tile. */
internal fun TilePlane.pieces(tileX: Int, tileY: Int, source: RoadTiles): List<RoadPiece> {
    val roads = pieces(tileX, tileY, source.roads(tileX, tileY))
    return if (roads.isEmpty()) roads else roads + links(tileX, tileY, source.links.at(tileX, tileY))
}

private fun TilePlane.links(tileX: Int, tileY: Int, links: List<RoadLink>): List<RoadPiece> = links.map { link ->
    fun spot(corner: Corner) =
        Spot(xInTile(tileX, corner.x / LINK_UNITS), yInTile(tileY, corner.y / LINK_UNITS), isLineEnd = true)
    RoadPiece(
        from = spot(link.from),
        to = spot(link.to),
        level = 0,
        direction = if (link.isOneWay) RoadDirection.FORWARD else RoadDirection.BOTH,
        tile = tileX to tileY,
        isLink = true,
    )
}

/** The side of a tile in the units of [RoadLinks]. */
private const val LINK_UNITS = 4_096.0

/** The pieces of a tile's roads inside the tile: neighbours draw a little over each other's edge. */
private fun TilePlane.pieces(tileX: Int, tileY: Int, roads: List<RoadLine>): List<RoadPiece> {
    val tile = tileX to tileY
    return roads.flatMap { road ->
        val last = road.xs.lastIndex
        val inside = (1..last).map { clipToTile(road, it) }

        // Also cut off: a road that bends exactly on the edge, with the piece before or after the bend outside.
        fun isOutside(i: Int) = i in 1..last && inside[i - 1] == null
        (1..last).mapNotNull { i ->
            inside[i - 1]?.let { (start, stop) ->
                fun spot(part: Double, isLineEnd: Boolean, isAtEdge: Boolean) = Spot(
                    x = xInTile(tileX, road.xs[i - 1] + part * (road.xs[i] - road.xs[i - 1])),
                    y = yInTile(tileY, road.ys[i - 1] + part * (road.ys[i] - road.ys[i - 1])),
                    isLineEnd = isLineEnd,
                    isAtEdge = isAtEdge,
                )
                RoadPiece(
                    from = spot(start, isLineEnd = i == 1 && start == 0.0, isAtEdge = start > 0.0 || isOutside(i - 1)),
                    to = spot(stop, isLineEnd = i == last && stop == 1.0, isAtEdge = stop < 1.0 || isOutside(i + 1)),
                    level = road.level,
                    direction = road.direction,
                    tile = tile,
                    kind = road.kind,
                )
            }
        }
    }
}

/** Part of the line to point [i] of [road] that lies in the tile (Liang–Barsky); null when none does. */
private fun clipToTile(road: RoadLine, i: Int): Pair<Double, Double>? {
    val dx = road.xs[i] - road.xs[i - 1]
    val dy = road.ys[i] - road.ys[i - 1]
    var start = 0.0
    var stop = 1.0
    fun cut(step: Double, room: Double) {
        when {
            step < 0 -> start = max(start, room / step)
            step > 0 -> stop = min(stop, room / step)
            room < 0 -> stop = -1.0
        }
    }
    cut(-dx, road.xs[i - 1])
    cut(dx, 1 - road.xs[i - 1])
    cut(-dy, road.ys[i - 1])
    cut(dy, 1 - road.ys[i - 1])
    return if (start < stop) start to stop else null
}
