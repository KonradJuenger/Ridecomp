package com.ridecomp.core.engine.wayback

import com.ridecomp.core.engine.map.PmTilesHeader
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea
import com.ridecomp.core.util.getOrNull
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorldExtractTest {
    private val berlin = TrailPoint(52.52437, 13.41053)
    private val berlinArea = WorldArea(berlin, 40, "Berlin")
    private val road = Town.tile(TestRoad(0 to 0, 100 to 0))

    private fun ByteArray.source() = FileBytes { offset, length ->
        if (offset + length > size) null else copyOfRange(offset.toInt(), offset.toInt() + length)
    }

    @Test
    fun `Berlin extract preserves road data and opens offline with its own local bounds`() {
        val original = pmTiles(8802, 5372, road)
        val plan = WorldExtract.plan(original.source(), berlinArea.bounds)
        val output = ByteArrayOutputStream()
        var written = 0L
        plan.write(output) { written = it }
        assertEquals(plan.sizeBytes, written)
        assertEquals(written, output.size().toLong())
        val data = output.toByteArray()
        val info = assertNotNull(PmTilesHeader.parse(data).getOrNull())
        assertTrue(info.bounds.contains(52.52, 13.41))
        assertTrue(!info.bounds.contains(48.13, 11.58))
        val reader = assertNotNull(PmTilesReader.open(data.source()))
        assertContentEquals(road, reader.tile(8802, 5372))
        assertNull(reader.tile(8803, 5372))
    }

    @Test
    fun `selects the expected road tile in both hemispheres`() {
        fun verify(point: TrailPoint, x: Int, y: Int) {
            val plan = WorldExtract.plan(pmTiles(x, y, road).source(), WorldArea(point, 5, "").bounds)
            val output = ByteArrayOutputStream()
            plan.write(output) {}
            assertContentEquals(road, PmTilesReader.open(output.toByteArray().source())?.tile(x, y))
        }
        verify(TrailPoint(-33.87, 151.2), 15073, 9831)
        verify(TrailPoint(40.715, -74.0), 4824, 6159)
        verify(TrailPoint(35.67, 139.75), 14552, 6452)
    }

    @Test
    fun `Berlin squares retain all zooms and readable road tiles across leaf directories`() {
        val planet = pmTilesRun(0, 400_000_000, road)
        for ((width, count) in listOf(40 to 1092L, 200 to 24621L)) {
            val plan = WorldExtract.plan(planet.source(), berlinArea.copy(widthKm = width).bounds)
            val output = ByteArrayOutputStream()
            var written = 0L
            plan.write(output) { written = it }
            val data = output.toByteArray()
            assertEquals(plan.sizeBytes, data.size.toLong())
            assertEquals(plan.sizeBytes, written)
            val header = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(count, header.getLong(72))
            assertTrue(header.getLong(8) + header.getLong(16) <= 16384)
            assertEquals(width == 200, header.getLong(48) > 0)
            val reader = assertNotNull(PmTilesReader.open(data.source()))
            assertContentEquals(road, reader.tile(8802, 5372))
            if (width == 200) {
                assertContentEquals(road, reader.tile(8735, 5304))
                assertContentEquals(road, reader.tile(8869, 5439))
                assertNull(reader.tile(8870, 5439))
                val last = assertNotNull(reader.locate(PmTilesReader.tileId(8869, 5439)))
                assertTrue(last.offset > header.getLong(56))
            } else {
                assertNull(reader.tile(8735, 5304))
            }
        }
    }

    @Test
    fun `wrapped taps and polar widths stay within map and tile limits`() {
        assertEquals(200, WorldArea.widths(berlin.latDeg).last())
        val north = WorldArea.at(TrailPoint(86.0, 181.0), 200)
        assertEquals(TrailPoint(WorldArea.MAX_LAT, -179.0), north.center)
        assertEquals(20, north.widthKm)
        assertEquals(WorldArea.MAX_LAT, north.bounds.maxLat)
        val source = pmTilesRun(0, 400_000_000, road).source()
        WorldExtract.plan(source, north.bounds)
        assertFailsWith<IllegalArgumentException> {
            WorldExtract.plan(source, berlinArea.copy(widthKm = 500).bounds)
        }
    }

    @Test
    fun `truncated tile range fails before installation`() {
        val input = pmTiles(8802, 5372, road)
        val plan = WorldExtract.plan(input.copyOf(input.size - 1).source(), berlinArea.bounds)
        assertFailsWith<IOException> { plan.write(ByteArrayOutputStream()) {} }
    }

    @Test
    fun `inputs respect map limits and names cannot escape the map folder`() {
        assertEquals(berlin, WorldArea.coordinates("52.52437, 13.41053"))
        listOf("", "Berlin", "12,34,56", "NaN,0", "86,0", "0,181").forEach {
            assertNull(WorldArea.coordinates(it))
        }
        assertTrue(40 in WorldArea.widths(berlin.latDeg))
        assertEquals(listOf(5, 10, 20), WorldArea.widths(85.0))
        assertTrue(WorldArea(berlin, 10, "../").name.none { it in "./" })
        assertEquals(180.0, WorldArea(TrailPoint(0.0, 179.99), 20, "").bounds.maxLon)
    }
}
