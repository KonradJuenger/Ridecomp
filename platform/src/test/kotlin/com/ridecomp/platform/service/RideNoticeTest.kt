package com.ridecomp.platform.service

import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.engine.route.RouteProgress
import com.ridecomp.core.engine.safety.IncidentState
import com.ridecomp.core.model.BatteryMode
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.model.UnitSystem
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.platform.R
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** What the recording notification says in each situation (T33.5). */
class RideNoticeTest {
    private val riding = LiveRide(
        status = RideStatus.RECORDING,
        distanceM = 24_600.0,
        movingMs = 4_328_000,
        speedMps = 7.89,
        pausedSinceMs = 5,
    )
    private val route = RouteProgress(
        distanceAlongM = 24_600.0,
        distanceRemainingM = 17_400.0,
        distanceFromRouteM = 0.0,
        isOffRoute = false,
        etaMs = null,
        remainingAscentM = null,
    )

    private fun notice(live: LiveRide, units: UnitSystem = UnitSystem.METRIC) =
        rideNotice(live, UnitFormatter(units, Locale.US)) { "clock $it" }

    private fun numbers(live: LiveRide) = assertIs<RideNotice.Numbers>(notice(live))

    @Test
    fun `a ride without a route has three numbers and no bar`() {
        val expected = RideNotice.Numbers(
            state = R.string.notification_title_recording,
            isPaused = false,
            distance = "24.6",
            time = "1:12:08",
            speed = "28.4",
            progress = null,
            notes = emptyList(),
        )
        assertEquals(expected, notice(riding))
    }

    @Test
    fun `a followed route adds its progress and what is left`() {
        val notice = numbers(riding.copy(route = route))
        assertEquals(58, notice.progress)
        assertEquals(listOf(NoticeText(R.string.notification_route_left, "17.4 km")), notice.notes)

        val miles = assertIs<RideNotice.Numbers>(notice(riding.copy(route = route), UnitSystem.IMPERIAL))
        assertEquals("15.3", miles.distance)
        assertEquals("10.8 mi", miles.notes.single().value)
    }

    @Test
    fun `a pause by hand drops the speed and tells since when`() {
        val notice = numbers(riding.copy(status = RideStatus.PAUSED, route = route))
        assertEquals(true, notice.isPaused)
        assertNull(notice.speed)
        assertEquals(58, notice.progress)
        assertEquals(listOf(NoticeText(R.string.notification_stopped_since, "clock 5")), notice.notes)
    }

    @Test
    fun `an auto pause is not a pause by hand`() {
        val notice = numbers(riding.copy(status = RideStatus.AUTO_PAUSED, speedMps = 0.0))
        assertEquals(false, notice.isPaused)
        assertEquals("0.0", notice.speed)
        assertEquals(listOf(NoticeText(R.string.notification_auto_resume)), notice.notes)
    }

    @Test
    fun `the battery is told next to the rest, a critical one first`() {
        val left = NoticeText(R.string.notification_route_left, "17.4 km")
        assertEquals(
            listOf(left, NoticeText(R.string.notification_battery_saver)),
            numbers(riding.copy(route = route, batteryMode = BatteryMode.SAVER)).notes,
        )
        listOf(BatteryMode.CRITICAL, BatteryMode.EMERGENCY).forEach { mode ->
            assertEquals(
                listOf(NoticeText(R.string.notification_battery_critical), left),
                numbers(riding.copy(route = route, batteryMode = mode)).notes,
            )
        }
    }

    @Test
    fun `a finished ride asks to be saved`() {
        val notice = numbers(riding.copy(status = RideStatus.FINISHED, route = route))
        assertNull(notice.speed)
        assertNull(notice.progress)
        assertEquals(listOf(NoticeText(R.string.notification_save_or_discard)), notice.notes)
    }

    @Test
    fun `an incident hides the numbers and never claims an SMS that did not go out`() {
        fun title(state: IncidentState) =
            assertIs<RideNotice.Incident>(notice(riding.copy(status = RideStatus.PAUSED, incident = state))).title

        assertEquals(R.string.notification_title_incident, title(IncidentState.Countdown(0, isManual = false)))
        assertEquals(R.string.notification_title_incident_sent, title(IncidentState.Alerted(1, 1, isRetrying = true)))
        assertEquals(
            R.string.notification_title_incident_retrying,
            title(IncidentState.Alerted(0, 2, isRetrying = true)),
        )
        assertEquals(
            R.string.notification_title_incident_failed,
            title(IncidentState.Alerted(0, 2, isRetrying = false)),
        )
    }

    @Test
    fun `only a visible change makes a new notice`() {
        assertEquals(notice(riding), notice(riding.copy(distanceM = 24_601.0, nowMs = 9)))
        assertNotEquals(notice(riding), notice(riding.copy(movingMs = 4_329_000)))
    }
}
