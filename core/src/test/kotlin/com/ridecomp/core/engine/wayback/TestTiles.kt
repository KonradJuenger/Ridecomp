package com.ridecomp.core.engine.wayback

import com.ridecomp.core.engine.map.TrailPoint
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPOutputStream

/** A road for [townTile]: corners in meters east and south of the tile's corner. */
internal class TestRoad(vararg val corners: Pair<Int, Int>, val tags: Map<String, String> = emptyMap())

/** A connection the map leaves out. */
internal class TestLink(val from: Pair<Double, Double>, val to: Pair<Double, Double>, val isOneWay: Boolean = false)

/** One map tile, in the middle of nowhere, that holds [roads]. */
internal object Town {
    const val TILE_X = 13_209
    const val TILE_Y = 8_549
    private const val EXTENT = 4_096
    private val corner = TilePlane(-7.79, 110.37)
    private val originX = corner.xInTile(TILE_X, 0.0)
    private val originY = corner.yInTile(TILE_Y, 0.0)
    val sideM = corner.xInTile(TILE_X, 1.0) - originX

    fun at(eastM: Double, southM: Double): TrailPoint = corner.point(originX + eastM, originY + southM)

    fun tiles(vararg roads: TestRoad): RoadTiles {
        val tile = tile(*roads)
        return RoadTiles { x, y -> tile.takeIf { x == TILE_X && y == TILE_Y } }
    }

    /** The tile and [neighbours], so many tiles to the east and south; their roads count from their own corner. */
    fun tiles(roads: List<TestRoad>, vararg neighbours: Pair<Pair<Int, Int>, List<TestRoad>>): RoadTiles {
        val tiles = (neighbours.toMap() + ((0 to 0) to roads)).mapValues { (_, lines) -> tile(*lines.toTypedArray()) }
        return RoadTiles { x, y -> tiles[x - TILE_X to y - TILE_Y] }
    }

    /** [tiles] with [links], from and to in meters from the tile's corner. */
    fun tiles(roads: List<TestRoad>, links: List<TestLink>): RoadTiles {
        val inner = tiles(*roads.toTypedArray())
        fun corner(at: Pair<Double, Double>) = Corner(units(at.first), units(at.second))
        val file = roadLinks(
            mapOf((TILE_X to TILE_Y) to links.map { RoadLink(corner(it.from), corner(it.to), it.isOneWay) }),
        )
        return object : RoadTiles by inner {
            override val links = RoadLinks.parse(file)
        }
    }

    private fun units(meters: Double) = Math.round(meters / sideM * EXTENT).toInt()

    fun tile(vararg roads: TestRoad): ByteArray {
        val keys = roads.flatMap { it.tags.keys }.distinct()
        val values = roads.flatMap { it.tags.values }.distinct()
        val layer = Proto().text(1, "roads")
        roads.forEach { road ->
            val tags = Proto().apply {
                road.tags.forEach { (key, value) ->
                    varint(keys.indexOf(key).toLong())
                    varint(values.indexOf(value).toLong())
                }
            }
            val geometry = Proto().apply {
                var x = 0
                var y = 0
                road.corners.forEachIndexed { i, (east, south) ->
                    if (i == 0) {
                        varint(MOVE_ONCE)
                    } else if (i == 1) {
                        varint((road.corners.size - 1L) shl 3 or 2)
                    }
                    val nextX = (east / sideM * EXTENT).toInt()
                    val nextY = (south / sideM * EXTENT).toInt()
                    zigzag(nextX - x)
                    zigzag(nextY - y)
                    x = nextX
                    y = nextY
                }
            }
            layer.message(2, Proto().message(2, tags).number(3, 2).message(4, geometry))
        }
        keys.forEach { layer.text(3, it) }
        values.forEach { layer.message(4, Proto().text(1, it)) }
        return Proto().message(3, layer.number(5, EXTENT.toLong())).bytes()
    }

    private const val MOVE_ONCE = 9L
}

/** Writes protocol buffer fields. */
internal class Proto {
    private val out = ByteArrayOutputStream()

    fun bytes(): ByteArray = out.toByteArray()

    fun varint(value: Long) {
        var left = value
        while (left > 0x7F) {
            out.write((left and 0x7F or 0x80).toInt())
            left = left ushr 7
        }
        out.write(left.toInt())
    }

