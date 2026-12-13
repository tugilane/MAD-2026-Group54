package ee.ut.cs.mad.strideset

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import ee.ut.cs.mad.strideset.ui.home.HomeScreen
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Checks that Home's two buttons say "Resume" while a workout or run is in progress (bug F1a, issue #53). */
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    private var workoutClicks = 0
    private var runClicks = 0

    /** Shows Home with the given active sessions and counts button clicks. */
    private fun showHome(hasActiveWorkout: Boolean, hasActiveRun: Boolean) {
        compose.setContent {
            StrideSetTheme {
                HomeScreen(
                    hasActiveWorkout = hasActiveWorkout,
                    hasActiveRun = hasActiveRun,
                    onWorkoutClick = { workoutClicks++ },
                    onRunClick = { runClicks++ },
                )
            }
        }
    }

    @Test fun noActiveSessionsShowStartLabels() {
        showHome(hasActiveWorkout = false, hasActiveRun = false)
        compose.onNodeWithText("Start workout").assertIsDisplayed()
        compose.onNodeWithText("Start run").assertIsDisplayed()
        compose.onNodeWithText("Resume workout").assertDoesNotExist()
        compose.onNodeWithText("Resume run").assertDoesNotExist()
    }

    @Test fun activeWorkoutShowsResumeWorkout() {
        showHome(hasActiveWorkout = true, hasActiveRun = false)
        compose.onNodeWithText("Start workout").assertDoesNotExist()
        compose.onNodeWithText("Start run").assertIsDisplayed()
        compose.onNodeWithText("Resume workout").performClick()
        assertEquals(1, workoutClicks)
        assertEquals(0, runClicks)
    }

    @Test fun bothSessionsActiveShowBothResumeLabels() {
        showHome(hasActiveWorkout = true, hasActiveRun = true)
        compose.onNodeWithText("Resume workout").assertIsDisplayed()
        compose.onNodeWithText("Resume run").performClick()
        assertEquals(1, runClicks)
        assertEquals(0, workoutClicks)
    }
}
