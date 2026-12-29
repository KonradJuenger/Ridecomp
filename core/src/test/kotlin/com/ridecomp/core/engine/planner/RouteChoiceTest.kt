package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.elevation.TerrainHeights
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.math.hypot
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

/** Routes to choose from (T41.4): from (400, 1000) to (2000, 1000), with two ways between 600 and 1800. */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteChoiceTest {
    private val roads = FakeRoadTileSource()
    private var terrain = FakeTerrainSource()
    private val a = at(400, 1000)
    private val b = at(2000, 1000)
    private val plan = RoutePlan(listOf(a, b))

    private fun at(eastM: Int, southM: Int) = PlanPoint(Town.at(eastM.toDouble(), southM.toDouble()))

    private fun road(kind: String, vararg corners: Pair<Int, Int>) =
        TestRoad(*corners, tags = mapOf("kind_detail" to kind))

    /** Straight on, 1200 m. */
    private fun straight(kind: String) = road(kind, 600 to 1000, 1200 to 1000, 1800 to 1000)

    /** [asideM] to the south, without a turn at a junction. */
    private fun beside(kind: String, asideM: Int) =
        road(kind, 600 to 1000, 800 to 1000 + asideM, 1600 to 1000 + asideM, 1800 to 1000)

    private fun besideM(asideM: Int) = 400 + 800 + 2 * hypot(200.0, asideM.toDouble())

    /** Halfway the straight road, 300 m to each side. */
    private fun hill(topM: () -> Double): TerrainHeights {
        val corner = Town.at(0.0, 0.0)
        val far = Town.at(1000.0, 1000.0)
        return TerrainHeights { latDeg, lonDeg ->
            val eastM = (lonDeg - corner.lonDeg) / (far.lonDeg - corner.lonDeg) * 1000
            val southM = (latDeg - corner.latDeg) / (far.latDeg - corner.latDeg) * 1000
            max(0.0, 1 - hypot(eastM - 1200, southM - 1000) / 300) * topM()
        }
    }

    private fun town(vararg between: TestRoad) {
        val ends = arrayOf(road("tertiary", 300 to 1000, 600 to 1000), road("tertiary", 1800 to 1000, 2100 to 1000))
        roads.tiles = Town.tiles(*ends, *between)
    }

    private fun TestScope.planner() =
        RoutePlanner(LegFinder(roads, terrain, TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))))

    private suspend fun RoutePlanner.choicesOf(plan: RoutePlan): List<RouteChoice> {
        while (findNext(plan)) yield()
        while (findOthers(plan)) yield()
        return assertNotNull(choices(plan))
    }

    private fun List<RouteChoice>.styles() = map { it.style }

    private fun assertAt(eastM: Int, southM: Int, place: TrailPoint?) {
        val awayM = distanceM(Town.at(eastM.toDouble(), southM.toDouble()), assertNotNull(place))
        assertTrue(awayM < 40, "$awayM m away")
    }

    @Test
    fun `the small road beside the main one is a choice, each with its length and a place for its name`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        val planner = planner()
        assertNull(planner.choices(plan))
        val choices = planner.choicesOf(plan)

        // The shortest way is the small road too, and saves only 31 m.
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.SMALL_ROADS), choices.styles())
        assertEquals(besideM(80), choices[0].route.distanceM, 5.0)
        assertEquals(1_600.0, choices[1].route.distanceM, 5.0)
        // Each on its own road, not one above the other.
        assertAt(1450, 1080, choices[0].nameAt)
        assertAt(950, 1000, choices[1].nameAt)
    }

    @Test
    fun `main roads are a choice when the balanced route avoids them`() = runTest {
        town(straight("trunk"), beside("unclassified", 80))
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.MAIN_ROADS), planner().choicesOf(plan).styles())
    }

    @Test
    fun `the shortest way is a choice only when it saves a good deal`() = runTest {
        town(straight("path"), beside("tertiary", 250))
        val choices = planner().choicesOf(plan)
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.SHORTEST), choices.styles())
        assertEquals(1_600.0, choices[1].route.distanceM, 5.0)

        town(straight("path"), beside("tertiary", 130))
        assertEquals(emptyList(), planner().choicesOf(plan))
    }

    @Test
    fun `the gentle way is a choice only when it climbs a good deal less`() = runTest {
        val pieces = (600..1800 step 100).map { it to 1000 }.toTypedArray()
        town(road("tertiary", *pieces), beside("tertiary", 300))
        terrain = FakeTerrainSource(hill { 14.0 })
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.GENTLE), planner().choicesOf(plan).styles())

        terrain = FakeTerrainSource(hill { 7.0 })
        assertEquals(emptyList(), planner().choicesOf(plan))
        terrain = FakeTerrainSource()
        assertEquals(emptyList(), planner().choicesOf(plan))
    }

    @Test
    fun `routes on the same road, or hardly apart, are no choice`() = runTest {
        town(straight("tertiary"))
        assertEquals(emptyList(), planner().choicesOf(plan))
        town(straight("residential"), beside("tertiary", 30))
        assertEquals(emptyList(), planner().choicesOf(plan))
    }

    @Test
    fun `at most three, the ones most unlike the balanced route`() {
        /** Leaves the balanced route after [sharedM] of its 4 km. */
        fun route(style: RouteStyle, sharedM: Int, asideM: Int, lengthM: Double, mainRoadM: Double): StyledRoute {
            val line = listOf(0 to 0, sharedM to 0, sharedM + 1 to asideM, 4000 to asideM)
                .map { (eastM, southM) -> Town.at(eastM.toDouble(), southM.toDouble()) }
            val leg = RouteLeg(line, lengthM, LegKind.ROAD)
            return StyledRoute(style, PlannedRoute(listOf(line.first(), line.last()), listOf(leg)), mainRoadM)
        }
        val routes = listOf(
            route(RouteStyle.BALANCED, sharedM = 3999, asideM = 0, lengthM = 4_000.0, mainRoadM = 2_000.0),
            route(RouteStyle.SHORTEST, sharedM = 1500, asideM = 100, lengthM = 3_500.0, mainRoadM = 1_750.0),
            route(RouteStyle.GENTLE, sharedM = 1000, asideM = 200, lengthM = 4_000.0, mainRoadM = 2_000.0),
            route(RouteStyle.MAIN_ROADS, sharedM = 500, asideM = 300, lengthM = 4_000.0, mainRoadM = 3_000.0),
            route(RouteStyle.SMALL_ROADS, sharedM = 100, asideM = 310, lengthM = 4_000.0, mainRoadM = 1_000.0),
        )
        val ascents = mapOf(RouteStyle.BALANCED to 100.0, RouteStyle.GENTLE to 50.0)
        fun styles(chosen: RouteStyle) = choicesFrom(routes, ascents, chosen).styles()

        // The main roads are nearly where the small ones are.
        assertEquals(
            listOf(RouteStyle.BALANCED, RouteStyle.GENTLE, RouteStyle.SMALL_ROADS),
            styles(RouteStyle.BALANCED),
        )
        assertEquals(
            listOf(RouteStyle.BALANCED, RouteStyle.SHORTEST, RouteStyle.SMALL_ROADS),
            styles(RouteStyle.SHORTEST),
        )
    }

    @Test
    fun `names keep away from each other, also when one has little room`() {
        fun route(style: RouteStyle, mainRoadM: Double, vararg corners: Pair<Int, Int>): StyledRoute {
            val line = corners.map { (eastM, southM) -> Town.at(eastM.toDouble(), southM.toDouble()) }
            val route = PlannedRoute(listOf(line.first(), line.last()), listOf(RouteLeg(line, 4_000.0, LegKind.ROAD)))
            return StyledRoute(style, route, mainRoadM)
        }
        val balanced = route(RouteStyle.BALANCED, 2_000.0, 0 to 0, 4000 to 0)
        val main = route(RouteStyle.MAIN_ROADS, 4_000.0, 0 to 500, 4000 to 500)
        val beside = route(RouteStyle.SMALL_ROADS, 0.0, 0 to 1000, 4000 to 1000)
        val corner = route(RouteStyle.SMALL_ROADS, 0.0, 0 to 0, 900 to 0, 900 to 700, 1100 to 700, 1100 to 0, 4000 to 0)
        for (small in listOf(beside, corner)) {
            val names = choicesFrom(listOf(balanced, main, small), emptyMap(), RouteStyle.BALANCED)
                .map { assertNotNull(it.nameAt) }
            for ((a, b) in listOf(0 to 1, 0 to 2, 1 to 2)) {
                val apartM = distanceM(names[a], names[b])
                assertTrue(apartM > 600, "$a and $b: $apartM m")
            }
        }
    }

    @Test
    fun `choosing costs no search, keeps the choices, and is undone`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        val planner = planner()
        val choices = planner.choicesOf(plan)
        val history = PlanHistory(plan).edit { it.choose(RouteStyle.SMALL_ROADS) }
        val reads = roads.reads

        assertEquals(choices, planner.choices(history.plan))
        assertEquals(1_600.0, planner.now(history.plan).distanceM, 5.0)
        assertEquals(false, planner.findNext(history.plan))
        assertEquals(false, planner.findOthers(history.plan))
        assertEquals(reads, roads.reads)
        assertEquals(plan, history.undo().plan)
    }

    @Test
    fun `the chosen style stays a choice when it is no different any more`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        val planner = planner()
        val chosen = plan.choose(RouteStyle.SMALL_ROADS)
        planner.choicesOf(chosen)
        // Before the two ways part.
        val moved = chosen.move(1, at(580, 1000))
        val choices = planner.choicesOf(moved)
        assertEquals(RouteStyle.SMALL_ROADS, moved.style)
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.SMALL_ROADS), choices.styles())
        assertEquals(listOf(null, null), choices.map { it.nameAt })
        // Without it nothing is left to choose.
        val another = planner()
        assertEquals(emptyList(), another.choicesOf(moved.choose(RouteStyle.BALANCED)))
        // Undone: it is chosen again.
        assertEquals(choices.styles(), another.choicesOf(moved).styles())
    }

    @Test
    fun `another style leaves the points where they are`() = runTest {
        // Against its northern road the block is ridden all the way round.
        roads.tiles = Town.tiles(
            TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes")),
            TestRoad(500 to 1500, 1500 to 1500),
            TestRoad(500 to 500, 500 to 1500),
            TestRoad(1500 to 500, 1500 to 1500),
        )
        val planner = planner()
        val round = RoutePlan(listOf(at(1200, 490), at(700, 510)))
        planner.choicesOf(round)
        assertEquals(false, planner.findNext(round.choose(RouteStyle.SHORTEST)))
    }

    @Test
    fun `edits keep the style`() {
        val route = RoutePlan(listOf(a, at(1000, 1000), b)).choose(RouteStyle.SHORTEST)
        val edits = listOf(
            route.closed(),
            route.closed().opened(),
            route.reversed(),
            route.remove(1),
            route.move(1, at(900, 1000)),
            route.add(at(300, 1000)),
            route.choose(0, LegChoice.STRAIGHT),
        )
        edits.forEach { assertEquals(RouteStyle.SHORTEST, it.style) }
    }

    @Test
    fun `a leg the rider chose stays the same in every choice`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        val planner = planner()
        val line = RoutePlan(listOf(at(1200, 1080), a, b)).choose(0, LegChoice.STRAIGHT)
        val choices = planner.choicesOf(line)
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.SMALL_ROADS), choices.styles())
        choices.forEach { assertEquals(LegKind.CHOSEN, it.route.legs.first()?.kind) }
        assertEquals(emptyList(), planner().choicesOf(plan.choose(0, LegChoice.STRAIGHT)))
    }

    @Test
    fun `without a map there is no choice, and the map is not asked again for each style`() = runTest {
        roads.tiles = null
        val planner = planner()
        while (planner.findNext(plan)) yield()
        val reads = roads.reads
        assertEquals(emptyList(), planner.choicesOf(plan))
        assertEquals(reads, roads.reads)
    }

    @Test
    fun `a saved route has the same choices as when it was drawn`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        for (style in listOf(RouteStyle.BALANCED, RouteStyle.SMALL_ROADS)) {
            val drawn = planner()
            val choices = drawn.choicesOf(plan.choose(style))
            val route = drawn.now(plan.choose(style))
            val saved = RoutePlan(route.places.map { PlanPoint(it) }, style = style)
            // What is stored of a leg.
            val legs = route.legs.filterNotNull().map { RouteLeg(it.points, it.distanceM, it.kind, it.walkedM) }

            val opened = planner()
            opened.restore(saved, legs)
            assertEquals(choices.styles(), opened.choicesOf(saved).styles())
            assertEquals(legs, opened.now(saved).legs)
        }
    }

    @Test
    fun `two points on one place are no reason to choose, or to stop`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        assertEquals(emptyList(), planner().choicesOf(RoutePlan(listOf(at(400, 1000), at(400, 1004)))))
        assertEquals(2, planner().choicesOf(RoutePlan(listOf(a, at(400, 1004), b))).size)
    }

    @Test
    fun `a saved route without its map has no straight lines to choose from`() = runTest(timeout = 5.seconds) {
        for (style in listOf(RouteStyle.BALANCED, RouteStyle.SHORTEST)) {
            town(straight("residential"), beside("tertiary", 80))
            val drawn = planner()
            while (drawn.findNext(plan.choose(style))) yield()
            val route = drawn.now(plan.choose(style))
            val saved = RoutePlan(route.places.map { PlanPoint(it) }, style = style)

            roads.tiles = null
            val opened = planner()
            opened.restore(saved, route.legs.filterNotNull())
            assertEquals(emptyList(), opened.choicesOf(saved))
            // The map is there again.
            town(straight("residential"), beside("tertiary", 80))
            opened.retryStraight()
            assertEquals(2, opened.choicesOf(saved).size)
        }
    }

    @Test
    fun `without any road there is nothing to choose`() = runTest(timeout = 5.seconds) {
        roads.tiles = null
        assertEquals(emptyList(), planner().choicesOf(plan.choose(RouteStyle.SHORTEST)))
        town(straight("residential"), beside("tertiary", 80))
        val line = plan.choose(0, LegChoice.STRAIGHT).choose(RouteStyle.SMALL_ROADS)
        assertEquals(emptyList(), planner().choicesOf(line))
    }

    @Test
    fun `climb data that arrives while the choices are made counts`() = runTest {
        var topM = 7.0
        var onRead: () -> Unit = {}
        val hill = hill { topM.also { onRead() } }
        terrain = FakeTerrainSource(hill)
        val pieces = (600..1800 step 100).map { it to 1000 }.toTypedArray()
        town(road("tertiary", *pieces), beside("tertiary", 300))
        val planner = planner()
        assertEquals(emptyList(), planner.choicesOf(plan))

        planner.onNewHeights()
        onRead = {
            onRead = {}
            launch(UnconfinedTestDispatcher(testScheduler)) {
                planner.onNewHeights()
                topM = 14.0
            }
        }
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.GENTLE), planner.choicesOf(plan).styles())
    }

    @Test
    fun `with very many points only the way back to the balanced route is left`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        val planner = planner()
        val some = RoutePlan(List(PlannerConfig.MAX_CHOICE_POINTS) { if (it % 2 == 0) a else b })
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.SMALL_ROADS), planner.choicesOf(some).styles())

        val many = some.add(a)
        assertEquals(emptyList(), planner.choices(many))
        val chosen = many.choose(RouteStyle.SHORTEST)
        assertNull(planner.choices(chosen))
        assertEquals(listOf(RouteStyle.BALANCED, RouteStyle.SHORTEST), planner.choicesOf(chosen).styles())
        // The row stays under the finger.
        assertEquals(2, planner.choices(many)?.size)
        assertEquals(emptyList(), planner.choices(RoutePlan(listOf(a))))
        assertEquals(emptyList(), planner.choices(RoutePlan().choose(RouteStyle.SHORTEST)))
    }

    @Test
    fun `the longest route fits in memory, so the search ends`() = runTest {
        town(straight("residential"), beside("tertiary", 80))
        val places = List(PlannerConfig.MAX_POINTS) { at((if (it % 2 == 0) 310 else 1810) + 2 * it, 1000) }
        val planner = planner()
        val loop = RoutePlan(places, isLoop = true, RouteStyle.SMALL_ROADS)
        var steps = 0
        while (planner.findNext(loop) || planner.findReason(loop, null) || planner.findOthers(loop)) {
            assertTrue(++steps < 1_000)
        }
        assertEquals(2, planner.choices(loop)?.size)
    }
}
