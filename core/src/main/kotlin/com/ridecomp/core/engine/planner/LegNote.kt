package com.ridecomp.core.engine.planner

import kotlin.math.min

/** What the rider should know about the leg from point [leg] to the next one (T41.7). */
public data class LegNote(
    val leg: Int,
    /** [LegChoice.ROADS]: it goes a long way round. */
    val choice: LegChoice,
    /** The straighter way goes against a one-way road. */
    val isAgainst: Boolean = false,
    /** For a long way round: there is a road that is a good deal shorter. */
    val hasShorter: Boolean = false,
)

/** The ways from point [leg] to the next one, as far as they are known. */
public data class LegOptions(
    val leg: Int,
    val chosen: LegChoice,
    val straightM: Double,
    val isSearching: Boolean,
    val roads: RouteLeg?,
    /** Null when there is no such way, or it is hardly shorter. */
    val direct: RouteLeg?,
) {
    public val isRound: Boolean get() = roads?.isRound(straightM) == true
}

/** A long way round for so short a distance. */
internal fun RouteLeg.isRound(straightM: Double): Boolean = kind == LegKind.ROAD &&
    distanceM > straightM * PlannerConfig.ROUND_FACTOR &&
    distanceM > straightM + PlannerConfig.ROUND_EXTRA_M

/** This way is a good deal shorter than the one over the [roads]. */
internal fun RouteLeg.isWorthIt(roads: RouteLeg, straightM: Double): Boolean {
    val savedM = roads.distanceM - distanceM
    return kind == LegKind.DIRECT &&
        (
            roads.kind != LegKind.ROAD ||
                savedM >= PlannerConfig.MIN_SAVED_M &&
                savedM >= min((roads.distanceM - straightM) * PlannerConfig.MIN_SAVED_PART, PlannerConfig.MUCH_SAVED_M)
            )
}

public val RouteLeg.isAgainst: Boolean get() = walkedM >= PlannerConfig.MIN_AGAINST_M
