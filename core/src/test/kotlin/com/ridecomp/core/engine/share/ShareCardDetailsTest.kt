package com.ridecomp.core.engine.share

import com.ridecomp.core.engine.track.RideTrack
import com.ridecomp.core.model.RideSample
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Elevation strip of a share card (T4.5b). */
class ShareCardDetailsTest {
    private fun track(speeds: List<Double?>, altitude: (Int) -> Double? = { null }): RideTrack = RideTrack().apply {
        var distance = 0.0
        speeds.forEachIndexed { second, speed ->
            if (speed == null) return@forEachIndexed
            distance += speed
            add(RideSample(timeMs = second * 1_000L, distanceM = distance, altitudeM = altitude(second)))
        }
    }

    @Test
    fun `the elevation strip has a fixed number of points and is empty without altitude`() {
        val hilly = track(List(500) { 8.0 }) { it.toDouble() }

        assertEquals(ShareCardConfig.PROFILE_POINTS, ShareCardDetails.elevation(hilly).size)
        assertTrue(ShareCardDetails.elevation(track(List(500) { 8.0 })).isEmpty())
    }
}
