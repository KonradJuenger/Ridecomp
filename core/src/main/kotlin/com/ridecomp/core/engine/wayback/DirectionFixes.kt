package com.ridecomp.core.engine.wayback

import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.zip.GZIPInputStream

/** A corner of a line in tile units. */
internal data class Corner(val x: Int, val y: Int)

/**
 * The part of a line from its corner [start] on to [end], [steps] further, runs the wrong way. Tiles leave out corners
 * on straight stretches, also where two roads were joined: then the wrong part starts at [first], after [start], or
 * stops at [last], before [end].
 */
internal data class DirectionFix(
    val start: Corner,
    val steps: Int,
    val end: Corner,
    val first: Corner? = null,
    val last: Corner? = null,
)

/**
 * One-way roads that run the wrong way in the map packs (T32.3, D-288); written by `scripts/maps/build-oneway-fixes`.
 * A fix names the corners in the wrong order, so it does nothing in a map that has the road right.
 */
public class DirectionFixes private constructor(private val byTile: Map<Int, List<DirectionFix>>) {
    public val isEmpty: Boolean get() = byTile.isEmpty()

    internal fun at(tileX: Int, tileY: Int): List<DirectionFix> = byTile[tileX * TILES_PER_SIDE + tileY].orEmpty()

    public companion object {
        private const val HAS_FIRST = 1
        private const val HAS_LAST = 2
        private const val TILES_PER_SIDE = 1 shl PmTilesReader.ZOOM

        /** Name and version of the format. */
        private val MAGIC = "RCOW\u0001".toByteArray()

        public val NONE: DirectionFixes = DirectionFixes(emptyMap())

        /** [NONE] when the file is damaged. */
        public fun parse(file: ByteArray): DirectionFixes = try {
            val bytes = GZIPInputStream(ByteArrayInputStream(file)).use { it.readBytes() }
            if (!bytes.take(
                    MAGIC.size,
                ).toByteArray().contentEquals(MAGIC)
            ) {
                throw TileFormatException("Not a list of fixes")
            }
            DirectionFixes(tiles(ProtoReader(bytes, position = MAGIC.size)))
        } catch (_: IOException) {
            NONE
        }

        private fun tiles(reader: ProtoReader): Map<Int, List<DirectionFix>> = buildMap {
            var tile = 0L
            repeat(reader.varint().toInt()) {
                tile += reader.varint()
                put(tile.toInt(), fixes(reader))
            }
        }

        private fun fixes(reader: ProtoReader): List<DirectionFix> = buildList {
            repeat(reader.varint().toInt()) {
                val start = Corner(reader.zigzag(), reader.zigzag())
                val steps = reader.varint().toInt()
                if (steps < 1) throw TileFormatException("Empty part")
                fun corner() = Corner(start.x + reader.zigzag(), start.y + reader.zigzag())
                val end = corner()
                val seams = reader.varint().toInt()
                val first = if (seams and HAS_FIRST != 0) corner() else null
                val last = if (seams and HAS_LAST != 0) corner() else null
                add(DirectionFix(start, steps, end, first, last))
            }
        }
    }
}
