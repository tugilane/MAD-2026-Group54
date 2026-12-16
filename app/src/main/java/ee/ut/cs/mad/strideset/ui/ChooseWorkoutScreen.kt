package ee.ut.cs.mad.strideset.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.ui.components.ScreenLayout
import ee.ut.cs.mad.strideset.ui.theme.Dimens
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme

/** A row in the saved-plan list. The name and count are displayed, and the ID identifies the plan to start or edit. */
internal data class WorkoutPlanChoice(val id: Long, val name: String, val exerciseCount: Int)

/**
 * Displays plans supplied by the caller and reports which action the user chose.
 * [plans] is null while the plans are still loading, so "No saved plans yet." only shows when there really are none.
 */
@Composable
internal fun ChooseWorkoutScreen(
    plans: List<WorkoutPlanChoice>?,
    onBack: () -> Unit,
    onStartWorkout: (Long?) -> Unit,
    onEditPlan: (Long?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    ScreenLayout(
        title = stringResource(R.string.choose_workout_title),
        onBack = onBack,
    ) {
        // Stack the cards vertically and allow scrolling on shorter screens.
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
        ) {
            Surface(
                onClick = { onStartWorkout(null) },
                shape = shape,
                border = BorderStroke(1.dp, colors.outline),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.spacingLarge),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Let the text take the available space so the plus stays on the right.
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.start_empty_workout), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.empty_workout_hint), color = colors.onSurfaceVariant)
                    }
                    Text("+", style = MaterialTheme.typography.titleMedium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.spacingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.saved_plans), style = MaterialTheme.typography.labelSmall)
                Surface(onClick = { onEditPlan(null) }, shape = shape, color = colors.primary) {
                    Text(
                        stringResource(R.string.create_plan),
                        modifier = Modifier.padding(Dimens.spacingSmall),
                        color = colors.onPrimary,
                    )
                }
            }
            if (plans != null) {
                if (plans.isEmpty()) {
                    Text(
                        stringResource(R.string.no_saved_plans),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                plans.forEach { plan ->
                    WorkoutPlanRow(plan, onStart = { onStartWorkout(plan.id) }, onEdit = { onEditPlan(plan.id) })
                }
            }
        }
    }
}

@Composable
private fun WorkoutPlanRow(plan: WorkoutPlanChoice, onStart: () -> Unit, onEdit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onStart, shape = MaterialTheme.shapes.medium, color = colors.surfaceVariant) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dimens.spacingLarge),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(plan.name, style = MaterialTheme.typography.titleMedium)
                // Android picks “exercise” or “exercises” based on the count.
                Text(
                    pluralStringResource(R.plurals.plan_exercise_count, plan.exerciseCount, plan.exerciseCount),
                    color = colors.onSurfaceVariant,
                )
            }
            Surface(onClick = onEdit, shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, colors.outline), color = colors.surfaceVariant) {
                Text(stringResource(R.string.edit_plan), Modifier.padding(Dimens.spacingSmall))
            }
        }
    }
}

/** Preview of Choose workout after every plan has been deleted. */
@Preview(name = "No saved plans", showBackground = true)
@Composable
private fun ChooseWorkoutScreenEmptyPreview() {
    StrideSetTheme {
        ChooseWorkoutScreen(plans = emptyList(), onBack = {}, onStartWorkout = {}, onEditPlan = {})
    }
}
