package ee.ut.cs.mad.strideset.ui.calendar

import android.database.sqlite.SQLiteException
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ee.ut.cs.mad.strideset.data.model.Run
import ee.ut.cs.mad.strideset.data.model.UnitSettings
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.ui.StrideSetApp
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import org.junit.Rule
import org.junit.Test

/** When the Calendar can't read its activities, it shows an error with Retry instead of an empty day. */
class CalendarLoadErrorTest {
    @get:Rule
    val compose = createComposeRule()

    private val errorText = "Could not load your activities. Your saved data is kept."
    private val emptyDayText = "No activities on this day"

    private val now = Instant.now()
    private val workout = Workout(id = 1, name = "Push day", startedAt = now, finishedAt = now.plusSeconds(600))
    private val run = Run(id = 1, startedAt = now, finishedAt = now.plusSeconds(600), distanceMeters = 5000.0)

    /** While true, reading workouts (or runs) fails like a broken database read. Tests turn it off to "repair" it. */
    private var workoutsFail = false
    private var runsFail = false

    @Test
    fun failedWorkoutReadShowsTheErrorInsteadOfAnEmptyDay() {
        workoutsFail = true

        openCalendar()

        awaitText(errorText)
        compose.onNodeWithText("Retry").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(emptyDayText).assertDoesNotExist()
    }

    @Test
    fun failedRunReadShowsTheError() {
        runsFail = true

        openCalendar()

        awaitText(errorText)
    }

    @Test
    fun retryShowsTheActivitiesOnceReadingWorksAgain() {
        workoutsFail = true
        runsFail = true
        openCalendar()
        awaitText(errorText)
        workoutsFail = false
        runsFail = false

        compose.onNodeWithText("Retry").performScrollTo().performClick()

        awaitText("Push day")
        compose.onNodeWithText("5.00 km", substring = true).assertExists()
        compose.onNodeWithText(errorText).assertDoesNotExist()
    }

    @Test
    fun retryShowsTheErrorAgainWhileReadingStillFails() {
        workoutsFail = true
        openCalendar()
        awaitText(errorText)

        compose.onNodeWithText("Retry").performScrollTo().performClick()

        awaitText(errorText)
        compose.onNodeWithText("Retry").assertExists()
    }

    @Test
    fun anotherMonthLoadsNormallyAfterAnError() {
        workoutsFail = true
        openCalendar()
        awaitText(errorText)
        workoutsFail = false

        compose.onNodeWithContentDescription("Previous month").performScrollTo().performClick()

        awaitText(emptyDayText)
        compose.onNodeWithText(errorText).assertDoesNotExist()
    }

    /** Opens the whole app with fake data and goes to the Calendar tab, which selects today. */
    private fun openCalendar() {
        compose.setContent {
            StrideSetTheme {
                StrideSetApp(
                    settings = UnitSettings(),
                    savedPlans = emptyFlow(),
                    activeWorkoutFlow = emptyFlow(),
                    onStartWorkout = { true },
                    onDiscardWorkout = { true },
                    onUpdateWorkoutSet = {},
                    onAddWorkoutExercise = { _, _ -> true },
                    onAddWorkoutSet = {},
                    onFinishWorkout = { null },
                    onDistanceUnitSelected = {},
                    onWeightUnitSelected = {},
                    finishedWorkouts = { _, _ -> readWorkouts() },
                    finishedRuns = { _, _ -> readRuns() },
                )
            }
        }
        compose.onNodeWithText("Calendar").performClick()
    }

    /** Like the Room query: the read happens, and can fail, only when the screen starts collecting. */
    private fun readWorkouts(): Flow<List<Workout>> = flow {
        if (workoutsFail) throw SQLiteException("Test: workouts can't be read")
        emit(listOf(workout))
    }

    /** The same for runs. */
    private fun readRuns(): Flow<List<Run>> = flow {
        if (runsFail) throw SQLiteException("Test: runs can't be read")
        emit(listOf(run))
    }

    private fun awaitText(text: String) {
        compose.waitUntil { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
