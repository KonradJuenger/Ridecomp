package com.ridecomp.core.usecase

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.engine.backup.BackupArchiveConfig
import com.ridecomp.core.engine.backup.BackupArchiveException
import com.ridecomp.core.engine.backup.BackupError
import com.ridecomp.core.engine.backup.BackupKey
import com.ridecomp.core.engine.backup.DriveRetention
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveStamps
import com.ridecomp.core.model.DriveUpload
import com.ridecomp.core.model.PendingDriveUpload
import com.ridecomp.core.repository.ActivityRepository
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.DriveAuthorizer
import com.ridecomp.core.source.DriveBackupStore
import com.ridecomp.core.source.Logger
import com.ridecomp.core.source.NetworkStatusSource
import com.ridecomp.core.source.RideController
import com.ridecomp.core.util.Outcome
import com.ridecomp.core.util.asFailure
import com.ridecomp.core.util.asSuccess
import com.ridecomp.core.util.flatMap
import com.ridecomp.core.util.getOrNull
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.time.ZoneId
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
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

public enum class DriveSkip { NOT_CONNECTED, NO_PASSWORD, AUTOMATIC_OFF, RIDE, NO_RIDES, NO_CHANGE, NO_NETWORK, WAITING_WIFI }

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
        MutableSharedFlow<DriveTrigger>(extraBufferCapacity = WAITING_REQUESTS, onBufferOverflow = BufferOverflow.DROP_OLDEST)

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
    public operator fun invoke(): Flow<DriveBackupStatus> =
        combine(store.observe(), activities.observeFinishedCount(), run.isRunning, run.lastRun) {
                state,
                count,
                isRunning,
                last,
            ->
            DriveBackupStatus(state, count, isRunning, last, DriveReminders.isPasswordDue(state, clock.nowMs()))
        }

    /** False on phones without Google Play services. */
    public suspend fun isAvailable(): Boolean = authorizer.isAvailable()
}

internal object DriveReminders {
    fun isOverdue(state: DriveBackupState, nowMs: Long): Boolean =
        isPast(state.unsafeSinceMs, DriveConfig.OVERDUE_DAYS, nowMs)

    fun isPasswordDue(state: DriveBackupState, nowMs: Long): Boolean =
        state.isReady && !state.isPasswordChecked &&
            isPast(state.passwordSetAtMs, DriveConfig.PASSWORD_CHECK_DAYS, nowMs)

    private fun isPast(sinceMs: Long?, days: Long, nowMs: Long): Boolean =
        sinceMs != null && nowMs - sinceMs >= days * BackupReminderConfig.MS_PER_DAY
}

/** Archive and safety steps of one upload, grouped to keep the constructor short (KT-05). */
public class DriveArchiver(
    private val writer: BackupWriter,
    private val database: BackupDatabase,
    private val files: BackupFiles,
) {
    public val phoneName: String get() = files.phoneName

    public suspend fun stamps(): DriveStamps =
        DriveStamps(database.changeStamp(StampScope.RIDES), database.changeStamp(StampScope.ALL))

    public suspend fun hasSpace(): Boolean =
        files.freeBytes() >= database.sizeBytes() * DriveConfig.WORK_SPACE_FACTOR + DriveConfig.WORK_SPACE_MARGIN_BYTES

    /** Runs [block] with a finished, locked archive that is deleted afterwards. */
    public suspend fun <T> withArchive(
        key: BackupKey,
        block: suspend (File, BackupWritten) -> Outcome<T, DriveError>,
    ): Outcome<T, DriveError> {
        val work = files.newWorkDir()
        return try {
            val archive = File(work, ARCHIVE_NAME)
            val written = writer.write(archive.outputStream(), key)
            block(archive, written)
        } catch (e: BackupArchiveException) {
            val isDamaged = e.error == BackupError.INVALID_DATABASE
            (if (isDamaged) DriveError.DAMAGED_DATABASE else DriveError.WRITE_FAILED).asFailure()
        } catch (_: IOException) {
            DriveError.WRITE_FAILED.asFailure()
        } finally {
            work.deleteRecursively()
        }
    }

    private companion object {
        const val ARCHIVE_NAME = "drive.rcbackup"
    }
}

/**
 * One Drive backup, if one is needed (Phase 30, DESIGN "Kapan backup berjalan"). Single instance: a second
 * request waits for the first and then finds nothing new. Nothing old is deleted before the new file is known
 * to be whole, and a ride that starts stops the upload.
 */
