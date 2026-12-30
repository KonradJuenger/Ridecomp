package com.ridecomp.core.usecase

import com.ridecomp.core.engine.efforts.BestEffort
import com.ridecomp.core.engine.efforts.BestEffortKey
import com.ridecomp.core.engine.share.ShareRecord
import com.ridecomp.core.model.Activity
import com.ridecomp.core.model.ActivityKind
import com.ridecomp.core.model.ActivityStatus
import com.ridecomp.core.model.RideSample
import com.ridecomp.core.model.RideTotals
import com.ridecomp.core.repository.RideEffort
import com.ridecomp.core.testing.FakeActivityProfileRepository
import com.ridecomp.core.testing.FakeActivityRepository
import com.ridecomp.core.testing.FakeBestEffortRepository
import com.ridecomp.core.testing.FakeClock
import com.ridecomp.core.testing.FakeProfileRepository
import com.ridecomp.core.testing.FakeSegmentRepository
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** What a share card is made of (T34.2). */
class LoadShareCardUseCaseTest {
    private val activities = FakeActivityRepository()
    private val efforts = FakeBestEffortRepository(activities)

    private fun ride(id: Long, startedAtMs: Long) = activities.put(
        Activity(id, "u$id", "Ride", ActivityStatus.FINISHED, startedAtMs, null, RideTotals(distanceM = 5_000.0), 0),
    )

    private fun TestScope.load(): LoadShareCardUseCase {
        val dispatchers = TestDispatcherProvider(StandardTestDispatcher(testScheduler))
        return LoadShareCardUseCase(
            activities,
            efforts,
            FakeSegmentRepository(activities),
            GetActivityKindUseCase(FakeActivityProfileRepository()),
            GetLoadInputsUseCase(FakeProfileRepository(), FakeClock()),
            ReadRideTrackUseCase(activities, dispatchers),
            dispatchers,
        )
    }

    @Test
    fun `the record compares with earlier rides and splits come in both units`() = runTest {
        ride(1, 1_000)
        ride(2, 2_000)
        listOf(1L to 200.0, 2L to 180.0).forEach { (id, seconds) ->
            val effort = RideEffort(BestEffort(BestEffortKey.FASTEST_1_KM, seconds, 0, 1), isPr = true)
            efforts.replace(id, ActivityKind.ROAD, listOf(effort))
        }
        activities.samples[2] = (0..500).map {
            RideSample(it * 1_000L, -7.0 + it * 1e-4, 110.0, distanceM = it * 10.0)
        }.toMutableList()

        val details = requireNotNull(load()(2)).details

        assertEquals(ShareRecord(BestEffortKey.FASTEST_1_KM, 180.0, 200.0), details.record)
        assertEquals(5, details.splitsKm.size)
        assertEquals(3, details.splitsMi.size)
        assertNull(requireNotNull(load()(1)).details.record)
        assertNull(load()(99))
    }
}
