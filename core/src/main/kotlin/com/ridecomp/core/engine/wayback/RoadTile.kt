package com.ridecomp.core.engine.wayback

import java.io.IOException
import kotlin.math.max

/** Which way a road may be ridden, seen along its line. */
internal enum class RoadDirection { BOTH, FORWARD, BACKWARD }

/** One road line of a tile; [xs] and [ys] are parts of the tile's side (a little outside 0..1 at the edge). */
internal class RoadLine(
    val xs: DoubleArray,
    val ys: DoubleArray,
    val level: Int,
    val direction: RoadDirection,
    val kind: RoadKind,
)

/** The rideable roads in a Protomaps vector tile (layer `roads`), T27.0. */
internal object RoadTile {
    private const val LAYERS = 3
    private const val LAYER_NAME = 1
    private const val LAYER_FEATURES = 2
    private const val LAYER_KEYS = 3
    private const val LAYER_VALUES = 4
    private const val LAYER_EXTENT = 5
    private const val FEATURE_TAGS = 2
    private const val FEATURE_TYPE = 3
    private const val FEATURE_GEOMETRY = 4
    private const val VALUE_TEXT = 1
    private const val TYPE_LINE = 2L
    private const val COMMAND_BITS = 3
    private const val COMMAND_MASK = 7
    private const val MOVE_TO = 1
    private const val LINE_TO = 2
    private const val DEFAULT_EXTENT = 4_096L
    private const val ROADS = "roads"
    private const val KIND_DETAIL = "kind_detail"

    /** `highway` = toll roads and motorways: closed to bicycles. */
    private val CLOSED_KINDS = setOf("highway", "rail", "ferry", "aeroway", "aerialway")
    private val CLOSED_DETAILS = setOf(
        "motorway",
        "motorway_link",
        "steps",
        "corridor",
        "sidewalk",
        "crossing",
        "raceway",
    )
    private val CLOSED_ACCESS = setOf("no", "private")

    /** Empty when the tile has no roads or is damaged. */
    fun roads(tile: ByteArray, fixes: List<DirectionFix> = emptyList()): List<RoadLine> = try {
        val reader = ProtoReader(tile)
        buildList {
            while (reader.hasMore) {
                if (reader.nextField() == LAYERS) addAll(layer(reader.message(), fixes)) else reader.skip()
            }
        }
    } catch (_: IOException) {
        emptyList()
    }

    private fun layer(reader: ProtoReader, fixes: List<DirectionFix>): List<RoadLine> {
        var name = ""
        var extent = DEFAULT_EXTENT
        val features = mutableListOf<ProtoReader>()
        val keys = mutableListOf<String>()
        val values = mutableListOf<String>()
        while (reader.hasMore) {
            when (reader.nextField()) {
                LAYER_NAME -> name = reader.text()
                LAYER_FEATURES -> features += reader.message()
                LAYER_KEYS -> keys += reader.text()
                LAYER_VALUES -> values += value(reader.message())
                LAYER_EXTENT -> extent = reader.varint()
                else -> reader.skip()
            }
        }
        // Every corner takes at least two bytes.
        val isPlausible = extent > 0 && features.sumOf { it.remaining } <= WayBackConfig.MAX_NUMBERS_PER_TILE
        return if (name == ROADS && isPlausible) {
            features.flatMap { feature(it, keys, values) }
                .flatMap { it.parts(fixes) }
                .map { it.toRoadLine(extent.toDouble()) }
        } else {
            emptyList()
        }
    }

    /** Texts as they are; flags and numbers only matter by being there. */
    private fun value(reader: ProtoReader): String {
        var text = ""
        while (reader.hasMore) if (reader.nextField() == VALUE_TEXT) text = reader.text() else reader.skip()
        return text
    }

    private fun feature(reader: ProtoReader, keys: List<String>, values: List<String>): List<TileLine> {
        val tags = mutableMapOf<String, String>()
        var type = 0L
        var geometry: ProtoReader? = null
        while (reader.hasMore) {
            when (reader.nextField()) {
                FEATURE_TAGS -> tags += tags(reader.message(), keys, values)
                FEATURE_TYPE -> type = reader.varint()
                FEATURE_GEOMETRY -> geometry = reader.message()
                else -> reader.skip()
            }
        }
        val lines = geometry?.takeIf { type == TYPE_LINE && isRideable(tags) } ?: return emptyList()
        return lines(lines, tags)
    }

