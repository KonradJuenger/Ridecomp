package com.ridecomp.core.engine.wayback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DirectionFixesTest {
    private val oneWay = mapOf("oneway" to "yes")

    /** The corners of a road in tile units, as they are in the tile. */
    private fun corners(road: TestRoad): List<Corner> = RoadTile.roads(Town.tile(road)).single().corners()

    private fun RoadLine.corners() = xs.indices.map { Corner((xs[it] * 4_096).toInt(), (ys[it] * 4_096).toInt()) }

    private fun fixes(vararg fixes: DirectionFix) =
        DirectionFixes.parse(directionFixes(Town.TILE_X, Town.TILE_Y, *fixes))

    private fun roads(road: TestRoad, fixes: DirectionFixes) =
        RoadTile.roads(Town.tile(road), fixes.at(Town.TILE_X, Town.TILE_Y))

    @Test
    fun `only the wrong part of a line is turned round`() {
        val road = TestRoad(200 to 500, 500 to 500, 800 to 500, 1100 to 900, tags = oneWay)
        val corners = corners(road)

        val lines = roads(road, fixes(DirectionFix(corners[1], 1, corners[2])))

        assertEquals(
            listOf(RoadDirection.FORWARD, RoadDirection.BACKWARD, RoadDirection.FORWARD),
            lines.map { it.direction },
        )
        assertEquals(
            listOf(corners.subList(0, 2), corners.subList(1, 3), corners.subList(2, 4)),
            lines.map {
                it.corners()
            },
        )
    }

    @Test
    fun `a whole line, and two parts of one line`() {
        val road = TestRoad(200 to 500, 500 to 500, 800 to 500, 1100 to 900, tags = oneWay)
        val c = corners(road)

        assertEquals(
            listOf(RoadDirection.BACKWARD),
            roads(road, fixes(DirectionFix(c[0], 3, c[3]))).map {
                it.direction
            },
        )
        assertEquals(
            listOf(RoadDirection.BACKWARD, RoadDirection.FORWARD, RoadDirection.BACKWARD),
            roads(road, fixes(DirectionFix(c[2], 1, c[3]), DirectionFix(c[0], 1, c[1]))).map { it.direction },
        )
    }

    @Test
    fun `of two sides of a ring with the same ends only the wrong one is turned round`() {
        // The script splits the fix at a corner that the other side does not have.
        val wrong = TestRoad(200 to 500, 400 to 300, 600 to 300, 800 to 500, tags = oneWay)
        val right = TestRoad(200 to 500, 400 to 700, 600 to 700, 800 to 500, tags = oneWay)
        val c = corners(wrong)
        val fixes = fixes(DirectionFix(c[0], 1, c[1]), DirectionFix(c[1], 2, c[3]))

        assertEquals(listOf(RoadDirection.FORWARD), roads(right, fixes).map { it.direction })
        val lines = roads(wrong, fixes)
        assertEquals(listOf(RoadDirection.BACKWARD, RoadDirection.BACKWARD), lines.map { it.direction })
        assertEquals(listOf(c.subList(0, 2), c.subList(1, 4)), lines.map { it.corners() })
    }

    @Test
    fun `a line that passes the same corner twice is turned where the fix says`() {
        val road = TestRoad(500 to 500, 800 to 500, 800 to 800, 500 to 500, 200 to 500, tags = oneWay)
        val c = corners(road)

        val lines = roads(road, fixes(DirectionFix(c[3], 1, c[4])))

        assertEquals(listOf(RoadDirection.FORWARD, RoadDirection.BACKWARD), lines.map { it.direction })
        assertEquals(c.subList(3, 5), lines.last().corners())
    }

    @Test
    fun `a ring in the middle of a line is turned round, the rest is not`() {
        val road = TestRoad(200 to 500, 500 to 500, 800 to 500, 800 to 800, 500 to 500, 500 to 200, tags = oneWay)
        val c = corners(road)

        val lines = roads(road, fixes(DirectionFix(c[1], 3, c[4])))

        assertEquals(
            listOf(RoadDirection.FORWARD, RoadDirection.BACKWARD, RoadDirection.FORWARD),
            lines.map { it.direction },
        )
        assertEquals(listOf(c.subList(0, 2), c.subList(1, 5), c.subList(4, 6)), lines.map { it.corners() })
    }

    @Test
    fun `a line is cut where the tile left out the corner`() {
        val road = TestRoad(200 to 500, 1000 to 500, 1000 to 900, tags = oneWay)
        val (a, b, c) = corners(road)
        val seam = Corner(a.x + 100, a.y)
        val other = Corner(a.x + 200, a.y)

        val before = roads(road, fixes(DirectionFix(a, 1, b, last = seam)))
        assertEquals(listOf(RoadDirection.BACKWARD, RoadDirection.FORWARD), before.map { it.direction })
        assertEquals(listOf(listOf(a, seam), listOf(seam, b, c)), before.map { it.corners() })

        val after = roads(road, fixes(DirectionFix(a, 2, c, first = seam)))
        assertEquals(listOf(RoadDirection.FORWARD, RoadDirection.BACKWARD), after.map { it.direction })
        assertEquals(listOf(listOf(a, seam), listOf(seam, b, c)), after.map { it.corners() })

        // Right only between the two seams.
        val both = roads(road, fixes(DirectionFix(a, 1, b, last = seam), DirectionFix(a, 2, c, first = other)))
        assertEquals(
            listOf(RoadDirection.BACKWARD, RoadDirection.FORWARD, RoadDirection.BACKWARD),
            both.map { it.direction },
        )
        assertEquals(listOf(listOf(a, seam), listOf(seam, other), listOf(other, b, c)), both.map { it.corners() })
    }

    @Test
    fun `of two fixes for the same part the first one counts`() {
        val road = TestRoad(200 to 500, 1000 to 500, 1000 to 900, tags = oneWay)
        val (a, b, c) = corners(road)
        val seam = Corner(a.x + 100, a.y)

        val lines = roads(road, fixes(DirectionFix(a, 1, b, last = seam), DirectionFix(a, 1, b)))

        assertEquals(listOf(RoadDirection.BACKWARD, RoadDirection.FORWARD), lines.map { it.direction })
        assertEquals(listOf(listOf(a, seam), listOf(seam, b, c)), lines.map { it.corners() })
    }

    @Test
    fun `a map that is already right, a two-way road and other tiles stay as they are`() {
        val road = TestRoad(200 to 500, 500 to 500, 800 to 500, tags = oneWay)
        val c = corners(road)
        val fixes = fixes(DirectionFix(c[0], 1, c[1]))

        val right = TestRoad(800 to 500, 500 to 500, 200 to 500, tags = oneWay)
        assertEquals(listOf(RoadDirection.FORWARD), roads(right, fixes).map { it.direction })
        val twoWay = TestRoad(*road.corners)
        assertEquals(listOf(RoadDirection.BOTH), roads(twoWay, fixes).map { it.direction })
        assertTrue(fixes.at(Town.TILE_X + 1, Town.TILE_Y).isEmpty())
    }

    @Test
    fun `the part of a two-way road that is a roundabout becomes one-way`() {
        val road = TestRoad(200 to 500, 500 to 500, 800 to 500, 1100 to 900)
        val c = corners(road)
        fun part(real: RoadDirection) = DirectionFix(c[1], 1, c[2], drawn = RoadDirection.BOTH, real = real)

        for (real in listOf(RoadDirection.FORWARD, RoadDirection.BACKWARD)) {
            val lines = roads(road, fixes(part(real)))

            assertEquals(listOf(RoadDirection.BOTH, real, RoadDirection.BOTH), lines.map { it.direction })
            assertEquals(listOf(c.subList(0, 2), c.subList(1, 3), c.subList(2, 4)), lines.map { it.corners() })
        }

        // A map that has it as a one-way road is left alone.
        val oneWayRoad = TestRoad(*road.corners, tags = oneWay)
        val lines = roads(oneWayRoad, fixes(part(RoadDirection.BACKWARD)))
        assertEquals(listOf(RoadDirection.FORWARD), lines.map { it.direction })
    }

    @Test
    fun `a damaged list changes nothing`() {
        val whole =
            directionFixes(Town.TILE_X, Town.TILE_Y, DirectionFix(Corner(1, 2), 3, Corner(4, 5), first = Corner(2, 2)))

        for (size in 0 until whole.size) assertTrue(DirectionFixes.parse(whole.copyOf(size)).isEmpty, "$size")
        for (at in whole.indices) DirectionFixes.parse(whole.copyOf().also { it[at] = -1 })
        assertTrue(DirectionFixes.parse(gzip("RCOW".toByteArray() + 9)).isEmpty)
    }

    @Test
    fun `the format of the script`() {
        // The bytes of test_encode in scripts/maps/test_oneway.py.
        val bytes = "RCOW".toByteArray() +
            intArrayOf(1, 1, 0xC1, 0x80, 0x01, 1, 0x90, 0x03, 5, 2, 0xC7, 0x01, 0xCE, 0x01, 3, 1, 2, 4, 6).map {
                it.toByte()
            }

        val fix = DirectionFixes.parse(gzip(bytes)).at(1, 65).single()

        val expected = DirectionFix(Corner(200, -3), 2, Corner(100, 100), Corner(199, -2), Corner(202, 0))
        assertEquals(expected, fix)

        for ((marks, real) in listOf(12 to RoadDirection.FORWARD, 4 to RoadDirection.BACKWARD)) {
            val roundabout = bytes.copyOf(bytes.size - 5) + marks.toByte()
            assertEquals(
                DirectionFix(Corner(200, -3), 2, Corner(100, 100), drawn = RoadDirection.BOTH, real = real),
                DirectionFixes.parse(gzip(roundabout)).at(1, 65).single(),
            )
        }
    }
}
