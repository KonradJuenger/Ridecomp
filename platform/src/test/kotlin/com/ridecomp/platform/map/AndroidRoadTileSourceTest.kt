package com.ridecomp.platform.map

import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.map.OfflineMap
import com.ridecomp.core.engine.map.PmTilesInfo
import com.ridecomp.core.repository.OfflineMapRepository
import com.ridecomp.core.testing.FakeOfflineMapRepository
import com.ridecomp.core.testing.RecordingLogger
import com.ridecomp.core.testing.TestDispatcherProvider
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** The lists of what is wrong and missing in the maps reach whoever reads the roads (T32.3, T32.6). */
@OptIn(ExperimentalCoroutinesApi::class)
class AndroidRoadTileSourceTest {
    private val bounds = MapBounds(107.0, -7.0, 108.0, -6.0)
    private val file = File.createTempFile("map", ".pmtiles").apply { writeBytes(emptyPack()) }

    /** The province next to it, with a tile everywhere. */
    private val nextBounds = MapBounds(108.02, -7.0, 109.0, -6.0)
    private val nextFile = File.createTempFile("next", ".pmtiles").apply { writeBytes(fullPack()) }
    private val logger = RecordingLogger()

    @AfterTest
    fun deleteMap() {
        file.delete()
        nextFile.delete()
    }

    private fun source(openAsset: (String) -> InputStream): AndroidRoadTileSource {
        fun map(file: File, bounds: MapBounds) =
            OfflineMap(file.name, file.length(), PmTilesInfo(bounds, 0, ZOOM), importedAtMs = 0, path = file.path)
        return AndroidRoadTileSource(
            object : OfflineMapRepository by FakeOfflineMapRepository() {
                override fun observeAll() = flowOf(listOf(map(file, bounds), map(nextFile, nextBounds)))
            },
            openAsset,
            TestDispatcherProvider(UnconfinedTestDispatcher()),
            logger,
        )
    }

    @Test
    fun `the roads come with the lists, which are read once`() = runTest {
        val opened = mutableListOf<String>()
        val source = source { name ->
            opened += name
            File("../app/src/main/assets/$name").inputStream()
        }

        repeat(2) { assertEquals(false, source.read(bounds) { it.fixes.isEmpty || it.links.isEmpty }) }
        assertEquals(listOf(AndroidRoadTileSource.FIXES_ASSET, AndroidRoadTileSource.LINKS_ASSET), opened)
    }

    @Test
    fun `a damaged list is reported`() = runTest {
        val source = source { "damaged".byteInputStream() }

        assertEquals(true, source.read(bounds) { it.fixes.isEmpty && it.links.isEmpty })
        for (name in listOf(AndroidRoadTileSource.FIXES_ASSET, AndroidRoadTileSource.LINKS_ASSET)) {
            assertEquals(1, logger.entries.count { it.level == RecordingLogger.Level.WARN && name in it.message })
        }
    }

    @Test
    fun `roads just over the border come from the map next to it`() = runTest {
        val source = source { throw FileNotFoundException() }
        fun box(lon: Double) = MapBounds(lon, -6.5, lon, -6.5)

        assertEquals(true, source.read(box(107.99)) { it.tile(0, 0) != null })
        assertEquals(false, source.read(box(107.5)) { it.tile(0, 0) != null })
        // No map here, however near the next one is.
        assertNull(source.read(box(108.01)) { it.tile(0, 0) != null })
    }

    @Test
    fun `without the lists the roads can still be read`() = runTest {
        val source = source { throw FileNotFoundException() }

        assertEquals(true, source.read(bounds) { it.fixes.isEmpty && it.links.isEmpty })
        assertTrue(logger.entries.any { it.level == RecordingLogger.Level.WARN })
        assertFalse(logger.entries.any { it.level == RecordingLogger.Level.ERROR })
    }

    private companion object {
        const val ZOOM = 14

        /** One entry that gives every place the same tile of one byte; nothing is compressed. */
        fun fullPack(): ByteArray {
            val directory = byteArrayOf(1, 0, -128, -128, -128, -128, 4, 1, 1)
            val header = emptyPack()
            header[97] = 1
            header[98] = 1
            ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                .putLong(8, header.size.toLong())
                .putLong(16, directory.size.toLong())
                .putLong(56, header.size.toLong() + directory.size)
            return header + directory + 0
        }

        /** A PMTiles v3 header without tiles. */
        fun emptyPack() = ByteArray(127).also { header ->
            "PMTiles".toByteArray().copyInto(header)
            header[7] = 3
            header[97] = 2
            header[98] = 2
            header[99] = 1
            header[101] = ZOOM.toByte()
            val box = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            listOf(107, -7, 108, -6).forEachIndexed { i, deg -> box.putInt(102 + Int.SIZE_BYTES * i, deg * 10_000_000) }
        }
    }
}
