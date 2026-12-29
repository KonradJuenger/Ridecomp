package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** The block of [LegFinderTest]; the numbers are the cases of PHASE-PLAN.md. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoutePlannerTest {
    private val block = Town.tiles(
        TestRoad(500 to 500, 1500 to 500),
        TestRoad(500 to 1500, 1500 to 1500),
        TestRoad(500 to 500, 500 to 1500),
        TestRoad(1500 to 500, 1500 to 1500),
    )
    private val roads = FakeRoadTileSource(block)
    private val a = at(700, 510)
    private val b = at(1200, 490)
    private val c = at(1490, 900)

    private fun at(eastM: Int, southM: Int) = PlanPoint(place(eastM, southM))

    private fun place(eastM: Int, southM: Int): TrailPoint = Town.at(eastM.toDouble(), southM.toDouble())

    private fun TestScope.planner() =
        RoutePlanner(LegFinder(roads, TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))))

    private suspend fun RoutePlanner.found(plan: RoutePlan): PlannedRoute {
        searches(plan)
        return now(plan)
    }

    /** How many searches a plan still needs. */
    private suspend fun RoutePlanner.searches(plan: RoutePlan): Int {
        var count = 0
        while (findNext(plan)) count++
        return count
    }

    @Test
    fun `7 - points show at once, the line follows, and an old answer never replaces a new one`() = runTest {
        val planner = planner()
        val first = RoutePlan(listOf(a, b))
        assertEquals(listOf(a.tap, b.tap), planner.now(first).places)
        assertEquals(listOf(null), planner.now(first).legs)
        assertFalse(planner.now(first).canSave)

        // Half found, then edited: the answer for the old plan arrives, the new plan still finds its own.
        planner.findNext(first)
        val edited = first.move(1, c)
        val route = planner.found(edited)
        planner.found(first)
        assertEquals(route, planner.now(edited))
        assertEquals(1_200.0, route.distanceM, 8.0)
        assertTrue(route.canSave)
    }

    @Test
    fun `13, 20 - only the legs beside an edit are searched, undo needs none`() = runTest {
        val planner = planner()
        val d = at(1000, 1500)
        val history = PlanHistory(RoutePlan(listOf(a, b, c, d)))
        // Four places, three legs.
        assertEquals(7, planner.searches(history.plan))

        val moved = history.edit { it.move(3, at(700, 1500)) }
        assertEquals(2, planner.searches(moved.plan))
        assertEquals(0, planner.searches(moved.undo().plan))
        assertEquals(1, planner.searches(history.edit { it.remove(1) }.plan))
    }

    @Test
    fun `12 - one point or none has no line`() = runTest {
        for (plan in listOf(RoutePlan(), RoutePlan(listOf(a)))) {
            val route = planner().found(plan)
            assertEquals(emptyList(), route.line())
            assertFalse(route.canSave)
        }
    }

    @Test
    fun `17 - a loop ends at its start, without double points`() = runTest {
        val route = planner().found(RoutePlan(listOf(a, b, c)).closed())
        val line = route.line()

        assertEquals(3, route.legs.size)
        assertEquals(route.places.first(), line.first())
        assertEquals(line.first(), line.last())
        assertTrue(line.zipWithNext().none { (p, q) -> p == q })
        assertEquals(2_400.0, route.distanceM, 15.0)
    }

    @Test
    fun `15 - a point wins over the line, the line over the ground`() = runTest {
        val route = planner().found(RoutePlan(listOf(a, b, c)))

        assertEquals(TapTarget.Point(1), route.targetAt(place(1190, 520), 50.0))
        val line = assertIs<TapTarget.Line>(route.targetAt(place(1000, 520), 50.0))
        assertEquals(1, line.insertAt)
        assertEquals(place(1000, 500).latDeg, line.at.latDeg, 0.00002)
        assertEquals(2, assertIs<TapTarget.Line>(route.targetAt(place(1480, 700), 50.0)).insertAt)
        assertEquals(TapTarget.Ground, route.targetAt(place(1000, 800), 50.0))
        assertEquals(TapTarget.Ground, PlannedRoute(emptyList(), emptyList()).targetAt(place(1000, 800), 50.0))
    }

    @Test
    fun `15 - the line can be tapped while it is still searched, on a loop also the way home`() = runTest {
        val route = planner().now(RoutePlan(listOf(at(500, 500), at(1500, 500), at(1500, 1500))).closed())

        assertEquals(3, assertIs<TapTarget.Line>(route.targetAt(place(1000, 1000), 50.0)).insertAt)
    }

    @Test
    fun `16 - on a road ridden twice the first pass counts`() = runTest {
        val route = planner().found(RoutePlan(listOf(a, c, at(720, 500))))

        assertEquals(1, assertIs<TapTarget.Line>(route.targetAt(place(1000, 505), 50.0)).insertAt)
    }

    @Test
    fun `22 - after the map is there the straight lines follow the road`() = runTest {
        roads.tiles = null
        val planner = planner()
        val plan = RoutePlan(listOf(a, c))
        assertEquals(LegKind.NO_MAP, planner.found(plan).legs.single()?.kind)

        roads.tiles = block
        planner.retryStraight()
        assertNull(planner.now(plan).legs.single())
        assertEquals(LegKind.ROAD, planner.found(plan).legs.single()?.kind)
    }

    @Test
    fun `24, 35 - without its map a saved line stays, only what is edited turns straight`() = runTest {
        val before = planner().found(RoutePlan(listOf(a, b, c)))
        roads.tiles = null
        val planner = planner()
        val plan = RoutePlan(before.places.map { PlanPoint(it) })
        planner.restore(plan, before.legs.filterNotNull())
        assertEquals(before, planner.found(plan))

        planner.retryStraight()
        assertEquals(before, planner.found(plan))
        val edited = planner.found(plan.move(2, at(1490, 1200)))
        assertEquals(listOf(LegKind.ROAD, LegKind.NO_MAP), edited.legs.map { it?.kind })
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

    @Test
    fun `8 - a full plan is found completely, a line over the limit cannot be saved`() = runTest {
        val zigzag = (0 until 100).fold(RoutePlan()) { plan, i ->
            plan.add(
                at(
                    600 + i * 8,
                    if (i % 2 ==
                        0
                    ) {
                        500
                    } else {
                        1500
                    },
                ),
            )
        }
        assertEquals(100, zigzag.points.size)
        assertTrue(planner().found(zigzag).canSave)

        val endless = RouteLeg(List(50_001) { place(it, 0) }, 1_000.0, LegKind.ROAD)
        assertFalse(PlannedRoute(listOf(a.tap, b.tap), listOf(endless)).canSave)
    }
}
