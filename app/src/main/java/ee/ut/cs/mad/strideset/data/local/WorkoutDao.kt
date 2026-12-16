package ee.ut.cs.mad.strideset.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import kotlinx.coroutines.flow.Flow

enum class WorkoutFinishResult { FINISHED, NO_COMPLETED_SETS, INVALID_COMPLETED_SETS }

@Dao
interface WorkoutDao {
    // ---- Reading ----

    /** The workout with no finish time yet, or null. */
    @Transaction
    @Query("SELECT * FROM workouts WHERE finishedAt IS NULL LIMIT 1")
    fun observeActive(): Flow<WorkoutWithExercises?>

    @Query("SELECT id FROM workouts WHERE finishedAt IS NULL LIMIT 1")
    suspend fun getActiveId(): Long?

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun countExercises(workoutId: Long): Int

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observeById(id: Long): Flow<WorkoutWithExercises?>

    /** Finished workouts that started at or after fromMillis and before toMillis, oldest first. */
    @Transaction
    @Query(
        """
        SELECT * FROM workouts
        WHERE finishedAt IS NOT NULL AND startedAt >= :fromMillis AND startedAt < :toMillis
        ORDER BY startedAt
        """
    )
    fun observeFinishedBetween(fromMillis: Long, toMillis: Long): Flow<List<WorkoutWithExercises>>

    /** This exercise in the most recent finished workout where at least one of its sets was completed. */
    @Transaction
    @Query(
        """
        SELECT workout_exercises.* FROM workout_exercises
        JOIN workouts ON workouts.id = workout_exercises.workoutId
        WHERE workout_exercises.exerciseId = :exerciseId
          AND workouts.finishedAt IS NOT NULL
          AND EXISTS (
              SELECT 1 FROM workout_sets
              WHERE workout_sets.workoutExerciseId = workout_exercises.id AND workout_sets.isCompleted = 1
          )
        ORDER BY workouts.startedAt DESC
        LIMIT 1
        """
    )
    suspend fun getLastFinishedEntry(exerciseId: Long): WorkoutExerciseWithSets?

    @Query("SELECT startedAt FROM workouts WHERE id = :id")
    suspend fun getStartedAt(id: Long): Long?

    @Query(
        """
        SELECT COUNT(*) FROM workout_sets
        JOIN workout_exercises ON workout_exercises.id = workout_sets.workoutExerciseId
        WHERE workout_exercises.workoutId = :workoutId AND workout_sets.isCompleted = 1
        """
    )
    suspend fun countCompletedSets(workoutId: Long): Int

    @Query(
        """
        SELECT COUNT(*) FROM workout_sets
        JOIN workout_exercises ON workout_exercises.id = workout_sets.workoutExerciseId
        JOIN exercises ON exercises.id = workout_exercises.exerciseId
        WHERE workout_exercises.workoutId = :workoutId
          AND workout_sets.isCompleted = 1
          AND (workout_sets.reps <= 0 OR
              (exercises.type != 'BODYWEIGHT' AND
                  (workout_sets.weightKg <= 0 OR NOT (workout_sets.weightKg < 1e999))))
        """
    )
    suspend fun countInvalidCompletedSets(workoutId: Long): Int

    @Query(
        """
        SELECT exercises.type FROM workout_sets
        JOIN workout_exercises ON workout_exercises.id = workout_sets.workoutExerciseId
        JOIN exercises ON exercises.id = workout_exercises.exerciseId
        WHERE workout_sets.id = :setId
        LIMIT 1
        """
    )
    suspend fun getExerciseTypeForSet(setId: Long): ExerciseType?

    // Next free position: 0 when empty, otherwise the highest + 1.
    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun nextExercisePosition(workoutId: Long): Int

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun nextSetPosition(workoutExerciseId: Long): Int

    // ---- Writing ----

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert
    suspend fun insertExercise(exercise: WorkoutExerciseEntity): Long

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Query(
        """
        UPDATE workout_sets
        SET reps = :reps, weightKg = :weightKg, isCompleted = :isCompleted
        WHERE id = :id AND EXISTS (
            SELECT 1 FROM workout_exercises
            JOIN workouts ON workouts.id = workout_exercises.workoutId
            WHERE workout_exercises.id = workout_sets.workoutExerciseId
              AND workouts.finishedAt IS NULL
        )
        """
    )
    suspend fun updateSetIfWorkoutActive(id: Long, reps: Int, weightKg: Double, isCompleted: Boolean): Int

