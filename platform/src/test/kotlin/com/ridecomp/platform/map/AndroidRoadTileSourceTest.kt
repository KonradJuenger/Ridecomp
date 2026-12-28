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
    private val logger = RecordingLogger()

    @AfterTest
    fun deleteMap() {
        file.delete()
    }

    private fun source(openAsset: (String) -> InputStream): AndroidRoadTileSource {
        val map = OfflineMap("map", file.length(), PmTilesInfo(bounds, 0, ZOOM), importedAtMs = 0, path = file.path)
        return AndroidRoadTileSource(
            object : OfflineMapRepository by FakeOfflineMapRepository() {
                override fun observeAll() = flowOf(listOf(map))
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
    fun `without the lists the roads can still be read`() = runTest {
        val source = source { throw FileNotFoundException() }

        assertEquals(true, source.read(bounds) { it.fixes.isEmpty && it.links.isEmpty })
        assertTrue(logger.entries.any { it.level == RecordingLogger.Level.WARN })
        assertFalse(logger.entries.any { it.level == RecordingLogger.Level.ERROR })
    }

    private companion object {
        const val ZOOM = 14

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
