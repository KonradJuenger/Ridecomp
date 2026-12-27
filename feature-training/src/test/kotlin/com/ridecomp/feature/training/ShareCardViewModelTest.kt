package com.ridecomp.feature.training

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.ridecomp.core.engine.map.NetworkStatus
import com.ridecomp.core.engine.share.ElementPlacement
import com.ridecomp.core.engine.share.ShareCategory
import com.ridecomp.core.engine.share.ShareColors
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareFormat
import com.ridecomp.core.engine.share.ShareNeed
import com.ridecomp.core.engine.share.ShareStat
import com.ridecomp.core.model.Activity
import com.ridecomp.core.model.ActivityStatus
import com.ridecomp.core.model.RideSample
import com.ridecomp.core.model.RideTotals
import com.ridecomp.core.testing.FakeActivityProfileRepository
import com.ridecomp.core.testing.FakeActivityRepository
import com.ridecomp.core.testing.FakeBestEffortRepository
import com.ridecomp.core.testing.FakeClock
import com.ridecomp.core.testing.FakeNetworkStatusSource
import com.ridecomp.core.testing.FakeOfflineMapRepository
import com.ridecomp.core.testing.FakeProfileRepository
import com.ridecomp.core.testing.FakeSegmentRepository
import com.ridecomp.core.testing.FakeSettingsRepository
import com.ridecomp.core.testing.FakeShareCardFiles
import com.ridecomp.core.testing.FakeShareStyleRepository
import com.ridecomp.core.testing.TestDispatcherProvider
import com.ridecomp.core.usecase.DeleteShareStyleUseCase
import com.ridecomp.core.usecase.GetActivityKindUseCase
import com.ridecomp.core.usecase.GetLoadInputsUseCase
import com.ridecomp.core.usecase.LoadShareCardUseCase
import com.ridecomp.core.usecase.ObserveMapTilesUseCase
import com.ridecomp.core.usecase.ObserveRideSettingsUseCase
import com.ridecomp.core.usecase.ObserveShareStylesUseCase
import com.ridecomp.core.usecase.ReadRideTrackUseCase
import com.ridecomp.core.usecase.SaveShareCardUseCase
import com.ridecomp.core.usecase.SaveShareStyleUseCase
import com.ridecomp.core.usecase.ShareCardImageUseCase
import com.ridecomp.feature.training.viewmodel.ShareAction
import com.ridecomp.feature.training.viewmodel.ShareCardUiEvent
import com.ridecomp.feature.training.viewmodel.ShareCardUiState
import com.ridecomp.feature.training.viewmodel.ShareCardUseCases
import com.ridecomp.feature.training.viewmodel.ShareCardViewModel
import com.ridecomp.feature.training.viewmodel.ShareMessage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class ShareCardViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = TestDispatcherProvider(dispatcher)
    private val activities = FakeActivityRepository()
    private val files = FakeShareCardFiles()
    private val styles = FakeShareStyleRepository()
    private var slowPhoto = CompletableDeferred(Unit)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        ride(points = 401)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A straight ride with a point every 10 m, climbing 1 m each. */
    private fun ride(points: Int, hasPosition: Boolean = true, hasAltitude: Boolean = true) {
        val totals = RideTotals(distanceM = points * 10.0, avgHeartRateBpm = 140)
        activities.put(Activity(1, "u1", "Gowes Pagi", ActivityStatus.FINISHED, 0, null, totals, 0))
        activities.samples[1] = (0 until points).map {
            RideSample(
                timeMs = it * 1_000L,
                latDeg = if (hasPosition) -7.8 + it * 10.0 / 111_320.0 else null,
                lonDeg = if (hasPosition) 110.37 else null,
                altitudeM = if (hasAltitude) it.toDouble() else null,
                distanceM = it * 10.0,
            )
        }.toMutableList()
    }

    private fun viewModel(isOnline: Boolean = true) = ShareCardViewModel(
        1,
        ShareCardUseCases(
            LoadShareCardUseCase(
                activities,
                FakeBestEffortRepository(activities),
                FakeSegmentRepository(activities),
                GetActivityKindUseCase(FakeActivityProfileRepository()),
                GetLoadInputsUseCase(FakeProfileRepository(), FakeClock()),
                ReadRideTrackUseCase(activities, dispatchers),
                dispatchers,
            ),
            ObserveRideSettingsUseCase(FakeSettingsRepository()),
            ShareCardImageUseCase(files, FakeClock()),
            SaveShareCardUseCase(files, FakeClock()),
            ObserveMapTilesUseCase(
                FakeNetworkStatusSource(NetworkStatus(isConnected = isOnline, isUnmetered = isOnline)),
                FakeSettingsRepository(),
                FakeOfflineMapRepository(),
            ),
            ObserveShareStylesUseCase(styles),
            SaveShareStyleUseCase(styles),
            DeleteShareStyleUseCase(styles),
        ),
        { uri, _ ->
            if (uri == SLOW) slowPhoto.await()
            if (uri == BROKEN) null else FakeImage
        },
        dispatchers,
    )

    private val ShareCardViewModel.state: ShareCardUiState get() = uiState.value

    private fun ShareCardViewModel.recolor(colors: ShareColors) =
        onEvent(ShareCardUiEvent.Edit { copy(colors = colors) })

    @Test
    fun `privacy is on by default and hides the ends of the line and the map`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }

        assertEquals(301, viewModel.state.lineOf(viewModel.state.style).line.points.size)
        assertEquals(301, viewModel.state.lineOf(viewModel.state.style).trail.size)

        viewModel.onEvent(ShareCardUiEvent.Edit { copy(isEndsHidden = false) })
        assertEquals(401, viewModel.state.lineOf(viewModel.state.style).line.points.size)
    }

    @Test
    fun `only designs with data are offered`() {
        val all = viewModel().state.available
        assertEquals(ShareDesign.entries.filter { ShareNeed.RECORD !in it.needs }, all)

        val offline = viewModel(isOnline = false).state
        assertTrue(offline.available.none { it.category == ShareCategory.MAP })

        ride(points = 401, hasPosition = false, hasAltitude = false)
        val indoor = viewModel().state.available
        assertTrue(indoor.none { ShareNeed.ROUTE in it.needs || ShareNeed.ELEVATION in it.needs })
        assertTrue(ShareDesign.SPLIT_BOARD in indoor)

        ride(points = 151)
        assertTrue(viewModel().state.available.none { ShareNeed.SPLITS in it.needs })
    }

    @Test
    fun `the category filters the gallery and the pile`() {
        val viewModel = viewModel()
        viewModel.onEvent(ShareCardUiEvent.SetCategory(ShareCategory.GLASS))
        val glass = viewModel.state.designs
        assertEquals(4, glass.size)

        viewModel.onEvent(ShareCardUiEvent.Open(glass.last()))
        assertEquals(glass.take(2), viewModel.state.following(glass.last(), 2))
        viewModel.onEvent(ShareCardUiEvent.NextDesign)
        assertEquals(glass.first(), viewModel.state.design)
        viewModel.onEvent(ShareCardUiEvent.PreviousDesign)
        assertEquals(glass.last(), viewModel.state.design)
    }

    @Test
    fun `every design keeps its own edits and undo steps`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        viewModel.recolor(ShareColors.MAROON)
        viewModel.recolor(ShareColors.STEEL)

        viewModel.onEvent(ShareCardUiEvent.NextDesign)
        assertNull(viewModel.state.style.colors)
        assertFalse(viewModel.state.canUndo)

        viewModel.onEvent(ShareCardUiEvent.PreviousDesign)
        assertEquals(ShareColors.STEEL, viewModel.state.style.colors)
        viewModel.onEvent(ShareCardUiEvent.Undo)
        assertEquals(ShareColors.MAROON, viewModel.state.style.colors)
        viewModel.onEvent(ShareCardUiEvent.Redo)
        assertEquals(ShareColors.STEEL, viewModel.state.style.colors)
        assertFalse(viewModel.state.canRedo)
    }

    @Test
    fun `a design opened later takes over format, title and privacy`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        viewModel.onEvent(
            ShareCardUiEvent.Edit { copy(format = ShareFormat.SQUARE, title = "Lunas!", isEndsHidden = false) },
        )

        viewModel.onEvent(ShareCardUiEvent.NextDesign)

        assertEquals(ShareFormat.SQUARE, viewModel.state.style.format)
        assertEquals("Lunas!", viewModel.state.style.title)
        assertFalse(viewModel.state.style.isEndsHidden)
        assertFalse(viewModel.state.canUndo)
    }

    @Test
    fun `one drag is one step and reset can be undone`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        repeat(5) { i ->
            viewModel.onEvent(
                ShareCardUiEvent.Edit("move") {
                    withPlacement(ShareElement.ROUTE, ElementPlacement(dx = i + 1f))
                },
            )
        }
        viewModel.onEvent(ShareCardUiEvent.EndGesture)
        viewModel.onEvent(ShareCardUiEvent.Reset)
        assertTrue(viewModel.state.style.placements.isEmpty())

        viewModel.onEvent(ShareCardUiEvent.Undo)
        assertEquals(5f, viewModel.state.style.placements[ShareElement.ROUTE]?.dx)
        viewModel.onEvent(ShareCardUiEvent.Undo)
        assertTrue(viewModel.state.style.placements.isEmpty())
        assertFalse(viewModel.state.canUndo)
    }

    @Test
    fun `a photo is blended into a card but not into a sticker, a broken one is refused`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        viewModel.onEvent(ShareCardUiEvent.PhotoPicked(BROKEN))
        assertEquals(ShareMessage.PHOTO_FAILED, viewModel.state.message)
        assertNull(viewModel.state.style.photo)
        assertFalse(viewModel.state.canUndo)

        viewModel.onEvent(ShareCardUiEvent.PhotoPicked("photo"))
        assertEquals(70, viewModel.state.style.photo?.blendPercent)
        assertEquals(FakeImage, viewModel.state.photo)
        assertNull(viewModel.state.message)

        viewModel.onEvent(ShareCardUiEvent.Open(ShareDesign.LABELS))
        assertEquals("photo", viewModel.state.style.photo?.uri)
        assertEquals(0, viewModel.state.style.photo?.blendPercent)
    }

    @Test
    fun `undo brings back the photo before`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.LABELS)) }
        viewModel.onEvent(ShareCardUiEvent.PhotoPicked("first"))
        viewModel.onEvent(ShareCardUiEvent.PhotoPicked("second"))
        assertEquals("second", viewModel.state.photoUri)

        viewModel.onEvent(ShareCardUiEvent.Undo)

        assertEquals("first", viewModel.state.style.photo?.uri)
        assertEquals("first", viewModel.state.photoUri)
    }

    @Test
    fun `a saved style is used on another design without its positions`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        viewModel.recolor(ShareColors.MAROON)
        viewModel.onEvent(
            ShareCardUiEvent.Edit { withPlacement(ShareElement.LOGO, ElementPlacement(dx = 9f)) },
        )
        viewModel.onEvent(ShareCardUiEvent.SaveStyle("  "))
        assertTrue(viewModel.state.savedStyles.isEmpty())
        viewModel.onEvent(ShareCardUiEvent.SaveStyle("Tim marun"))
        val saved = viewModel.state.savedStyles.single()

        viewModel.onEvent(ShareCardUiEvent.Open(ShareDesign.PEAKS))
        viewModel.onEvent(ShareCardUiEvent.UseStyle(saved))
        assertEquals(ShareColors.MAROON, viewModel.state.style.colors)
        assertTrue(viewModel.state.style.placements.isEmpty())
        assertTrue(viewModel.state.canUndo)

        viewModel.onEvent(ShareCardUiEvent.DeleteStyle("Tim marun"))
        assertTrue(viewModel.state.savedStyles.isEmpty())
    }

    @Test
    fun `nothing changes while the card is drawn and a failure is shown`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        viewModel.onEvent(ShareCardUiEvent.Export(ShareAction.Share))
        viewModel.recolor(ShareColors.MAROON)
        assertNull(viewModel.state.style.colors)
        assertEquals(ShareAction.Share, viewModel.state.pending)

        viewModel.onEvent(ShareCardUiEvent.Drawn(null))
        assertEquals(ShareMessage.FAILED, viewModel.state.message)
        assertFalse(viewModel.state.isBusy)
        assertTrue(files.shared.isEmpty())
    }

    @Test
    fun `a full design swaps its last statistic`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        val stats = viewModel.state.stats
        assertFalse(ShareStat.AVG_POWER in stats)

        viewModel.onEvent(
            ShareCardUiEvent.Edit { toggled(ShareStat.AVG_HEART_RATE, ShareDesign.TRACK_LINE, stats) },
        )

        val shown = viewModel.state.style.statsFor(ShareDesign.TRACK_LINE, stats)
        assertEquals(3, shown.size)
        assertTrue(ShareStat.AVG_HEART_RATE in shown)
    }

    @Test
    fun `an export without an open design does not lock the page`() {
        // The system closed the app behind the save screen: the answer comes to a fresh page.
        val viewModel = viewModel()
        viewModel.onEvent(ShareCardUiEvent.Export(ShareAction.Save("content://file")))
        assertFalse(viewModel.state.isBusy)

        viewModel.onEvent(ShareCardUiEvent.Open(ShareDesign.LABELS))
        assertEquals(ShareDesign.LABELS, viewModel.state.design)
    }

    @Test
    fun `the card waits for its photo and a late photo of another design is dropped`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.LABELS)) }
        viewModel.onEvent(ShareCardUiEvent.PhotoPicked(SLOW))
        viewModel.onEvent(ShareCardUiEvent.PhotoPicked("second"))
        slowPhoto = CompletableDeferred()
        viewModel.onEvent(ShareCardUiEvent.Undo)
        assertTrue(viewModel.state.isPhotoLoading)
        viewModel.onEvent(ShareCardUiEvent.Export(ShareAction.Share))
        assertFalse(viewModel.state.isBusy)

        viewModel.onEvent(ShareCardUiEvent.Redo)
        slowPhoto.complete(Unit)

        assertEquals("second", viewModel.state.photoUri)
        assertFalse(viewModel.state.isPhotoLoading)
    }

    @Test
    fun `an unfinished gesture ends when the design is opened again`() {
        val viewModel = viewModel().apply { onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE)) }
        fun type(title: String) = viewModel.onEvent(ShareCardUiEvent.Edit("title") { copy(title = title) })
        type("A")
        viewModel.onEvent(ShareCardUiEvent.BackToGallery)
        viewModel.onEvent(ShareCardUiEvent.Open(ShareDesign.TRACK_LINE))
        type("B")

        viewModel.onEvent(ShareCardUiEvent.Undo)

        assertEquals("A", viewModel.state.style.title)
    }

    @Test
    fun `a ride without altitude shows no climbing`() {
        ride(points = 401, hasPosition = false, hasAltitude = false)
        assertFalse(ShareStat.ASCENT in viewModel().state.stats)
        ride(points = 401)
        assertTrue(ShareStat.ASCENT in viewModel().state.stats)
    }

    /** Pixels are never read in these tests. */
    private object FakeImage : ImageBitmap {
        override val width = 1
        override val height = 1
        override val colorSpace = ColorSpaces.Srgb
        override val hasAlpha = false
        override val config = androidx.compose.ui.graphics.ImageBitmapConfig.Argb8888

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = Unit

        override fun prepareToDraw() = Unit
    }

    private companion object {
        const val BROKEN = "broken"
        const val SLOW = "slow"
    }
}