    private fun tags(pairs: ProtoReader, keys: List<String>, values: List<String>): Map<String, String> = buildMap {
        while (pairs.hasMore) {
            val key = keys.getOrNull(pairs.varint().toInt())
            val value = values.getOrNull(pairs.varint().toInt())
            if (key != null && value != null) put(key, value)
        }
    }

    private fun isRideable(tags: Map<String, String>): Boolean = tags["kind"] !in CLOSED_KINDS &&
        tags[KIND_DETAIL] !in CLOSED_DETAILS &&
        tags["access"] !in CLOSED_ACCESS

    private fun lines(reader: ProtoReader, tags: Map<String, String>): List<TileLine> {
        val level = (if ("is_bridge" in tags) 1 else 0) - (if ("is_tunnel" in tags) 1 else 0)
        val direction = when (tags["oneway"]) {
            "yes" -> RoadDirection.FORWARD
            "-1" -> RoadDirection.BACKWARD
            else -> RoadDirection.BOTH
        }
        val lines = mutableListOf<MutableList<Corner>>()
        var x = 0
        var y = 0
        while (reader.hasMore) {
            val command = reader.varint().toInt()
            val kind = command and COMMAND_MASK
            if (kind != MOVE_TO && kind != LINE_TO) throw TileFormatException("Not a line")
            repeat(command ushr COMMAND_BITS) {
                x += reader.zigzag()
                y += reader.zigzag()
                if (kind == MOVE_TO || lines.isEmpty()) lines += mutableListOf<Corner>()
                lines.last() += Corner(x, y)
            }
        }
        val kind = RoadKind.of(tags[KIND_DETAIL])
        return lines.map { TileLine(it, level, direction, kind) }
    }
}

/** A line as the tile has it. */
private class TileLine(val corners: List<Corner>, val level: Int, val direction: RoadDirection, val kind: RoadKind) {
    /** The line cut where its direction changes; the parts named by [fixes] get their real direction. */
    fun parts(fixes: List<DirectionFix>): List<TileLine> {
        val mine = fixes.filter { it.drawn == direction }
        return if (mine.isEmpty()) listOf(this) else cut(mine)
    }

    private fun cut(fixes: List<DirectionFix>): List<TileLine> {
        val wrong = fixes.mapNotNull { fix -> startOf(fix)?.let { it to fix } }.sortedBy { it.first }
        val parts = mutableListOf<TileLine>()
        fun add(corners: List<Corner>, direction: RoadDirection) {
            if (corners.distinct().size > 1) parts += TileLine(corners, level, direction, kind)
        }
        var from = corners.first()
        var next = 1
        for ((start, fix) in wrong) {
            val end = start + fix.steps
            // Two fixes for the same part: the first one counts. After a seam only another seam can start a part.
            val isBehind = start == next - 1 && fix.first == null && from != fix.start
            if (start < next - 1 || isBehind) continue
            val first = fix.first ?: fix.start
            val last = fix.last ?: fix.end
            val untilFirst = if (fix.first == null) start else start + 1
            add(listOf(from) + corners.subList(next, max(next, untilFirst)) + first, direction)
            add(listOf(first) + corners.subList(start + 1, end) + last, fix.real)
            from = last
            next = if (fix.last == null) end + 1 else end
        }
        add(listOf(from) + corners.subList(next, corners.size), direction)
        return parts
    }

    private fun startOf(fix: DirectionFix): Int? = (0 until corners.size - fix.steps).firstOrNull {
        corners[it] == fix.start && corners[it + fix.steps] == fix.end
    }

    fun toRoadLine(extent: Double) = RoadLine(
        xs = DoubleArray(corners.size) { corners[it].x / extent },
        ys = DoubleArray(corners.size) { corners[it].y / extent },
        level = level,
        direction = direction,
        kind = kind,
    )
}
