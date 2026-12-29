package com.ridecomp.ui.map

import androidx.compose.ui.unit.dp
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.ridecomp.ui.theme.DarkRideCompColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.collections.immutable.persistentListOf

/** The map to draw a route on (T41.8). */
class PlannerMapStyleTest {
    private val labels = MapLabelSources(MapLabelLevel.FULL, persistentListOf())
    private val layers: List<JsonObject> = JsonParser.parseString(
        OfflineMapStyle.json(
            isOnline = true,
            isCached = false,
            regionPaths = emptyList(),
            colors = DarkRideCompColors,
            use = MapUse.PLANNER,
            labels = labels,
        ),
    ).asJsonObject.getAsJsonArray("layers").map { it.asJsonObject }
    private val ids = layers.map { it.get("id").asString }

    @Test
    fun `T41_8 - no name lies on the line of the route`() {
        val names = layers.filter { it.getAsJsonObject("layout")?.has("text-field") == true }
        val lines = listOf("route_edge", "route").map { ids.indexOf(it) }

        assertTrue("online_road_names_major" in names.map { it.get("id").asString })
        assertTrue(names.maxOf { layers.indexOf(it) } < lines.min())
        assertTrue(lines.max() < ids.indexOf("position"))
    }

    @Test
    fun `T41_8 - 3D has its buildings, the ends of a ride are not drawn`() {
        assertTrue("online_buildings_3d" in ids)
        assertTrue("endpoint" !in ids)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `T41_8 - the buttons never reach the header or the tip`() {
        assertEquals(1, buttonsPerRow(500.dp), "a normal phone")
        assertEquals(2, buttonsPerRow(330.dp))
        assertEquals(0, buttonsPerRow(220.dp), "a small phone with the panel open")
        assertEquals(0, buttonsPerRow(0.dp))
    }
}
