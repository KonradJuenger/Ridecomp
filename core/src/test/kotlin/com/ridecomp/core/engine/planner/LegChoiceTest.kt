package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

/** Long ways round, and the way the rider chooses instead (T41.7). */
@OptIn(ExperimentalCoroutinesApi::class)
class LegChoiceTest {
    private val roads = FakeRoadTileSource()
    private val a = at(700, 510)
    private val b = at(1200, 490)

    private fun at(eastM: Int, southM: Int) = PlanPoint(place(eastM, southM))

    private fun place(eastM: Int, southM: Int): TrailPoint = Town.at(eastM.toDouble(), southM.toDouble())

    private fun TestScope.planner() = RoutePlanner(
        LegFinder(roads, FakeTerrainSource(), TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))),
    )

    private suspend fun RoutePlanner.found(plan: RoutePlan): PlannedRoute {
        while (findNext(plan)) yield()
        return now(plan)
    }

    /** Against its northern road the block is ridden all the way round. */
    private val oneWayBlock = Town.tiles(
        TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes")),
        TestRoad(500 to 1500, 1500 to 1500),
        TestRoad(500 to 500, 500 to 1500),
        TestRoad(1500 to 500, 1500 to 1500),
    )

    private suspend fun RoutePlanner.explained(plan: RoutePlan, asked: Int? = null): LegNote? {
        found(plan)
        var isFound = true
        while (isFound) isFound = findReason(plan, asked)
        return note(plan)
    }

    @Test
    fun `T41_7 - a long way round is explained, an ordinary leg is not`() = runTest {
        roads.tiles = oneWayBlock
        val planner = planner()
        val against = RoutePlan(listOf(b, a))
        planner.found(against)
        assertNull(planner.note(against))
        assertEquals(
            LegNote(0, LegChoice.ROADS, isAgainst = true, hasShorter = true),
            planner.explained(against),
        )
        assertNull(planner.explained(RoutePlan(listOf(a, b))))

        // The last leg with something to tell counts.
        assertEquals(0, planner.explained(RoutePlan(listOf(b, a, at(1000, 500))))?.leg)
        assertEquals(1, planner.explained(RoutePlan(listOf(a, b, at(900, 500))))?.leg)
    }

    @Test
    fun `T41_7 - without a straighter road that is the reason, without the map there is none`() = runTest {
        // A dead end on both sides of a river.
        roads.tiles = Town.tiles(
            TestRoad(500 to 500, 1500 to 500),
            TestRoad(500 to 700, 1500 to 700),
            TestRoad(1500 to 500, 1500 to 700),
        )
        val plan = RoutePlan(listOf(at(600, 500), at(600, 700)))
        val planner = planner()
        assertEquals(LegNote(0, LegChoice.ROADS), planner.explained(plan))

        val opened = planner()
        opened.restore(
            RoutePlan(
                planner.now(plan).places.map {
                    PlanPoint(it)
                },
            ),
            planner.now(plan).legs.filterNotNull(),
        )
        roads.tiles = null
        assertNull(opened.explained(RoutePlan(planner.now(plan).places.map { PlanPoint(it) })))
    }

    @Test
    fun `T41_7 - a shorter road that suits a bicycle less is not kept secret`() = runTest {
        roads.tiles = Town.tiles(
            TestRoad(500 to 500, 825 to 500, 825 to 1000, 500 to 1000, tags = mapOf("kind_detail" to "tertiary")),
            TestRoad(500 to 500, 290 to 500, 290 to 1000, 500 to 1000, tags = mapOf("kind_detail" to "path")),
        )
        val planner = planner()
        val plan = RoutePlan(listOf(at(500, 500), at(500, 1000)))
        assertEquals(1_150.0, planner.found(plan).distanceM, 5.0)
        assertEquals(LegNote(0, LegChoice.ROADS, hasShorter = true), planner.explained(plan))
        assertEquals(920.0, planner.options(plan, 0)?.direct?.distanceM ?: 0.0, 5.0)
    }

    @Test
    fun `T41_9 - a road that saves much is told, also when both go a long way round`() = runTest {
        suspend fun ways(shorterM: Int): Pair<LegNote?, Double?> {
            // 400 m apart: 1750 m over the good road.
            val pathM = 1_000 - (1_750 - shorterM - 400) / 2
            roads.tiles = Town.tiles(
                TestRoad(1000 to 500, 1675 to 500, 1675 to 900, 1000 to 900, tags = mapOf("kind_detail" to "tertiary")),
                TestRoad(1000 to 500, pathM to 500, pathM to 900, 1000 to 900, tags = mapOf("kind_detail" to "path")),
            )
            val planner = planner()
            val plan = RoutePlan(listOf(at(1000, 500), at(1000, 900)))
            assertEquals(1_750.0, planner.found(plan).distanceM, 5.0)
            return planner.explained(plan) to planner.options(plan, 0)?.direct?.distanceM
        }

        val (note, lengthM) = ways(shorterM = 250)
        assertEquals(LegNote(0, LegChoice.ROADS, hasShorter = true), note)
        assertEquals(1_500.0, lengthM ?: 0.0, 5.0)
        assertEquals(LegNote(0, LegChoice.ROADS) to null, ways(shorterM = 150))
    }

    @Test
    fun `T41_7 - the rider takes the straight road, a straight line, or goes back to the roads`() = runTest {
        roads.tiles = oneWayBlock
        val planner = planner()
        val plan = RoutePlan(listOf(b, a))
        assertEquals(3_500.0, planner.found(plan).distanceM, 15.0)

        val direct = plan.choose(0, LegChoice.DIRECT)
        val leg = planner.found(direct).legs.single()
        assertEquals(LegKind.DIRECT, leg?.kind)
        assertEquals(500.0, leg?.walkedM ?: 0.0, 3.0)
        assertEquals(LegNote(0, LegChoice.DIRECT, isAgainst = true), planner.explained(direct))

        // Known by now, whatever is chosen next.
        planner.explained(plan)
        val straight = plan.choose(0, LegChoice.STRAIGHT)
        assertEquals(LegKind.CHOSEN, planner.found(straight).legs.single()?.kind)
        assertEquals(2, planner.now(straight).line().size)
        assertEquals(LegNote(0, LegChoice.STRAIGHT), planner.explained(straight))
        // The places stay where they are, and what was found is not searched again.
        assertEquals(planner.now(plan).places, planner.now(straight).places)
        val reads = roads.reads
        planner.explained(plan)
        assertEquals(reads, roads.reads)
    }

    @Test
    fun `T41_7 - all ways of a leg with their lengths, also of one that does not go round`() = runTest {
        roads.tiles = oneWayBlock
        val planner = planner()
        val plan = RoutePlan(listOf(b, a, at(1000, 500)))
        planner.found(plan)
        assertTrue(checkNotNull(planner.options(plan, 0)).isSearching)
        planner.explained(plan)
        val round = checkNotNull(planner.options(plan, 0))
        assertTrue(round.isRound)
        assertFalse(round.isSearching)
        assertEquals(
            listOf(3_500.0, 500.0, 500.0),
            listOf(round.roads?.distanceM, round.direct?.distanceM, round.straightM)
                .map { Math.round((it ?: 0.0) / 100) * 100.0 },
        )

        // Asked for: also searched when the leg is an ordinary one; no shorter way is no choice.
        assertTrue(checkNotNull(planner.options(plan, 1)).isSearching)
        planner.explained(plan, asked = 1)
        val ordinary = checkNotNull(planner.options(plan, 1))
        assertFalse(ordinary.isSearching)
        assertFalse(ordinary.isRound)
        assertNull(ordinary.direct)
        assertNull(planner.options(plan, 2))
        assertNull(planner.options(plan, -1))
    }

    @Test
    fun `T41_7 - where the straight road is gone the ordinary way counts`() = runTest {
        roads.tiles = null
        val planner = planner()
        val plan = RoutePlan(listOf(b, a)).choose(0, LegChoice.DIRECT)
        assertEquals(LegKind.NO_MAP, planner.found(plan).legs.single()?.kind)
        assertNull(planner.explained(plan))

        // The rider's own straight line stays when a map is downloaded, the others are searched again.
        val straight = plan.choose(0, LegChoice.STRAIGHT)
        planner.found(straight)
        roads.tiles = oneWayBlock
        planner.retryStraight()
        assertEquals(LegKind.DIRECT, planner.found(plan).legs.single()?.kind)
        assertEquals(LegKind.CHOSEN, planner.found(straight).legs.single()?.kind)
    }

    /** A divided road, 15 m between its halves; one can only turn at its ends. */
    private val divided = Town.tiles(
        TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes")),
        TestRoad(1500 to 485, 500 to 485, tags = mapOf("oneway" to "yes")),
        TestRoad(500 to 485, 500 to 500),
        TestRoad(1500 to 485, 1500 to 500),
    )

    @Test
    fun `T41_7 - a point on the wrong side of a divided road moves to the other side`() = runTest {
        roads.tiles = divided
        val planner = planner()
        // To the west, but tapped nearer to the half that goes east.
        val plan = RoutePlan(listOf(at(1200, 499), at(700, 499)))
        val route = planner.found(plan)
        assertTrue(route.distanceM < 1_600, "${route.distanceM}")
        assertNull(planner.explained(plan))

        // The way back needs the first side again.
        val there = planner.found(plan.reversed())
        assertEquals(500.0, there.distanceM, 40.0)
        assertEquals(route, planner.found(plan))
    }

    @Test
    fun `T41_7 - the points of a saved route stay on their side`() = runTest {
        roads.tiles = divided
        val places = RoutePlan(listOf(at(1200, 500), at(700, 500)))
        val old =
            RouteLeg(
                listOf(place(1200, 500), place(1500, 500), place(500, 485), place(700, 500)),
                1_530.0,
                LegKind.ROAD,
            )
        val planner = planner()
        planner.restore(places, listOf(old))
        assertEquals(places.points.map { it.tap }, planner.found(places).places)
        assertEquals(old, planner.now(places).legs.single())
    }

    @Test
    fun `T41_7 - a saved route without its straight road stays the same when the map gets one`() = runTest {
        roads.tiles = oneWayBlock
        val places = RoutePlan(listOf(at(1200, 500), at(700, 500))).choose(0, LegChoice.DIRECT)
        val old = RouteLeg(places.points.map { it.tap }, 3_500.0, LegKind.ROAD)
        val planner = planner()
        planner.restore(places, listOf(old))
        assertEquals(old, planner.found(places).legs.single())
        assertEquals(0, roads.reads)
    }

    @Test
    fun `T41_7 - what is known of one leg stays while the reason of a later one is searched`() = runTest {
        roads.tiles = oneWayBlock
        val planner = planner()
        val plan = RoutePlan(listOf(a, at(900, 500), b, a)).choose(0, LegChoice.STRAIGHT)
        planner.found(plan)
        assertEquals(0, planner.note(plan)?.leg)
        assertEquals(2, planner.explained(plan)?.leg)
    }
}
