package ee.ut.cs.mad.strideset.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import org.junit.Rule
import org.junit.Test

/** Choose workout must tell "no plans" apart from "plans are still loading". */
class ChooseWorkoutScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun noPlansShowsEmptyMessage() {
        showScreen(plans = emptyList())

        compose.onNodeWithText("No saved plans yet.").assertIsDisplayed()
    }

    @Test
    fun loadingPlansShowsNoEmptyMessage() {
        showScreen(plans = null)

        compose.onNodeWithText("No saved plans yet.").assertDoesNotExist()
        compose.onNodeWithText("Start empty workout").assertIsDisplayed()
    }

    @Test
    fun savedPlansShowNoEmptyMessage() {
        showScreen(plans = listOf(WorkoutPlanChoice(id = 1, name = "Push day", exerciseCount = 2)))

        compose.onNodeWithText("Push day").assertIsDisplayed()
        compose.onNodeWithText("No saved plans yet.").assertDoesNotExist()
    }

    /** Shows Choose workout with these plans. null = the plans are still loading. */
    private fun showScreen(plans: List<WorkoutPlanChoice>?) {
        compose.setContent {
            StrideSetTheme {
                ChooseWorkoutScreen(plans = plans, onBack = {}, onStartWorkout = {}, onEditPlan = {})
            }
        }
    }
}
