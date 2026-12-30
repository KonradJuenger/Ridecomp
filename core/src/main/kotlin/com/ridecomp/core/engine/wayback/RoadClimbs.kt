package com.ridecomp.core.engine.wayback

import com.ridecomp.core.engine.elevation.ClimbCounter
import com.ridecomp.core.engine.elevation.Stretch
import com.ridecomp.core.engine.elevation.TerrainHeights
import kotlin.math.max

/** How much the roads of a network rise (T41.2), from the terrain at both ends of each piece. */
internal class RoadClimbs private constructor(private val heightsM: FloatArray) {
    /** Meters up over [edge]; 0 when it goes down or a height is unknown. */
    fun climbM(edge: RoadNetwork.Edge): Double {
        val riseM = heightsM[edge.to] - heightsM[edge.from]
        return if (riseM.isNaN()) 0.0 else max(0f, riseM).toDouble()
    }

    /** Meters up over [way] as a rider counts them: without the trees and houses beside the road. */
    fun climbM(way: RoadWay): Double {
        val stretch = Stretch(way.parts.size)
        way.parts.forEach { (edge, part) ->
            val heightM = heightsM[edge.to].toDouble()
            if (!heightM.isNaN()) stretch.add(edge.lengthM * part, heightM)
        }
        return ClimbCounter().also(stretch::countInto).ascentM
    }

    companion object {
        /** Heights are averaged this far around a place: houses and trees are in them too. */
        private const val AROUND_M = 40.0
        private val PLACES = listOf(0 to 0, 1 to 0, -1 to 0, 0 to 1, 0 to -1)

        fun of(network: RoadNetwork, plane: TilePlane, terrain: TerrainHeights): RoadClimbs {
            val corner = plane.point(0.0, 0.0)
            val aside = plane.point(AROUND_M, AROUND_M)
            val aroundLatDeg = aside.latDeg - corner.latDeg
            val aroundLonDeg = aside.lonDeg - corner.lonDeg
            return RoadClimbs(
                FloatArray(network.xs.size) { node ->
                    val at = plane.point(network.xs[node], network.ys[node])
                    val sumM = PLACES.sumOf { (south, east) ->
                        terrain.heightM(at.latDeg + south * aroundLatDeg, at.lonDeg + east * aroundLonDeg) ?: Double.NaN
                    }
                    (sumM / PLACES.size).toFloat()
                },
            )
        }
    }
}
