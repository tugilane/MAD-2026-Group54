package ee.ut.cs.mad.strideset.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import ee.ut.cs.mad.strideset.data.model.UnitSettings
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.data.model.WorkoutExercise
import ee.ut.cs.mad.strideset.data.model.WorkoutSet
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test

/** Finishing a workout must always leave the workout screen, never an endless loading spinner. */
class FinishWorkoutTest {
    @get:Rule
    val compose = createComposeRule()

    private val workout = Workout(
        id = 1,
        name = "Push day",
        startedAt = Instant.now().minusSeconds(600),
        exercises = listOf(
            WorkoutExercise(
                id = 1,
                exercise = Exercise(id = 1, name = "Bench press", type = ExerciseType.BARBELL),
                sets = listOf(WorkoutSet(id = 1, reps = 8, weightKg = 60.0, isCompleted = true)),
            ),
        ),
    )
    private val finishedWorkout = workout.copy(finishedAt = Instant.now())
    private val activeWorkout = MutableStateFlow<Workout?>(workout)

    /** Lets a test hold the finished workout back until the workout screen is gone. */
    private val finishedWorkoutLoaded = CompletableDeferred<Unit>()

    @Test
    fun summaryOpensWhenTheWorkoutScreenDisappearsBeforeFinishingIsDone() {
        compose.setContent { App() }
        finishWorkout()
        // The active workout is gone, but the finished one is not loaded yet.
        compose.waitUntil { compose.onAllNodesWithText("Finish workout").fetchSemanticsNodes().isEmpty() }

        finishedWorkoutLoaded.complete(Unit)

        compose.waitUntil { compose.onAllNodesWithText("Workout complete").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun recreatingTheScreenOnTheSummaryShowsTheSummaryAgain() {
        recreateOnSummary(loadWorkout = { id -> finishedWorkout.takeIf { it.id == id } })

        compose.onNodeWithText("Workout complete").assertIsDisplayed()
    }

    @Test
    fun recreatingTheScreenReturnsHomeWhenTheWorkoutCannotBeLoaded() {
        recreateOnSummary(loadWorkout = { null })

        compose.onNodeWithText("Start workout").assertIsDisplayed()
    }

    private fun recreateOnSummary(loadWorkout: suspend (Long) -> Workout?) {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { App(loadWorkout) }
        finishedWorkoutLoaded.complete(Unit)
        finishWorkout()
        compose.waitUntil { compose.onAllNodesWithText("Workout complete").fetchSemanticsNodes().isNotEmpty() }

        restoration.emulateSavedInstanceStateRestore()
    }

    private fun finishWorkout() {
        compose.onNodeWithText("Resume workout").performClick()
        compose.onNodeWithText("Finish workout").performScrollTo().performClick()
    }

    @Composable
    private fun App(loadWorkout: suspend (Long) -> Workout? = { null }) {
        StrideSetTheme {
            StrideSetApp(
                settings = UnitSettings(),
                savedPlans = emptyFlow(),
                activeWorkoutFlow = activeWorkout,
                onStartWorkout = { true },
                onDiscardWorkout = { true },
                onUpdateWorkoutSet = {},
                onAddWorkoutExercise = { _, _ -> true },
                onAddWorkoutSet = {},
                onFinishWorkout = {
                    activeWorkout.value = null
                    finishedWorkoutLoaded.await()
                    finishedWorkout
                },
                loadWorkout = loadWorkout,
                onDistanceUnitSelected = {},
                onWeightUnitSelected = {},
            )
        }
    }
}
