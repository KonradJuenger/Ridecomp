package com.ridecomp.core.usecase

import com.ridecomp.core.config.Units
import com.ridecomp.core.engine.share.LinePoint
import com.ridecomp.core.engine.share.SavedShareStyle
import com.ridecomp.core.engine.share.ShareCardConfig
import com.ridecomp.core.engine.share.ShareCardDetails
import com.ridecomp.core.engine.share.ShareDetails
import com.ridecomp.core.engine.share.ShareRecord
import com.ridecomp.core.engine.share.ShareSplits
import com.ridecomp.core.engine.training.ZoneTime
import com.ridecomp.core.model.Activity
import com.ridecomp.core.repository.ActivityRepository
import com.ridecomp.core.repository.BestEffortRepository
import com.ridecomp.core.repository.SegmentRepository
import com.ridecomp.core.repository.ShareStyleRepository
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Share card images (12-FEATURE-SPECS §11): written to the app cache, shared through the FileProvider
 * (SEC-PLT-04) and deleted at the next app start. Implemented in :platform.
 */
public interface ShareCardFiles {
    /** Writes the PNG and returns its absolute path. */
    public suspend fun save(fileName: String, png: ByteArray): String

    /** Opens the Android share sheet with the image. */
    public suspend fun share(path: String, fileName: String)

    /** Whether [saveToGallery] works here: Android 10+, older versions would need a storage permission. */
    public val canSaveToGallery: Boolean

    /** Writes the PNG to the phone's pictures; false when it failed. */
    public suspend fun saveToGallery(fileName: String, png: ByteArray): Boolean

    /** Writes the PNG to a document the rider picked ("Simpan gambar", SAF); false when it failed. */
    public suspend fun saveTo(destinationUri: String, png: ByteArray): Boolean

    /** Deletes every card written before. */
    public suspend fun clear()
}

/** What a card is made of: the ride, its line (not yet trimmed) and its training details. */
public data class ShareCardData(
    val activity: Activity,
    val line: List<LinePoint>,
    val details: ShareDetails = ShareDetails(),
) {
    val newRecords: Int get() = details.records
}

@Suppress("LongParameterList") // The sources a card is made of, injected.
public class LoadShareCardUseCase(
    private val activities: ActivityRepository,
    private val efforts: BestEffortRepository,
    private val segments: SegmentRepository,
    private val kindOf: GetActivityKindUseCase,
    private val loadInputs: GetLoadInputsUseCase,
    private val readTrack: ReadRideTrackUseCase,
    private val dispatchers: DispatcherProvider,
) {
    public suspend operator fun invoke(activityId: Long): ShareCardData? {
        val activity = activities.get(activityId) ?: return null
        val track = readTrack(activityId)
        val hrMax = loadInputs().hrMaxBpm
        val (line, details) = withContext(dispatchers.default) {
            ShareCardDetails.line(track) to ShareDetails(
                elevationM = ShareCardDetails.elevation(track),
                zonesS = ZoneTime.heartRate(track, hrMax),
                splitsKm = ShareSplits.of(track, Units.METERS_PER_KM),
                splitsMi = ShareSplits.of(track, Units.METERS_PER_MILE),
            )
        }
        val withRecords = details.copy(
            records = efforts.countRecords(activityId),
            segmentRecords = segments.countRecords(activityId),
            record = ShareRecord.best(
                efforts.observeRanked(activityId).first(),
                efforts.bestsBefore(kindOf(activity), activity.startedAtMs),
            ),
        )
        return ShareCardData(activity, line, withRecords)
    }
}

/** Saves the rendered card and opens the share sheet. */
public class ShareCardImageUseCase(private val files: ShareCardFiles, private val clock: Clock) {
    public suspend operator fun invoke(png: ByteArray) {
        val fileName = cardFileName(clock.nowMs())
        files.share(files.save(fileName, png), fileName)
    }
}

/** Saves the rendered card to the gallery, or where the rider chose. */
public class SaveShareCardUseCase(private val files: ShareCardFiles, private val clock: Clock) {
    public val canSaveToGallery: Boolean get() = files.canSaveToGallery

    /** [destinationUri] null = the gallery. */
    public suspend operator fun invoke(destinationUri: String?, png: ByteArray): Boolean = if (destinationUri == null) {
        files.saveToGallery(cardFileName(clock.nowMs()), png)
    } else {
        files.saveTo(destinationUri, png)
    }
}

/** The name every card file gets. */
public fun cardFileName(timeMs: Long): String = ShareCardConfig.FILE_PREFIX + timeMs + ShareCardConfig.FILE_EXTENSION

/** Removes the cards of earlier sessions (§11: "dihapus saat app dibuka berikutnya"). */
public class ClearShareCardsUseCase(private val files: ShareCardFiles) {
    public suspend operator fun invoke() {
        files.clear()
    }
}

/** The rider's own share styles, "Gayaku" (T34.3). */
public class ObserveShareStylesUseCase(private val styles: ShareStyleRepository) {
    public operator fun invoke(): Flow<List<SavedShareStyle>> = styles.observe()
}

public class SaveShareStyleUseCase(private val styles: ShareStyleRepository) {
    public suspend operator fun invoke(style: SavedShareStyle) {
        if (style.name.isNotEmpty()) styles.save(style)
    }
}

public class DeleteShareStyleUseCase(private val styles: ShareStyleRepository) {
    public suspend operator fun invoke(name: String) {
        styles.delete(name)
    }
}
