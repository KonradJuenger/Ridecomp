package com.ridecomp.core.engine.wayback

import java.util.PriorityQueue
import kotlin.math.cos
import kotlin.math.hypot

/** Roads as nodes and one-way edges; built by [RoadJoiner]. Positions are meters on the [TilePlane]. */
internal class RoadNetwork private constructor(val xs: DoubleArray, val ys: DoubleArray, val edges: List<Edge>) {
    /** [isAgainst]: the wrong way on a one-way road, on foot. */
    class Edge(val from: Int, val to: Int, val lengthM: Double, val kind: RoadKind, val isAgainst: Boolean = false)

    /** Edges leaving a node, chained: [firstEdge] of the node, then [nextEdge] of the edge; -1 ends. */
    private val firstEdge = IntArray(xs.size) { NONE }
    private val nextEdge = IntArray(edges.size) { NONE }

    init {
        edges.forEachIndexed { index, edge ->
            nextEdge[index] = firstEdge[edge.from]
            firstEdge[edge.from] = index
        }
    }

    /**
     * The cheapest way from the road nearest to ([x], [y]). [gain] tells how much a node is worth as the goal, at
     * most [maxGain]; null when it is no goal. The points start on that road and end at the goal; null when no
     * road is near or no goal can be reached.
     */
    fun wayFrom(x: Double, y: Double, maxGain: Double, gain: (x: Double, y: Double) -> Double?): List<Spot>? {
        val search = Search()
        val start = search.startNear(x, y) ?: return null
        var best = NONE
        var bestCost = Double.MAX_VALUE
        var node = search.next()
        // Farther nodes cannot win any more once even the highest gain would not make up for the distance.
        while (node != NONE && search.distances[node] - maxGain < bestCost) {
            if (firstEdge[node] != NONE || search.previous[node] != NONE) {
                val cost = gain(xs[node], ys[node])?.let { search.distances[node] - it }
                if (cost != null && cost < bestCost) {
                    bestCost = cost
                    best = node
                }
            }
            search.leave(node)
            node = search.next()
        }
        return if (best == NONE) null else listOf(start) + search.pathTo(best)
    }

    /** Every edge that leaves [node]. */
    inline fun forEachFrom(node: Int, action: (edge: Int) -> Unit) {
        var edge = firstEdge[node]
        while (edge != NONE) {
            action(edge)
            edge = nextEdge[edge]
        }
    }

    /** The nearest place on a road within [maxM]; roads that lead nowhere are passed over. */
    fun placeNear(x: Double, y: Double, maxM: Double): Spot? {
        var nearest: Edge? = null
        var nearestM = maxM
        for (edge in edges) {
            val part = partOf(edge, x, y)
            val awayM = hypot(xAt(edge, part) - x, yAt(edge, part) - y)
            if (awayM <= nearestM && groupLengthsM[groups[edge.from]] >= MIN_GROUP_M) {
                nearest = edge
                nearestM = awayM
            }
        }
        return nearest?.let { edge -> partOf(edge, x, y).let { Spot(xAt(edge, it), yAt(edge, it)) } }
    }

    fun isOnRoad(place: Spot): Boolean = edgesAt(place).isNotEmpty()

    /**
     * The numbers of the roads at a [place], both directions. Junctions shift the ends of roads a little, not the same
     * in every network: the nearest road counts then.
     */
    fun edgesAt(place: Spot): List<Int> {
        val awayM = DoubleArray(edges.size) { i ->
            val part = partOf(edges[i], place.x, place.y)
            hypot(xAt(edges[i], part) - place.x, yAt(edges[i], part) - place.y)
        }
        val nearestM = awayM.minOrNull()?.takeIf { it <= WayBackConfig.JOIN_END_M } ?: return emptyList()
        return awayM.indices.filter { awayM[it] <= nearestM + SAME_JUNCTION_M }
    }

    /** The same roads, with the wrong way on one-way roads for who pushes the bicycle (T41.7). */
    fun onFoot(): RoadNetwork = RoadNetwork(
        xs,
        ys,
        edges + edges.filter(::isOneWay).map { Edge(it.to, it.from, it.lengthM, it.kind, isAgainst = true) },
    )

    /**
     * The same place on the other half of a divided road: a one-way road beside this one, within [maxM], that runs the
     * other way (T41.7). Null when the road here has no other half.
     */
    fun otherSideOf(place: Spot, maxM: Double): Spot? {
        val here = edgesAt(place).map { edges[it] }
        if (here.isEmpty() || here.any { !isOneWay(it) }) return null
        fun runsBack(edge: Edge): Boolean = here.all { mine ->
            val inX = xs[mine.to] - xs[mine.from]
            val inY = ys[mine.to] - ys[mine.from]
            val outX = xs[edge.to] - xs[edge.from]
            val outY = ys[edge.to] - ys[edge.from]
            inX * outX + inY * outY < OPPOSITE * mine.lengthM * edge.lengthM
        }
        return edges.asSequence()
            .filter { edge -> awayFrom(edge, place) <= maxM && isOneWay(edge) && runsBack(edge) }
            .minByOrNull { awayFrom(it, place) }
            ?.let { edge -> partOf(edge, place).let { Spot(xAt(edge, it), yAt(edge, it)) } }
    }

