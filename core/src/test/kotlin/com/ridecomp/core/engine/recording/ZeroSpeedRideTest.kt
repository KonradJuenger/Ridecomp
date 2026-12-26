package com.ridecomp.core.engine.recording

import com.ridecomp.core.model.LocationFix
import com.ridecomp.core.model.RideSettings
import com.ridecomp.core.model.RideStatus
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A ride on a phone whose GPS reports speed 0 all the time (T27.8). */
class ZeroSpeedRideTest {
    private fun startedRide(isAutoPauseEnabled: Boolean = false) =
        RideSimulator(RideSettings(isAutoPauseEnabled = isAutoPauseEnabled)).apply { action(RideAction.START) }

    /** One fix a second with speed 0; [wanderM] moves only the reported position, by the second. */
    private fun RideSimulator.rideZeroSpeed(
        seconds: Int,
        kmh: Double,
        accuracyM: Double = 5.0,
        wanderM: (Int) -> Double = { 0.0 },
    ): LiveRide = (1..seconds).map {
        second++
        northM += kmh / 3.6
        val latDeg = -7.0 + (northM + wanderM(it)) * RIDE_SIM_METER_IN_LAT_DEG
        recorder.onLocation(LocationFix(nowMs, latDeg, 110.0, 100.0, accuracyM, 0.0))
        recorder.tick(nowMs).live
    }.last()

    @Test
    fun `the way is counted from the start, with its speed`() {
        val live = startedRide(isAutoPauseEnabled = true).rideZeroSpeed(120, kmh = 20.0)

        assertEquals(119 * 20.0 / 3.6, live.distanceM, 6.0)
        assertEquals(20.0, (live.speedMps ?: 0.0) * 3.6, 1.0)
        assertEquals(RideStatus.RECORDING, live.status)
    }

    @Test
    fun `a stop adds nothing and the way after it is counted once`() {
        val sim = startedRide()
        val before = sim.rideZeroSpeed(60, kmh = 20.0).distanceM

        val stopped = sim.rideZeroSpeed(60, kmh = 0.0).distanceM
        val after = sim.rideZeroSpeed(60, kmh = 20.0).distanceM

        assertEquals(before, stopped, 6.0)
        assertEquals(60 * 20.0 / 3.6, after - stopped, 6.0)
    }

    @Test
    fun `a stop still pauses the ride, and riding on resumes it`() {
        val sim = startedRide(isAutoPauseEnabled = true)
        sim.rideZeroSpeed(60, kmh = 20.0)

        assertEquals(RideStatus.AUTO_PAUSED, sim.rideZeroSpeed(60, kmh = 0.0).status)
        assertEquals(RideStatus.RECORDING, sim.rideZeroSpeed(40, kmh = 20.0).status)
    }

    @Test
    fun `a position that wanders or jumps while standing adds no distance`() {
        val wandering = startedRide().rideZeroSpeed(600, kmh = 0.0) { 10 * sin(it * 2 * PI / 60) }
        val jumped = startedRide().rideZeroSpeed(120, kmh = 0.0) { if (it > 60) 30.0 else 0.0 }
        val spiked = startedRide().rideZeroSpeed(120, kmh = 0.0) { if (it % 7 == 0) 30.0 else 0.0 }
        val inaccurate = startedRide().rideZeroSpeed(600, kmh = 0.0, accuracyM = 25.0) { 30 * sin(it * 2 * PI / 60) }

        assertEquals(listOf(0.0, 0.0, 0.0, 0.0), listOf(wandering, jumped, spiked, inaccurate).map { it.distanceM })
    }

    @Test
    fun `movement while paused is not added after the resume`() {
        val sim = startedRide()
        sim.rideZeroSpeed(30, kmh = 20.0)
        sim.action(RideAction.PAUSE)
        val paused = sim.rideZeroSpeed(30, kmh = 20.0).distanceM
        sim.action(RideAction.RESUME)

        val live = sim.rideZeroSpeed(30, kmh = 20.0)

        assertTrue(live.distanceM - paused <= 30 * 20.0 / 3.6 + 1.0)
    }
}
