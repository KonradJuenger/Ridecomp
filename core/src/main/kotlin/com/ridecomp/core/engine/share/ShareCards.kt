package com.ridecomp.core.engine.share

import com.ridecomp.core.config.Units
import com.ridecomp.core.engine.geo.GeoMath
import com.ridecomp.core.engine.track.RideTrack
import kotlin.math.cos

/** Share card rules (12-FEATURE-SPECS §11). */
public object ShareCardConfig {
    /** "Sembunyikan awal & akhir rute" cuts this much from both ends (default on). */
    public const val HIDDEN_ENDS_M: Double = 500.0

    /** Pixel sizes of the two formats. */
    public const val STORY_WIDTH_PX: Int = 1_080
    public const val STORY_HEIGHT_PX: Int = 1_920
    public const val SQUARE_SIZE_PX: Int = 1_080

    /** At most this many statistics on a card (the list and grid layouts show six, T10.6). */
    public const val MAX_STATS: Int = 6

    /** The full sticker shows the first four in a 2 × 2 grid. */
    public const val GRID_STATS: Int = 4

    /** The one-row layouts show the first three. */
    public const val ROW_STATS: Int = 3

    /** PNG files live in the app cache and are deleted at the next app start (§11). */
    public const val FILE_PREFIX: String = "RideComp_card_"
    public const val FILE_EXTENSION: String = ".png"
    public const val MIME_TYPE: String = "image/png"

    /** Points of the elevation strip on a card. */
    public const val PROFILE_POINTS: Int = 80

    /** A card is 1080 px wide: more points than this only cost time in 36 thumbnails (T34.2). */
    public const val MAX_LINE_POINTS: Int = 1_000

    /** The speed at a point is taken over this long before and after it, so GPS noise does not flicker. */
    public const val PACE_WINDOW_S: Long = 15

    /** The slowest and fastest colours start here (share of the points), so one spike does not grey out the rest. */
    public const val PACE_EDGE_SHARE: Double = 0.05
}

/** Training details of a ride for a card; empty lists when the ride has no such data. */
public data class ShareDetails(
    /** Altitude at equal distances along the ride, oldest first; null = no altitude there. */
    val elevationM: List<Double?> = emptyList(),
    /** Seconds in heart-rate zones Z1..Z5. */
    val zonesS: List<Long> = emptyList(),
    /** New personal records and segment records of the ride. */
    val records: Int = 0,
    val segmentRecords: Int = 0,
    /** Every full kilometre, and every full mile for imperial units. */
    val splitsKm: List<ShareSplit> = emptyList(),
    val splitsMi: List<ShareSplit> = emptyList(),
    /** The record this ride broke, if any. */
    val record: ShareRecord? = null,
)

/** The line and the elevation of a ride for a card. */
public object ShareCardDetails {
    /** The located points of a ride with the speed around each of them. */
    public fun line(track: RideTrack): List<LinePoint> {
        val points = mutableListOf<LinePoint>()
        val windowMs = ShareCardConfig.PACE_WINDOW_S * Units.MS_PER_SECOND
        var from = 0
        var to = 0
        for (i in 0 until track.size) {
            while (track.timeMs(i) - track.timeMs(from) > windowMs) from++
            while (to < track.size - 1 && track.timeMs(to + 1) - track.timeMs(i) <= windowMs) to++
            if (!track.hasPosition(i)) continue
            val seconds = (track.timeMs(to) - track.timeMs(from)).toDouble() / Units.MS_PER_SECOND
            val speed = if (seconds > 0) (track.distanceM(to) - track.distanceM(from)) / seconds else 0.0
            points += LinePoint(track.latDeg(i), track.lonDeg(i), track.distanceM(i), speed)
        }
        return points
    }

    public fun elevation(track: RideTrack): List<Double?> {
        if (track.size < 2) return emptyList()
        val startM = track.distanceM(0)
        val stepM = (track.distanceM(track.size - 1) - startM) / (ShareCardConfig.PROFILE_POINTS - 1)
        var i = 0
        return (0 until ShareCardConfig.PROFILE_POINTS).map { n ->
            while (i < track.size - 1 && track.distanceM(i) < startM + n * stepM) i++
            track.altitudeM(i).takeUnless(Double::isNaN)
        }.takeIf { values -> values.any { it != null } }.orEmpty()
    }
}

