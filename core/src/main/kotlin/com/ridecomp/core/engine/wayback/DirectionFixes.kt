package com.ridecomp.core.engine.wayback

import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.zip.GZIPInputStream

/** A corner of a line in tile units. */
internal data class Corner(val x: Int, val y: Int)

/**
 * The part of a line from its corner [start] on to [end], [steps] further, is [real] and not as [drawn]: a one-way road
 * that runs the wrong way, or a roundabout drawn as a road for both ways. Tiles leave out corners on straight
 * stretches, also where two roads were joined: then the wrong part starts at [first], after [start], or stops at
 * [last], before [end].
 */
internal data class DirectionFix(
    val start: Corner,
    val steps: Int,
    val end: Corner,
    val first: Corner? = null,
    val last: Corner? = null,
    val drawn: RoadDirection = RoadDirection.FORWARD,
    val real: RoadDirection = RoadDirection.BACKWARD,
)

/**
 * One-way roads that run the wrong way in the map packs (T32.3, D-288), and roundabouts that are two-way in them
 * (T32.7); written by `scripts/maps/build-oneway-fixes`. A fix names the corners and the direction that are wrong, so
 * it does nothing in a map that has the road right.
 */
public class DirectionFixes private constructor(private val byTile: Map<Int, List<DirectionFix>>) {
    public val isEmpty: Boolean get() = byTile.isEmpty()

    internal fun at(tileX: Int, tileY: Int): List<DirectionFix> = byTile[tileX * TILES_PER_SIDE + tileY].orEmpty()

    public companion object {
        private const val HAS_FIRST = 1
        private const val HAS_LAST = 2
        private const val IS_DRAWN_TWO_WAY = 4
        private const val IS_FORWARD = 8
        private const val TILES_PER_SIDE = 1 shl PmTilesReader.ZOOM

        /** Name and version of the format. */
        private val MAGIC = "RCOW\u0001".toByteArray()

        public val NONE: DirectionFixes = DirectionFixes(emptyMap())

        /** [NONE] when the file is damaged. */
        public fun parse(file: ByteArray): DirectionFixes = try {
            val bytes = GZIPInputStream(ByteArrayInputStream(file)).use { it.readBytes() }
            val isFormat = bytes.size >= MAGIC.size && bytes.copyOf(MAGIC.size).contentEquals(MAGIC)
            if (!isFormat) throw TileFormatException("Not a list of fixes")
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
                val marks = reader.varint().toInt()
                val first = if (marks and HAS_FIRST != 0) corner() else null
                val last = if (marks and HAS_LAST != 0) corner() else null
                val drawn = if (marks and IS_DRAWN_TWO_WAY != 0) RoadDirection.BOTH else RoadDirection.FORWARD
                val real = if (marks and IS_FORWARD != 0) RoadDirection.FORWARD else RoadDirection.BACKWARD
                add(DirectionFix(start, steps, end, first, last, drawn, real))
            }
        }
    }
}
