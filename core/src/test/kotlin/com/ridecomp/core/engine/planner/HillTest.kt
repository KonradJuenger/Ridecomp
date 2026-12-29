package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.elevation.TerrainHeights
import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.source.TerrainSource
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import java.io.IOException
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

/**
 * Hills in the way (T41.2). From (400, 1000) to (1600, 1000): straight on over (1000, 1000), 1200 m, or round it by the
 * south without a turn, 1340 m. South is down.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HillTest {
    private fun road(vararg corners: Pair<Int, Int>) = TestRoad(*corners, tags = mapOf("kind_detail" to "tertiary"))

    private val straight = road(*(200..1800 step 100).map { it to 1000 }.toTypedArray())
    private val round = road(400 to 1000, 600 to 1125, 800 to 1250, 1200 to 1250, 1400 to 1125, 1600 to 1000)

    /** [topM] high at (1000, 1000), level again 200 m away. */
    private fun hill(topM: Double) =
        heights { east, south -> max(0.0, 1 - hypot(east - 1000, south - 1000) / 200) * topM }

    private fun heights(heightM: (eastM: Double, southM: Double) -> Double?): FakeTerrainSource {
        val corner = Town.at(0.0, 0.0)
        val eastDeg = Town.at(1000.0, 0.0).lonDeg - corner.lonDeg
        val southDeg = Town.at(0.0, 1000.0).latDeg - corner.latDeg
        return FakeTerrainSource(
            TerrainHeights { latDeg, lonDeg ->
                heightM((lonDeg - corner.lonDeg) / eastDeg * 1000, (latDeg - corner.latDeg) / southDeg * 1000)
            },
        )
    }

    private fun TestScope.finder(terrain: TerrainSource, vararg roads: TestRoad = arrayOf(straight, round)) = LegFinder(
        FakeRoadTileSource(Town.tiles(*roads)),
        terrain,
        TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
    )

    private suspend fun TestScope.wayM(
        terrain: TerrainSource,
        style: RouteStyle = RouteStyle.BALANCED,
        roads: Array<TestRoad> = arrayOf(straight, round),
    ): Double {
        val finder = finder(terrain, *roads)
        suspend fun place(eastM: Double) = finder.place(Town.at(eastM, 1000.0), PlannerConfig.MIN_TO_ROAD_M)
        return finder.leg(place(400.0), place(1600.0), style).distanceM
    }

    private val roundM = 2 * (2 * hypot(200.0, 125.0) + 200)

    @Test
    fun `a hill is ridden round when that is hardly longer`() = runTest {
        assertEquals(roundM, wayM(hill(topM = 40.0)), 5.0)
    }

    @Test
    fun `a low hill is not worth the way round`() = runTest {
        assertEquals(1200.0, wayM(hill(topM = 5.0)), 5.0)
    }

    @Test
    fun `without climb data the way is as before`() = runTest {
        assertEquals(1200.0, wayM(FakeTerrainSource(heights = null)), 5.0)
    }

    @Test
    fun `where heights are unknown the way is as before`() = runTest {
        assertEquals(1200.0, wayM(heights { _, _ -> null }), 5.0)
    }

    @Test
    fun `climb data that cannot be read does not stop the search`() = runTest {
        val broken = object : TerrainSource {
            override suspend fun <T : Any> read(use: (TerrainHeights) -> T?): T? = throw IOException("deleted")
        }

        assertEquals(1200.0, wayM(broken), 5.0)
    }

    @Test
    fun `the shortest way goes over the hill`() = runTest {
        assertEquals(1200.0, wayM(hill(topM = 40.0), RouteStyle.SHORTEST), 5.0)
    }

    @Test
    fun `houses and trees in the heights are no hills`() = runTest {
        // Two metres up and down again every 150 m, only along the straight road.
        val bumps = heights { east, south -> if (south < 1050) sin(east / 75 * Math.PI) else 0.0 }

        assertEquals(1200.0, wayM(bumps), 5.0)
    }

    @Test
    fun `a hill is not worth a way much longer`() = runTest {
        // 1200 m is the shortest: at most 1540 m. The round road is 1600 m.
        val far = road(400 to 1000, 400 to 1200, 1600 to 1200, 1600 to 1000)

        assertEquals(1200.0, wayM(hill(topM = 40.0), roads = arrayOf(straight, far)), 5.0)
    }

    @Test
    fun `climb data downloaded meanwhile counts from the next leg on`() = runTest {
        val terrain = FakeTerrainSource(heights = null)
        val planner = RoutePlanner(finder(terrain))
        suspend fun lengthM(vararg eastM: Double): Double {
            val plan = eastM.map { PlanPoint(Town.at(it, 1000.0), PlannerConfig.MIN_TO_ROAD_M) }
                .fold(RoutePlan(), RoutePlan::add)
            while (planner.findNext(plan)) yield()
            return planner.now(plan).distanceM
        }
        assertEquals(1200.0, lengthM(400.0, 1600.0), 5.0)
        terrain.heights = hill(topM = 40.0).heights
        planner.onNewHeights()

        assertEquals(1200.0 + roundM, lengthM(400.0, 1600.0, 400.0), 10.0)
    }

    @Test
    fun `trees along a road do not send the way over a hill`() = runTest {
        // Trees 15 m high every 100 m along the straight road, a hill of 20 m under the round one.
        val trees = heights { east, south ->
            if (south < 1050) max(0.0, cos(east / 50 * Math.PI)) * 15 else max(0.0, 1 - abs(east - 1000) / 400) * 20
        }
        val bends = road(*(200..1800 step 50).map { it to 1000 }.toTypedArray())

        assertEquals(1200.0, wayM(trees, roads = arrayOf(bends, round)), 5.0)
    }

    @Test
    fun `a climb that no road avoids changes nothing`() = runTest {
        assertEquals(1200.0, wayM(heights { east, _ -> east / 10 }), 5.0)
    }
}
