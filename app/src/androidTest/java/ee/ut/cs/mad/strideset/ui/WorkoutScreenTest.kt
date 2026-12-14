package ee.ut.cs.mad.strideset.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CompletableDeferred
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.model.ExercisePerformance
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.data.model.WorkoutExercise
import ee.ut.cs.mad.strideset.data.model.WorkoutSet
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WorkoutScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyWorkoutShowsZeroCountAndBlocksFinishUntilASetIsCompleted() {
        var finished = false
        val startedAt = Instant.parse("2026-01-01T00:00:00Z")
        val workout = Workout(name = "Workout", startedAt = startedAt)

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workout,
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = { finished = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                    initialNow = startedAt.plusSeconds(3_661),
                )
            }
        }

        compose.onNodeWithText("0 exercises").assertIsDisplayed()
        compose.onNodeWithText("Empty workout").assertIsDisplayed()
        compose.onNodeWithText("01:01:01").assertIsDisplayed()
        compose.onNodeWithText("Finish workout").performClick()
        compose.onNodeWithText("Complete at least one valid set before finishing.").assertIsDisplayed()
        assertFalse(finished)
    }

    @Test
    fun populatedWorkoutShowsExerciseRowsAndSetToggleReportsUpdatedSet() {
        var changedSet: WorkoutSet? = null

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { changedSet = it },
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithText("1 exercise").assertIsDisplayed()
        compose.onNodeWithText("Back squat").assertIsDisplayed()
        compose.onNodeWithText("Barbell").assertIsDisplayed()
        compose.onNodeWithContentDescription("Repetitions for set 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Weight for set 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark set 1 complete").performClick()

        assertTrue(changedSet?.isCompleted == true)
    }

    @Test
    fun zeroRepSetCannotBeCompletedAndShowsFeedback() {
        var changedSet: WorkoutSet? = null

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(reps = 0),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { changedSet = it },
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Mark set 1 complete").performClick()

        compose.onNodeWithText("Enter at least one rep before completing this set.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark set 1 complete").assertIsOff()
        assertTrue(changedSet == null)
    }

    @Test
    fun weightedSetWithZeroWeightCannotBeCompletedAndShowsFeedback() {
        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(weightKg = 0.0),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Mark set 1 complete").performClick()

        compose.onNodeWithText("Enter a weight greater than zero for this exercise.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark set 1 complete").assertIsOff()
    }

    @Test
    fun editingCompletedSetToZeroRepsUnchecksItAndShowsFeedback() {
        val workoutState = mutableStateOf(workoutWithExercise(completed = true))

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutState.value,
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { updated ->
                        val workout = workoutState.value
                        workoutState.value = workout.copy(
                            exercises = workout.exercises.map { exercise ->
                                exercise.copy(sets = exercise.sets.map { if (it.id == updated.id) updated else it })
                            },
                        )
                    },
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNode(hasSetTextAction() and hasText("8")).performTextReplacement("0")

        compose.onNodeWithText("Enter at least one rep before completing this set.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark set 1 complete").assertIsOff()
    }

    @Test
    fun rapidRepsAndWeightEditsCannotFinishWithStaleCompletedValues() {
        val workoutState = mutableStateOf(workoutWithExercise(completed = true))
        val saveStarted = CompletableDeferred<Unit>()
        val allowSave = CompletableDeferred<Unit>()
        var finishCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutState.value,
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { updated ->
                        if (saveStarted.complete(Unit)) allowSave.await()
                        val currentWorkout = workoutState.value
                        workoutState.value = currentWorkout.copy(
                            exercises = currentWorkout.exercises.map { exercise ->
                                exercise.copy(sets = exercise.sets.map { if (it.id == updated.id) updated else it })
                            },
                        )
                    },
                    onFinishWorkout = { finishCalled = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNode(hasSetTextAction() and hasText("8")).performTextReplacement("0")
        compose.onNode(hasSetTextAction() and hasText("80")).performTextReplacement("0")
        compose.onNodeWithContentDescription("Mark set 1 complete").performClick()

        compose.onNodeWithContentDescription("Mark set 1 complete").assertIsOff()
        compose.onNodeWithText("Enter at least one rep before completing this set.").assertIsDisplayed()
        compose.onNodeWithText("Finish workout").performClick()
        compose.onNodeWithText("Complete at least one valid set before finishing.").assertIsDisplayed()
        assertFalse(finishCalled)

        allowSave.complete(Unit)
        compose.waitUntil(timeoutMillis = 5_000) {
            workoutState.value.exercises.single().sets.single().reps == 0 &&
                workoutState.value.exercises.single().sets.single().weightKg == 0.0 &&
                !workoutState.value.exercises.single().sets.single().isCompleted
        }
    }

    @Test
    fun finishWaitsForSetEditsToSaveBeforeCallingFinish() {
        val workoutState = mutableStateOf(workoutWithExercise(completed = true))
        val saveStarted = CompletableDeferred<Unit>()
        val allowSave = CompletableDeferred<Unit>()
        var finishCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutState.value,
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { updated ->
                        if (saveStarted.complete(Unit)) allowSave.await()
                        val currentWorkout = workoutState.value
                        workoutState.value = currentWorkout.copy(
                            exercises = currentWorkout.exercises.map { exercise ->
                                exercise.copy(sets = exercise.sets.map { if (it.id == updated.id) updated else it })
                            },
                        )
                    },
                    onFinishWorkout = { finishCalled = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNode(hasSetTextAction() and hasText("8")).performTextReplacement("9")
        compose.onNode(hasSetTextAction() and hasText("80")).performTextReplacement("82.5")
        compose.waitUntil(timeoutMillis = 5_000) { saveStarted.isCompleted }
        compose.onNodeWithText("Finish workout").performClick()
        assertFalse(finishCalled)

        allowSave.complete(Unit)
        compose.waitUntil(timeoutMillis = 5_000) { finishCalled }
        assertEquals(9, workoutState.value.exercises.single().sets.single().reps)
        assertEquals(82.5, workoutState.value.exercises.single().sets.single().weightKg, 0.0)
    }

    @Test
    fun bodyweightSetWithZeroWeightCanBeCompleted() {
        var changedSet: WorkoutSet? = null
        val workout = workoutWithExercise(
            exerciseType = ExerciseType.BODYWEIGHT,
            reps = 8,
            weightKg = 0.0,
        )

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workout,
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { changedSet = it },
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Mark set 1 complete").performClick()

        assertTrue(changedSet?.isCompleted == true)
        assertTrue(changedSet?.weightKg == 0.0)
    }

    @Test
    fun persistedInvalidSetIsUncheckedBeforeValidWorkoutCanFinish() {
        var finishCalled = false
        val workout = workoutWithInvalidAndValidCompletedSets()

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workout,
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = { finishCalled = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Mark set 1 complete").assertIsOff()
        compose.onNodeWithText("Enter a weight greater than zero for this exercise.").assertIsDisplayed()
        compose.onNodeWithText("Finish workout").performClick()
        compose.waitUntil(timeoutMillis = 5_000) { finishCalled }
        assertTrue(finishCalled)
    }

    @Test
    fun addExerciseAndFinishActionsAreReported() {
        var addedExercise: Exercise? = null
        var finishCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(completed = true),
                    exercises = listOf(Exercise(id = 1, name = "Back squat", type = ExerciseType.BARBELL)),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = { addedExercise = it },
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = { finishCalled = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithText("+ Add exercise").performClick()
        compose.onAllNodesWithText("Back squat").get(1).performClick()
        compose.onAllNodesWithText("Apply").get(1).performClick()
        compose.onNodeWithText("Finish workout").performClick()

        assertTrue(addedExercise?.id == 1L)
        assertTrue(finishCalled)
    }

    @Test
    fun discardRequiresConfirmation() {
        var discardCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = Workout(name = "Workout", startedAt = Instant.now()),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = {},
                    onDiscardWorkout = { discardCalled = true },
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithText("Discard", useUnmergedTree = true).performClick()
        compose.onNodeWithText("This workout and its sets will be deleted.").assertIsDisplayed()
        assertFalse(discardCalled)
        compose.onAllNodesWithText("Discard", useUnmergedTree = true).get(1).performClick()

        assertTrue(discardCalled)
    }

    @Test
    fun backShowsFinishDiscardAndContinueChoices() {
        var minimized = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = { minimized = true },
                )
            }
        }

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Leave this workout?").assertIsDisplayed()
        compose.onNodeWithText("Finish and save").assertIsDisplayed()
        compose.onNodeWithText("Keep workout running in background").assertIsDisplayed()
        compose.onAllNodesWithText("Discard").get(1).assertIsDisplayed()
        compose.onNodeWithText("Continue workout").performClick()
        compose.onNodeWithText("Leave this workout?").assertDoesNotExist()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Keep workout running in background").performClick()
        assertTrue(minimized)
        compose.onNodeWithText("Leave this workout?").assertDoesNotExist()
    }

    @Test
    fun backFinishWithNoCompletedSetsShowsWhyAndKeepsConfirmationOpen() {
        var finishCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = { finishCalled = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Finish and save").performClick()
        compose.onAllNodesWithText("Complete at least one valid set before finishing.").get(0).assertIsDisplayed()
        compose.onNodeWithText("Leave this workout?").assertIsDisplayed()
        assertFalse(finishCalled)
    }

    @Test
    fun backFinishWithCompletedSetCallsFinishCallback() {
        var finishCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(completed = true),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = { finishCalled = true },
                    onDiscardWorkout = {},
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Finish and save").performClick()

        assertTrue(finishCalled)
        compose.onNodeWithText("Leave this workout?").assertDoesNotExist()
    }

    @Test
    fun backDiscardRequiresConfirmation() {
        var discardCalled = false

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(),
                    weightUnit = WeightUnit.KILOGRAMS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = {},
                    onFinishWorkout = {},
                    onDiscardWorkout = { discardCalled = true },
                    onMinimize = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onAllNodesWithText("Discard").get(1).performClick()

        compose.onNodeWithText("Discard workout?").assertIsDisplayed()
        assertFalse(discardCalled)
        compose.onAllNodesWithText("Discard").get(1).performClick()

        assertTrue(discardCalled)
        compose.onNodeWithText("Leave this workout?").assertDoesNotExist()
    }

    private fun workoutWithExercise(
        completed: Boolean = false,
        reps: Int = 8,
        weightKg: Double = 80.0,
        exerciseType: ExerciseType = ExerciseType.BARBELL,
    ) = Workout(
        name = "Leg day",
        startedAt = Instant.now(),
        exercises = listOf(
            WorkoutExercise(
                id = 1,
                exercise = Exercise(id = 1, name = "Back squat", type = exerciseType),
                sets = listOf(WorkoutSet(id = 1, reps = reps, weightKg = weightKg, isCompleted = completed)),
            ),
        ),
    )

    private fun workoutWithInvalidAndValidCompletedSets() = Workout(
        name = "Leg day",
        startedAt = Instant.now(),
        exercises = listOf(
            WorkoutExercise(
                id = 1,
                exercise = Exercise(id = 1, name = "Back squat", type = ExerciseType.BARBELL),
                sets = listOf(WorkoutSet(id = 1, reps = 8, weightKg = 0.0, isCompleted = true)),
            ),
            WorkoutExercise(
                id = 2,
                exercise = Exercise(id = 2, name = "Bench press", type = ExerciseType.BARBELL),
                sets = listOf(WorkoutSet(id = 2, reps = 8, weightKg = 50.0, isCompleted = true)),
            ),
        ),
    )


    @Test
    fun poundsShowConvertedWeightsAndSaveTypedPoundsAsKilograms() {
        var changedSet: WorkoutSet? = null
        val lastTime = ExercisePerformance(
            exerciseId = 1,
            performedAt = Instant.parse("2026-01-01T00:00:00Z"),
            sets = listOf(WorkoutSet(id = 9, reps = 8, weightKg = 20.0, isCompleted = true)),
        )

        compose.setContent {
            StrideSetTheme {
                WorkoutScreen(
                    workout = workoutWithExercise(weightKg = 20.0),
                    weightUnit = WeightUnit.POUNDS,
                    onAddExercise = {},
                    onAddSet = {},
                    onSetChanged = { changedSet = it },
                    onFinishWorkout = {},
                    onDiscardWorkout = {},
                    onMinimize = {},
                    lastPerformance = mapOf(1L to lastTime),
                )
            }
        }

        // The stored 20 kg is shown in pounds, also in the "Last" hint.
        compose.onNodeWithText("44.09").assertIsDisplayed()
        compose.onNodeWithText("Last: 8 × 44.09 lb").assertIsDisplayed()
        // The label next to the field follows the setting.
        compose.onNodeWithText("lb").assertIsDisplayed()
        compose.onAllNodesWithText("kg").assertCountEquals(0)

        // What the user types in pounds is saved in kilograms.
        compose.onNodeWithText("44.09").performTextReplacement("100")
        assertEquals(45.359237, changedSet!!.weightKg, 0.000001)

        // Third decimal is ignored, the field keeps its last valid value.
        compose.onNodeWithText("100").performTextReplacement("100.123")
        compose.onNodeWithText("100").assertIsDisplayed()
        compose.onAllNodesWithText("100.123").assertCountEquals(0)
    }
}
