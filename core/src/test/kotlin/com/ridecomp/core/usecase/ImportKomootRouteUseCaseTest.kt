package com.ridecomp.core.usecase

import com.ridecomp.core.engine.route.GpxLimits
import com.ridecomp.core.engine.route.GpxPoint
import com.ridecomp.core.source.KomootError
import com.ridecomp.core.source.KomootTrack
import com.ridecomp.core.testing.FakeClock
import com.ridecomp.core.testing.FakeKomootSource
import com.ridecomp.core.testing.FakeRouteRepository
import com.ridecomp.core.testing.TestDispatcherProvider
import com.ridecomp.core.util.asFailure
import com.ridecomp.core.util.asSuccess
import com.ridecomp.core.util.errorOrNull
import com.ridecomp.core.util.getOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ImportKomootRouteUseCaseTest {
    private val source = FakeKomootSource()
    private val routes = FakeRouteRepository()

    private fun TestScope.importer() = ImportKomootRouteUseCase(
        source,
        routes,
        FakeClock(),
        TestDispatcherProvider(StandardTestDispatcher(testScheduler)),
    )

    @Test
    fun `shared route keeps geometry and ascent but no share token`() = runTest {
        val id = assertNotNull(importer()("https://www.komoot.com/tour/42?share_token=example").getOrNull())
        val route = assertNotNull(routes.observe(id).first())
        assertEquals("Komoot", route.sourceLabel)
        assertEquals("Lake", route.name)
        assertTrue(route.distanceM in 1110.0..1113.0)
        assertEquals(30.0, route.ascentM)
        assertEquals(2, routes.getPoints(id).size)
    }

    @Test
    fun `bad coordinates and oversized tours never reach storage`() = runTest {
        val import = importer()
        val point = GpxPoint(1.0, 1.0, null)
        for (points in listOf(
            listOf(point),
            listOf(point, point.copy(lonDeg = Double.NaN)),
            listOf(point, point.copy(latDeg = -91.0)),
            listOf(point, point.copy(elevationM = 10000.0)),
        )) {
            source.track = KomootTrack("Bad", points).asSuccess()
            assertEquals(KomootError.INVALID_DATA, import(source, 1).errorOrNull())
        }
        source.track = KomootTrack("Big", List(GpxLimits.MAX_POINTS + 1) { point }).asSuccess()
        assertEquals(KomootError.TOO_LARGE, import(source, 1).errorOrNull())
        assertTrue(routes.observeAll().first().isEmpty())
    }

    @Test
    fun `storage and download failures are distinct`() = runTest {
        val import = importer()
        routes.isFailing = true
        assertEquals(KomootError.SAVE, import(source, 1).errorOrNull())
        source.track = KomootError.NETWORK.asFailure()
        assertEquals(KomootError.NETWORK, import(source, 1).errorOrNull())
    }
}
