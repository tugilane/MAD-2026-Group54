package ee.ut.cs.mad.strideset

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AppNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /** The app's real repositories: Home watches them for an unfinished workout or run. */
    private val container = (
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as StrideSetApplication
        ).container
    private val workoutRepository = container.workoutRepository
    private val runRepository = container.runRepository

    /** These tests use the real database, so a session left over from manual testing would change Home's labels. */
    @Before
    fun setUp() {
        discardActiveSessions()
    }

    @Test
    fun workoutOpensChooseWorkoutAndBackReturnsHome() {
        compose.onNodeWithText("Start workout").performClick()
        compose.onNodeWithText("Choose workout").assertIsDisplayed()
        compose.onNodeWithText("Start empty workout").assertIsDisplayed()
        compose.onNodeWithText("Calendar").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Start workout").assertIsDisplayed()
    }

    @Test
    fun runOpensItsReadyScreenAndAndroidBackReturnsHome() {
        compose.onNodeWithText("Start run").performClick()
        compose.onNodeWithText("Run").assertIsDisplayed()
        compose.onNodeWithText("Calendar").assertDoesNotExist()
        pressAndroidBack()
        compose.onNodeWithText("Start run").assertIsDisplayed()
    }

    @Test
    fun switchingAndReselectingTabsDoesNotAccumulateBackHistory() {
        tab("Calendar").performClick()
        heading("Calendar").assertIsDisplayed()
        tab("Calendar").assertIsSelected()
        tab("Settings").performClick()
        tab("Settings").performClick()
        heading("Settings").assertIsDisplayed()
        tab("Settings").assertIsSelected()
        pressAndroidBack()
        compose.onNodeWithText("Start workout").assertIsDisplayed()
        tab("Start").assertIsSelected()
    }

    @Test
    fun currentDestinationSurvivesActivityRecreation() {
        tab("Settings").performClick()
        compose.activityRule.scenario.recreate()
        heading("Settings").assertIsDisplayed()
        tab("Settings").assertIsSelected()
        tab("Start").performClick()
        compose.onNodeWithText("Start workout").assertIsDisplayed()
    }

    @Test
    fun activeWorkoutResumesFromHome() {
        startEmptyWorkout()
        awaitText("Resume workout")
        compose.onNodeWithText("Resume workout").performClick()
        heading("Workout").assertIsDisplayed()
        compose.onNodeWithText("Choose workout").assertDoesNotExist()
    }

    @Test
    fun discardingResumedWorkoutReturnsHome() {
        startEmptyWorkout()
        awaitText("Resume workout")
        compose.onNodeWithText("Resume workout").performClick()
        heading("Workout").assertIsDisplayed()

        pressAndroidBack()
        compose.onNodeWithText("Leave this workout?").assertIsDisplayed()
        compose.onAllNodesWithText("Discard", useUnmergedTree = true).get(1).performClick()
        compose.onNodeWithText("Discard workout?").assertIsDisplayed()
        compose.onAllNodesWithText("Discard", useUnmergedTree = true).get(1).performClick()

        awaitText("Start workout")
        compose.onNodeWithText("Resume workout").assertDoesNotExist()
        tab("Start").assertIsSelected()
    }

    @Test
    fun keepInBackgroundReturnsHomeWithResume() {
        startEmptyWorkout()
        awaitText("Resume workout")
        compose.onNodeWithText("Resume workout").performClick()
        heading("Workout").assertIsDisplayed()
        pressAndroidBack()
        compose.onNodeWithText("Leave this workout?").assertIsDisplayed()
        compose.onNodeWithText("Keep workout running in background").performClick()
        compose.onNodeWithText("Resume workout").assertIsDisplayed()
        tab("Start").assertIsSelected()
    }

    @Test
    fun resumeWorkoutSurvivesRecreation() {
        startEmptyWorkout()
        awaitText("Resume workout")
        compose.onNodeWithText("Resume workout").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Resume workout").assertIsDisplayed()
    }

    @Test
    fun discardedWorkoutShowsStartAgain() {
        startEmptyWorkout()
        awaitText("Resume workout")
        compose.onNodeWithText("Resume workout").assertIsDisplayed()
        discardActiveSessions()
        awaitText("Start workout")
        compose.onNodeWithText("Start workout").assertIsDisplayed()
        compose.onNodeWithText("Resume workout").assertDoesNotExist()
    }

    /** Removes a workout a test left unfinished, so the next test starts with "Start workout" on Home. */
    @After
    fun tearDown() {
        discardActiveSessions()
    }

    /** Saves an unfinished empty workout, like one the user left running in the background. */
    private fun startEmptyWorkout() {
        runBlocking { workoutRepository.startWorkout() }
    }

    /** Deletes the unfinished workout and run, if there are any. */
    private fun discardActiveSessions() {
        runBlocking {
            val activeWorkout = workoutRepository.observeActiveWorkout().first()
            if (activeWorkout != null) {
                workoutRepository.discardWorkout(activeWorkout.id)
            }
            val activeRun = runRepository.observeActiveRun().first()
            if (activeRun != null) {
                runRepository.discardRun(activeRun.id)
            }
        }
    }

    /**
     * Waits until Home shows this text. Room reports a database change on its own thread, so right after a test
     * writes to the database, Compose may not have redrawn Home yet.
     */
    private fun awaitText(text: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tab(label: String) = compose.onNode(
        hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
    )

    private fun heading(label: String) = compose.onNode(
        hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    )

    private fun pressAndroidBack() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }
}