public class RunDriveBackupUseCase(
    private val calls: DriveCalls,
    private val store: DriveBackupStore,
    private val archiver: DriveArchiver,
    private val activities: ActivityRepository,
    private val network: NetworkStatusSource,
    private val controller: RideController,
    private val clock: Clock,
    private val zone: ZoneId,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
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
            controller.liveRide.value.isRideInProgress() -> DriveSkip.RIDE
            // An empty phone never pushes good backups out.
            activities.observeFinishedCount().first() == 0 -> DriveSkip.NO_RIDES
            else -> null
        }
        if (reason != null) return DriveRunResult.Skipped(reason)
        val stamps = archiver.stamps()
        val isSame = if (trigger == DriveTrigger.AUTOMATIC) {
            state.stamps?.rides == stamps.rides
        } else {
            state.stamps?.all == stamps.all
        }
        if (isSame && !(trigger != DriveTrigger.AUTOMATIC && isGoneFromDrive(state.lastFileId))) {
            save(state) { it.copy(problem = null, unsafeSinceMs = null) }
            return DriveRunResult.Skipped(DriveSkip.NO_CHANGE)
        }
        save(state) { it.copy(unsafeSinceMs = it.unsafeSinceMs ?: clock.nowMs()) }
        val isMobileAllowed = state.usesMobileData || trigger == DriveTrigger.MANUAL_MOBILE_DATA
        val status = network.observe().first()
        return when {
            !state.isReady -> DriveRunResult.Skipped(DriveSkip.NO_PASSWORD)
            trigger == DriveTrigger.AUTOMATIC && !state.isAutomatic -> DriveRunResult.Skipped(DriveSkip.AUTOMATIC_OFF)
            !status.isConnected -> DriveRunResult.Skipped(DriveSkip.NO_NETWORK)
            !status.isUnmetered && !isMobileAllowed -> DriveRunResult.Skipped(DriveSkip.WAITING_WIFI)
            else -> uploadUnlessStopped(state, stamps, isMobileAllowed)
        }
    }

    /** The rider emptied the folder: the button makes a new backup, although nothing changed on the phone. */
    private suspend fun isGoneFromDrive(fileId: String?): Boolean {
        val reply = fileId?.let { id -> calls.run { find(it, id) } } ?: return false
        return reply == Outcome.Success(null) || reply == Outcome.Failure(DriveError.NOT_FOUND)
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
                flow { emit(finish(state, upload(state, stamps))) },
                controller.liveRide.filter { it.isRideInProgress() }.map { DriveRunResult.Skipped(DriveSkip.RIDE) },
                network.observe().filter { it.isConnected && !it.isUnmetered && !isMobileAllowed }
                    .map { DriveRunResult.Skipped(DriveSkip.WAITING_WIFI) },
            ).first()
        } finally {
            running.value = false
        }
    }

    private suspend fun finish(
        state: DriveBackupState,
        outcome: Outcome<DriveBackupInfo, DriveError>,
    ): DriveRunResult = when (outcome) {
        is Outcome.Success -> DriveRunResult.Done(outcome.value)
        is Outcome.Failure -> {
            logger.info(TAG) { "Drive backup failed: ${outcome.error}" }
            save(state) { it.copy(problem = outcome.error) }
            DriveRunResult.Failed(outcome.error)
        }
    }

    private suspend fun upload(state: DriveBackupState, stamps: DriveStamps): Outcome<DriveBackupInfo, DriveError> {
        val key = state.key ?: return DriveError.ACCESS_LOST.asFailure()
        val earlier = when (val reply = settlePending(state)) {
            is Outcome.Failure -> return reply
            is Outcome.Success -> reply.value
        }
        if (earlier.done != null && earlier.done.stamps == stamps) return earlier.done.info.asSuccess()
        if (!archiver.hasSpace()) return DriveError.PHONE_FULL.asFailure()
        return archiver.withArchive(key) { archive, written ->
            val info = DriveBackupInfo(written.createdAtMs, written.activityCount, archive.length())
            prepare(state, earlier.freeId, stamps, info, archive).flatMap { send(state, it, archive) }
        }
    }

    /** What became of an upload whose end was not seen; [freeId] can be used for the next one. */
    private class Earlier(val done: PendingDriveUpload? = null, val freeId: String? = null)

    private suspend fun settlePending(state: DriveBackupState): Outcome<Earlier, DriveError> {
        val pending = state.pending ?: return Earlier().asSuccess()
        val found = when (val reply = calls.run { find(it, pending.fileId) }) {
            // The id is taken by something that is no backup (in the bin, for example): use a new one.
            is Outcome.Failure -> return if (reply.error == DriveError.NOT_FOUND) Earlier().asSuccess() else reply
            is Outcome.Success -> reply.value
        }
        return when {
            found == null -> Earlier(freeId = pending.fileId)
            found.sha256 == pending.sha256 && found.sizeBytes == pending.info.sizeBytes -> {
                record(state, pending)
                Earlier(done = pending)
            }
            else -> Earlier()
        }.asSuccess()
    }

    private suspend fun prepare(
        state: DriveBackupState,
        freeId: String?,
        stamps: DriveStamps,
        info: DriveBackupInfo,
        archive: File,
    ): Outcome<PendingDriveUpload, DriveError> {
        val free = when (val reply = calls.run { account(it) }) {
            is Outcome.Failure -> return reply
            is Outcome.Success -> reply.value.freeBytes
        }
        if (free != null && free < info.sizeBytes) return DriveError.DRIVE_FULL.asFailure()
        val id = freeId?.asSuccess() ?: calls.run { newId(it) }
        return id.flatMap { fileId ->
            val pending = PendingDriveUpload(fileId, stamps, info, sha256(archive))
            // Before sending: a lost reply must not lead to a second file.
            save(state) { it.copy(pending = pending) }
            pending.asSuccess()
        }
    }

    private suspend fun send(
        state: DriveBackupState,
        pending: PendingDriveUpload,
        archive: File,
    ): Outcome<DriveBackupInfo, DriveError> {
        val phoneId = state.phoneId ?: return DriveError.ACCESS_LOST.asFailure()
        val upload = { folderId: String ->
            DriveUpload(
                fileId = pending.fileId,
                folderId = folderId,
                fileName = BackupFileNames.suggest(pending.info.atMs, zone),
                phoneId = phoneId,
                phoneName = archiver.phoneName,
                rideCount = pending.info.rideCount,
                sizeBytes = pending.info.sizeBytes,
            )
        }
        val session = calls.run { token -> folder(token).flatMap { startUpload(token, upload(it)) } }
        return session.flatMap { sendWithRetries(it, archive) }
            .flatMap { calls.run { token -> find(token, pending.fileId) } }
            .flatMap { file ->
                if (file?.sha256 == pending.sha256 && file.sizeBytes == pending.info.sizeBytes) {
                    record(state, pending)
                    deleteOld(phoneId)
                    pending.info.asSuccess()
                } else {
                    dropDamaged(state, pending.fileId)
                    DriveError.CHECKSUM_MISMATCH.asFailure()
                }
            }
    }

    private suspend fun sendWithRetries(session: String, archive: File): Outcome<Unit, DriveError> {
        repeat(DriveConfig.MAX_RESUMES) {
            val reply = calls.api.send(session, archive) {}
            if (reply != Outcome.Failure(DriveError.OFFLINE)) return reply
            delay(DriveConfig.RESUME_DELAY_MS)
        }
        return calls.api.send(session, archive) {}
    }

    /** Not cancelled halfway: the file is on Drive, so this phone must know it. */
    private suspend fun record(state: DriveBackupState, pending: PendingDriveUpload) = withContext(NonCancellable) {
        save(state) {
            it.copy(
                last = pending.info,
                lastFileId = pending.fileId,
                stamps = pending.stamps,
                pending = null,
                problem = null,
                unsafeSinceMs = null,
            )
        }
    }

    /**
     * Nothing is noted when the rider disconnected or changed the password since [started]: this upload then
     * says nothing about the new account or password.
     */
    private suspend fun save(started: DriveBackupState, change: (DriveBackupState) -> DriveBackupState) {
        store.update { if (it.account == started.account && it.key == started.key) change(it) else it }
    }

    /** A failure here costs only some space; the next backup tidies up. */
    private suspend fun deleteOld(phoneId: String) {
        val files = calls.run { list(it) }.getOrNull().orEmpty()
        DriveRetention.toDelete(files, phoneId).forEach { file -> calls.run { delete(it, file.id) } }
    }

    private suspend fun dropDamaged(state: DriveBackupState, fileId: String) {
        calls.run { delete(it, fileId) }
        save(state) { it.copy(pending = null) }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance(BackupArchiveConfig.DIGEST)
        val buffer = ByteArray(BackupArchiveConfig.COPY_BUFFER_BYTES)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val TAG = "DriveBackup"
    }
}
