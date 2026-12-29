package com.ridecomp.core.engine.wayback

import java.util.PriorityQueue
import kotlin.math.cos
import kotlin.math.hypot

/** A way over the roads, both ends included; [parts] = the roads it takes and how far. */
internal class RoadWay(val spots: List<Spot>, parts: List<Pair<RoadNetwork.Edge, Double>>) {
    val lengthM: Double = parts.sumOf { (_, lengthM) -> lengthM }

    /** The wrong way on one-way roads. */
    val againstM: Double = parts.sumOf { (edge, lengthM) -> if (edge.isAgainst) lengthM else 0.0 }
}

/** Ways between two places on the [roads]. */
internal class RoadTrip(private val roads: RoadNetwork, private val from: Spot, private val to: Spot) {
    private val edges = roads.edges
    private val starts = roads.edgesAt(from)
    private val goals = roads.edgesAt(to)

    /** The cheapest way; null when none leads there. Between two places on one straight piece of road: along it. */
    fun way(costs: RideCosts): RoadWay? {
        val lengthM = hypot(to.x - from.x, to.y - from.y)
        val along = starts.filter { it in goals && roads.partOf(edges[it], from) <= roads.partOf(edges[it], to) }
            .map { edges[it] }
            .minByOrNull { it.isAgainst }
        val direct = along?.let { RoadWay(listOf(from, to), listOf(it to lengthM)) }
        // Against a one-way road, its other half may be the better way.
        val isAllowed = along != null && !along.isAgainst
        return if (isAllowed) direct else Search(costs, lengthM.takeIf { along != null }).way() ?: direct
    }

    /**
     * Dijkstra's algorithm over edges, not nodes: what a turn costs depends on the road before it. It looks towards the
     * goal first (A*). Nothing is found when it would cost as much as going [againstM] the wrong way.
     *
     * Only the cheapest way to each edge is kept. One that costs a little more but has just turned could be cheaper
     * after the next turn, see [ONE_TURN_M]; keeping both changes 4% of the routes in `RouteSamplesTest`, and hardly
     * the number of turns.
     */
    private inner class Search(private val costs: RideCosts, againstM: Double?) {
        private val spentM = DoubleArray(edges.size) { Double.MAX_VALUE }
        private val previous = IntArray(edges.size) { NONE }

        /** From the last turn that counted to the end of the edge. */
        private val sinceTurnM = DoubleArray(edges.size) { Double.MAX_VALUE }
        private val isDone = BooleanArray(edges.size)
        private val queue = PriorityQueue<Reached>()
        private var last = NONE
        private var goal = NONE
        private var allM = againstM?.let { it * RideCosts.AGAINST } ?: Double.MAX_VALUE

        fun way(): RoadWay? {
            for (edge in starts) {
                reach(edge, NONE, (1 - roads.partOf(edges[edge], from)) * costs.of(edges[edge]), isTurn = false)
            }
            while (true) {
                val edge = queue.poll()?.takeIf { it.orderM < allM }?.index ?: break
                if (!isDone[edge]) goOnFrom(edge)
            }
            return if (last == NONE) null else wayOver()
        }

        private fun goOnFrom(edge: Int) {
            isDone[edge] = true
            // Two turns close together are one: a staggered junction, or a small roundabout.
            val canTurn = costs.turnM > 0 && sinceTurnM[edge] >= ONE_TURN_M && onwardFrom(edge) > 1
            roads.forEachFrom(edges[edge].to) { next ->
                // Turning round never helps: a trip starts on both directions of its road.
                if (edges[next].to != edges[edge].from) {
                    val isTurn = canTurn && isTurn(edge, next)
                    val beforeM = spentM[edge] + if (isTurn) costs.turnM else 0.0
                    val nextM = costs.of(edges[next])
                    if (next in goals) arrive(edge, next, beforeM + roads.partOf(edges[next], to) * nextM)
                    reach(next, edge, beforeM + nextM, isTurn)
                }
            }
        }

        private fun arrive(edge: Int, onGoal: Int, costM: Double) {
            if (costM >= allM) return
            last = edge
            goal = onGoal
            allM = costM
        }

        private fun reach(edge: Int, before: Int, costM: Double, isTurn: Boolean) {
            if (costM >= spentM[edge]) return
            spentM[edge] = costM
            previous[edge] = before
            val beforeM = if (before == NONE) Double.MAX_VALUE else sinceTurnM[before]
            sinceTurnM[edge] = edges[edge].lengthM + if (isTurn) 0.0 else beforeM
            queue += Reached(edge, costM + hypot(roads.xs[edges[edge].to] - to.x, roads.ys[edges[edge].to] - to.y))
        }

        private fun wayOver(): RoadWay {
            val ridden = generateSequence(last) { previous[it].takeIf { edge -> edge != NONE } }.toList().asReversed()
            val parts = ridden.mapIndexed { i, edge ->
                val skipped = if (i == 0) roads.partOf(edges[edge], from) else 0.0
                edges[edge] to (1 - skipped) * edges[edge].lengthM
            }
            val nodes = ridden.map { edges[it].to }
            return RoadWay(
                spots = listOf(from) + nodes.map { Spot(roads.xs[it], roads.ys[it]) } + to,
                parts = parts + (edges[goal] to roads.partOf(edges[goal], to) * edges[goal].lengthM),
            )
        }

        private fun isTurn(edge: Int, next: Int): Boolean {
            val node = edges[edge].to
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
