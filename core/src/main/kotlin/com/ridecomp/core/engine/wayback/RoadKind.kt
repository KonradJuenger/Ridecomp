package com.ridecomp.core.engine.wayback

/** What kind of road it is to a cyclist (T41.1); [details] = the `kind_detail` of the map packs. */
internal enum class RoadKind(private vararg val details: String) {
    NATIONAL("trunk", "trunk_link"),
    PROVINCIAL("primary", "primary_link"),
    MIDDLE("secondary", "secondary_link", "tertiary", "tertiary_link", "cycleway"),
    MINOR("unclassified", "road"),
    RESIDENTIAL("residential"),
    LANE("living_street", "alley"),
    PATH("path", "footway", "pedestrian", "track", "bridleway", "pier"),

    /** To a building or through a parking lot, and whatever else the map has. */
    SERVICE,
    ;

    /** Roads that lead somewhere else, not only to the houses along them. */
    val isMain: Boolean get() = this == NATIONAL || this == PROVINCIAL || this == MIDDLE

    companion object {
        private val byDetail = entries.flatMap { kind -> kind.details.map { it to kind } }.toMap()

        fun of(detail: String?): RoadKind = byDetail[detail] ?: SERVICE
    }
}

/**
 * What makes one way better than another, in meters of a good road: a meter of each kind counts for [perMeter], a turn
 * at a junction for [turnM], a meter up for [climbM].
 */
internal class RideCosts(private val perMeter: Map<RoadKind, Double>, val turnM: Double, val climbM: Double) {
    private val factors = DoubleArray(RoadKind.entries.size) { perMeter[RoadKind.entries[it]] ?: 1.0 }

    init {
        // The search counts on it: what is left is never less than the straight distance.
        require(factors.all { it >= 1 })
    }

    fun of(edge: RoadNetwork.Edge): Double =
        edge.lengthM * factors[edge.kind.ordinal] * if (edge.isAgainst) AGAINST else 1.0

    /** Closer to the shortest way. */
    fun halved(): RideCosts =
        RideCosts(perMeter.mapValues { (_, factor) -> 1 + (factor - 1) / 2 }, turnM / 2, climbM / 2)

    companion object {
        /** The wrong way on a one-way road (T41.7): just enough to take the right side of a divided one. */
        const val AGAINST = 1.1

        val SHORTEST = RideCosts(emptyMap(), turnM = 0.0, climbM = 0.0)
    }
}