    fun zigzag(value: Int) = varint(((value shl 1) xor (value shr 31)).toLong())

    fun number(field: Int, value: Long) = apply {
        varint(field.toLong() shl 3)
        varint(value)
    }

    fun text(field: Int, value: String) = raw(field, value.toByteArray())

    fun message(field: Int, value: Proto) = raw(field, value.bytes())

    private fun raw(field: Int, value: ByteArray) = apply {
        varint(field.toLong() shl 3 or 2)
        varint(value.size.toLong())
        out.write(value)
    }
}

/** A PMTiles file with one tile, found through a leaf directory. */
internal fun pmTiles(tileX: Int, tileY: Int, tile: ByteArray): ByteArray =
    pmTilesRun(PmTilesReader.tileId(tileX, tileY), 1, tile)

/** Consecutive tile IDs sharing the same bytes, as in a uniform region of a planet archive. */
internal fun pmTilesRun(id: Long, count: Long, tile: ByteArray): ByteArray {
    fun directory(runs: Long, length: Int) = gzip(
        Proto().apply {
            varint(1)
            varint(id)
            varint(runs)
            varint(length.toLong())
            varint(1)
        }.bytes(),
    )
    val data = gzip(tile)
    val leaf = directory(runs = count, length = data.size)
    val root = directory(runs = 0, length = leaf.size)
    val header = ByteBuffer.allocate(127).order(ByteOrder.LITTLE_ENDIAN)
    header.put("PMTiles".toByteArray()).put(3)
    val leafAt = 127L + root.size
    listOf(127L, root.size.toLong(), 0L, 0L, leafAt, leaf.size.toLong(), leafAt + leaf.size, data.size.toLong())
        .forEach(header::putLong)
    header.put(97, 2).put(98, 2).put(99, 1).put(100, 0).put(101, 14)
    listOf(110.0, -8.0, 111.0, -7.0).forEachIndexed { i, deg -> header.putInt(102 + 4 * i, (deg * 1e7).toInt()) }
    return header.array() + root + leaf + data
}

internal fun gzip(bytes: ByteArray): ByteArray =
    ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()

/** The file of `scripts/maps/build-oneway-fixes` for one tile. */
internal fun directionFixes(tileX: Int, tileY: Int, vararg fixes: DirectionFix): ByteArray = gzip(
    "RCOW".toByteArray() + 1 + Proto().apply {
        varint(1)
        varint(tileX * 16_384L + tileY)
        varint(fixes.size.toLong())
        fixes.forEach { fix ->
            fun corner(corner: Corner) {
                zigzag(corner.x - fix.start.x)
                zigzag(corner.y - fix.start.y)
            }
            zigzag(fix.start.x)
            zigzag(fix.start.y)
            varint(fix.steps.toLong())
            corner(fix.end)
            val isTwoWay = fix.drawn == RoadDirection.BOTH
            val marks = listOf(fix.first != null, fix.last != null, isTwoWay, fix.real == RoadDirection.FORWARD)
            varint(marks.withIndex().sumOf { (bit, isSet) -> if (isSet) 1L shl bit else 0L })
            fix.first?.let(::corner)
            fix.last?.let(::corner)
        }
    }.bytes(),
)

/** The file of `scripts/maps/build-road-links`. */
internal fun roadLinks(tiles: Map<Pair<Int, Int>, List<RoadLink>>): ByteArray = gzip(
    "RCRL".toByteArray() + 1 + Proto().apply {
        varint(tiles.size.toLong())
        var last = 0L
        tiles.entries.sortedBy { (tile, _) -> tile.first * 16_384L + tile.second }.forEach { (tile, links) ->
            val number = tile.first * 16_384L + tile.second
            varint(number - last)
            last = number
            varint(links.size.toLong())
            var at = Corner(0, 0)
            links.forEach { link ->
                zigzag(link.from.x - at.x)
                zigzag(link.from.y - at.y)
                val eastwards = link.to.x - link.from.x
                varint((((eastwards shl 1) xor (eastwards shr 31)).toLong() shl 1) + if (link.isOneWay) 1 else 0)
                zigzag(link.to.y - link.from.y)
                at = link.from
            }
        }
    }.bytes(),
)
