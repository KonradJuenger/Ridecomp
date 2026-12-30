package com.ridecomp.core.engine.wayback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoadLinksTest {
    private val first = RoadLink(Corner(10, 4_000), Corner(3, 4_006), isOneWay = false)
    private val second = RoadLink(Corner(900, 20), Corner(907, 20), isOneWay = true)
    private val point = RoadLink(Corner(-2, 5), Corner(-2, 5), isOneWay = false)
    private val file = roadLinks(mapOf((1 to 65) to listOf(first, second), (1 to 70) to listOf(point)))

    @Test
    fun `every tile has its own links`() {
        val links = RoadLinks.parse(file)

        assertFalse(links.isEmpty)
        assertEquals(listOf(first, second), links.at(1, 65))
        assertEquals(listOf(point), links.at(1, 70))
        assertEquals(emptyList(), links.at(1, 66))
        assertEquals(emptyList(), links.at(65, 1))
    }

    @Test
    fun `a damaged file counts as no links`() {
        for (size in file.indices) assertTrue(RoadLinks.parse(file.copyOf(size)).isEmpty, "$size")
        for (at in file.indices) RoadLinks.parse(file.copyOf().also { it[at] = -1 })
        assertTrue(RoadLinks.parse(gzip("RCRL".toByteArray() + 9)).isEmpty)
        // The same tile twice, and a tile outside the world: they could not be found again.
        val twoTiles = byteArrayOf(1, 2, 5, 0)
        assertFalse(RoadLinks.parse(gzip("RCRL".toByteArray() + twoTiles + 1 + 0)).isEmpty)
        assertTrue(RoadLinks.parse(gzip("RCRL".toByteArray() + twoTiles + 0 + 0)).isEmpty)
        assertTrue(RoadLinks.parse(gzip("RCRL".toByteArray() + twoTiles + byteArrayOf(-1, -1, -1, -1, 1) + 0)).isEmpty)
        // Says it holds more than it does.
        assertTrue(RoadLinks.parse(gzip("RCRL".toByteArray() + 1 + 1 + 1 + 100)).isEmpty)
        assertTrue(RoadLinks.parse(gzip("RCRL".toByteArray() + 1 + ByteArray(9) { -1 } + 1)).isEmpty)
    }
}
