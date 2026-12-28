package com.ridecomp.core.engine.wayback

import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import kotlin.math.max

/** A very short road between two others, or only the place where they meet ([from] = [to]). */
internal data class RoadLink(val from: Corner, val to: Corner, val isOneWay: Boolean)

/**
 * Connections that OpenStreetMap has and the map packs lack (T32.6); written by `scripts/maps/build-road-links`.
 * Maps leave out roads shorter than about 5 m, mostly small bridges. The list stays packed in memory: [tiles] has the
 * tiles that hold any, in order, and [starts] where the links of each begin in [bytes].
 */
public class RoadLinks private constructor(
    private val bytes: ByteArray,
    private val tiles: IntArray,
    private val starts: IntArray,
) {
    public val isEmpty: Boolean get() = tiles.isEmpty()

    internal fun at(tileX: Int, tileY: Int): List<RoadLink> {
        val index = tiles.binarySearch(tileX * TILES_PER_SIDE + tileY)
        return if (index < 0) emptyList() else links(ProtoReader(bytes, position = starts[index]))
    }

    public companion object {
        private const val TILES_PER_SIDE = 1 shl PmTilesReader.ZOOM
        private const val TILES = TILES_PER_SIDE * TILES_PER_SIDE

        /** Its number and how many links it has. */
        private const val MIN_BYTES_PER_TILE = 2

        /** Name and version of the format. */
        private val MAGIC = "RCRL\u0001".toByteArray()

        public val NONE: RoadLinks = RoadLinks(ByteArray(0), IntArray(0), IntArray(0))

        /** [NONE] when the file is damaged. */
        public fun parse(file: ByteArray): RoadLinks = try {
            val bytes = GZIPInputStream(ByteArrayInputStream(file)).use { it.readBytes() }
            val isFormat = bytes.size >= MAGIC.size && bytes.copyOf(MAGIC.size).contentEquals(MAGIC)
            if (!isFormat) throw TileFormatException("Not a list of links")
            index(bytes)
        } catch (_: IOException) {
            NONE
        }

        /** Reads everything once, so a damaged file is found here and not during a ride. */
        private fun index(bytes: ByteArray): RoadLinks {
            val reader = ProtoReader(bytes, position = MAGIC.size)
            val count = reader.varint()
            if (count !in 0..reader.remaining / MIN_BYTES_PER_TILE) throw TileFormatException("Too many tiles")
            val tiles = IntArray(count.toInt())
            val starts = IntArray(count.toInt())
            var last = -1
            for (i in tiles.indices) {
                val tile = max(last, 0) + reader.varint()
                // In order, or it could not be found again.
                if (tile <= last || tile >= TILES) throw TileFormatException("Bad tile")
                last = tile.toInt()
                tiles[i] = last
                starts[i] = reader.position
                links(reader)
            }
            return RoadLinks(bytes, tiles, starts)
        }

        private fun links(reader: ProtoReader): List<RoadLink> {
            val count = reader.varint()
            if (count !in 0..reader.remaining) throw TileFormatException("Too many links")
            var x = 0
            var y = 0
            return List(count.toInt()) {
                x += reader.zigzag()
                y += reader.zigzag()
                val east = reader.varint()
                val eastwards = east ushr 1
                RoadLink(
                    from = Corner(x, y),
                    to = Corner(x + ((eastwards ushr 1) xor -(eastwards and 1)).toInt(), y + reader.zigzag()),
                    isOneWay = east and 1 == 1L,
                )
            }
        }
    }
}
