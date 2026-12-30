package com.ridecomp.platform.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.engine.recording.RideAction
import com.ridecomp.core.engine.safety.IncidentAction
import com.ridecomp.core.engine.safety.IncidentState
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.platform.R
import java.util.Date

/**
 * Foreground notification of the recording (T1.10, T33.5): distance, time, speed and a Pause/Resume action.
 * Android 16+ gets the system's own style, which it may promote to a "Live Update" (status bar chip, lock
 * screen); older versions get big numbers. An incident is full red everywhere, so it is no Live Update (D-292).
 * It is also the data display when the screen mode is "off" (02-DESIGN §6). Updated at most once per
 * second and only when its content changes, silently (BAT-06).
 */
internal class RecordingNotification(private val context: Context) {
    private val manager: NotificationManager? = context.getSystemService(NotificationManager::class.java)
    private var lastNotice: RideNotice? = null

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_recording),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_recording_description)
            setShowBadge(false)
        }
        manager?.createNotificationChannel(channel)
    }

    fun build(live: LiveRide, formatter: UnitFormatter): Notification = build(notice(live, formatter), live, formatter)

    /** Re-posts the notification only when its content changed (BAT-06). */
    fun update(live: LiveRide, formatter: UnitFormatter) {
        val notice = notice(live, formatter)
        if (notice == lastNotice) return
        lastNotice = notice
        manager?.notify(NOTIFICATION_ID, build(notice, live, formatter))
    }

    private fun notice(live: LiveRide, formatter: UnitFormatter): RideNotice =
        rideNotice(live, formatter) { DateFormat.getTimeFormat(context).format(Date(it)) }

    private fun build(notice: RideNotice, live: LiveRide, formatter: UnitFormatter): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_ride)
            .setSubText(context.getString(notice.state))
            .setShowWhen(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
        when (notice) {
            is RideNotice.Incident -> {
                builder.showIncident(notice)
                incidentActions(live.incident).forEach(builder::addAction)
            }
            is RideNotice.Numbers -> {
                builder.showNumbers(notice, formatter)
                pauseResumeAction(live.status)?.let(builder::addAction)
            }
        }
        return builder.build()
    }

    private fun NotificationCompat.Builder.showIncident(notice: RideNotice.Incident) {
        val title = context.getString(notice.title)
        val hint = context.getString(notice.hint)
        // Android 8 keeps the views of the ride before it, unless the incident has its own (T33.1).
        val views = RemoteViews(context.packageName, R.layout.notification_incident).apply {
            setTextViewText(R.id.notification_title, title)
            setTextViewText(R.id.notification_note, hint)
        }
        setContentTitle(title)
        setContentText(hint)
        setColor(color(R.color.notification_incident))
        setColorized(true)
        setCustomContentView(views)
        setCustomBigContentView(views)
        setStyle(NotificationCompat.DecoratedCustomViewStyle())
    }

    private fun NotificationCompat.Builder.showNumbers(notice: RideNotice.Numbers, formatter: UnitFormatter) {
        val distance = "${notice.distance} ${formatter.distanceUnit}"
        val speed = notice.speed?.let { "$it ${formatter.speedUnit}" }
        val notes = notice.notes.map { note ->
            note.value?.let { context.getString(note.res, it) } ?: context.getString(note.res)
        }
        setContentTitle(listOf(distance, notice.time).joinToString(SEPARATOR))
        setContentText((listOfNotNull(speed) + notes).joinToString(SEPARATOR))
        val accent = color(if (notice.isPaused) R.color.notification_paused else R.color.notification_accent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            setColor(color(R.color.notification_accent))
            setRequestPromotedOngoing(true)
            setShortCriticalText(distance)
            notice.progress?.let { setStyle(progressStyle(it, accent)) }
        } else {
            setColor(accent)
            setColorized(notice.isPaused)
            setCustomContentView(smallViews(notice, distance, speed))
            setCustomBigContentView(bigViews(notice, formatter, notes.joinToString(SEPARATOR)))
            setStyle(NotificationCompat.DecoratedCustomViewStyle())
        }
    }

    private fun progressStyle(progress: Int, accent: Int) = NotificationCompat.ProgressStyle()
        .addProgressSegment(NotificationCompat.ProgressStyle.Segment(RideNotice.PROGRESS_MAX).setColor(accent))
        .setProgressTrackerIcon(IconCompat.createWithResource(context, R.drawable.ic_progress_tracker))
        .setProgressEndIcon(IconCompat.createWithResource(context, R.drawable.ic_progress_end))
        .setProgress(progress)

    private fun smallViews(notice: RideNotice.Numbers, distance: String, speed: String?): RemoteViews {
        // Black on yellow is its own layout: a color set from code can stay behind in the next state (T33.1).
        val layout = if (notice.isPaused) R.layout.notification_small_paused else R.layout.notification_small
        return RemoteViews(context.packageName, layout).apply {
            setTextViewText(R.id.notification_distance, distance)
            setTextViewText(R.id.notification_time, notice.time)
            if (!notice.isPaused) setTextViewText(R.id.notification_speed, speed.orEmpty())
        }
    }

    /** Sets every view each time: Android 8 may reuse those of the state before. */
    private fun bigViews(notice: RideNotice.Numbers, formatter: UnitFormatter, note: String): RemoteViews {
        val layout = if (notice.isPaused) R.layout.notification_big_paused else R.layout.notification_big
        return RemoteViews(context.packageName, layout).apply {
            setTextViewText(R.id.notification_distance, notice.distance)
            setTextViewText(R.id.notification_distance_unit, formatter.distanceUnit)
            setTextViewText(R.id.notification_time, notice.time)
            // From code: text in a layout follows the phone's language, not the app's.
            setTextViewText(R.id.notification_time_label, context.getString(R.string.notification_time))
            if (!notice.isPaused) {
                setTextViewText(R.id.notification_speed, notice.speed.orEmpty())
                setTextViewText(R.id.notification_speed_unit, formatter.speedUnit)
                setViewVisibility(R.id.notification_speed_column, visibleIf(notice.speed != null))
            }
            setProgressBar(R.id.notification_progress, RideNotice.PROGRESS_MAX, notice.progress ?: 0, false)
            setViewVisibility(R.id.notification_progress, visibleIf(notice.progress != null))
            setTextViewText(R.id.notification_note, note)
            setViewVisibility(R.id.notification_note, visibleIf(note.isNotEmpty()))
        }
    }

    private fun visibleIf(isVisible: Boolean): Int = if (isVisible) View.VISIBLE else View.GONE

    private fun color(@ColorRes res: Int): Int = ContextCompat.getColor(context, res)

    /** Incident buttons, so the countdown can be stopped from the lock screen (12-FEATURE-SPECS §5.3). */
    private fun incidentActions(state: IncidentState): List<NotificationCompat.Action> = when (state) {
        IncidentState.None -> emptyList()
        is IncidentState.Countdown -> listOf(
            incidentAction(IncidentAction.CANCEL, R.string.notification_action_incident_ok),
            incidentAction(IncidentAction.SEND_NOW, R.string.notification_action_incident_send),
        )
        is IncidentState.Alerted -> listOf(
            incidentAction(IncidentAction.SAFE, R.string.notification_action_incident_safe),
        )
    }

    private fun incidentAction(action: IncidentAction, label: Int): NotificationCompat.Action {
        val intent = PendingIntent.getService(
            context,
            INCIDENT_REQUEST_BASE + action.ordinal,
            ServiceIntents.incident(context, action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action(null, context.getString(label), intent)
    }

    private fun pauseResumeAction(status: RideStatus): NotificationCompat.Action? {
        val (action, label) = when (status) {
            RideStatus.RECORDING, RideStatus.AUTO_PAUSED -> RideAction.PAUSE to R.string.notification_action_pause
            RideStatus.PAUSED -> RideAction.RESUME to R.string.notification_action_resume
            RideStatus.IDLE, RideStatus.FINISHED -> return null
        }
        val intent = PendingIntent.getService(
            context,
            action.ordinal,
            ServiceIntents.perform(context, action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action(null, context.getString(label), intent)
    }

    /** Opens the app's launcher activity; explicit and immutable (SEC-PLT-02). */
    private fun openAppIntent(): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(
            context,
            0,
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "ride_recording"
        const val NOTIFICATION_ID = 1_001
        private const val SEPARATOR = " · "

        /** Request codes of incident actions, apart from the pause/resume ones (RideAction ordinals). */
        private const val INCIDENT_REQUEST_BASE = 100
    }
}
