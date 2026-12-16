package ee.ut.cs.mad.strideset.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import ee.ut.cs.mad.strideset.data.model.PlanExercise
import ee.ut.cs.mad.strideset.data.model.PlanSet
import ee.ut.cs.mad.strideset.data.model.UnitSettings
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.WorkoutPlan
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Deleting a plan from Edit plan: the confirmation, and where the user ends up afterwards. */
class DeletePlanTest {
    @get:Rule
    val compose = createComposeRule()

    private val benchPress = Exercise(id = 1, name = "Bench press", type = ExerciseType.BARBELL)
    private val pushDay = WorkoutPlan(
        id = 12,
        name = "Push day",
        exercises = listOf(PlanExercise(benchPress, listOf(PlanSet(reps = 8, weightKg = 60.0)))),
    )

    /** How many times the editor reported a confirmed delete. */
    private var deleteCount = 0

    private val savedPlans = MutableStateFlow(listOf(pushDay))

    /** Lets a test hold the delete back until something else has happened. */
    private val deleteFinished = CompletableDeferred<Unit>()

    @Test
    fun newPlanHasNoDeleteButton() {
        compose.setContent { Editor(plan = null, onDelete = null) }

        compose.onNodeWithText("Delete plan").assertDoesNotExist()
    }

    @Test
    fun confirmingReportsDeleteOnce() {
        compose.setContent { Editor() }
        openDeleteDialog()
        compose.onNodeWithText("Your finished workouts stay in the calendar.").assertIsDisplayed()
        assertEquals(0, deleteCount)

        compose.onNodeWithText("Delete").performClick()

        compose.onNodeWithText("Delete “Push day”?").assertDoesNotExist()
        assertEquals(1, deleteCount)
    }

    @Test
    fun cancelKeepsThePlanAndUnsavedEdits() {
        compose.setContent { Editor() }
        compose.onNodeWithText("Push day").performTextReplacement("Leg day")
        openDeleteDialog()
        // The dialog names the plan that is really deleted, not the name being typed.
        compose.onNodeWithText("Delete “Push day”?").assertIsDisplayed()

        compose.onNodeWithText("Cancel").performClick()

        compose.onNodeWithText("Delete “Push day”?").assertDoesNotExist()
        compose.onNodeWithText("Leg day").assertIsDisplayed()
        assertEquals(0, deleteCount)
    }

    @Test
    fun deleteDialogSurvivesRecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Editor() }
        openDeleteDialog()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Delete “Push day”?").assertIsDisplayed()
    }

    @Test
    fun deleteIsDisabledWhileReordering() {
        compose.setContent { Editor() }

        compose.onNodeWithText("Reorder").performClick()

        compose.onNodeWithText("Delete plan").assertIsNotEnabled()
    }

    @Test
    fun deletingReturnsToChooseWorkoutEvenAfterTheEditorIsGone() {
        var deletedId: Long? = null
        compose.setContent {
            App(onDeletePlan = { id ->
                deletedId = id
                // Like Room: the plan disappears from the list before the delete call returns.
                savedPlans.value = emptyList()
                deleteFinished.await()
                true
            })
        }
        openEditor()
        openDeleteDialog()
        compose.onNodeWithText("Delete").performClick()
        compose.waitUntil { compose.onAllNodesWithText("Delete plan").fetchSemanticsNodes().isEmpty() }

        deleteFinished.complete(Unit)

        awaitText("No saved plans yet.")
        assertEquals(12L, deletedId)
    }

    @Test
    fun failedDeleteStaysInTheEditor() {
        compose.setContent {
            App(onDeletePlan = {
                deleteCount++
                false
            })
        }
        openEditor()
        openDeleteDialog()

        compose.onNodeWithText("Delete").performClick()

        compose.waitForIdle()
        assertEquals(1, deleteCount)
        compose.onNodeWithText("Edit plan").assertIsDisplayed()
        compose.onNodeWithText("Push day").assertIsDisplayed()
    }

    @Test
    fun backDuringDeleteStaysOnChooseWorkout() {
        compose.setContent {
            App(onDeletePlan = {
                deleteFinished.await()
                deleteCount++
                true
            })
        }
        openEditor()
        openDeleteDialog()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("Choose workout")

        deleteFinished.complete(Unit)

        compose.waitUntil { deleteCount == 1 }
        compose.waitForIdle()
        compose.onNodeWithText("Choose workout").assertIsDisplayed()
    }

    /** From Home to Edit plan for the only saved plan. */
    private fun openEditor() {
        compose.onNodeWithText("Start workout").performClick()
        awaitText("Edit")
        compose.onNodeWithText("Edit").performClick()
        awaitText("Delete plan")
    }

    private fun awaitText(text: String) {
        compose.waitUntil { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun openDeleteDialog() {
        compose.onNodeWithText("Delete plan").performScrollTo().performClick()
    }

    /** Only the plan editor. Counts confirmed deletes instead of deleting anything. */
    @Composable
    private fun Editor(plan: WorkoutPlan? = pushDay, onDelete: (() -> Unit)? = { deleteCount++ }) {
        StrideSetTheme {
            PlanEditorScreen(
                plan = plan,
                weightUnit = WeightUnit.KILOGRAMS,
                exercises = listOf(benchPress),
                onBack = {},
                onSave = {},
                onDelete = onDelete,
            )
        }
    }

    /** The whole app with fake data, to check the navigation around a delete. */
    @Composable
    private fun App(onDeletePlan: suspend (Long) -> Boolean) {
        StrideSetTheme {
            StrideSetApp(
                settings = UnitSettings(),
                savedPlans = savedPlans,
                onDeletePlan = onDeletePlan,
                activeWorkoutFlow = emptyFlow(),
                onStartWorkout = { true },
                onDiscardWorkout = { true },
                onUpdateWorkoutSet = {},
                onAddWorkoutExercise = { _, _ -> true },
                onAddWorkoutSet = {},
                onFinishWorkout = { null },
                onDistanceUnitSelected = {},
                onWeightUnitSelected = {},
            )
        }
    }
}
