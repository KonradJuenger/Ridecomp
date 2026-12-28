package com.ridecomp.core.engine.wayback

import kotlin.math.floor
import kotlin.math.hypot

/**
 * Finds the two parts of each road that the edge of a tile cuts in two (T32.5). An end only goes with the nearest end
 * in another tile that can be the same road, so the lanes of a divided road stay apart.
 */
internal class TileEdges(pieces: List<RoadPiece>) {
    /** [node] as numbered by [RoadJoiner]: 2i and 2i + 1 are the ends of piece i. */
    private class End(val node: Int, val spot: Spot, val piece: RoadPiece) {
        /** A one-way road is ridden towards this end. */
        val isWayOut = piece.direction == if (spot === piece.to) RoadDirection.FORWARD else RoadDirection.BACKWARD

        fun distanceM(other: End) = hypot(spot.x - other.spot.x, spot.y - other.spot.y)

        fun canGoOnIn(other: End): Boolean {
            val isTwoWay = piece.direction == RoadDirection.BOTH
            val isOtherTwoWay = other.piece.direction == RoadDirection.BOTH
            return piece.tile != other.piece.tile &&
                piece.level == other.piece.level &&
                isTwoWay == isOtherTwoWay &&
                (isTwoWay || isWayOut != other.isWayOut)
        }
    }

    private class Pairing(val a: End, val b: End, val distanceM: Double)

    private val squares: Map<Pair<Int, Int>, List<End>> = pieces
        .flatMapIndexed { i, piece ->
            listOf(End(2 * i, piece.from, piece), End(2 * i + 1, piece.to, piece)).filter { it.spot.isAtEdge }
        }
        .groupBy { square(it.spot.x) to square(it.spot.y) }
        .filterValues { it.size <= WayBackConfig.MAX_EDGE_ENDS_PER_SQUARE }

    /** Nearest first; every end is used once. */
    fun forEachPair(action: (nodeA: Int, nodeB: Int) -> Unit) {
        val used = HashSet<Int>()
        squares.flatMap { (square, ends) -> ends.flatMap { pairings(it, square) } }
            .sortedBy { it.distanceM }
            .forEach { pair ->
                if (pair.a.node !in used && pair.b.node !in used) {
                    used += pair.a.node
                    used += pair.b.node
                    action(pair.a.node, pair.b.node)
                }
            }
    }

    private fun pairings(end: End, square: Pair<Int, Int>): List<Pairing> =
        (square.first - 1..square.first + 1).flatMap { column ->
            (square.second - 1..square.second + 1).flatMap { row -> squares[column to row].orEmpty() }
        }.filter { it.node > end.node && end.canGoOnIn(it) }
            .map { Pairing(end, it, end.distanceM(it)) }
            .filter { it.distanceM <= WayBackConfig.JOIN_EDGE_M }

    private fun square(positionM: Double) = floor(positionM / WayBackConfig.JOIN_EDGE_M).toInt()
}
