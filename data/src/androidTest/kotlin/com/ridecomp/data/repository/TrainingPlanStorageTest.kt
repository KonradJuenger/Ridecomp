package com.ridecomp.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ridecomp.core.engine.training.DailyPlan
import com.ridecomp.core.engine.training.PlanReason
import com.ridecomp.core.engine.training.TrainingDayType
import com.ridecomp.core.model.TrainingGoal
import com.ridecomp.core.model.TrainingGoalType
import com.ridecomp.data.db.RideCompDatabase
import com.ridecomp.data.db.entity.ActivityProfileEntity
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Home and Training both write the plan when a goal is set: the second write must not crash (T36.9 B1). */
@RunWith(AndroidJUnit4::class)
class TrainingPlanStorageTest {
    private lateinit var db: RideCompDatabase
    private val today = LocalDate.of(2026, 12, 28)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RideCompDatabase::class.java)
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun plans_written_at_the_same_time_leave_one_per_day() = runTest {
        val profileId = profile()
        val repository = DailyPlanRepositoryImpl(db.dailyPlanDao())

        writeTogether { day, writer -> repository.save(plan(profileId, today.plusDays(day), durationS = writer)) }
        repository.save(plan(profileId, today, durationS = 3_600))

        assertEquals(3_600, repository.get(profileId, today)?.targetDurationS)
    }

    @Test
    fun goals_written_at_the_same_time_leave_one_per_profile() = runTest {
        val repository = TrainingGoalRepositoryImpl(db.trainingGoalDao())

        repeat(ROUNDS) {
            val profileId = profile()
            writeTogether { _, writer ->
                repository.set(TrainingGoal(profileId, TrainingGoalType.ENDURANCE, null, updatedAtMs = writer.toLong()))
            }
            repository.set(TrainingGoal(profileId, TrainingGoalType.PERFORMANCE, null, updatedAtMs = 1_000))

            assertEquals(TrainingGoalType.PERFORMANCE, repository.get(profileId)?.goal)
        }
    }

    private suspend fun writeTogether(write: suspend (day: Long, writer: Int) -> Unit) = withContext(Dispatchers.IO) {
        repeat(ROUNDS) { day -> repeat(WRITERS) { writer -> launch { write(day.toLong(), writer) } } }
    }

    private fun plan(profileId: Long, date: LocalDate, durationS: Int) =
        DailyPlan(profileId, date, TrainingDayType.EASY, durationS, PlanReason.entries.first(), generatedAtMs = 0)

    private suspend fun profile(): Long = db.activityProfileDao().insert(
        ActivityProfileEntity(
            name = "Road",
            kind = "road",
            isGpsEnabled = true,
            dataPagesJson = null,
            isAutoPauseEnabled = null,
            autoPauseSpeedMps = null,
            autoPauseDelayS = null,
            idlePromptMin = null,
            drinkIntervalMin = null,
            eatIntervalMin = null,
            reminderByDistanceM = null,
            autoLapM = null,
            screenMode = null,
            surface = "asphalt",
            ridingPosition = "hoods",
            fitSport = 2,
            fitSubSport = 0,
            sortOrder = 0,
        ),
    )

    private companion object {
        const val ROUNDS = 20
        const val WRITERS = 4
    }
}
