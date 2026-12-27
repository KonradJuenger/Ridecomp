package com.ridecomp.platform.service

import androidx.annotation.StringRes
import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.engine.safety.IncidentState
import com.ridecomp.core.model.BatteryMode
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.platform.R

/** A translated text with at most one value in it. */
internal data class NoticeText(@param:StringRes val res: Int, val value: String? = null)

/** What the recording notification says (T33.5); two equal notices look the same (BAT-06). */
internal sealed interface RideNotice {
    /** Word next to the app's name. */
    val state: Int

    data class Numbers(
        @param:StringRes override val state: Int,
        val isPaused: Boolean,
        val distance: String,
        val time: String,
        /** Null when the ride stands still for good: paused by hand or finished. */
        val speed: String?,
        /** Part of the followed route behind the rider, 0..[PROGRESS_MAX]; null without a route. */
        val progress: Int?,
        val notes: List<NoticeText>,
    ) : RideNotice

    data class Incident(
        @param:StringRes override val state: Int,
        @param:StringRes val title: Int,
        @param:StringRes val hint: Int,
    ) : RideNotice

    companion object {
        const val PROGRESS_MAX = 100
    }
}

/** [clockTime] writes a moment as the phone's clock does. */
internal fun rideNotice(live: LiveRide, formatter: UnitFormatter, clockTime: (Long) -> String): RideNotice =
    when (val incident = live.incident) {
        IncidentState.None -> numbers(live, formatter, clockTime)
        is IncidentState.Countdown ->
            incident(R.string.notification_title_incident, R.string.notification_incident_hint)
        is IncidentState.Alerted -> when {
            incident.sentContacts > 0 ->
                incident(R.string.notification_title_incident_sent, R.string.notification_incident_sent_hint)
            incident.isRetrying ->
                incident(R.string.notification_title_incident_retrying, R.string.notification_incident_retrying_hint)
            else -> incident(R.string.notification_title_incident_failed, R.string.notification_incident_failed_hint)
        }
    }

private fun incident(@StringRes title: Int, @StringRes hint: Int) =
    RideNotice.Incident(R.string.notification_title_emergency, title, hint)

private fun numbers(live: LiveRide, formatter: UnitFormatter, clockTime: (Long) -> String): RideNotice.Numbers {
    val isStanding = live.status == RideStatus.PAUSED || live.status == RideStatus.FINISHED
    return RideNotice.Numbers(
        state = when (live.status) {
            RideStatus.RECORDING -> R.string.notification_title_recording
            RideStatus.PAUSED -> R.string.notification_title_paused
            RideStatus.AUTO_PAUSED -> R.string.notification_title_auto_paused
            RideStatus.FINISHED -> R.string.notification_title_finished
            RideStatus.IDLE -> R.string.notification_title_starting
        },
        isPaused = live.status == RideStatus.PAUSED,
        distance = formatter.totalDistance(live.distanceM),
        time = formatter.duration(live.movingMs),
        speed = if (isStanding) null else formatter.speed(live.speedMps),
        progress = live.route?.takeIf { live.status != RideStatus.FINISHED }
            ?.let { (it.fractionDone * RideNotice.PROGRESS_MAX).toInt() },
        notes = listOfNotNull(
            NoticeText(R.string.notification_battery_critical).takeIf {
                live.batteryMode == BatteryMode.CRITICAL || live.batteryMode == BatteryMode.EMERGENCY
            },
            statusNote(live, formatter, clockTime),
            NoticeText(R.string.notification_battery_saver).takeIf { live.batteryMode == BatteryMode.SAVER },
        ),
    )
}

private fun statusNote(live: LiveRide, formatter: UnitFormatter, clockTime: (Long) -> String): NoticeText? =
    when (live.status) {
        RideStatus.IDLE -> null
        RideStatus.RECORDING -> live.route?.let {
            val left = "${formatter.totalDistance(it.distanceRemainingM)} ${formatter.distanceUnit}"
            NoticeText(R.string.notification_route_left, left)
        }
        RideStatus.PAUSED -> live.pausedSinceMs?.let {
            NoticeText(R.string.notification_stopped_since, clockTime(it))
        }
        RideStatus.AUTO_PAUSED -> NoticeText(R.string.notification_auto_resume)
        RideStatus.FINISHED -> NoticeText(R.string.notification_save_or_discard)
    }
