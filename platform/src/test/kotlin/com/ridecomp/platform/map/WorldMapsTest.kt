package com.ridecomp.platform.map

import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorldMapsTest {
    @Test
    fun `Berlin ranks above districts and names ignore accents`() {
        val cities = sequenceOf(
            "Berlin Köpenick\tGermany\t52.44\t13.58",
            "Berlin\tGermany\t52.52437\t13.41053",
            "São Paulo\tBrazil\t-23.55\t-46.63",
        )
        assertEquals("Berlin", CitySearch.find("BERLIN", cities).first().name)
        assertEquals("São Paulo", CitySearch.find("sao p", cities).single().name)
    }

    @Test
    fun `terrarium encoding handles sea level and below sea level`() {
        assertEquals(0, WorldTerrain.halfMetres(0xff800000.toInt()))
        assertEquals(71, WorldTerrain.halfMetres(0xff802380.toInt()))
        assertEquals(-10, WorldTerrain.halfMetres(0xff7ffb00.toInt()))
    }

    @Test
    fun `Berlin terrain storage includes whole tiles and the grid header`() {
        val berlin = WorldArea(TrailPoint(52.52437, 13.41053), 40, "Berlin")
        assertEquals(2_621_472L, WorldTerrain(berlin.bounds).size)
        assertEquals(40_108_064L, WorldTerrain(berlin.copy(widthKm = 200).bounds).size)
    }

    @Test
    fun `terrain is read offline only inside its selected bounds`() {
        val area = WorldTerrain(MapBounds(13.4, 52.51, 13.42, 52.53))
        val file = File.createTempFile("world", ".terrain")
        try {
            RandomAccessFile(file, "rw").use { input ->
                input.setLength(area.size)
                val heights = area.read(input)
                assertEquals(0.0, heights.heightM(52.52, 13.41))
                assertNull(heights.heightM(48.0, 13.41))
            }
        } finally {
            file.delete()
        }
    }
}