    private fun isOneWay(edge: Edge): Boolean {
        forEachFrom(edge.to) { if (edges[it].to == edge.from) return false }
        return true
    }

    private fun awayFrom(edge: Edge, place: Spot): Double {
        val part = partOf(edge, place)
        return hypot(xAt(edge, part) - place.x, yAt(edge, part) - place.y)
    }

    /** Which nodes are connected at all: a number per node. */
    private val groups: IntArray by lazy {
        IntArray(xs.size) { it }.also { groups ->
            fun root(node: Int): Int {
                var at = node
                while (groups[at] != at) {
                    groups[at] = groups[groups[at]]
                    at = groups[at]
                }
                return at
            }
            edges.forEach { groups[root(it.from)] = root(it.to) }
            for (node in groups.indices) groups[node] = root(node)
        }
    }

    /** Length of the roads per group; two-way roads count twice. */
    private val groupLengthsM: DoubleArray by lazy {
        DoubleArray(xs.size).also { lengths -> edges.forEach { lengths[groups[it.from]] += it.lengthM } }
    }

    /** One run of Dijkstra's algorithm. */
    private inner class Search {
        val distances = DoubleArray(xs.size) { Double.MAX_VALUE }
        val previous = IntArray(xs.size) { NONE }
        private val isDone = BooleanArray(xs.size)
        private val queue = PriorityQueue<Reached>()

        fun startNear(x: Double, y: Double): Spot? {
            fun distance(edge: Edge): Double {
                val part = partOf(edge, x, y)
                return hypot(xAt(edge, part) - x, yAt(edge, part) - y)
            }
            val nearest = edges.minByOrNull(::distance)?.takeIf { distance(it) <= WayBackConfig.MAX_TO_ROAD_M }
                ?: return null
            val distanceM = distance(nearest)
            // Both directions of the road, or both roads at a junction.
            edges.filter { distance(it) <= distanceM + SAME_ROAD_M }.forEach { edge ->
                reach(edge.to, NONE, (1 - partOf(edge, x, y)) * edge.lengthM)
            }
            return partOf(nearest, x, y).let { Spot(xAt(nearest, it), yAt(nearest, it)) }
        }

        fun next(): Int {
            var reached = queue.poll()
            while (reached != null && isDone[reached.index]) reached = queue.poll()
            return reached?.index?.also { isDone[it] = true } ?: NONE
        }

        fun leave(node: Int) {
            forEachFrom(node) { reach(edges[it].to, node, distances[node] + edges[it].lengthM) }
        }

        fun pathTo(goal: Int): List<Spot> = generateSequence(goal) { previous[it].takeIf { node -> node != NONE } }
            .map { Spot(xs[it], ys[it]) }
            .toList()
            .asReversed()

        fun reach(node: Int, from: Int, distanceM: Double) {
            if (distanceM >= distances[node]) return
            distances[node] = distanceM
            previous[node] = from
            queue += Reached(node, distanceM)
        }
    }

    /** How far along [edge] the [place] is, 0..1. */
    fun partOf(edge: Edge, place: Spot): Double = partOf(edge, place.x, place.y)

    private fun partOf(edge: Edge, x: Double, y: Double) =
        partNearest(x, y, xs[edge.from], ys[edge.from], xs[edge.to], ys[edge.to])

    private fun xAt(edge: Edge, part: Double) = xs[edge.from] + part * (xs[edge.to] - xs[edge.from])

    private fun yAt(edge: Edge, part: Double) = ys[edge.from] + part * (ys[edge.to] - ys[edge.from])

    class Builder(private val xs: DoubleArray, private val ys: DoubleArray) {
        private val edges = ArrayList<Edge>()

        fun add(from: Int, to: Int, direction: RoadDirection, kind: RoadKind) {
            val lengthM = hypot(xs[to] - xs[from], ys[to] - ys[from])
            if (direction != RoadDirection.BACKWARD) edges += Edge(from, to, lengthM, kind)
            if (direction != RoadDirection.FORWARD) edges += Edge(to, from, lengthM, kind)
        }

        fun build() = RoadNetwork(xs, ys, edges)
    }

    companion object {
        const val NONE = -1

        /** Lines this much farther than the nearest one are the same road: its other direction. */
        private const val SAME_ROAD_M = 0.5

        /** For a place that was put on a road: all roads that meet at a junction there count too (T32.6). */
        private const val SAME_JUNCTION_M = 1.5

        /** Less than 45 degrees from the opposite direction. */
        private val OPPOSITE = -cos(Math.toRadians(45.0))

        /** Shorter bits of road, not connected to others, are no use for a route. */
        private const val MIN_GROUP_M = 1_000.0
    }
}

/** An entry of a search's queue: a node or an edge, the nearest first. */
internal class Reached(val index: Int, val orderM: Double) : Comparable<Reached> {
    override fun compareTo(other: Reached): Int = orderM.compareTo(other.orderM)
}
