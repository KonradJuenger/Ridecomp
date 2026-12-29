package com.ridecomp.feature.settings

import com.ridecomp.core.engine.map.MapPackError
import com.ridecomp.core.engine.map.NetworkStatus
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea
import com.ridecomp.core.source.WorldCity
import com.ridecomp.core.source.WorldMapSize
import com.ridecomp.core.source.WorldMapSource
import com.ridecomp.core.testing.FakeElevationPackRepository
import com.ridecomp.core.testing.FakeLocationSource
import com.ridecomp.core.testing.FakeNetworkStatusSource
import com.ridecomp.core.testing.FakeOfflineMapRepository
import com.ridecomp.core.testing.FakePlacePackRepository
import com.ridecomp.core.testing.FakeRideController
import com.ridecomp.core.testing.FakeSettingsRepository
import com.ridecomp.core.usecase.FindPositionUseCase
import com.ridecomp.core.usecase.MapLimitCheck
import com.ridecomp.core.usecase.ObserveMapTilesUseCase
import com.ridecomp.feature.settings.viewmodel.WorldMapsViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class WorldMapsViewModelTest {
    private val network = FakeNetworkStatusSource()
    private val rides = FakeRideController()
    private var requested: WorldArea? = null
    private val source = object : WorldMapSource {
        override suspend fun search(query: String) = emptyList<WorldCity>()

        override suspend fun download(
            area: WorldArea,
            room: Long,
            confirm: suspend (WorldMapSize) -> Unit,
            progress: (Long, Long) -> Unit,
        ): MapPackError? {
            confirm(WorldMapSize(20, 4))
            requested = area
            progress(12, 24)
            awaitCancellation()
        }
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun model() = WorldMapsViewModel(
        source,
        FindPositionUseCase(FakeLocationSource()),
        MapLimitCheck(
            FakeOfflineMapRepository(),
            FakeElevationPackRepository(),
            FakePlacePackRepository(),
            FakeSettingsRepository(),
        ),
        network,
        rides,
        ObserveMapTilesUseCase(network, FakeSettingsRepository(), FakeOfflineMapRepository()),
    ).apply {
        query("52.52, 13.41")
        assertNull(ui.value.area)
        select(ui.value.results.single())
    }

    @Test
    fun `requests Berlin only on explicit download and stops during a ride`() {
        val model = model()
        model.width(40)
        assertNull(requested)
        model.download(false)
        assertTrue(model.ui.value.isDownloading)
        assertEquals(WorldMapSize(20, 4), model.ui.value.review)
        assertEquals(24L, model.ui.value.total)
        assertNull(requested)
        model.confirmDownload()
        assertEquals(40, requested?.widthKm)
        assertEquals(13.41, requested?.center?.lonDeg)
        assertEquals(12L, model.ui.value.done)
        rides.activityId.value = 2L
        assertEquals(MapPackError.RIDING, model.ui.value.error)
        assertFalse(model.ui.value.isDownloading)
        assertEquals(0, network.activeCollectors)
    }

    @Test
    fun `preview and download use the same adjusted square and cancel discards the plan`() {
        val model = model()
        model.width(200)
        assertEquals(200, model.ui.value.area?.widthKm)
        model.download(false)
        model.cancelDownload()
        assertNull(model.ui.value.review)
        assertNull(requested)
        assertEquals(0, network.activeCollectors)
        val moved = WorldArea.at(TrailPoint(52.4, 13.1), 160)
        model.selectArea(moved)
        model.download(false)
        model.width(5)
        model.query("Berlin")
        assertNull(requested)
        model.confirmDownload()
        assertEquals(moved, requested)
        assertEquals(moved, model.ui.value.area)
        model.stop()
    }

    @Test
    fun `mobile data is opt in and leaving the screen stops the transfer`() {
        val model = model()
        network.status.value = NetworkStatus(isConnected = true, isUnmetered = false)
        model.download(false)
        assertNull(requested)
        assertEquals(MapPackError.NEEDS_WIFI, model.ui.value.error)
        model.download(true)
        assertTrue(model.ui.value.isDownloading)
        model.stop()
        assertNull(requested)
        assertFalse(model.ui.value.isDownloading)
        assertEquals(0, network.activeCollectors)
    }
}
