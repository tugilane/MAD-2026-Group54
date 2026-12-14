package ee.ut.cs.mad.strideset.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.ui.components.CompletedWorkoutDetails
import ee.ut.cs.mad.strideset.ui.components.PrimaryButton
import ee.ut.cs.mad.strideset.ui.components.ScreenLayout
import ee.ut.cs.mad.strideset.ui.components.SecondaryButton
import ee.ut.cs.mad.strideset.ui.components.previewCompletedWorkout
import ee.ut.cs.mad.strideset.ui.theme.Dimens
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme

/**
 * Summary shown after a workout is finished: time, counts and every completed set.
 * [weightUnit] comes from Settings; weights are stored in kg and converted only for display.
 * The cards themselves are [CompletedWorkoutDetails], shared with the Calendar's workout details.
 */
@Composable
internal fun WorkoutCompleteScreen(
    workout: Workout,
    weightUnit: WeightUnit,
    onViewCalendar: () -> Unit,
    onDone: () -> Unit,
) {
    ScreenLayout(title = stringResource(R.string.workout_complete_title)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            // Only the cards scroll, so the buttons below always stay visible.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                CompletedWorkoutDetails(workout = workout, weightUnit = weightUnit)
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
                PrimaryButton(R.string.view_calendar, onViewCalendar)
                SecondaryButton(R.string.done, onDone)
            }
        }
    }
}

@Preview(name = "Workout complete", showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun WorkoutCompleteScreenPreview() {
    StrideSetTheme {
        WorkoutCompleteScreen(
            workout = previewCompletedWorkout(),
            weightUnit = WeightUnit.KILOGRAMS,
            onViewCalendar = {},
            onDone = {},
        )
    }
}
