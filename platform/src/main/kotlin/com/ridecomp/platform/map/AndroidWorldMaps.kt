package com.ridecomp.platform.map

import android.content.Context
import com.ridecomp.core.engine.map.MapPackError
import com.ridecomp.core.engine.map.OfflineMapConfig
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea
import com.ridecomp.core.engine.wayback.WorldExtract
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.WorldCity
import com.ridecomp.core.source.WorldMapSize
import com.ridecomp.core.source.WorldMapSource
import com.ridecomp.core.util.runCatchingCancellable
import com.ridecomp.platform.system.TrafficTags
import com.ridecomp.platform.system.withTrafficTag
import java.io.File
import java.text.Normalizer
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class AndroidWorldMaps(
    private val context: Context,
    private val maps: AndroidOfflineMapStore,
    private val dispatchers: DispatcherProvider,
) : WorldMapSource {
    override suspend fun search(query: String): List<WorldCity> = withContext(dispatchers.io) {
        context.assets.open("maps/cities.tsv").bufferedReader().useLines { cities ->
            CitySearch.find(query, cities)
        }
    }

    override suspend fun download(
        area: WorldArea,
        room: Long,
        confirm: suspend (WorldMapSize) -> Unit,
        progress: (Long, Long) -> Unit,
    ): MapPackError? {
        val job = currentCoroutineContext()
        val plan = withContext(dispatchers.io) {
            withTrafficTag(TrafficTags.MAP_PACKS) {
                WorldExtract.plan(PlanetSource { job.ensureActive() }, area.bounds)
            }
        }
        val terrain = WorldTerrain(area.bounds)
        val size = WorldMapSize(plan.sizeBytes, terrain.size)
        val total = size.totalBytes
        withContext(dispatchers.io) { storageError(total, room) }?.let {
            progress(0, total)
            return it
        }
        confirm(size)
        return withContext(dispatchers.io) {
            storageError(total, room)?.let { return@withContext it }
            val map = File.createTempFile("world", ".map", context.cacheDir)
            val heights = File.createTempFile("world", ".dem", context.cacheDir)
            try {
                val ready = withTrafficTag(TrafficTags.MAP_PACKS) {
                    map.outputStream().buffered().use { out -> plan.write(out) { progress(it, total) } }
                    // Missing terrain must not prevent the rider from using the roads.
                    runCatchingCancellable {
                        terrain.download(heights, { job.ensureActive() }) { progress(plan.sizeBytes + it, total) }
                    }.isSuccess
                }
                job.ensureActive()
                withContext(NonCancellable) {
                    maps.installArea(map, area.name, heights.takeIf { ready })
                }
            } finally {
                map.delete()
                heights.delete()
            }
        }
    }

    private fun storageError(total: Long, room: Long): MapPackError? = when {
        total > room || total > OfflineMapConfig.MAX_FILE_BYTES -> MapPackError.TOTAL_LIMIT
        maps.allocatableBytes() - total < OfflineMapConfig.MIN_FREE_AFTER_IMPORT_BYTES -> MapPackError.NO_SPACE
        else -> null
    }
}

/** Input is population ordered. Prefer exact names over districts, e.g. Berlin before Berlin Mitte. */
internal object CitySearch {
    private const val RESULTS = 6
    private val marks = Regex("\\p{M}+")

    private fun String.key() = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(marks, "")

    fun find(query: String, cities: Sequence<String>): List<WorldCity> {
        val wanted = query.trim().key()
        val matches = mutableListOf<WorldCity>()
        val exact = mutableListOf<WorldCity>()
        for (line in cities) {
            val name = line.substringBefore('\t').key()
            if (name.startsWith(wanted)) {
                val fields = line.split('\t')
                val target = if (name == wanted) exact else matches
                val point = TrailPoint(fields[2].toDouble(), fields.last().toDouble())
                if (target.size < RESULTS) target.add(WorldCity(fields.first(), fields[1], point))
            }
        }
        return (exact + matches).take(RESULTS)
    }
}
