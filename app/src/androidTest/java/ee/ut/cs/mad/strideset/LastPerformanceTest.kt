package ee.ut.cs.mad.strideset

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import ee.ut.cs.mad.strideset.data.AppContainer
import ee.ut.cs.mad.strideset.data.local.SeedDefaultExercises
import ee.ut.cs.mad.strideset.data.local.StrideSetDatabase
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.repository.RoomExerciseRepository
import ee.ut.cs.mad.strideset.data.repository.RoomWorkoutPlanRepository
import ee.ut.cs.mad.strideset.data.repository.RoomWorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The Workout screen shows "Last: reps × weight" from the previous finished workout. */
class LastPerformanceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = context.applicationContext as StrideSetApplication
    private lateinit var original: AppContainer
    private lateinit var database: StrideSetDatabase
    private lateinit var workouts: RoomWorkoutRepository
    private lateinit var exercises: List<Exercise>

    /** Gives the app a fresh in-memory database, so the test never touches real workouts. */
    @Before
    fun setUp() {
        original = app.container
        database = Room.inMemoryDatabaseBuilder(context, StrideSetDatabase::class.java)
            .addCallback(SeedDefaultExercises)
            .build()
        val exerciseRepository = RoomExerciseRepository(database.exerciseDao())
        val planRepository = RoomWorkoutPlanRepository(database.workoutPlanDao())
        workouts = RoomWorkoutRepository(database.workoutDao(), planRepository)
        exercises = runBlocking { exerciseRepository.observeExercises().first() }
        app.container = object : AppContainer by original {
            override val exerciseRepository = exerciseRepository
            override val workoutPlanRepository = planRepository
            override val workoutRepository = workouts
        }
    }

    @After
    fun tearDown() {
        compose.activityRule.scenario.close()
        app.container = original
        database.close()
    }

    @Test
    fun exerciseDoneBeforeShowsItsLastResult() {
        runBlocking {
            saveFinishedWorkout("Bench press", reps = 8, weightKg = 60.0)
            saveActiveWorkout("Bench press")
        }
        openActiveWorkout()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Last: 8 × 60", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Last: 8 × 60", substring = true).assertIsDisplayed()
    }

    @Test
    fun exerciseNeverDoneShowsNoLastLine() {
        runBlocking {
            saveFinishedWorkout("Bench press", reps = 8, weightKg = 60.0)
            saveActiveWorkout("Deadlift")
        }
        openActiveWorkout()
        compose.onNodeWithText("Deadlift").assertIsDisplayed()
        compose.onAllNodesWithText("Last:", substring = true).assertCountEquals(0)
    }

    /** Relaunches the activity so it reads the test database, then opens the workout from Home. */
    private fun openActiveWorkout() {
        compose.activityRule.scenario.recreate()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Resume workout").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Resume workout").performClick()
    }

    /** Saves a finished workout with one completed set of this exercise. */
    private suspend fun saveFinishedWorkout(exerciseName: String, reps: Int, weightKg: Double) {
        val id = workouts.startWorkout()
        val entryId = workouts.addExercise(id, exercise(exerciseName).id)
        val setId = workouts.addSet(entryId, reps, weightKg)
        val set = workouts.observeWorkout(id).first()!!.exercises[0].sets.first { it.id == setId }
        workouts.updateSet(set.copy(isCompleted = true))
        workouts.finishWorkout(id)
    }

    /** Saves an unfinished workout with one empty set of this exercise, like one left running in the background. */
    private suspend fun saveActiveWorkout(exerciseName: String) {
        val id = workouts.startWorkout()
        val entryId = workouts.addExercise(id, exercise(exerciseName).id)
        workouts.addSet(entryId, reps = 0, weightKg = 0.0)
    }

    private fun exercise(name: String): Exercise = exercises.first { it.name == name }
}
