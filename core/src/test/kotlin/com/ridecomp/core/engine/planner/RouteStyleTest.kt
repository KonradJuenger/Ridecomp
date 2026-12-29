package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.geo.GeoMath
import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** Which of several ways is taken (T41.1). From (500, 500) to (900, 500), 400 m apart; south is down. */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteStyleTest {
    private fun road(kind: String, vararg corners: Pair<Int, Int>) =
        TestRoad(*corners, tags = mapOf("kind_detail" to kind))

    /** Straight ahead. */
    private fun direct(kind: String) = road(kind, 500 to 500, 900 to 500)

    /** Round by the south, [extraM] longer. */
    private fun round(kind: String, extraM: Int) =
        road(kind, 500 to 500, 500 to 500 + extraM / 2, 900 to 500 + extraM / 2, 900 to 500)

    private val before = road("tertiary", 200 to 500, 500 to 500)
    private val after = road("tertiary", 900 to 500, 1200 to 500)

    private suspend fun TestScope.leg(
        vararg roads: TestRoad,
        from: Pair<Int, Int> = 400 to 500,
        to: Pair<Int, Int> = 1000 to 500,
        style: RouteStyle = RouteStyle.BALANCED,
    ): RouteLeg {
        val source = FakeRoadTileSource(Town.tiles(*roads))
        val dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))
        val finder = LegFinder(source, FakeTerrainSource(), dispatchers)
        suspend fun place(at: Pair<Int, Int>) =
            finder.place(Town.at(at.first.toDouble(), at.second.toDouble()), PlannerConfig.MIN_TO_ROAD_M)
        return finder.leg(place(from), place(to), style)
    }

    /** What is ridden between the two places beyond the 200 m they share. */
    private suspend fun TestScope.betweenM(vararg roads: TestRoad, style: RouteStyle = RouteStyle.BALANCED): Double {
        val leg = leg(before, after, *roads, style = style)
        assertEquals(LegKind.ROAD, leg.kind)
        return leg.distanceM - 200
    }

    private fun assertPasses(at: Pair<Int, Int>, leg: RouteLeg) {
        val place = Town.at(at.first.toDouble(), at.second.toDouble())
        val awayM = leg.points.minOf { GeoMath.distanceM(it.latDeg, it.lonDeg, place.latDeg, place.lonDeg) }
        assertTrue(awayM < 3, "Passes at $awayM m")
    }

    @Test
    fun `a path that saves little is left for a road`() = runTest {
        for (kind in listOf("path", "footway", "track", "pedestrian")) {
            assertEquals(460.0, betweenM(direct(kind), round("tertiary", extraM = 60)), 4.0, kind)
        }
        assertEquals(
            400.0,
            betweenM(direct("path"), round("tertiary", extraM = 60), style = RouteStyle.SHORTEST),
            4.0,
        )
    }

    @Test
    fun `an alley and a national road are left for a road of the middle kind`() = runTest {
        for (kind in listOf("living_street", "service", "trunk")) {
            // Leaves and joins it without a turn.
            val beside = road("tertiary", 500 to 500, 700 to 560, 900 to 500)
            assertEquals(417.6, betweenM(direct(kind), beside), 4.0, kind)
        }
    }

    @Test
    fun `any kind of road is ridden when nothing else leads there`() = runTest {
        for (kind in listOf("path", "track", "footway", "service", "living_street", "trunk", "escape", "alley")) {
            assertEquals(400.0, betweenM(direct(kind)), 4.0, kind)
        }
    }

    @Test
    fun `a road much longer than the shortest way is not worth it`() = runTest {
        // 600 m in all is the shortest: at most 820 m, so 620 m between the two places.
        assertEquals(600.0, betweenM(direct("path"), round("tertiary", extraM = 200)), 4.0)
        assertEquals(400.0, betweenM(direct("path"), round("tertiary", extraM = 260)), 4.0)
    }

    @Test
    fun `when the best road is too long the next best may still do`() = runTest {
        // The quiet road costs a little more than the good one, but is within the limit.
        val good = road("tertiary", 500 to 500, 500 to 380, 900 to 380, 900 to 500)
        assertEquals(560.0, betweenM(direct("path"), good, round("residential", extraM = 160)), 4.0)
    }

    @Test
    fun `from a place on a path the road is looked for first`() = runTest {
        // A block of 200 x 200 m with paths on two sides: as long over the paths as over the roads.
        val leg = leg(
            road("path", 700 to 500, 700 to 700, 900 to 700),
            road("tertiary", 600 to 500, 900 to 500, 900 to 1000),
            from = 700 to 560,
            to = 900 to 640,
        )

        assertEquals(400.0, leg.distanceM, 4.0)
        assertPasses(900 to 500, leg)
    }

    @Test
    fun `of ways of the same length the one with the fewest turns is taken`() = runTest {
        val streets = (0..5).flatMap { i ->
            listOf(
                road("residential", 500 to 500 + i * 100, 1000 to 500 + i * 100),
                road("residential", 500 + i * 100 to 500, 500 + i * 100 to 1000),
            )
        }
        val leg = leg(*streets.toTypedArray(), from = 500 to 550, to = 950 to 1000)

        assertEquals(900.0, leg.distanceM, 6.0)
        assertPasses(500 to 1000, leg)
    }

    @Test
    fun `a bend in a road is no turn`() = runTest {
        // Four sharp bends in one road, or a road that is 70 m shorter with two bends and two turns.
        val bends = road("tertiary", 500 to 500, 600 to 540, 640 to 440, 700 to 540, 800 to 460, 900 to 500)

        assertEquals(568.0, betweenM(bends, round("tertiary", extraM = 100)), 5.0)
    }

    @Test
    fun `a junction where the road goes on a little to the side is one turn`() = runTest {
        val roads = arrayOf(
            road("tertiary", 200 to 500, 700 to 500),
            road("tertiary", 700 to 400, 700 to 600),
            road("tertiary", 700 to 520, 1200 to 520),
            // Leaves and joins the road without a turn, 110 m longer: more than one turn, less than two.
            road("tertiary", 300 to 500, 700 to 747, 1100 to 520),
        )

        assertEquals(920.0, leg(*roads, from = 250 to 500, to = 1150 to 520).distanceM, 5.0)
    }

    @Test
    fun `turns a block apart are two, also with one straight piece of road between them`() = runTest {
        val roads = arrayOf(
            road("tertiary", 200 to 500, 700 to 500),
            road("tertiary", 700 to 400, 700 to 700),
            road("tertiary", 700 to 600, 1200 to 600),
            // Leaves and joins the road without a turn, 115 m longer: more than one turn, less than two.
            road("tertiary", 300 to 500, 700 to 860, 1100 to 600),
        )

        assertEquals(1_115.0, leg(*roads, from = 250 to 500, to = 1150 to 600).distanceM, 5.0)
    }

    @Test
    fun `a small roundabout counts as one turn`() = runTest {
        val ring = (0..16).map { i ->
            val angle = -i * PI / 8
            1100 + (15 * cos(angle)).roundToInt() to 1000 - (15 * sin(angle)).roundToInt()
        }
        val roads = arrayOf(
            road("tertiary", 200 to 1000, 1085 to 1000),
            road("tertiary", 1115 to 1000, 2000 to 1000),
            road("tertiary", 1100 to 985, 1100 to 800),
            road("tertiary", 1100 to 1015, 1100 to 1400),
            TestRoad(*ring.toTypedArray(), tags = mapOf("kind_detail" to "tertiary", "oneway" to "yes")),
            // Leaves and joins the road without a turn, 146 m longer.
            road("tertiary", 400 to 1000, 1100 to 672, 1800 to 1000),
        )
        val leg = leg(*roads, from = 300 to 1000, to = 1900 to 1000)

        assertEquals(1_617.0, leg.distanceM, 8.0)
    }
}