public enum class ShareFormat(public val widthPx: Int, public val heightPx: Int) {
    STORY(ShareCardConfig.STORY_WIDTH_PX, ShareCardConfig.STORY_HEIGHT_PX),
    SQUARE(ShareCardConfig.SQUARE_SIZE_PX, ShareCardConfig.SQUARE_SIZE_PX),
}

/** Statistics a card can show (§11). */
public enum class ShareStat { DISTANCE, ASCENT, TIME, AVG_POWER, AVG_SPEED, CALORIES, AVG_HEART_RATE }

/** A point of the card's line in 0..1 (x right, y down), keeping the ride's proportions; pace 0 = slow, 1 = fast. */
public data class SharePoint(val x: Float, val y: Float, val pace: Float = 0f)

/** A ride position and its distance from the start, as read for the card. */
public data class LinePoint(val latDeg: Double, val lonDeg: Double, val distanceM: Double, val speedMps: Double = 0.0)

/** The card's line with the speeds its slowest and fastest colours stand for (null without a line). */
public data class PacedLine(val points: List<SharePoint>, val slowMps: Double? = null, val fastMps: Double? = null)

/**
 * The ride's shape for a card (§11 privacy): optionally without the first and last 500 m, projected to 0..1
 * so no coordinate ever reaches the image. Empty when nothing is left to draw.
 */
public object ShareCardLine {
    public fun of(points: List<LinePoint>, isEndsHidden: Boolean): List<SharePoint> = paced(points, isEndsHidden).points

    /** As [of], with the pace of every point between the slow and fast speeds of the part that is shown. */
    public fun paced(points: List<LinePoint>, isEndsHidden: Boolean): PacedLine {
        val kept = thinned(trimmed(points, isEndsHidden))
        val shape = if (kept.isEmpty()) emptyList() else normalize(kept)
        if (shape.isEmpty()) return PacedLine(emptyList())
        val speeds = kept.map { it.speedMps }.sorted()
        val slow = speeds[(speeds.lastIndex * ShareCardConfig.PACE_EDGE_SHARE).toInt()]
        val fast = speeds[(speeds.lastIndex * (1 - ShareCardConfig.PACE_EDGE_SHARE)).toInt()]
        val range = (fast - slow).takeIf { it > 0 } ?: 1.0
        val paced = shape.mapIndexed { i, p ->
            p.copy(pace = ((kept[i].speedMps - slow) / range).coerceIn(0.0, 1.0).toFloat())
        }
        return PacedLine(paced, slow, fast)
    }

    /** Evenly picked points, first and last always kept. */
    private fun thinned(points: List<LinePoint>): List<LinePoint> {
        val max = ShareCardConfig.MAX_LINE_POINTS
        if (points.size <= max) return points
        return List(max) { points[(it.toLong() * points.lastIndex / (max - 1)).toInt()] }
    }

    /**
     * The located points left to draw, optionally without the first and last 500 m; empty when fewer than two
     * remain. Only the map cards (T10.6) use these coordinates, and only to place the map.
     */
    public fun trimmed(points: List<LinePoint>, isEndsHidden: Boolean): List<LinePoint> {
        val located = points.filter { GeoMath.isValidCoordinate(it.latDeg, it.lonDeg) }
        val total = located.lastOrNull()?.distanceM ?: return emptyList()
        val hidden = if (isEndsHidden) ShareCardConfig.HIDDEN_ENDS_M else 0.0
        val kept = located.filter { it.distanceM >= hidden && it.distanceM <= total - hidden }
        return if (kept.size < 2) emptyList() else kept
    }

    /** Equirectangular projection fitted into the unit square, centred, north up. */
    private fun normalize(points: List<LinePoint>): List<SharePoint> {
        val lonScale = cos(Math.toRadians(points.first().latDeg))
        val xs = points.map { it.lonDeg * lonScale }
        val ys = points.map { it.latDeg }
        val minX = xs.min()
        val maxY = ys.max()
        val width = xs.max() - minX
        val height = maxY - ys.min()
        val span = maxOf(width, height).takeIf { it > 0 } ?: return emptyList()
        val offsetX = (1 - width / span) / 2
        val offsetY = (1 - height / span) / 2
        return points.indices.map { i ->
            SharePoint(
                x = (offsetX + (xs[i] - minX) / span).toFloat(),
                y = (offsetY + (maxY - ys[i]) / span).toFloat(),
            )
        }
    }
}
