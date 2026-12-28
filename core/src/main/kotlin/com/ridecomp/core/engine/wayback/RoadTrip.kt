package com.ridecomp.core.engine.wayback

import java.util.PriorityQueue
import kotlin.math.cos
import kotlin.math.hypot

/** A way over the roads, both ends included. */
internal class RoadWay(val spots: List<Spot>, val lengthM: Double)

/** Ways between two places on the [roads]; one-way roads are only ridden their way. */
internal class RoadTrip(private val roads: RoadNetwork, private val from: Spot, private val to: Spot) {
    private val edges = roads.edges
    private val starts = roads.edgesAt(from)
    private val goals = roads.edgesAt(to)

    /** The cheapest way; null when none leads there. */
    fun way(costs: RideCosts): RoadWay? {
        val isDirect = starts.any { it in goals && roads.partOf(edges[it], from) <= roads.partOf(edges[it], to) }
        return if (isDirect) RoadWay(listOf(from, to), hypot(to.x - from.x, to.y - from.y)) else Search(costs).way()
    }

    /**
     * Dijkstra's algorithm over edges, not nodes: what a turn costs depends on the road before it. It looks towards the
     * goal first (A*).
     */
    private inner class Search(private val costs: RideCosts) {
        private val spentM = DoubleArray(edges.size) { Double.MAX_VALUE }
        private val previous = IntArray(edges.size) { NONE }
        private val hasTurned = BooleanArray(edges.size)
        private val isDone = BooleanArray(edges.size)
        private val queue = PriorityQueue<Reached>()

        fun way(): RoadWay? {
            for (edge in starts) {
                reach(edge, NONE, (1 - roads.partOf(edges[edge], from)) * costs.of(edges[edge]), isTurn = false)
            }
            var best = NONE
            var bestM = Double.MAX_VALUE
            var bestGoal = NONE
            while (true) {
                val reached = queue.poll()?.takeIf { it.orderM < bestM } ?: break
                val edge = reached.index
                if (isDone[edge]) continue
                isDone[edge] = true
                val onward = onwardFrom(edge)
                roads.forEachFrom(edges[edge].to) { next ->
                    // Turning round never helps: a trip starts on both directions of its road.
                    if (edges[next].to == edges[edge].from) return@forEachFrom
                    val isTurn = costs.turnM > 0 && onward > 1 && isTurn(edge, next)
                    val beforeM = spentM[edge] + if (isTurn) costs.turnM else 0.0
                    if (next in goals) {
                        val allM = beforeM + roads.partOf(edges[next], to) * costs.of(edges[next])
                        if (allM < bestM) {
                            best = edge
                            bestM = allM
                            bestGoal = next
                        }
                    }
                    reach(next, edge, beforeM + costs.of(edges[next]), isTurn)
                }
            }
            return if (best == NONE) null else wayOver(best, bestGoal)
        }

        private fun reach(edge: Int, before: Int, costM: Double, isTurn: Boolean) {
            if (costM >= spentM[edge]) return
            spentM[edge] = costM
            previous[edge] = before
            hasTurned[edge] = isTurn
            queue += Reached(edge, costM + hypot(roads.xs[edges[edge].to] - to.x, roads.ys[edges[edge].to] - to.y))
        }

        private fun wayOver(last: Int, goal: Int): RoadWay {
            val ridden = generateSequence(last) { previous[it].takeIf { edge -> edge != NONE } }.toList().asReversed()
            val lengthM = ridden.sumOf { edges[it].lengthM } -
                roads.partOf(edges[ridden.first()], from) * edges[ridden.first()].lengthM +
                roads.partOf(edges[goal], to) * edges[goal].lengthM
            val nodes = ridden.map { edges[it].to }
            return RoadWay(listOf(from) + nodes.map { Spot(roads.xs[it], roads.ys[it]) } + to, lengthM)
        }

        /** Two turns close together are one: a staggered junction, or a small roundabout. */
        private fun isTurn(edge: Int, next: Int): Boolean {
            val node = edges[edge].to
            var at = edge
            var sinceM = 0.0
            while (at != NONE && sinceM < ONE_TURN_M) {
                if (hasTurned[at]) return false
                sinceM += edges[at].lengthM
                at = previous[at]
            }
            val start = startOfRoadTo(edge)
            val end = endOfRoadFrom(next)
            val inX = roads.xs[node] - roads.xs[start]
            val inY = roads.ys[node] - roads.ys[start]
            val outX = roads.xs[end] - roads.xs[node]
            val outY = roads.ys[end] - roads.ys[node]
            return inX * outX + inY * outY < STRAIGHT * hypot(inX, inY) * hypot(outX, outY)
        }

        /** Where the last [HEADING_M] before a junction began, or the junction before it: short pieces are inexact. */
        private fun startOfRoadTo(edge: Int): Int {
            var at = edge
            var lengthM = edges[at].lengthM
            while (lengthM < HEADING_M && previous[at] != NONE && onwardFrom(previous[at]) == 1) {
                at = previous[at]
                lengthM += edges[at].lengthM
            }
            return edges[at].from
        }
    }

    private fun endOfRoadFrom(edge: Int): Int {
        var at = edge
        var lengthM = edges[at].lengthM
        var pieces = 1
        while (lengthM < HEADING_M && pieces++ < MAX_HEADING_PIECES && onwardFrom(at) == 1) {
            val back = edges[at].from
            var next = NONE
            roads.forEachFrom(edges[at].to) { if (edges[it].to != back) next = it }
            at = next
            lengthM += edges[at].lengthM
        }
        return edges[at].to
    }

    /** How many ways there are to go on after [edge], without turning round. */
    private fun onwardFrom(edge: Int): Int {
        val back = edges[edge].from
        var count = 0
        roads.forEachFrom(edges[edge].to) { if (edges[it].to != back) count++ }
        return count
    }

    private companion object {
        const val NONE = RoadNetwork.NONE

        /** Turns closer together than this count once. */
        const val ONE_TURN_M = 30.0

        /** The direction of a road at a junction is taken over this length. */
        const val HEADING_M = 15.0

        /** Against damaged maps with pieces without a length. */
        const val MAX_HEADING_PIECES = 10

        /** Less than 45 degrees to the side is straight on. */
        val STRAIGHT = cos(Math.toRadians(45.0))
    }
}
