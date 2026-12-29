package com.ridecomp.platform.map

import android.graphics.BitmapFactory
import com.ridecomp.core.engine.elevation.TerrainHeights
import com.ridecomp.core.engine.map.MapBounds
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.floor
import kotlin.math.tan

/**
 * AWS Open Data terrain tiles in Terrarium encoding. Store a rectangular grid of half-metre samples,
 * tile by tile, so a route profile can read just the four surrounding pixels without loading the map.
 */
internal class WorldTerrain(private val bounds: MapBounds) {
    private val cols = tiles(x(bounds.minLon), x(bounds.maxLon))
    private val rows = tiles(y(bounds.maxLat), y(bounds.minLat))
    val size: Long = HEADER + cols.count().toLong() * rows.count() * TILE_BYTES

    private fun tiles(min: Double, max: Double): IntRange =
        floor(min / SIDE).toInt().coerceAtLeast(0)..floor((max + 1) / SIDE).toInt().coerceAtMost(COUNT - 1)

    fun download(file: File, checkActive: () -> Unit, progress: (Long) -> Unit) {
        DataOutputStream(file.outputStream().buffered()).use { out ->
            out.writeDouble(bounds.minLon)
            out.writeDouble(bounds.minLat)
            out.writeDouble(bounds.maxLon)
            out.writeDouble(bounds.maxLat)
            for (row in rows) {
                for (col in cols) {
                    checkActive()
                    val data = fetch("$TERRARIUM/$ZOOM/$col/$row.png", MAX_PNG)
                    writeTile(data, out)
                    progress(out.size().toLong())
                }
            }
        }
    }

    private fun writeTile(data: ByteArray, out: DataOutputStream) {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, options)
        if (options.outWidth != SIDE || options.outHeight != SIDE) throw IOException("Wrong tile size")
        val image = BitmapFactory.decodeByteArray(data, 0, data.size) ?: throw IOException("Invalid terrain")
        val pixels = IntArray(SIDE * SIDE)
        image.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)
        image.recycle()
        for (pixel in pixels) out.writeShort(halfMetres(pixel))
    }

    fun read(file: RandomAccessFile): TerrainHeights {
        require(file.length() == size)
        return TerrainHeights { lat, lon ->
            if (!bounds.contains(lat, lon)) return@TerrainHeights null
            val px = x(lon).coerceIn(0.0, LAST_PIXEL)
            val py = y(lat).coerceIn(0.0, LAST_PIXEL)
            val left = px.toInt()
            val top = py.toInt()
            fun line(row: Int): Double {
                val a = sample(file, left, row)
                val b = sample(file, left + 1, row)
                return a + (b - a) * (px - left)
            }
            val north = line(top)
            north + (line(top + 1) - north) * (py - top)
        }
    }

    private fun sample(file: RandomAccessFile, col: Int, row: Int): Double {
        val tile = (row / SIDE - rows.first) * cols.count() + col / SIDE - cols.first
        val pixel = row % SIDE * SIDE + col % SIDE
        file.seek(HEADER + tile * TILE_BYTES + pixel * Short.SIZE_BYTES)
        return file.readShort().toDouble() / 2
    }

    companion object {
        const val EXTENSION = ".terrain"
        private const val TERRARIUM = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium"
        private const val ZOOM = 11
        private const val COUNT = 1 shl ZOOM
        private const val SIDE = 256
        private const val LAST_PIXEL = COUNT * SIDE - 2.0
        private const val MAX_PNG = 512 * 1024
        private const val HEADER = 4L * Double.SIZE_BYTES
        private const val TILE_BYTES = SIDE * SIDE * Short.SIZE_BYTES
        private const val HALF_TURN = 180.0
        private const val RGB = 0xffffff
        private const val HALF_UNIT = 128
        private const val ZERO = 65536
        private const val CENTER = 0.5

        fun halfMetres(pixel: Int): Int = (pixel and RGB) / HALF_UNIT - ZERO

        fun bounds(file: RandomAccessFile): MapBounds =
            MapBounds(file.readDouble(), file.readDouble(), file.readDouble(), file.readDouble())

        private fun x(lon: Double) = (lon / HALF_TURN + 1) / 2 * COUNT * SIDE - CENTER
        private fun y(lat: Double) = (1 - asinh(tan(lat * PI / HALF_TURN)) / PI) / 2 * COUNT * SIDE - CENTER
    }
}
