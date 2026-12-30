package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.elevation.ElevationPack
import com.ridecomp.core.engine.elevation.RouteProfile
import com.ridecomp.core.engine.elevation.TerrainHeights
import com.ridecomp.core.engine.geo.GeoMath
import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.route.RoutePoint
import com.ridecomp.core.engine.route.TurnDetector
import com.ridecomp.core.engine.wayback.DirectionFixes
import com.ridecomp.core.engine.wayback.FileBytes
import com.ridecomp.core.engine.wayback.PmTilesReader
import com.ridecomp.core.engine.wayback.RoadLinks
import com.ridecomp.core.engine.wayback.RoadTiles
import com.ridecomp.core.source.RoadTileSource
import com.ridecomp.core.testing.FakeTerrainSource
import com.ridecomp.core.testing.TestDispatcherProvider
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assume.assumeTrue

/**
 * Rides the routes of `scripts/maps/route-samples` in the real map packs and writes how they compare with
 * OpenStreetMap (T32.5). Skipped unless RIDECOMP_ROUTE_SAMPLES names a folder with samples.tsv and the packs.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteSamplesTest {
    /** [road] = the way over the roads of OpenStreetMap, each point with the number of the road that leads to it. */
    private class Sample(val place: String, val osmM: Double, val road: List<Pair<TrailPoint, String>>)

    @Test
    fun `routes in every province are as long as in OpenStreetMap`() {
        val folder = System.getenv("RIDECOMP_ROUTE_SAMPLES")?.let(::File)
        assumeTrue(folder != null)
        val samples = File(folder, "samples.tsv").readLines().map { line ->
            val parts = line.split('\t')
            val road = parts.last().split(';').map { step ->
                val (lat, lon, way) = step.split(',')
                TrailPoint(lat.toDouble(), lon.toDouble()) to way
            }
            Sample(parts.first(), parts[parts.lastIndex - 1].toDouble(), road)
        }
        fun asset(name: String) = File("../app/src/main/assets/maps/$name").readBytes()
        val fixes = DirectionFixes.parse(asset("oneway-fixes.bin"))
        val links = RoadLinks.parse(asset("road-links.bin"))
        fun forEachPlace(result: String, ride: (List<Sample>, RoadTiles, (String) -> Unit) -> Unit) =
            File(folder, result).printWriter().use { out ->
                samples.groupBy { it.place }.forEach { (place, routes) ->
                    val pack = File(folder, "${CITY_PACKS[place] ?: place}.pmtiles")
                    RandomAccessFile(pack, "r").use { file -> ride(routes, tiles(file, fixes, links), out::println) }
                }
            }
        forEachPlace("result.tsv", ::ride)
        forEachPlace("styles.tsv", ::rideStyles)
        fun withHeights(place: String, ride: (TerrainHeights) -> Unit) {
            val pack = File(folder, "elevation-${CITY_PACKS[place] ?: place}${ElevationPack.FILE_EXTENSION}")
            if (pack.exists()) {
                RandomAccessFile(pack, "r").use { file ->
                    ride(requireNotNull(ElevationPack.open { offset, length -> file.read(offset, length) }))
                }
            }
        }
        forEachPlace("climbs.tsv") { routes, tiles, write ->
            withHeights(routes.first().place) { rideHills(routes, tiles, it, write) }
        }
        forEachPlace("choices.tsv") { routes, tiles, write ->
            withHeights(routes.first().place) { offerChoices(routes, tiles, it, write) }
        }
    }

    /** Place, time for the route and for the others, then of each choice: style, length, climb and line (T41.4). */
    private fun offerChoices(
        routes: List<Sample>,
        tiles: RoadTiles,
        heights: TerrainHeights,
        write: (String) -> Unit,
    ) = runTest(timeout = TIMEOUT) {
        val planner = RoutePlanner(finder(tiles, heights))
        for (route in routes) {
            val plan = RoutePlan(listOf(route.road.first(), route.road.last()).map { (at, _) -> PlanPoint(at) })
            val startNs = System.nanoTime()
            while (planner.findNext(plan)) yield()
            val foundNs = System.nanoTime()
            while (planner.findOthers(plan)) yield()
            val ms = listOf(foundNs - startNs, System.nanoTime() - foundNs).joinToString("\t") {
                "%.2f".format(Locale.ROOT, it / 1e6)
            }
            val choices = planner.choices(plan).orEmpty().joinToString("\t") { (style, found) ->
                val ascentM = RouteProfile.of(found.line(), heights).ascentM ?: 0.0
                val line = found.line().joinToString(";") { "${it.latDeg},${it.lonDeg}" }
                "$style\t${found.distanceM.toInt()}\t${ascentM.toInt()}\t$line"
            }
            write("${route.place}\t$ms\t$choices")
        }
    }

    /** Place, then without and with climb data: kind, length, climb, time to read and to search, and line (T41.2). */
    private fun rideHills(routes: List<Sample>, tiles: RoadTiles, heights: TerrainHeights, write: (String) -> Unit) =
        runTest(timeout = TIMEOUT) {
            val finders = listOf(finder(tiles), finder(tiles, heights))
            for (route in routes) {
                val found = finders.map { finder ->
                    val from = finder.place(route.road.first().first, PlannerConfig.MIN_TO_ROAD_M)
                    val to = finder.place(route.road.last().first, PlannerConfig.MIN_TO_ROAD_M)
                    val readNs = System.nanoTime()
                    finder.leg(from, to, RouteStyle.SHORTEST)
                    val startNs = System.nanoTime()
                    val leg = finder.leg(from, to)
                    val ms = listOf(startNs - readNs, System.nanoTime() - startNs)
                        .joinToString("\t") { "%.2f".format(Locale.ROOT, it / 1e6) }
                    val ascentM = RouteProfile.of(leg.points, heights).ascentM ?: 0.0
                    val line = leg.points.joinToString(";") { "${it.latDeg},${it.lonDeg}" }
                    "${leg.kind}\t${leg.distanceM.toInt()}\t${ascentM.toInt()}\t$ms\t$line"
                }
                write("${route.place}\t${found.joinToString("\t")}")
            }
        }

    /** What the rider gets: place, style, length, turns, time and line of every route (T41.1). */
    private fun rideStyles(routes: List<Sample>, tiles: RoadTiles, write: (String) -> Unit) =
        runTest(timeout = TIMEOUT) {
            val finder = finder(tiles)
            for (route in routes) {
                val from = finder.place(route.road.first().first, PlannerConfig.MIN_TO_ROAD_M)
                val to = finder.place(route.road.last().first, PlannerConfig.MIN_TO_ROAD_M)
                // Reads the roads: only the search is timed.
                finder.leg(from, to, RouteStyle.SHORTEST)
                for (style in RouteStyle.entries) {
                    val startNs = System.nanoTime()
                    val leg = finder.leg(from, to, style)
                    val ms = "%.2f".format(Locale.ROOT, (System.nanoTime() - startNs) / 1e6)
                    val turns = TurnDetector.detect(leg.points.asRoute()).size
                    val line = leg.points.joinToString(";") { "${it.latDeg},${it.lonDeg}" }
                    write("${route.place}\t$style\t${leg.kind}\t${leg.distanceM.toInt()}\t$turns\t$ms\t$line")
                }
            }
        }

    private fun List<TrailPoint>.asRoute(): List<RoutePoint> =
        zip(lengthsM(this)) { at, m -> RoutePoint(at.latDeg, at.lonDeg, elevationM = null, cumDistanceM = m) }

    /** From the first point to each of them. */
    private fun lengthsM(line: List<TrailPoint>): List<Double> =
        line.zipWithNext { a, b -> GeoMath.distanceM(a.latDeg, a.lonDeg, b.latDeg, b.lonDeg) }
            .runningFold(0.0, Double::plus)

    private fun ride(routes: List<Sample>, tiles: RoadTiles, write: (String) -> Unit) = runTest(timeout = TIMEOUT) {
        val finder = finder(tiles)
        routes.forEach { route ->
            val leg = finder.legTo(route, route.road.lastIndex)
            val wrong = if (leg.isAsShortAs(route.osmM)) null else finder.firstWrong(route)
            val ends = listOf(route.road.first(), route.road.last()).joinToString("\t") { (at, _) ->
                "${at.latDeg}\t${at.lonDeg}"
            }
            val where = wrong?.let { (at, way) -> "${at.latDeg}\t${at.lonDeg}\t$way" } ?: "\t\t"
            val line = leg.points.joinToString(";") { "${it.latDeg},${it.lonDeg}" }
            write("${route.place}\t$ends\t${route.osmM.toInt()}\t${leg.distanceM.toInt()}\t${leg.kind}\t$where\t$line")
        }
    }

    private suspend fun LegFinder.legTo(route: Sample, index: Int): RouteLeg = leg(
        place(route.road.first().first, PlannerConfig.MIN_TO_ROAD_M),
        place(route.road[index].first, PlannerConfig.MIN_TO_ROAD_M),
        RouteStyle.SHORTEST,
    )

    private fun RouteLeg.isAsShortAs(osmM: Double) = kind == LegKind.ROAD && distanceM <= osmM + SLACK_M

    /** The first place on the road the app only reaches by a detour, or not at all: what is wrong is there. */
    private suspend fun LegFinder.firstWrong(route: Sample): Pair<TrailPoint, String> {
        val lengths = lengthsM(route.road.map { (at, _) -> at })
        var good = 0
        var wrong = route.road.lastIndex
        while (wrong - good > 1) {
            val middle = (good + wrong) / 2
            if (legTo(route, middle).isAsShortAs(lengths[middle])) good = middle else wrong = middle
        }
        return route.road[wrong]
    }

    private fun TestScope.finder(tiles: RoadTiles, heights: TerrainHeights? = null): LegFinder {
        val source = object : RoadTileSource {
            override suspend fun <T : Any> read(bounds: MapBounds, use: (RoadTiles) -> T?): T? = use(tiles)
        }
        val dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))
        return LegFinder(source, FakeTerrainSource(heights), dispatchers)
    }

    private fun tiles(file: RandomAccessFile, directionFixes: DirectionFixes, roadLinks: RoadLinks): RoadTiles {
        val reader = requireNotNull(
            PmTilesReader.open(
                FileBytes { offset, length -> file.read(offset, length) },
            ),
        )
        return object : RoadTiles {
            override val fixes = directionFixes
            override val links = roadLinks

            override fun tile(x: Int, y: Int) = reader.tile(x, y)
        }
    }

    private fun RandomAccessFile.read(offset: Long, length: Int): ByteArray? = if (offset + length > length()) {
        null
    } else {
        ByteArray(length).also {
            seek(offset)
            readFully(it)
        }
    }

    private companion object {
        const val SLACK_M = 50.0
        val TIMEOUT = kotlin.time.Duration.INFINITE
        val CITY_PACKS = mapOf(
            "unpad" to "jawa-barat",
            "bandung" to "jawa-barat",
            "jakarta" to "dki-jakarta",
            "yogyakarta" to "di-yogyakarta",
        )
    }
}
