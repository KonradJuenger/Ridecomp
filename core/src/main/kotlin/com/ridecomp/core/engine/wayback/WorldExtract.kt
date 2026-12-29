package com.ridecomp.core.engine.wayback

import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.map.PmTilesHeader
import com.ridecomp.core.engine.wayback.PmTilesReader.Span
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPOutputStream
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.tan

/**
 * Selects Protomaps tiles by Hilbert id. Only directories and the requested tiles cross the network.
 * Emit a standalone PMTiles v3 archive so rendering and road routing use exactly the same bytes.
 */
public class WorldExtract private constructor(
    private val source: FileBytes,
    private val header: ByteArray,
    private val index: Index,
    private val tiles: List<Span>,
) {
    public val sizeBytes: Long = header.size + index.size + METADATA.size + tiles.sumOf { it.length }

    /** Coalesce nearby ranges without retaining the whole map in memory. */
    public fun write(output: OutputStream, progress: (Long) -> Unit) {
        output.write(header)
        output.write(index.root)
        output.write(METADATA)
        output.write(index.leaves)
        var written = (header.size + index.size + METADATA.size).toLong()
        var i = 0
        while (i < tiles.size) {
            val start = tiles[i].offset
            var end = start + tiles[i].length
            var next = i + 1
            while (next < tiles.size && tiles[next].offset in start..(end + MAX_GAP)) {
                val limit = tiles[next].offset + tiles[next].length
                if (limit - start > MAX_RANGE) break
                end = maxOf(end, limit)
                next++
            }
            val length = (end - start).toInt()
            val block = source.read(start, length)?.takeIf { it.size == length } ?: throw IOException("Short range")
            for (index in i until next) {
                val span = tiles[index]
                output.write(block, (span.offset - start).toInt(), span.length.toInt())
                written += span.length
            }
            progress(written)
            i = next
        }
    }

    public companion object {
        private const val HALF_TURN = 180.0

        // Even a 340 km projected square uses fewer than 30,000 tiles through zoom 14.
        private const val MAX_TILES = 30_000
        private const val LEAF_ENTRIES = 2048
        private const val MAX_GAP = 8192
        private const val MAX_RANGE = 4 * 1024 * 1024
        private const val ROOT_LIMIT = 16384 - PmTilesHeader.SIZE_BYTES
        private const val TILE_COMPRESSION = 98
        private const val E7 = 10_000_000.0
        private const val GZIP = 2
        private const val VECTOR = 1
        private const val VERSION = 3
        private const val COUNT_FIELDS = 3
        private val METADATA = gzip("{}".toByteArray())

        public fun plan(source: FileBytes, bounds: MapBounds): WorldExtract {
            val original = source.read(0, PmTilesHeader.SIZE_BYTES) ?: throw IOException("Missing header")
            val reader = PmTilesReader.open(source) ?: throw IOException("Unsupported planet archive")
            val selected = sortedMapOf<Long, Span>()
            var candidates = 0
            for (zoom in 0..PmTilesReader.ZOOM) {
                val side = 1 shl zoom
                fun index(value: Double) = (value * side).toInt().coerceIn(0, side - 1)
                fun x(lon: Double) = index((lon / HALF_TURN + 1) / 2)
                fun y(lat: Double) = index((1 - asinh(tan(lat * PI / HALF_TURN)) / PI) / 2)
                val columns = x(bounds.minLon)..x(bounds.maxLon)
                val rows = y(bounds.maxLat)..y(bounds.minLat)
                candidates += columns.count() * rows.count()
                require(candidates <= MAX_TILES)
                for (col in columns) {
                    for (row in rows) {
                        val id = PmTilesReader.tileId(col, row, zoom)
                        val span = reader.locate(id) ?: continue
                        selected[id] = span
                    }
                }
            }
            require(selected.isNotEmpty())
            val tiles = selected.values.toList()
            require(tiles.all { it.offset in 0..Long.MAX_VALUE - MAX_RANGE && it.length in 1..MAX_RANGE })
            val index = index(selected)
            require(index.root.size <= ROOT_LIMIT)
            val header = header(bounds, index, tiles, original[TILE_COMPRESSION])
            return WorldExtract(source, header, index, tiles)
        }

        /** PMTiles v3 requires the whole root in the first 16 KiB, even for large extracts. */
        private class Index(val root: ByteArray, val leaves: ByteArray = byteArrayOf()) {
            val size = root.size + leaves.size
        }

        private fun index(selected: Map<Long, Span>): Index {
            val entries = selected.entries.toList()
            if (entries.size <= LEAF_ENTRIES) return Index(directory(entries, 0, 1))
            val pointers = sortedMapOf<Long, Span>()
            val leaves = ByteArrayOutputStream()
            var tileOffset = 0L
            for (chunk in entries.chunked(LEAF_ENTRIES)) {
                val leaf = directory(chunk, tileOffset, 1)
                pointers[chunk.first().key] = Span(leaves.size().toLong(), leaf.size.toLong())
                leaves.write(leaf)
                tileOffset += chunk.sumOf { it.value.length }
            }
            return Index(directory(pointers.entries.toList(), 0, 0), leaves.toByteArray())
        }

        /** A run of zero points to a leaf. Each leaf starts with an absolute offset into tile data. */
        private fun directory(entries: List<Map.Entry<Long, Span>>, offset: Long, run: Long): ByteArray {
            val out = ByteArrayOutputStream()
            out.number(entries.size.toLong())
            var previous = 0L
            entries.forEach {
                out.number(it.key - previous)
                previous = it.key
            }
            repeat(entries.size) { out.number(run) }
            entries.forEach { out.number(it.value.length) }
            out.number(offset + 1)
            repeat(entries.size - 1) { out.number(0) }
            return gzip(out.toByteArray())
        }

        private fun header(bounds: MapBounds, index: Index, tiles: List<Span>, compression: Byte): ByteArray {
            val start = PmTilesHeader.SIZE_BYTES.toLong()
            val metadata = start + index.root.size
            val leaves = metadata + METADATA.size
            val data = leaves + index.leaves.size
            val out = ByteBuffer.allocate(PmTilesHeader.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
            out.put("PMTiles".toByteArray()).put(VERSION.toByte())
            out.putLong(start).putLong(index.root.size.toLong())
            out.putLong(metadata).putLong(METADATA.size.toLong())
            out.putLong(leaves).putLong(index.leaves.size.toLong())
            out.putLong(data).putLong(tiles.sumOf { it.length })
            repeat(COUNT_FIELDS) { out.putLong(tiles.size.toLong()) }
            out.put(1).put(GZIP.toByte()).put(compression).put(VECTOR.toByte())
            out.put(0).put(PmTilesReader.ZOOM.toByte())
            fun degrees(value: Double) = out.putInt((value * E7).toInt())
            degrees(bounds.minLon)
            degrees(bounds.minLat)
            degrees(bounds.maxLon)
            degrees(bounds.maxLat)
            out.put(PmTilesReader.ZOOM.toByte())
            degrees((bounds.minLon + bounds.maxLon) / 2)
            degrees((bounds.minLat + bounds.maxLat) / 2)
            return out.array()
        }

        private fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().apply {
            GZIPOutputStream(this).use { it.write(bytes) }
        }.toByteArray()

        private const val MASK = 127
        private const val MORE = 128
        private const val SHIFT = 7

        private fun OutputStream.number(value: Long) {
            var rest = value
            while (rest > MASK) {
                write(rest.toInt() and MASK or MORE)
                rest = rest ushr SHIFT
            }
            write(rest.toInt())
        }
    }
}
