package com.ridecomp.core.usecase

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveStamps
import com.ridecomp.core.repository.ActivityRepository
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.DriveAuthorizer
import com.ridecomp.core.source.DriveBackupStore
import com.ridecomp.core.source.NetworkStatusSource
import com.ridecomp.core.source.RideController
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

public enum class DriveTrigger {
    /** A ride was saved or the app was opened. */
    AUTOMATIC,

    /** "Back up now". */
    MANUAL,

    /** "Back up now" after the rider agreed to use mobile data this once. */
    MANUAL_MOBILE_DATA,
}

public enum class DriveSkip {
    NOT_CONNECTED,
    NO_PASSWORD,
    AUTOMATIC_OFF,
    RIDE,
    NO_RIDES,
    NO_CHANGE,
    NO_NETWORK,
    WAITING_WIFI,
}

public sealed interface DriveRunResult {
    public data class Done(val info: DriveBackupInfo) : DriveRunResult

    public data class Skipped(val reason: DriveSkip) : DriveRunResult

    public data class Failed(val error: DriveError) : DriveRunResult
}

/** One finished run; [number] tells two runs with the same result apart. */
public data class DriveRun(val number: Int, val trigger: DriveTrigger, val result: DriveRunResult)

/** Asks the app for a backup: it runs there, so leaving the screen does not stop it. Single instance. */
public class DriveBackupRequests {
    private val requests =
        MutableSharedFlow<DriveTrigger>(
            extraBufferCapacity = WAITING_REQUESTS,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    public val flow: Flow<DriveTrigger> = requests.asSharedFlow()

    public fun request(trigger: DriveTrigger) {
        requests.tryEmit(trigger)
    }

    private companion object {
        /** Room for more than one: opening the app must not push out a press on the button. */
        const val WAITING_REQUESTS = 8
    }
}

/** What the backup screen shows. */
public data class DriveBackupStatus(
    val state: DriveBackupState,
    val rideCount: Int = 0,
    val isRunning: Boolean = false,
    val lastRun: DriveRun? = null,
    /** Time for the one question "do you still know your password?". */
    val isPasswordDue: Boolean = false,
) {
    /** Rides that exist only on this phone. */
    val unsafeRides: Int get() = maxOf(0, rideCount - (state.last?.rideCount ?: 0))

    val isSafe: Boolean get() = state.last != null && state.unsafeSinceMs == null && unsafeRides == 0
}

public class ObserveDriveBackupUseCase(
    private val store: DriveBackupStore,
    private val authorizer: DriveAuthorizer,
    private val activities: ActivityRepository,
    private val run: RunDriveBackupUseCase,
    private val clock: Clock,
) {
    public operator fun invoke(): Flow<DriveBackupStatus> = combine(
        store.observe(),
        activities.observeFinishedCount(),
        run.isRunning,
        run.lastRun,
    ) { state, count, isRunning, last ->
        DriveBackupStatus(state, count, isRunning, last, DriveReminders.isPasswordDue(state, clock.nowMs()))
    }

    /** False on phones without Google Play services. */
    public suspend fun isAvailable(): Boolean = authorizer.isAvailable()
}

internal object DriveReminders {
    fun isOverdue(state: DriveBackupState, nowMs: Long): Boolean =
        isPast(state.unsafeSinceMs, DriveConfig.OVERDUE_DAYS, nowMs)

    fun isPasswordDue(state: DriveBackupState, nowMs: Long): Boolean = state.isReady &&
        !state.isPasswordChecked &&
        isPast(state.passwordSetAtMs, DriveConfig.PASSWORD_CHECK_DAYS, nowMs)

    private fun isPast(sinceMs: Long?, days: Long, nowMs: Long): Boolean =
        sinceMs != null && nowMs - sinceMs >= days * BackupReminderConfig.MS_PER_DAY
}

/** What may hold back or stop a backup, grouped to keep the constructor short (KT-05). */
public class DriveConditions(private val network: NetworkStatusSource, private val controller: RideController) {
    internal val isRiding: Boolean get() = controller.liveRide.value.isRideInProgress()

