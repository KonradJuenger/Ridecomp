package com.ridecomp.core.engine.wayback

import com.ridecomp.core.engine.route.RoutePoint
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A route south to north along x = 1000; the rider is on the parallel road x = 700. Meters, south is up. */
class WayBackFinderTest {
    private val route = TestRoad(1000 to 200, 1000 to 1800)
    private val parallel = TestRoad(700 to 200, 700 to 1800)
    private val routePoints = (0..16).map {
        val place = Town.at(1000.0, 200.0 + it * 100)
        RoutePoint(place.latDeg, place.lonDeg, elevationM = null, cumDistanceM = it * 100.0)
    }

    /** From (700, 1000), after leaving the route at 500 m (= south 700). */
    private fun wayWith(vararg roads: TestRoad, east: Double = 700.0, south: Double = 1000.0): WayBack? =
        wayIn(Town.tiles(*roads), east, south)

    private fun wayIn(tiles: RoadTiles, east: Double = 700.0, south: Double = 1000.0): WayBack? {
        val rider = Town.at(east, south)
        return WayBackFinder.load(rider.latDeg, rider.lonDeg, fromRouteM = 300.0, tiles)
            .find(rider.latDeg, rider.lonDeg, routePoints, progressM = 500.0)
            ?.rest(rider.latDeg, rider.lonDeg)?.way
    }

    private fun link(south: Int, vararg tags: Pair<String, String>) =
        TestRoad(700 to south, 1000 to south, tags = tags.toMap())

    private fun assertEndsAt(south: Double, way: WayBack?) {
        val end = assertNotNull(way).points.last()
        val expected = Town.at(1000.0, south)
        assertTrue(abs(end.latDeg - expected.latDeg) < 0.00003, "ends at $end, not $expected")
        assertTrue(abs(end.lonDeg - expected.lonDeg) < 0.00003, "ends at $end, not $expected")
    }

    @Test
    fun `joining the route ahead beats riding back to where it was left`() {
        val way = wayWith(route, parallel, link(700), link(1300))

        assertEndsAt(1300.0, way)
        assertEquals(600.0, assertNotNull(way).distanceM, 5.0)
    }

    @Test
    fun `the shortest way back is taken, whatever kind of road it is`() {
        assertEndsAt(1300.0, wayWith(route, parallel, link(700), link(1300, "kind_detail" to "track")))
    }

    @Test
    fun `without a road ahead the way leads back`() {
        assertEndsAt(700.0, wayWith(route, parallel, link(700)))
    }

    @Test
    fun `one-way streets are only ridden their way`() {
        assertEndsAt(700.0, wayWith(route, parallel, link(700), link(1300, "oneway" to "-1")))
        assertEndsAt(1300.0, wayWith(route, parallel, link(700), link(1300, "oneway" to "yes")))
    }

    @Test
    fun `a road that passes over another does not meet it`() {
        // The bridge crosses the rider's road without touching it.
        val bridge = TestRoad(500 to 1300, 1000 to 1300, tags = mapOf("is_bridge" to "true"))

        assertEndsAt(700.0, wayWith(route, parallel, link(700), bridge))
    }

    @Test
    fun `lanes side by side are not joined, a road that ends just short is`() {
        val lane = TestRoad(750 to 900, 702 to 1000, 702 to 1300, 1000 to 1300)

        assertNull(wayWith(route, parallel, lane, east = 690.0))
        assertEndsAt(1300.0, wayWith(route, parallel, TestRoad(701 to 1300, 1000 to 1300)))
        assertNull(wayWith(route, parallel, TestRoad(703 to 1300, 1000 to 1300)))
    }

    @Test
    fun `the way starts in the nearest lane, not in the one that goes the other way`() {
        val north = TestRoad(700 to 1800, 700 to 200, tags = mapOf("oneway" to "yes"))
        val south = TestRoad(702 to 200, 702 to 1800, tags = mapOf("oneway" to "yes"))
        val ahead = TestRoad(702 to 1300, 1000 to 1300)

        // Rounded to the tile's units the lanes are at 699.9 and 701.7: the other one is 1 m farther.
        assertEndsAt(700.0, wayWith(route, north, south, link(700), ahead, east = 700.3))
        assertEndsAt(1300.0, wayWith(route, north, south, link(700), ahead, east = 701.6))
    }

    @Test
    fun `a short road that is missing in the map is used too`() {
        val roads = listOf(route, parallel, link(700), TestRoad(705 to 1300, 1000 to 1300))

        assertEndsAt(700.0, wayIn(Town.tiles(roads, emptyList())))
        assertEndsAt(1300.0, wayIn(Town.tiles(roads, listOf(TestLink(700.0 to 1300.0, 705.0 to 1300.0)))))
    }

    @Test
    fun `the way goes on over the edge of a tile where the road does not quite meet`() {
        val edge = Town.sideM.toInt()
        val rider = Town.at(edge - 200.0, 1000.0)
        val path = (0..10).map {
            val place = Town.at(edge + 300.0, 500.0 + it * 100)
            RoutePoint(place.latDeg, place.lonDeg, elevationM = null, cumDistanceM = it * 100.0)
        }
        val tiles = Town.tiles(
            listOf(TestRoad(edge - 600 to 1000, edge + 40 to 1000)),
            (1 to 0) to listOf(TestRoad(-40 to 1004, 300 to 1004), TestRoad(300 to 500, 300 to 1500)),
        )

        val way = WayBackFinder.load(rider.latDeg, rider.lonDeg, fromRouteM = 500.0, tiles)
            .find(rider.latDeg, rider.lonDeg, path, progressM = 200.0)
            ?.rest(rider.latDeg, rider.lonDeg)?.way

        assertEquals(500.0, assertNotNull(way).distanceM, 12.0)
    }

    @Test
    fun `no way without roads near the rider, to the route or in the tile`() {
        assertNull(wayWith(route, parallel))
        assertNull(wayWith(route, parallel, link(700), east = 400.0))
        assertNull(wayWith())
        assertNull(wayWith(route, parallel, link(700, "kind" to "highway")))
    }

    @Test
    fun `the way gets shorter on it, ends at the route and is gone off it`() {
        val start = Town.at(700.0, 1000.0)
        val path = assertNotNull(
            WayBackFinder.load(start.latDeg, start.lonDeg, 300.0, Town.tiles(route, parallel, link(1300)))
                .find(start.latDeg, start.lonDeg, routePoints, progressM = 500.0),
        )
        fun restAt(east: Double, south: Double) = Town.at(east, south).let { path.rest(it.latDeg, it.lonDeg) }

        assertEquals(300.0, restAt(710.0, 1300.0)?.way?.distanceM ?: 0.0, 15.0)
        assertNull(assertNotNull(restAt(1000.0, 1300.0)).way)
        assertNull(restAt(600.0, 1000.0))
    }
}
