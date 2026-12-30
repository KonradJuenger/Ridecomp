package com.ridecomp.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ridecomp.data.db.DbNames
import com.ridecomp.data.db.entity.TrainingGoalEntity
import kotlinx.coroutines.flow.Flow

/** One active goal per profile (`training_goals`, T16.1/T16.2); unique index on `activity_profile_id`. */
@Dao
interface TrainingGoalDao {
    /** The profile's own goal, else the one set last (T10.17). */
    @Query(
        "SELECT * FROM ${DbNames.TABLE_TRAINING_GOALS} " +
            "ORDER BY activity_profile_id = :activityProfileId DESC, updated_at DESC LIMIT 1",
    )
    fun observe(activityProfileId: Long): Flow<TrainingGoalEntity?>

    /** One statement, so two writers at the same time cannot both add a row for the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(goal: TrainingGoalEntity)
}
