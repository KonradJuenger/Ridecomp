package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.wayback.DirectionFixes
import com.ridecomp.core.engine.wayback.FileBytes
import com.ridecomp.core.engine.wayback.PmTilesReader
import com.ridecomp.core.engine.wayback.RoadTiles
import com.ridecomp.core.source.RoadTileSource
import com.ridecomp.core.testing.TestDispatcherProvider
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.Test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue

/**
 * Rides the routes of `scripts/maps/route-samples` in the real map packs and writes how they compare with
 * OpenStreetMap (T32.5). Skipped unless RIDECOMP_ROUTE_SAMPLES names a folder with samples.tsv and the packs.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteSamplesTest {
    private class Sample(val place: String, val from: TrailPoint, val to: TrailPoint, val osmM: Double)

    @Test
    fun `routes in every province are as long as in OpenStreetMap`() {
        val folder = System.getenv("RIDECOMP_ROUTE_SAMPLES")?.let(::File)
        assumeTrue(folder != null)
        val samples = File(folder, "samples.tsv").readLines().map { line ->
            val numbers = line.split('\t').drop(1).map { it.toDouble() }
            fun point(at: Int) = TrailPoint(numbers[at], numbers[at + 1])
            Sample(line.substringBefore('\t'), point(0), point(2), numbers.last())
        }
        val fixes = DirectionFixes.parse(File("../app/src/main/assets/maps/oneway-fixes.bin").readBytes())
        File(folder, "result.tsv").printWriter().use { out ->
            samples.groupBy { it.place }.forEach { (place, routes) ->
                val pack = File(folder, "${CITY_PACKS[place] ?: place}.pmtiles")
                RandomAccessFile(pack, "r").use { file -> ride(routes, tiles(file, fixes), out::println) }
            }
        }
    }

    private fun ride(routes: List<Sample>, tiles: RoadTiles, write: (String) -> Unit) = runTest(timeout = TIMEOUT) {
        val finder = finder(tiles)
        routes.forEach { route ->
            val from = finder.place(route.from, PlannerConfig.MIN_TO_ROAD_M)
            val to = finder.place(route.to, PlannerConfig.MIN_TO_ROAD_M)
            val leg = finder.leg(from, to)
            val places = with(route) { "${from.latDeg}\t${from.lonDeg}\t${to.latDeg}\t${to.lonDeg}" }
            write("${route.place}\t$places\t${route.osmM.toInt()}\t${leg.distanceM.toInt()}\t${leg.kind}")
        }
    }

    private fun TestScope.finder(tiles: RoadTiles): LegFinder {
        val source = object : RoadTileSource {
            override suspend fun <T : Any> read(bounds: MapBounds, use: (RoadTiles) -> T?): T? = use(tiles)
        }
        return LegFinder(source, TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)))
    }

    private fun tiles(file: RandomAccessFile, directionFixes: DirectionFixes): RoadTiles {
        val reader = requireNotNull(
            PmTilesReader.open(
                FileBytes { offset, length ->
                    if (offset + length > file.length()) {
                        null
                    } else {
                        ByteArray(length).also {
                            file.seek(offset)
                            file.readFully(it)
                        }
                    }
                },
            ),
        )
        return object : RoadTiles {
            override val fixes = directionFixes

            override fun tile(x: Int, y: Int) = reader.tile(x, y)
        }
    }

    private companion object {
        val TIMEOUT = kotlin.time.Duration.INFINITE
        val CITY_PACKS = mapOf(
            "unpad" to "jawa-barat",
            "bandung" to "jawa-barat",
            "jakarta" to "dki-jakarta",
            "yogyakarta" to "di-yogyakarta",
        )
    }
}
