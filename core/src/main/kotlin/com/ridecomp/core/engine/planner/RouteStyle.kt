package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.wayback.RideCosts
import com.ridecomp.core.engine.wayback.RoadKind

/**
 * What the planner looks for in a way (Fase 41, D-319). Tuned with routes in all provinces, see `route-kinds`.
 * The rider chooses one for the whole route (T41.4), in this order.
 */
public enum class RouteStyle(internal val costs: RideCosts) {
    /** Roads of the middle kind and few turns; national roads and alleys only when they are much shorter. */
    BALANCED(
        RideCosts(
            perMeter = mapOf(
                RoadKind.MINOR to 1.05,
                RoadKind.PROVINCIAL to 1.2,
                RoadKind.RESIDENTIAL to 1.2,
                RoadKind.LANE to 1.5,
                RoadKind.NATIONAL to 1.6,
                RoadKind.SERVICE to 1.7,
                RoadKind.PATH to 5.0,
            ),
            turnM = 80.0,
            climbM = 20.0,
        ),
    ),

    SHORTEST(RideCosts.SHORTEST),

    /** Rather a longer way or a smaller road than a climb. */
    GENTLE(
        RideCosts(
            perMeter = mapOf(
                RoadKind.MINOR to 1.03,
                RoadKind.PROVINCIAL to 1.1,
                RoadKind.RESIDENTIAL to 1.1,
                RoadKind.LANE to 1.25,
                RoadKind.NATIONAL to 1.3,
                RoadKind.SERVICE to 1.35,
                RoadKind.PATH to 4.0,
            ),
            turnM = 40.0,
            climbM = 120.0,
        ),
    ),

    /** Wide roads and few turns. */
    MAIN_ROADS(
        RideCosts(
            perMeter = mapOf(
                RoadKind.MINOR to 1.6,
                RoadKind.RESIDENTIAL to 2.0,
                RoadKind.LANE to 2.6,
                RoadKind.SERVICE to 2.8,
                RoadKind.PATH to 7.0,
            ),
            turnM = 120.0,
            climbM = 20.0,
        ),
    ),

    /** Away from the traffic. */
    SMALL_ROADS(
        RideCosts(
            perMeter = mapOf(
                RoadKind.LANE to 1.3,
                RoadKind.MIDDLE to 1.7,
                RoadKind.SERVICE to 1.7,
                RoadKind.PROVINCIAL to 2.4,
                RoadKind.NATIONAL to 3.0,
                RoadKind.PATH to 5.0,
            ),
            turnM = 80.0,
            climbM = 20.0,
        ),
    ),
}
