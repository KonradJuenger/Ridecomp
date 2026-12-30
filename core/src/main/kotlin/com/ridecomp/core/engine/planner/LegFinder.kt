package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.elevation.RouteProfile
import com.ridecomp.core.engine.geo.GeoMath
import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.RoadTileSource
import com.ridecomp.core.source.TerrainSource
import com.ridecomp.core.util.runCatchingCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * How two waypoints are joined: over the roads ([ROAD]), the shortest way although it goes against one-way roads
 * ([DIRECT]), or by a straight line: chosen ([CHOSEN]), or for the reason the others name.
 */
public enum class LegKind {
    ROAD,
    NO_MAP,
    OFF_ROAD,
    NO_WAY,
    TOO_FAR,
    DIRECT,
    CHOSEN,
    ;

    public val isStraight: Boolean get() = this != ROAD && this != DIRECT
}

/** The stretch between two waypoints, both included. */
public data class RouteLeg(
    val points: List<TrailPoint>,
    val distanceM: Double,
    val kind: LegKind,
    /** The wrong way on one-way roads: there the bicycle is pushed (T41.7). */
    val walkedM: Double = 0.0,
    /** Over main roads (T41.4); null when unknown, e.g. of a saved route. */
    val mainRoadM: Double? = null,
)

/**
 * Finds the roads between waypoints in the offline maps (T31.1, D-266): no internet, and no position leaves the phone.
 * Keeps the roads read last, so tapping on in the same area is quick; [release] lets them go.
 */
