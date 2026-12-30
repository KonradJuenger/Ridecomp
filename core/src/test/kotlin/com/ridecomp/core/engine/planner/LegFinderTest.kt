package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.TestLink
import com.ridecomp.core.engine.wayback.TestRoad
import com.ridecomp.core.engine.wayback.Town
import com.ridecomp.core.testing.FakeRoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** A block of 1000 × 1000 m: corners (500, 500) to (1500, 1500), south is down. */
@OptIn(ExperimentalCoroutinesApi::class)
class LegFinderTest {
    private val north = TestRoad(500 to 500, 1500 to 500)
    private val south = TestRoad(500 to 1500, 1500 to 1500)
    private val west = TestRoad(500 to 500, 500 to 1500)
    private val east = TestRoad(1500 to 500, 1500 to 1500)
    private val nearM = PlannerConfig.MIN_TO_ROAD_M

    private fun TestScope.finder(source: FakeRoadTileSource) =
        LegFinder(source, FakeTerrainSource(), TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)))

    private fun TestScope.finder(vararg roads: TestRoad) = finder(FakeRoadTileSource(Town.tiles(*roads)))

    private suspend fun LegFinder.legBetween(from: Pair<Double, Double>, to: Pair<Double, Double>) = leg(
        place(Town.at(from.first, from.second), nearM),
        place(Town.at(to.first, to.second), nearM),
    )

    @Test
    fun `a tap near a road lands on it, a tap far from roads stays`() = runTest {
        val finder = finder(north, west)

        assertNear(Town.at(800.0, 500.0), finder.place(Town.at(800.0, 540.0), nearM))
        assertEquals(Town.at(800.0, 700.0), finder.place(Town.at(800.0, 700.0), nearM))
        assertNear(Town.at(800.0, 500.0), finder.place(Town.at(800.0, 700.0), maxM = 250.0))
    }

    @Test
    fun `a bit of road that leads nowhere is passed over`() = runTest {
        val alley = TestRoad(780 to 520, 820 to 520)

        assertNear(Town.at(800.0, 500.0), finder(north, west, alley).place(Town.at(800.0, 525.0), nearM))
    }

    @Test
    fun `the shortest way round the block is found`() = runTest {
        val leg = finder(north, east, south, west).legBetween(700.0 to 500.0, 500.0 to 900.0)

        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(600.0, leg.distanceM, 4.0)
        assertNear(Town.at(700.0, 500.0), leg.points.first())
        assertNear(Town.at(500.0, 900.0), leg.points.last())
    }

    @Test
    fun `two roads between the same two junctions are ridden from one to the other`() = runTest {
        val bow = TestRoad(500 to 500, 500 to 1500, 1500 to 1500, 1500 to 500)
        val finder = finder(north, bow)

        assertEquals(200.0, finder.legBetween(1400.0 to 500.0, 1500.0 to 600.0).distanceM, 3.0)
        assertEquals(200.0, finder.legBetween(500.0 to 600.0, 600.0 to 500.0).distanceM, 3.0)
    }

    @Test
    fun `two places on one road are joined along it, a one-way road only its way`() = runTest {
        assertEquals(400.0, finder(north, west).legBetween(700.0 to 500.0, 1100.0 to 500.0).distanceM, 3.0)

        val oneWay = TestRoad(500 to 500, 1500 to 500, tags = mapOf("oneway" to "yes"))
        val finder = finder(oneWay, east, south, west)
        assertEquals(400.0, finder.legBetween(700.0 to 500.0, 1100.0 to 500.0).distanceM, 3.0)
        // Against the arrow: all the way round.
        assertEquals(3_600.0, finder.legBetween(1100.0 to 500.0, 700.0 to 500.0).distanceM, 15.0)
    }

    @Test
    fun `without a road between them the places are joined straight, with the reason`() = runTest {
        // Two roads that never meet: a river between them.
        val split = finder(north, south).legBetween(700.0 to 500.0, 700.0 to 1500.0)
        assertEquals(LegKind.NO_WAY, split.kind)
        assertEquals(2, split.points.size)
        assertEquals(1_000.0, split.distanceM, 5.0)

        assertEquals(LegKind.OFF_ROAD, finder(north, west).legBetween(700.0 to 500.0, 1000.0 to 1000.0).kind)
        assertEquals(LegKind.NO_MAP, finder(FakeRoadTileSource()).legBetween(700.0 to 500.0, 900.0 to 500.0).kind)
        assertEquals(LegKind.TOO_FAR, finder(north, west).legBetween(700.0 to 500.0, 30_000.0 to 500.0).kind)
    }

    @Test
    fun `more roads than the phone can hold count as too far apart`() = runTest {
        val ladder = Town.tile(*Array(40) { TestRoad(*Array(1_500) { i -> (i + 1) to it * 20 + i % 2 * 5 }) })
        // The same crowded tile everywhere.
        val finder = finder(FakeRoadTileSource { _, _ -> ladder })

        assertEquals(LegKind.TOO_FAR, finder.leg(Town.at(700.0, 500.0), Town.at(5_000.0, 500.0)).kind)
    }

    @Test
    fun `a damaged map gives a straight line instead of failing`() = runTest {
        val broken = finder(FakeRoadTileSource { _, _ -> ByteArray(50) { 0x55 } })

        assertEquals(LegKind.NO_MAP, broken.legBetween(700.0 to 500.0, 900.0 to 500.0).kind)
    }

    @Test
    fun `the roads are read once while the taps stay in the area`() = runTest {
        val source = FakeRoadTileSource(Town.tiles(north, east, south, west))
        val finder = finder(source)
        repeat(3) { finder.legBetween(700.0 to 500.0, 1100.0 to 500.0) }
        assertEquals(1, source.reads)

        finder.release()
        finder.legBetween(700.0 to 500.0, 1100.0 to 500.0)
        assertEquals(2, source.reads)
    }

    private val edgeM = Town.sideM.toInt()

    private suspend fun TestScope.legOverEdge(west: List<TestRoad>, east: List<TestRoad>, fromSouthM: Double) =
        finder(FakeRoadTileSource(Town.tiles(west, (1 to 0) to east)))
            .legBetween(edgeM - 700.0 to fromSouthM, edgeM + 700.0 to fromSouthM)

    @Test
    fun `a road goes on in the next tile, also when the two parts do not quite meet`() = runTest {
        for (offM in listOf(0, 2, 5, 9)) {
            val leg = legOverEdge(
                west = listOf(TestRoad(500 to 1000, edgeM + 40 to 1000)),
                east = listOf(TestRoad(-40 to 1000 + offM, 1500 to 1000 + offM)),
                fromSouthM = 1000.0,
            )

            assertEquals(LegKind.ROAD, leg.kind, "$offM m apart")
            assertEquals(1400.0, leg.distanceM, 12.0)
        }
    }

    @Test
    fun `a road also goes on in the tile to the south and past the corner of a tile`() = runTest {
        val south = FakeRoadTileSource(
            Town.tiles(
                listOf(TestRoad(1000 to 500, 1000 to edgeM + 40)),
                (0 to 1) to listOf(TestRoad(1003 to -40, 1003 to 1500)),
            ),
        )
        assertEquals(1400.0, finder(south).legBetween(1000.0 to edgeM - 700.0, 1000.0 to edgeM + 700.0).distanceM, 12.0)

        // One tile has the road just left of the corner, the other just right of it; the tiles beside them miss it.
        val corner = FakeRoadTileSource(
            Town.tiles(
                listOf(TestRoad(edgeM - 1003 to edgeM - 1000, edgeM + 37 to edgeM + 40)),
                (1 to 1) to listOf(TestRoad(-37 to -40, 1003 to 1000)),
            ),
        )
        val leg = finder(corner).legBetween(edgeM - 700.0 to edgeM - 700.0, edgeM + 700.0 to edgeM + 700.0)
        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(1980.0, leg.distanceM, 12.0)
    }

    @Test
    fun `a road also goes on in the next tile when it bends exactly on the edge`() = runTest {
        val leg = legOverEdge(
            west = listOf(TestRoad(500 to 1000, edgeM + 40 to 1000)),
            east = listOf(TestRoad(-40 to 1010, 0 to 1005, 1500 to 1000)),
            fromSouthM = 1000.0,
        )

        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(1400.0, leg.distanceM, 12.0)
    }

    @Test
    fun `roads that end far apart at the edge of a tile stay apart`() = runTest {
        val leg = legOverEdge(
            west = listOf(TestRoad(500 to 1000, edgeM + 40 to 1000)),
            east = listOf(TestRoad(-40 to 1014, 1500 to 1014)),
            fromSouthM = 1000.0,
        )

        assertEquals(LegKind.NO_WAY, leg.kind)
    }

    @Test
    fun `the two lanes of a divided road are not joined at the edge of a tile`() = runTest {
        val oneWay = mapOf("oneway" to "yes")
        val leg = legOverEdge(
            west = listOf(
                TestRoad(500 to 1000, edgeM + 40 to 1000, tags = oneWay),
                TestRoad(edgeM + 40 to 1004, 500 to 1004, tags = oneWay),
            ),
            // Only the lane that comes back goes on.
            east = listOf(TestRoad(1500 to 1002, -40 to 1002, tags = oneWay)),
            fromSouthM = 1000.0,
        )

        assertEquals(LegKind.NO_WAY, leg.kind)
    }

    /** Two banks of a river, 400 m apart; the only bridge is 2.6 km to the south, in the next tile. */
    private fun river(vararg moreRoads: TestRoad) = FakeRoadTileSource(
        Town.tiles(
            listOf(TestRoad(500 to 100, 500 to edgeM + 20), TestRoad(900 to 100, 900 to edgeM + 20)) + moreRoads,
            (0 to 1) to listOf(TestRoad(500 to -20, 500 to 300, 900 to 300, 900 to -20)),
        ),
    )

    @Test
    fun `when no road leads there nearby, a bridge far away is found`() = runTest {
        val source = river()
        val finder = finder(source)
        val leg = finder.legBetween(500.0 to 150.0, 900.0 to 150.0)

        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(2 * (edgeM + 150.0) + 400, leg.distanceM, 12.0)
        // Kept for the next leg.
        val reads = source.reads
        finder.legBetween(500.0 to 150.0, 900.0 to 200.0)
        assertEquals(reads, source.reads)
    }

    @Test
    fun `when 3 km aside is not enough, a bridge up to 5 km away is found`() = runTest {
        val banks = listOf(TestRoad(500 to -20, 500 to edgeM + 20), TestRoad(900 to -20, 900 to edgeM + 20))
        val bridge = TestRoad(500 to -20, 500 to 100, 900 to 100, 900 to -20)
        val source = FakeRoadTileSource(Town.tiles(banks, (0 to 1) to banks, (0 to 2) to listOf(bridge)))
        val leg = finder(source).legBetween(500.0 to 150.0, 900.0 to 150.0)

        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(2 * (2 * edgeM - 50.0) + 400, leg.distanceM, 25.0)
        assertEquals(3, source.reads)
    }

    @Test
    fun `far away is only looked at once, and only when it is needed`() = runTest {
        val near = river(TestRoad(500 to 600, 900 to 600))
        val nearFinder = finder(near)
        assertEquals(1300.0, nearFinder.legBetween(500.0 to 150.0, 900.0 to 150.0).distanceM, 6.0)
        assertEquals(1, near.reads)

        val banks = FakeRoadTileSource(Town.tiles(TestRoad(500 to 100, 500 to 2000), TestRoad(900 to 100, 900 to 2000)))
        val finder = finder(banks)
        repeat(3) { assertEquals(LegKind.NO_WAY, finder.legBetween(500.0 to 150.0, 900.0 to 150.0).kind) }
        // Within 1, 3 and 5 km; after that the roads are still there.
        assertEquals(3, banks.reads)
    }

    @Test
    fun `after a long detour, a shorter way is looked for farther away`() = runTest {
        // Up and down between the banks in the first tile: 4.4 km more than over the bridge.
        val maze = TestRoad(
            500 to 100, 540 to 100, 540 to 1900, 580 to 1900, 580 to 100, 620 to 100, 620 to 1900, 660 to 1900,
            660 to 100, 700 to 100, 700 to 1900, 740 to 1900, 740 to 100, 900 to 100,
        )
        val source = river(maze)
        val leg = finder(source).legBetween(500.0 to 150.0, 900.0 to 150.0)

        assertEquals(2 * (edgeM + 150.0) + 400, leg.distanceM, 12.0)
        assertEquals(2, source.reads)
    }

    @Test
    fun `too many roads far away leave the leg without a way`() = runTest {
        // Below the limit in one tile, above it in two.
        val corners = Array(PlannerConfig.MAX_PIECES * 2 / 3) { 1000 + it % 2 to 1000 + it % 2 }
        val crowd = TestRoad(*corners)
        val source = FakeRoadTileSource(
            Town.tiles(
                listOf(TestRoad(500 to 100, 500 to 2000), TestRoad(900 to 100, 900 to 2000)) + crowd,
                (0 to 1) to listOf(crowd),
            ),
        )

        assertEquals(LegKind.NO_WAY, finder(source).legBetween(500.0 to 150.0, 900.0 to 150.0).kind)
        // Even farther away there are only more.
        assertEquals(2, source.reads)
    }

    @Test
    fun `a place at a junction is on every road that meets there`() = runTest {
        // Less than a meter into a one-way road that leads nowhere.
        val stub = TestRoad(700 to 500, 720 to 500, tags = mapOf("oneway" to "yes"))
        val leg = finder(TestRoad(700 to 100, 700 to 1500), stub).leg(Town.at(700.8, 500.0), Town.at(700.0, 900.0))

        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(400.0, leg.distanceM, 3.0)
    }

    @Test
    fun `a place just beside its road is on it`() = runTest {
        // Junctions shift the ends of roads a little, not the same in every set of roads read.
        val leg = finder(north, west).leg(Town.at(700.0, 501.0), Town.at(1100.0, 500.0))

        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(LegKind.OFF_ROAD, finder(north, west).leg(Town.at(700.0, 510.0), Town.at(1100.0, 500.0)).kind)
    }

    /** Two roads that pass each other at 4 m: the short road between them is not in the map. */
    private val upper = TestRoad(500 to 1000, 1500 to 1000)
    private val lower = TestRoad(500 to 1004, 1500 to 1004)
    private val onUpper = 700.0 to 996.0
    private val onLower = 1300.0 to 1008.0

    private fun TestScope.finder(roads: List<TestRoad>, vararg links: TestLink) =
        finder(FakeRoadTileSource(Town.tiles(roads, links.toList())))

    @Test
    fun `a short road that is missing in the map still leads from one road to the other`() = runTest {
        val roads = listOf(upper, lower)
        assertEquals(LegKind.NO_WAY, finder(roads).legBetween(onUpper, onLower).kind)

        val finder = finder(roads, TestLink(1000.0 to 1000.0, 1000.0 to 1004.0))
        val there = finder.legBetween(onUpper, onLower)
        assertEquals(LegKind.ROAD, there.kind)
        assertEquals(604.0, there.distanceM, 3.0)
        assertEquals(LegKind.ROAD, finder.legBetween(onLower, onUpper).kind)
    }

    @Test
    fun `a missing one-way road is only ridden its way`() = runTest {
        val finder = finder(listOf(upper, lower), TestLink(1000.0 to 1000.0, 1000.0 to 1004.0, isOneWay = true))

        assertEquals(LegKind.ROAD, finder.legBetween(onUpper, onLower).kind)
        assertEquals(LegKind.NO_WAY, finder.legBetween(onLower, onUpper).kind)
    }

    @Test
    fun `two missing roads in a row lead on`() = runTest {
        val far = TestRoad(500 to 1008, 1500 to 1008)
        val finder = finder(
            listOf(upper, far),
            TestLink(1000.0 to 1000.0, 1000.0 to 1004.0),
            TestLink(1000.0 to 1004.0, 1000.0 to 1008.0),
        )

        assertEquals(608.0, finder.legBetween(onUpper, 1300.0 to 1012.0).distanceM, 3.0)
    }

    @Test
    fun `a bridge that ends halfway a straight road is joined where the list says so`() = runTest {
        val bridge = TestRoad(1000 to 500, 1000 to 1000, tags = mapOf("is_bridge" to "true"))
        val from = 1000.0 to 700.0
        val to = 1300.0 to 1000.0
        assertEquals(LegKind.NO_WAY, finder(listOf(upper, bridge)).legBetween(from, to).kind)

        val leg = finder(listOf(upper, bridge), TestLink(1000.0 to 1000.0, 1000.0 to 1000.0)).legBetween(from, to)
        assertEquals(LegKind.ROAD, leg.kind)
        assertEquals(600.0, leg.distanceM, 3.0)
    }

    @Test
    fun `a missing road does not join a road it only comes near`() = runTest {
        val near = TestRoad(500 to 1007, 1500 to 1007)
        val finder = finder(listOf(upper, lower, near), TestLink(1000.0 to 1000.0, 1000.0 to 1004.0))

        assertEquals(LegKind.ROAD, finder.legBetween(onUpper, 1300.0 to 1005.0).kind)
        assertEquals(LegKind.NO_WAY, finder.legBetween(onUpper, 1300.0 to 1011.0).kind)
    }
}

internal fun assertNear(expected: TrailPoint, actual: TrailPoint) {
    assertTrue(abs(expected.latDeg - actual.latDeg) < 0.00002, "$actual, not $expected")
    assertTrue(abs(expected.lonDeg - actual.lonDeg) < 0.00002, "$actual, not $expected")
}
