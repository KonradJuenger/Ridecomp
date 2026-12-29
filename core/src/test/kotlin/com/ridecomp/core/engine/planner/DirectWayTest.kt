package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** The way against one-way roads (T41.7), on the block of [LegFinderTest]. */
@OptIn(ExperimentalCoroutinesApi::class)
class DirectWayTest {
    private val north = TestRoad(500 to 500, 1500 to 500)
    private val south = TestRoad(500 to 1500, 1500 to 1500)
    private val west = TestRoad(500 to 500, 500 to 1500)
    private val east = TestRoad(1500 to 500, 1500 to 1500)

    private fun TestScope.finder(source: FakeRoadTileSource) =
        LegFinder(source, FakeTerrainSource(), TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)))

    private fun TestScope.finder(vararg roads: TestRoad) = finder(FakeRoadTileSource(Town.tiles(*roads)))

    private suspend fun LegFinder.legBetween(from: Pair<Double, Double>, to: Pair<Double, Double>) =
        leg(Town.at(from.first, from.second), Town.at(to.first, to.second))

    @Test
    fun `T41_7 - directly goes against a one-way road, and tells how far on foot`() = runTest {
        val oneWay = TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes"))
        val finder = finder(oneWay, east, south, west)
        val leg = finder.direct(Town.at(1100.0, 500.0), Town.at(700.0, 500.0))
        assertEquals(LegKind.DIRECT, leg.kind)
        assertEquals(400.0, leg.distanceM, 3.0)
        assertEquals(400.0, leg.walkedM, 3.0)

        // Partly against it: only that part is on foot.
        val round = finder.direct(Town.at(700.0, 500.0), Town.at(500.0, 700.0))
        assertEquals(400.0, round.distanceM, 3.0)
        assertEquals(200.0, round.walkedM, 3.0)
        // Its own way nobody walks, and the ordinary search does not go against it.
        assertEquals(0.0, finder.direct(Town.at(700.0, 500.0), Town.at(1100.0, 500.0)).walkedM)
        assertEquals(3_600.0, finder.legBetween(1100.0 to 500.0, 700.0 to 500.0).distanceM, 15.0)
    }

    @Test
    fun `T41_7 - directly never takes a toll road, and says why there is no way`() = runTest {
        val toll = TestRoad(1000 to 500, 1000 to 1500, tags = mapOf("kind" to "highway"))
        val from = Town.at(1000.0, 500.0)
        val to = Town.at(1000.0, 1500.0)
        assertEquals(2_000.0, finder(north, east, south, west, toll).direct(from, to).distanceM, 10.0)

        assertEquals(LegKind.NO_WAY, finder(north, south).direct(from, to).kind)
        assertEquals(LegKind.NO_WAY, finder(north, west).direct(Town.at(1000.0, 1000.0), from).kind)
        assertEquals(LegKind.NO_MAP, finder(FakeRoadTileSource()).direct(from, to).kind)
        assertEquals(LegKind.TOO_FAR, finder(north, west).direct(from, Town.at(30_000.0, 500.0)).kind)
    }

    @Test
    fun `T41_7 - the roads are not read again for the direct way`() = runTest {
        val source = FakeRoadTileSource(Town.tiles(north, east, south, west))
        val finder = finder(source)
        finder.legBetween(700.0 to 500.0, 1100.0 to 500.0)
        finder.direct(Town.at(700.0, 500.0), Town.at(1100.0, 500.0))
        assertEquals(1, source.reads)
    }

    @Test
    fun `T41_7 - of two carriageways the one in the right direction is ridden`() = runTest {
        val there = TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes"))
        val back = TestRoad(1500 to 490, 500 to 490, tags = mapOf("oneway" to "yes"))
        val finder = finder(there, back, TestRoad(500 to 490, 500 to 500), TestRoad(1500 to 490, 1500 to 500))
        val leg = finder.direct(Town.at(1500.0, 500.0), Town.at(500.0, 500.0))

        assertEquals(0.0, leg.walkedM)
        assertEquals(1_020.0, leg.distanceM, 5.0)
    }

    @Test
    fun `T41_7 - the other side of a divided road`() = runTest {
        val there = TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes"))
        val back = TestRoad(1500 to 485, 500 to 485, tags = mapOf("oneway" to "yes"))
        val finder = finder(there, back, west, east)
        assertNear(Town.at(800.0, 485.0), checkNotNull(finder.otherSide(Town.at(800.0, 500.0))))
        assertNear(Town.at(800.0, 500.0), checkNotNull(finder.otherSide(Town.at(800.0, 485.0))))

        // Not a road for both ways, not one in the same direction, not one across a block, not a crossing.
        val twoWay = TestRoad(500 to 485, 1500 to 485)
        val same = TestRoad(500 to 485, 1500 to 485, tags = mapOf("oneway" to "yes"))
        val far = TestRoad(1500 to 400, 500 to 400, tags = mapOf("oneway" to "yes"))
        val across = TestRoad(810 to 500, 810 to 1500, tags = mapOf("oneway" to "yes"))
        for (other in listOf(twoWay, same, far, across)) {
            assertNull(finder(there, other, west, east).otherSide(Town.at(800.0, 500.0)))
        }
        assertNull(finder(north, back, west, east).otherSide(Town.at(800.0, 500.0)))
        assertNull(finder(FakeRoadTileSource()).otherSide(Town.at(800.0, 500.0)))
    }
}