    @Query("UPDATE workouts SET finishedAt = :finishedAt WHERE id = :id")
    suspend fun setFinishedAt(id: Long, finishedAt: Long)

    /**
     * Copies the weights of the workout's completed sets to the same sets of its plan, so the plan's next
     * workout starts with them. Sets that were not completed or have no weight leave the plan as it is.
     * Matching exerciseId too skips an exercise that was moved or replaced in the plan during the workout.
     */
    @Query(
        """
        UPDATE plan_sets
        SET weightKg = COALESCE(
            (
                SELECT workout_sets.weightKg FROM workout_sets
                JOIN workout_exercises ON workout_exercises.id = workout_sets.workoutExerciseId
                JOIN workouts ON workouts.id = workout_exercises.workoutId
                JOIN plan_exercises ON plan_exercises.planId = workouts.planId
                    AND plan_exercises.position = workout_exercises.position
                    AND plan_exercises.exerciseId = workout_exercises.exerciseId
                WHERE workouts.id = :workoutId
                  AND plan_exercises.planId = plan_sets.planId
                  AND plan_exercises.position = plan_sets.exercisePosition
                  AND workout_sets.position = plan_sets.setIndex
                  AND workout_sets.isCompleted = 1
                  AND workout_sets.weightKg > 0
                LIMIT 1
            ),
            weightKg
        )
        WHERE planId = (SELECT workouts.planId FROM workouts WHERE workouts.id = :workoutId)
        """
    )
    suspend fun copyCompletedWeightsToPlan(workoutId: Long)

    @Transaction
    suspend fun finishWorkoutIfValid(workoutId: Long, finishedAt: Long): WorkoutFinishResult {
        if (countInvalidCompletedSets(workoutId) > 0) return WorkoutFinishResult.INVALID_COMPLETED_SETS
        if (countCompletedSets(workoutId) == 0) return WorkoutFinishResult.NO_COMPLETED_SETS
        setFinishedAt(workoutId, finishedAt)
        copyCompletedWeightsToPlan(workoutId)
        return WorkoutFinishResult.FINISHED
    }

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteExercise(id: Long)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    // ---- Several steps in one transaction ----

    /**
     * Inserts a new workout and, when started from a plan, its exercises and sets.
     * @throws IllegalStateException if another workout is already in progress (nothing is saved)
     */
    @Transaction
    suspend fun startWorkout(
        workout: WorkoutEntity,
        exercises: List<StartingExercise>,
        replaceEmptyWorkoutId: Long? = null,
    ): Long {
        if (replaceEmptyWorkoutId == null) {
            check(getActiveId() == null) { "Another workout is already in progress" }
        } else {
            check(getActiveId() == replaceEmptyWorkoutId && countExercises(replaceEmptyWorkoutId) == 0) {
                "The active workout is no longer empty"
            }
            deleteWorkout(replaceEmptyWorkoutId)
        }
        val workoutId = insertWorkout(workout)
        exercises.forEachIndexed { position, item ->
            val workoutExerciseId = insertExercise(
                WorkoutExerciseEntity(workoutId = workoutId, position = position, exerciseId = item.exerciseId)
            )
            insertSets(item.sets.map { it.copy(workoutExerciseId = workoutExerciseId) })
        }
        return workoutId
    }

    /** Adds an exercise after the existing ones and returns its id. */
    @Transaction
    suspend fun addExercise(workoutId: Long, exerciseId: Long): Long = insertExercise(
        WorkoutExerciseEntity(workoutId = workoutId, position = nextExercisePosition(workoutId), exerciseId = exerciseId)
    )

    /** Adds a not-yet-completed set after the existing ones and returns its id. */
    @Transaction
    suspend fun addSet(workoutExerciseId: Long, reps: Int, weightKg: Double): Long = insertSet(
        WorkoutSetEntity(
            workoutExerciseId = workoutExerciseId,
            position = nextSetPosition(workoutExerciseId),
            reps = reps,
            weightKg = weightKg,
        )
    )
}
