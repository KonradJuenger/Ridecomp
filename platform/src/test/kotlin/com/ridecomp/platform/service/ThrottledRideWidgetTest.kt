package com.ridecomp.platform.service

import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.engine.route.RouteProgress
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.testing.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals

/** At most one widget update a minute (BAT-03), but a new situation shows at once (T33.4). */
class ThrottledRideWidgetTest {
    private val clock = FakeClock(0)
    private var refreshes = 0
    private val widget = ThrottledRideWidget({ refreshes++ }, clock)
    private val riding = LiveRide(status = RideStatus.RECORDING)

    @Test
    fun `an unchanged situation is drawn once a minute`() {
        repeat(120) { second ->
            widget.onRideUpdate(riding.copy(distanceM = second * 7.0))
            clock.advanceBy(1_000)
        }
        assertEquals(2, refreshes)
    }

    @Test
    fun `pausing, resuming and the first position on a route are drawn at once`() {
        widget.onRideUpdate(riding)
        widget.onRideUpdate(riding.copy(status = RideStatus.PAUSED))
        widget.onRideUpdate(riding)
        val route = RouteProgress(0.0, 1.0, 0.0, isOffRoute = false, etaMs = null, remainingAscentM = null)
        widget.onRideUpdate(riding.copy(route = route))
        widget.onRideUpdate(riding.copy(route = route.copy(distanceAlongM = 1.0)))

        assertEquals(4, refreshes)
    }
}