    internal suspend fun networkObstacle(isMobileAllowed: Boolean): DriveSkip? {
        val status = network.observe().first()
        return when {
            !status.isConnected -> DriveSkip.NO_NETWORK
            !status.isUnmetered && !isMobileAllowed -> DriveSkip.WAITING_WIFI
            else -> null
        }
    }

    /** Emits when a running upload has to give way. A lost connection does not: that upload is resumed. */
    internal fun stops(isMobileAllowed: Boolean): Flow<DriveSkip> = merge(
        controller.liveRide.filter { it.isRideInProgress() }.map { DriveSkip.RIDE },
        network.observe().filter { it.isConnected && !it.isUnmetered && !isMobileAllowed }
            .map { DriveSkip.WAITING_WIFI },
    )
}

/**
 * One Drive backup, if one is needed (Phase 30, DESIGN "Kapan backup berjalan"). Single instance: a second
 * request waits for the first and then finds nothing new. Nothing old is deleted before the new file is known
 * to be whole, and a ride that starts stops the upload.
 */
public class RunDriveBackupUseCase(
    private val store: DriveBackupStore,
    private val uploader: DriveUploader,
    private val activities: ActivityRepository,
    private val conditions: DriveConditions,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) {
    private val mutex = Mutex()
    private val running = MutableStateFlow(false)
    private val latest = MutableStateFlow<DriveRun?>(null)

    public val isRunning: StateFlow<Boolean> = running.asStateFlow()

    /** Null until something ran since the app started. */
    public val lastRun: StateFlow<DriveRun?> = latest.asStateFlow()

    public suspend operator fun invoke(trigger: DriveTrigger): DriveRunResult = mutex.withLock {
        withContext(dispatchers.io) { runOnce(trigger) }.also { result ->
            latest.update { DriveRun((it?.number ?: 0) + 1, trigger, result) }
        }
    }

    private suspend fun runOnce(trigger: DriveTrigger): DriveRunResult {
        val state = store.get()
        val reason = when {
            !state.isConnected -> DriveSkip.NOT_CONNECTED
            conditions.isRiding -> DriveSkip.RIDE
            // An empty phone never pushes good backups out.
            activities.observeFinishedCount().first() == 0 -> DriveSkip.NO_RIDES
            else -> null
        }
        return if (reason == null) runIfChanged(state, trigger) else DriveRunResult.Skipped(reason)
    }

    private suspend fun runIfChanged(state: DriveBackupState, trigger: DriveTrigger): DriveRunResult {
        val stamps = uploader.stamps()
        val isAutomatic = trigger == DriveTrigger.AUTOMATIC
        val isSame = if (isAutomatic) {
            state.stamps?.rides == stamps.rides
        } else {
            state.stamps?.all == stamps.all && !uploader.isGoneFromDrive(state.lastFileId)
        }
        store.save(state) {
            if (isSame) {
                it.copy(problem = null, unsafeSinceMs = null)
            } else {
                it.copy(unsafeSinceMs = it.unsafeSinceMs ?: clock.nowMs())
            }
        }
        val isMobileAllowed = state.usesMobileData || trigger == DriveTrigger.MANUAL_MOBILE_DATA
        val reason = when {
            isSame -> DriveSkip.NO_CHANGE
            !state.isReady -> DriveSkip.NO_PASSWORD
            isAutomatic && !state.isAutomatic -> DriveSkip.AUTOMATIC_OFF
            else -> conditions.networkObstacle(isMobileAllowed)
        }
        return if (reason ==
            null
        ) {
            uploadUnlessStopped(state, stamps, isMobileAllowed)
        } else {
            DriveRunResult.Skipped(reason)
        }
    }

    /** The upload, given up as soon as a ride starts or only mobile data is left. */
    private suspend fun uploadUnlessStopped(
        state: DriveBackupState,
        stamps: DriveStamps,
        isMobileAllowed: Boolean,
    ): DriveRunResult {
        running.value = true
        try {
            return merge<DriveRunResult>(
                flow { emit(uploader.upload(state, stamps)) },
                conditions.stops(isMobileAllowed).map { DriveRunResult.Skipped(it) },
            ).first()
        } finally {
            running.value = false
        }
    }
}
