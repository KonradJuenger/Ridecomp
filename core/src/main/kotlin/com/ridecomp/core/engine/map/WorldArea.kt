package com.ridecomp.core.engine.map

import kotlin.math.PI
import kotlin.math.cos

/** A square on the ground, clipped at the limits of the Web Mercator map. */
public data class WorldArea(val center: TrailPoint, val widthKm: Int, val label: String) {
    public val bounds: MapBounds
        get() {
            val dy = widthKm / (2 * KM_PER_DEGREE)
            val dx = dy / cos(center.latDeg * PI / HALF_TURN)
            return MapBounds(
                maxOf(-HALF_TURN, center.lonDeg - dx),
                maxOf(-MAX_LAT, center.latDeg - dy),
                minOf(HALF_TURN, center.lonDeg + dx),
                minOf(MAX_LAT, center.latDeg + dy),
            )
        }

    /** Include the coordinates so cities with the same name never replace one another. */
    public val name: String
        get() {
            val city = label.filter { it.isLetterOrDigit() }.take(MAX_LABEL)
            return "World-$city-${center.latDeg.e4()}_${center.lonDeg.e4()}-${widthKm}km"
        }

    private fun Double.e4(): Int = (this * PRECISION).toInt()

    public companion object {
        public const val MAX_LAT: Double = 85.051128
        private const val HALF_TURN = 180.0
        private const val KM_PER_DEGREE = 111.32
        private const val PRECISION = 10000
        private const val MAX_LABEL = 22

        /** Bound the number of Web Mercator tiles even close to the poles. */
        private const val MAX_WIDTH_AT_EQUATOR = 70
        private val sizes = listOf(5, 10, 20, 40)

        public fun widths(latitude: Double): List<Int> =
            sizes.filter { it <= MAX_WIDTH_AT_EQUATOR * cos(latitude * PI / HALF_TURN) }

        public fun coordinates(input: String): TrailPoint? {
            val parts = input.split(',')
            if (parts.size != 2) return null
            val lat = parts.first().trim().toDoubleOrNull() ?: Double.NaN
            val lon = parts.last().trim().toDoubleOrNull() ?: Double.NaN
            return TrailPoint(lat, lon).takeIf { lat in -MAX_LAT..MAX_LAT && lon in -HALF_TURN..HALF_TURN }
        }
    }
}
