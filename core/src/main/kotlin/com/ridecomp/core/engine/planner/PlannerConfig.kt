package com.ridecomp.core.engine.planner

import com.ridecomp.core.config.Units
import com.ridecomp.core.engine.route.GpxLimits

/** Route planner (Fase 31). */
public object PlannerConfig {
    /** A tap this close to a road means that road; the map may allow more when it is zoomed out. */
    public const val MIN_TO_ROAD_M: Double = 60.0
    public const val MAX_TO_ROAD_M: Double = 500.0

    /** Longest straight distance between two waypoints; in a dense city [MAX_PIECES] stops it sooner, after 10 km. */
    public const val MAX_LEG_M: Double = 20_000.0

    public const val MAX_POINTS: Int = 100
    public const val MAX_UNDO: Int = 50

    internal const val POSITION_TIMEOUT_MS = 30_000L

    /** Heights are read this far apart, or further on a very long route. */
    internal const val HEIGHT_STEP_M = 20.0
    internal const val MAX_HEIGHTS = 10_000

    /** Room for the heights a saved route gets beside its bends, so its GPX can be imported again. */
    internal const val MAX_LINE_POINTS = GpxLimits.MAX_POINTS - MAX_HEIGHTS

    /** Two points of a saved route closer than this are one. */
    internal const val MIN_STEP_M = 1.0

    /** The shortest part of the route that gets its own grade. */
    internal const val MIN_SECTION_M = 100.0

    /** Riding time (T31.4): the average of the last rides, or of a relaxed rider without any. */
    internal const val SPEED_RIDES = 10
    internal const val SPEED_MIN_RIDE_M = 1_000.0
    internal val DEFAULT_SPEED_MPS: Double = Units.kmhToMps(15.0)

    /** Neighbours closer than this are the same place: a double tap. */
    internal const val MIN_GAP_M = 10.0

    /** Lines this close are one road ridden twice. */
    internal const val SAME_LINE_M = 5.0

    /** Routes to choose from (T41.4): at most this many, with the balanced one, up to so many points. */
    internal const val MAX_CHOICES = 3
    internal const val MAX_CHOICE_POINTS = 20

    /** Two routes are different when this much of one, and this part of it, is so far from the other. */
    internal const val MIN_APART_M = 300.0
    internal const val MIN_APART_PART = 0.2
    internal const val APART_M = 40.0

    /** A choice keeps what its name promises: so much shorter, or so much less climb, than the balanced route. */
    internal const val MIN_SHORTER_M = 100.0
    internal const val MIN_SHORTER_PART = 0.03
    internal const val MIN_GENTLER_M = 10.0
    internal const val MIN_GENTLER_PART = 0.1

    /** Or so much more, or less, of the route over main roads. */
    internal const val MIN_MAIN_ROAD_PART = 0.1

    /**
     * Places and legs kept in memory; a whole plan always fits, with a straighter and a balanced way for each of its
     * legs, or up to [MAX_CHOICE_POINTS] points with a way for each style.
     */
    internal const val MAX_KEPT = 400

    /** Roads are read this far beside the straight line, or this part of its length: room for a detour. */
    internal const val MIN_MARGIN_M = 1_000.0
    internal const val MARGIN_PART = 0.2

    /** The second try, when the roads within the margin lead there with a detour or not at all (T32.6). */
    internal const val FAR_MARGIN_M = 3_000.0

    /** The third try, when even those roads do not lead there (T41.1): long legs round a bay or a mountain. */
    internal const val FARTHEST_MARGIN_M = 5_000.0

    /** A detour: this many times the straight distance and [MIN_MARGIN_M] together. */
    internal const val DETOUR_FACTOR = 2

    /** A leg goes round: more than this many times the straight distance, and this much more (T41.7). */
    internal const val ROUND_FACTOR = 2
    internal const val ROUND_EXTRA_M = 500.0

    /** Another way is worth it when it saves this much, and this part of what the leg has more than a straight line. */
    internal const val MIN_SAVED_M = 50.0
    internal const val MIN_SAVED_PART = 1.0 / 3

    /** Saving this much is always worth it (T41.9). */
    internal const val MUCH_SAVED_M = 200.0

    /** The halves of a divided road are at most this far apart. */
    internal const val MAX_TO_OTHER_SIDE_M = 40.0

    /** Less than this against a one-way road is a corner cut by the map. */
    internal const val MIN_AGAINST_M = 10.0

    /** Pushing a bicycle. */
    public val WALK_SPEED_MPS: Double = Units.kmhToMps(4.0)

    /** A way that suits a cyclist better is at most this many times the shortest one, and this much more (T41.1). */
    internal const val MAX_LONGER = 1.2
    internal const val MAX_LONGER_M = 100.0

    /** Jakarta at 10 km has 80,000. Fits in 48 MB of memory (T31.1); caps damaged or hostile files (SEC-IN-01). */
    internal const val MAX_PIECES = 100_000
}