public class LegFinder(
    private val roads: RoadTileSource,
    private val terrain: TerrainSource,
    private val dispatchers: DispatcherProvider,
) {
    /** One search at a time: two sets of roads would not fit a small phone. */
    private val mutex = Mutex()
    private var area: RoadArea? = null

    /** Where a tap lands: on the nearest road within [maxM], else where it was. */
    public suspend fun place(tap: TrailPoint, maxM: Double): TrailPoint = search {
        (roadsFor(tap, tap) as? RoadLoad.Loaded)?.area?.placeNear(tap, maxM) ?: tap
    }

    /** The best way over the roads from one [place] to another. */
    public suspend fun leg(from: TrailPoint, to: TrailPoint, style: RouteStyle = RouteStyle.BALANCED): RouteLeg =
        search {
            if (distanceM(from, to) > PlannerConfig.MAX_LEG_M) {
                straight(from, to, LegKind.TOO_FAR)
            } else {
                when (val roads = roadsFor(from, to)) {
                    is RoadLoad.Loaded -> {
                        val leg = over(roads.area, from, to, style)
                        if (mayBeShorterFarAway(leg, from, to)) roundFarAway(leg, from, to, style) else leg
                    }
                    RoadLoad.NoRoads -> straight(from, to, LegKind.NO_MAP)
                    RoadLoad.TooMany -> straight(from, to, LegKind.TOO_FAR)
                }
            }
        }

    /**
     * The shortest way, on foot where it goes against a one-way road (T41.7); toll roads stay closed. Without such a
     * way a straight line, with the reason.
     */
    public suspend fun direct(from: TrailPoint, to: TrailPoint): RouteLeg = search {
        val roads = if (distanceM(from, to) > PlannerConfig.MAX_LEG_M) RoadLoad.TooMany else roadsFor(from, to)
        when (roads) {
            is RoadLoad.Loaded -> roads.area.wayOnFoot(from, to)?.let { (way, walkedM) ->
                RouteLeg(way, lengthM(way), LegKind.DIRECT, walkedM)
            } ?: straight(from, to, LegKind.NO_WAY)
            RoadLoad.NoRoads -> straight(from, to, LegKind.NO_MAP)
            RoadLoad.TooMany -> straight(from, to, LegKind.TOO_FAR)
        }
    }

    /** Where the [place] would be on the other half of its divided road; null when there is no such half. */
    public suspend fun otherSide(place: TrailPoint): TrailPoint? = search {
        (roadsFor(place, place) as? RoadLoad.Loaded)?.area?.otherSide(place)
    }

    /** No way at all, or one so long that the roads beside the ones read may lead there sooner. */
    private fun mayBeShorterFarAway(leg: RouteLeg, from: TrailPoint, to: TrailPoint) = when (leg.kind) {
        LegKind.NO_WAY -> true
        LegKind.ROAD ->
            leg.distanceM > PlannerConfig.DETOUR_FACTOR * (distanceM(from, to) + PlannerConfig.MIN_MARGIN_M)
        else -> false
    }

    /** Round a river or a bay: over roads farther aside, else the [leg] itself. */
    private suspend fun roundFarAway(leg: RouteLeg, from: TrailPoint, to: TrailPoint, style: RouteStyle): RouteLeg {
        val far = within(PlannerConfig.FAR_MARGIN_M, leg, from, to, style)
        // Only without any way: so many roads take time to read.
        return if (far.kind == LegKind.NO_WAY) within(PlannerConfig.FARTHEST_MARGIN_M, far, from, to, style) else far
    }

    /** Over the roads up to [marginM] aside; the [leg] itself when they lead nowhere, or are too many to read. */
    private suspend fun within(
        marginM: Double,
        leg: RouteLeg,
        from: TrailPoint,
        to: TrailPoint,
        style: RouteStyle,
    ): RouteLeg {
        // Without an area there were too many roads nearer by.
        if (area?.covers(from, to, marginM) != false) return leg
        val roads = roadsFor(from, to, marginM) as? RoadLoad.Loaded
        return roads?.let { over(it.area, from, to, style) }?.takeIf { it.kind == LegKind.ROAD } ?: leg
    }

    private fun over(roads: RoadArea, from: TrailPoint, to: TrailPoint, style: RouteStyle): RouteLeg =
        roads.way(from, to, style) ?: straight(
            from,
            to,
            if (roads.isOnRoad(from) && roads.isOnRoad(to)) LegKind.NO_WAY else LegKind.OFF_ROAD,
        )

    /** Which of the [routes] the rider can choose from (T41.4), always the [chosen] one; climbs as they are shown. */
    internal suspend fun choices(routes: List<StyledRoute>, chosen: RouteStyle): List<RouteChoice> = search {
        val ascents = runCatchingCancellable {
            terrain.read { heights -> routes.associate { it.style to RouteProfile.of(it.line, heights).ascentM } }
        }.getOrNull().orEmpty()
        choicesFrom(routes, ascents, chosen)
    }

    public suspend fun release() {
        mutex.withLock { area = null }
    }

    private suspend fun <T> search(block: suspend () -> T): T =
        withContext(dispatchers.default) { mutex.withLock { block() } }

    /** Climb data that cannot be read is logged with the heights of the route; the roads are of use without it. */
    private suspend fun onTerrain(roads: RoadArea): RoadArea =
        runCatchingCancellable { terrain.read(roads::on) }.getOrNull() ?: roads

    private suspend fun roadsFor(
        from: TrailPoint,
        to: TrailPoint,
        minMarginM: Double = PlannerConfig.MIN_MARGIN_M,
    ): RoadLoad {
        area?.takeIf { it.covers(from, to, minMarginM) }?.let { return RoadLoad.Loaded(it) }
        // Let go first: both at once would take twice the memory.
        area = null
        val load = roads.read(MapBounds.around(from, to)) { RoadArea.load(from, to, minMarginM, it) }
            ?: RoadLoad.NoRoads
        return if (load is RoadLoad.Loaded) RoadLoad.Loaded(onTerrain(load.area).also { area = it }) else load
    }
}

internal fun lengthM(way: List<TrailPoint>): Double = way.zipWithNext(::distanceM).sum()

internal fun straight(from: TrailPoint, to: TrailPoint, kind: LegKind): RouteLeg =
    RouteLeg(listOf(from, to), distanceM(from, to), kind)

internal fun distanceM(a: TrailPoint, b: TrailPoint): Double = GeoMath.distanceM(a.latDeg, a.lonDeg, b.latDeg, b.lonDeg)
