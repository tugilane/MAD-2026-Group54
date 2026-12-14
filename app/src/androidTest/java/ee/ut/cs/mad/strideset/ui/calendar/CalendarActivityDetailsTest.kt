package ee.ut.cs.mad.strideset.ui.calendar

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ee.ut.cs.mad.strideset.data.model.DistanceUnit
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import ee.ut.cs.mad.strideset.data.model.Run
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.data.model.WorkoutExercise
import ee.ut.cs.mad.strideset.data.model.WorkoutSet
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Checks the popups that open from a Calendar row: a finished workout's sets, a run's distance/time/pace. */
class CalendarActivityDetailsTest {
    @get:Rule
    val compose = createComposeRule()

    private val day = LocalDate.of(2026, 10, 18) // a Sunday

    /** A moment on [day] in the phone's time zone, so the shown day is right wherever the test runs. */
    private fun at(hour: Int, minute: Int): Instant =
        day.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant()

    private fun workout(id: Long, name: String, exercises: List<WorkoutExercise>) = Workout(
        id = id,
        name = name,
        startedAt = at(17, 5),
        finishedAt = at(17, 50),
        exercises = exercises,
    )

    private fun exercise(id: Long, name: String, sets: List<WorkoutSet>) = WorkoutExercise(
        id = id,
        exercise = Exercise(id = id, name = name, type = ExerciseType.BARBELL),
        sets = sets,
    )

    private fun run(id: Long, meters: Double, activeMinutes: Long) = Run(
        id = id,
        startedAt = at(17, 5),
        finishedAt = at(17, 40),
        activeDuration = Duration.ofMinutes(activeMinutes),
        distanceMeters = meters,
    )

    private fun show(
        openedId: Long?,
        openedIsRun: Boolean,
        workouts: List<Workout> = emptyList(),
        runs: List<Run> = emptyList(),
        weightUnit: WeightUnit = WeightUnit.KILOGRAMS,
        distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
        onClose: () -> Unit = {},
    ) {
        compose.setContent {
            StrideSetTheme {
                CalendarActivityDetails(
                    openedId = openedId,
                    openedIsRun = openedIsRun,
                    workouts = workouts,
                    runs = runs,
                    weightUnit = weightUnit,
                    distanceUnit = distanceUnit,
                    onClose = onClose,
                )
            }
        }
    }

    @Test
    fun workoutPopupShowsOnlyCompletedSetsInPounds() {
        val pushDay = workout(
            id = 2,
            name = "Push day",
            exercises = listOf(
                exercise(
                    1, "Back squat", listOf(
                        WorkoutSet(id = 1, reps = 8, weightKg = 80.0, isCompleted = true),
                        WorkoutSet(id = 2, reps = 10, weightKg = 100.0, isCompleted = false),
                    )
                ),
                exercise(2, "Curl", listOf(WorkoutSet(id = 3, reps = 12, weightKg = 10.0, isCompleted = false))),
            ),
        )
        show(openedId = 2, openedIsRun = false, workouts = listOf(pushDay), weightUnit = WeightUnit.POUNDS)

        compose.onNodeWithText("Workout · Sunday, October 18").assertIsDisplayed()
        compose.onNodeWithText("Push day · 17:05").assertIsDisplayed()
        compose.onNodeWithText("8 × 176.37 lb").assertIsDisplayed()
        compose.onAllNodesWithText("10 × 220.46 lb").assertCountEquals(0)
        compose.onAllNodesWithText("Curl").assertCountEquals(0)
    }

    @Test
    fun runPopupShowsDistanceTimeAndPaceInMiles() {
        show(openedId = 3, openedIsRun = true, runs = listOf(run(3, 5000.0, 25)), distanceUnit = DistanceUnit.MILES)

        compose.onNodeWithText("Run · Sunday, October 18").assertIsDisplayed()
        compose.onNodeWithText("17:05").assertIsDisplayed()
        compose.onNodeWithText("3.11").assertIsDisplayed()
        compose.onNodeWithText("mi").assertIsDisplayed()
        compose.onNodeWithText("00:25:00").assertIsDisplayed()
        compose.onNodeWithText("AVG. PACE · MIN/MI").assertIsDisplayed()
        compose.onNodeWithText("8:03").assertIsDisplayed()
    }

    @Test
    fun runDistanceUsesTheNormalDarkTextColour() {
        show(openedId = 3, openedIsRun = true, runs = listOf(run(3, 5000.0, 25)))

        // The darkest pixel of the text is the text colour itself (the rest is smoothed edges and background).
        val pixels = compose.onNodeWithText("5.00").captureToImage().toPixelMap()
        var darkest = 1f
        for (x in 0 until pixels.width) {
            for (y in 0 until pixels.height) {
                val colour = pixels[x, y]
                val brightness = (colour.red + colour.green + colour.blue) / 3f
                if (brightness < darkest) {
                    darkest = brightness
                }
            }
        }
        // onSurface #26262C has brightness ≈ 0.16, the grey onSurfaceVariant #78746F ≈ 0.46.
        assertTrue("darkest text pixel was $darkest, expected the dark onSurface colour", darkest < 0.3f)
    }

    @Test
    fun runWithoutDistanceShowsDashPace() {
        show(openedId = 4, openedIsRun = true, runs = listOf(run(4, 0.0, 10)))

        compose.onNodeWithText("—").assertIsDisplayed()
    }

    @Test
    fun runAndWorkoutWithSameIdOpenTheRightOne() {
        val legs = workout(1, "Legs", emptyList())
        show(openedId = 1, openedIsRun = true, workouts = listOf(legs), runs = listOf(run(1, 5000.0, 25)))

        compose.onNodeWithText("Run · Sunday, October 18").assertIsDisplayed()
        compose.onAllNodesWithText("Workout · Sunday, October 18").assertCountEquals(0)
    }

    @Test
    fun missingActivityShowsNothing() {
        show(openedId = 99, openedIsRun = false, workouts = listOf(workout(1, "Legs", emptyList())))

        compose.onAllNodesWithText("Close").assertCountEquals(0)
    }

    @Test
    fun closeCallsOnClose() {
        var closed = false
        show(openedId = 3, openedIsRun = true, runs = listOf(run(3, 5000.0, 25)), onClose = { closed = true })

        compose.onNodeWithText("Close").performClick()

        assertTrue(closed)
    }

    @Test
    fun longWorkoutScrollsAndCloseStaysVisible() {
        val exercises = mutableListOf<WorkoutExercise>()
        for (number in 1..8) {
            val set = WorkoutSet(id = number.toLong(), reps = 8, weightKg = 50.0, isCompleted = true)
            exercises.add(exercise(number.toLong(), "Exercise $number", listOf(set)))
        }
        show(openedId = 5, openedIsRun = false, workouts = listOf(workout(5, "Full body", exercises)))

        compose.onNodeWithText("Exercise 8").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Close").assertIsDisplayed()
    }
}
