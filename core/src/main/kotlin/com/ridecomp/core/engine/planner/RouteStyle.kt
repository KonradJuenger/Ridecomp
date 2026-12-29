package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.wayback.RideCosts
import com.ridecomp.core.engine.wayback.RoadKind

/** What the planner looks for in a way (Fase 41, D-319). Tuned with routes in all provinces, see `route-kinds`. */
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
}
