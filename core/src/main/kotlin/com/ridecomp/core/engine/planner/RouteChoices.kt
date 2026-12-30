package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.TilePlane
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max

/**
 * One of the routes the rider can choose from (T41.4). [nameAt] = where its name goes on the map: on a long part it has
 * for itself, away from the other names; null without such a part.
 */
public data class RouteChoice(val style: RouteStyle, val route: PlannedRoute, val nameAt: TrailPoint?)

/** The route of one style; [mainRoadM] = how much of it goes over main roads. */
internal class StyledRoute(val style: RouteStyle, val route: PlannedRoute, val mainRoadM: Double) {
    val line: List<TrailPoint> by lazy { route.line() }
}

/**
 * The balanced route and those most unlike it that keep what their name promises; none when nothing is left to choose.
 * [ascents] as far as they are known. CPU work.
 */
internal fun choicesFrom(
    routes: List<StyledRoute>,
    ascents: Map<RouteStyle, Double?>,
    chosen: RouteStyle,
): List<RouteChoice> {
    val balanced = routes.first { it.style == RouteStyle.BALANCED }
    val plane = balanced.line.first().let { TilePlane(it.latDeg, it.lonDeg) }
    val traces = routes.associateWith { Trace(it.line, plane) }
    fun StyledRoute.apartM(other: StyledRoute) = traces.getValue(this).apartM(traces.getValue(other))
    fun StyledRoute.isUnlike(other: StyledRoute) =
        apartM(other) >= max(PlannerConfig.MIN_APART_M, route.distanceM * PlannerConfig.MIN_APART_PART)

    val shown = routes.filterTo(mutableListOf()) { it == balanced || it.style == chosen }
    routes.filter { it !in shown && it.keepsPromise(balanced, ascents) }
        .sortedByDescending { it.apartM(balanced) }
        .forEach { if (shown.size < PlannerConfig.MAX_CHOICES && shown.all(it::isUnlike)) shown += it }
    if (shown.size == 1) return emptyList()
    val sorted = shown.sortedBy { it.style }
    val places = sorted.map { route ->
        traces.getValue(route).placesForName(sorted.filter { it != route }.map(traces::getValue))
    }
    return sorted.zip(farApart(places)) { route, name ->
        RouteChoice(route.style, route.route, name?.let { plane.point(it.x, it.y) })
    }
}

/** One of its [places] for each name, as far from each other as they can be. */
private fun farApart(places: List<List<Trace.Place>>): List<Trace.Place?> =
    places.fold(listOf(emptyList<Trace.Place?>())) { picked, next ->
        picked.flatMap { names -> next.ifEmpty { listOf(null) }.map { names + it } }
    }.maxBy { names ->
        val known = names.filterNotNull()
        known.flatMapIndexed { i, name -> known.drop(i + 1).map { it.awayFrom(name) } }.minOrNull() ?: 0.0
    }

/** A name is wider than high: one above the other is as good as far beside it. */
private fun Trace.Place.awayFrom(other: Trace.Place) = hypot(x - other.x, (y - other.y) * NAME_SHAPE)

private const val NAME_SHAPE = 3

private fun StyledRoute.keepsPromise(balanced: StyledRoute, ascents: Map<RouteStyle, Double?>): Boolean {
    val balancedM = balanced.route.distanceM
    val moreMainRoad = mainRoadM / route.distanceM - balanced.mainRoadM / balancedM
    return when (style) {
        RouteStyle.BALANCED -> true
        RouteStyle.SHORTEST ->
            balancedM - route.distanceM >=
                max(PlannerConfig.MIN_SHORTER_M, balancedM * PlannerConfig.MIN_SHORTER_PART)
        RouteStyle.GENTLE -> {
            val ascentM = ascents[style]
            val balancedAscentM = ascents[RouteStyle.BALANCED]
            ascentM != null &&
                balancedAscentM != null &&
                balancedAscentM - ascentM >=
                max(PlannerConfig.MIN_GENTLER_M, balancedAscentM * PlannerConfig.MIN_GENTLER_PART)
        }
        RouteStyle.MAIN_ROADS -> moreMainRoad >= PlannerConfig.MIN_MAIN_ROAD_PART
        RouteStyle.SMALL_ROADS -> -moreMainRoad >= PlannerConfig.MIN_MAIN_ROAD_PART
    }
}

/** A line as places close together, to see where it leaves another one. */
private class Trace(line: List<TrailPoint>, plane: TilePlane) {
    class Place(val x: Double, val y: Double, val lengthM: Double)

    private val places: List<Place> = line.zipWithNext().flatMap { (a, b) ->
        val x = plane.x(a.lonDeg)
        val y = plane.y(a.latDeg)
        val dx = plane.x(b.lonDeg) - x
        val dy = plane.y(b.latDeg) - y
        val lengthM = hypot(dx, dy)
        val steps = ceil(lengthM / STEP_M).toInt()
        List(steps) { Place(x + dx * it / steps, y + dy * it / steps, lengthM / steps) }
    }
    private val byCell = places.groupBy { cell(it) }

    /** How much of it is not beside [other]. */
    fun apartM(other: Trace): Double = places.sumOf { if (other.passes(it)) 0.0 else it.lengthM }

    /** The middle of the longest part that is beside none of the [others], then more places on such long parts. */
    fun placesForName(others: List<Trace>): List<Place> {
        val parts = mutableListOf<IntRange>()
        var start = 0
        places.indices.forEach { i ->
            if (others.any { it.passes(places[i]) }) {
                if (i > start) parts += start until i
                start = i + 1
            }
        }
        if (start < places.size) parts += start..places.lastIndex
        parts.sortByDescending { it.count() }
        return parts.filter { it.count() * LONG_PART >= parts.first().count() }
            .take(MAX_PARTS)
            .flatMap { part -> NAME_PLACES.map { places[part.first + (part.count() * it).toInt()] } }
    }

    private fun passes(at: Place): Boolean = (-1..1).any { east ->
        (-1..1).any { south ->
            byCell[cell(at, east, south)].orEmpty().any {
                abs(it.x - at.x) <= PlannerConfig.APART_M && hypot(it.x - at.x, it.y - at.y) <= PlannerConfig.APART_M
            }
        }
    }

    /** One number for the square around [at], or the one so many squares beside it. */
    private fun cell(at: Place, east: Int = 0, south: Int = 0): Long =
        (square(at.x) + east) * ROW + square(at.y) + south

    private fun square(m: Double) = floor(m / PlannerConfig.APART_M).toLong()

    private companion object {
        const val STEP_M = 25.0

        /** The longest part is at most so many times as long. */
        const val LONG_PART = 3
        const val MAX_PARTS = 3
        val NAME_PLACES = listOf(0.5, 0.25, 0.75)

        /** More squares than from pole to pole. */
        const val ROW = 1_000_000L
    }
}
