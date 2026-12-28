package com.ridecomp.platform.map

import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.wayback.DirectionFixes
import com.ridecomp.core.engine.wayback.FileBytes
import com.ridecomp.core.engine.wayback.PmTilesReader
import com.ridecomp.core.engine.wayback.RoadLinks
import com.ridecomp.core.engine.wayback.RoadTiles
import com.ridecomp.core.repository.OfflineMapRepository
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.Logger
import com.ridecomp.core.source.RoadTileSource
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Roads from the offline maps (T27.0); the files are open only while they are read. [openAsset] opens the lists of what
 * is wrong ([FIXES_ASSET], T32.3) and missing ([LINKS_ASSET], T32.6) in them, each read once per process.
 */
class AndroidRoadTileSource(
    private val maps: OfflineMapRepository,
    private val openAsset: (name: String) -> InputStream,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
) : RoadTileSource {
    private val fixes: DirectionFixes by lazy { list(FIXES_ASSET, DirectionFixes::parse, DirectionFixes.NONE) }
    private val links: RoadLinks by lazy { list(LINKS_ASSET, RoadLinks::parse, RoadLinks.NONE) }

    /** [none] when the list is missing or damaged: without it the roads are still of use. */
    private fun <T> list(name: String, parse: (ByteArray) -> T, none: T): T = try {
        val list = parse(openAsset(name).use { it.readBytes() })
        if (list === none) logger.warn(TAG) { "$name damaged" }
        list
    } catch (error: IOException) {
        logger.warn(TAG, error) { "$name missing" }
        none
    }

    override suspend fun <T : Any> read(bounds: MapBounds, use: (RoadTiles) -> T?): T? {
        val all = maps.observeAll().first()
        if (all.none { it.info.bounds.touches(bounds) }) return null
        val nearby = bounds.widerBy(AROUND_DEG)
        return withContext(dispatchers.io) {
            val files = mutableListOf<RandomAccessFile>()
            try {
                val readers = all.filter { it.info.bounds.touches(nearby) }.mapNotNull { map ->
                    PmTilesReader.open(RandomAccessFile(map.path, "r").also(files::add).asFileBytes())
                }
                if (readers.isEmpty()) null else use(PackTiles(readers, fixes, links))
            } catch (error: IOException) {
                // The map was deleted meanwhile, or its storage failed: no way back, the ride goes on.
                logger.warn(TAG, error) { "Offline map unreadable" }
                null
            } finally {
                files.forEach { it.close() }
            }
        }
    }

    companion object {
        const val FIXES_ASSET = "maps/oneway-fixes.bin"
        const val LINKS_ASSET = "maps/road-links.bin"
        private const val TAG = "RoadTiles"

        /** Roads are read up to about 6 km around the place, so also from the map of the province next to it. */
        private const val AROUND_DEG = 0.06
    }
}

/** Several maps as one; tiles at a border are the same in both. */
private class PackTiles(
    private val maps: List<RoadTiles>,
    override val fixes: DirectionFixes,
    override val links: RoadLinks,
) : RoadTiles {
    override fun tile(x: Int, y: Int): ByteArray? = maps.firstNotNullOfOrNull { it.tile(x, y) }
}

private fun MapBounds.widerBy(deg: Double) = MapBounds(minLon - deg, minLat - deg, maxLon + deg, maxLat + deg)

private fun RandomAccessFile.asFileBytes() = FileBytes { offset, length ->
    if (offset + length > length()) {
        null
    } else {
        ByteArray(length).also {
            seek(offset)
            readFully(it)
        }
    }
}
