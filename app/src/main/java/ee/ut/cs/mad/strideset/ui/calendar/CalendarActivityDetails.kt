package ee.ut.cs.mad.strideset.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.data.model.DistanceUnit
import ee.ut.cs.mad.strideset.data.model.Run
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.ui.components.CompletedWorkoutDetails
import ee.ut.cs.mad.strideset.ui.components.previewCompletedWorkout
import ee.ut.cs.mad.strideset.ui.running.RunMetric
import ee.ut.cs.mad.strideset.ui.running.formatRunDistance
import ee.ut.cs.mad.strideset.ui.running.formatRunDuration
import ee.ut.cs.mad.strideset.ui.running.formatRunPace
import ee.ut.cs.mad.strideset.ui.theme.Dimens
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Shows the details popup for the activity the user opened from the Calendar, or nothing.
 *
 * Workouts and runs are stored in separate tables, so workout 1 and run 1 can both exist: [openedIsRun] says which
 * list [openedId] belongs to. If the activity is not in the loaded lists (for example it was deleted), nothing is shown.
 *
 * @param openedId the opened workout's or run's id, or null when no popup is open.
 */
@Composable
fun CalendarActivityDetails(
    openedId: Long?,
    openedIsRun: Boolean,
    workouts: List<Workout>,
    runs: List<Run>,
    weightUnit: WeightUnit,
    distanceUnit: DistanceUnit,
    onClose: () -> Unit,
) {
    if (openedId == null) {
        return
    }
    if (openedIsRun) {
        var openedRun: Run? = null
        for (run in runs) {
            if (run.id == openedId) {
                openedRun = run
            }
        }
        if (openedRun != null) {
            RunDetailsPopup(run = openedRun, distanceUnit = distanceUnit, onClose = onClose)
        }
    } else {
        var openedWorkout: Workout? = null
        for (workout in workouts) {
            if (workout.id == openedId) {
                openedWorkout = workout
            }
        }
        if (openedWorkout != null) {
            WorkoutDetailsPopup(workout = openedWorkout, weightUnit = weightUnit, onClose = onClose)
        }
    }
}

/**
 * A finished workout: "Workout · Sunday, October 18", the workout's name and start time, then the same cards as
 * Workout Complete (summary and completed sets in [weightUnit]).
 */
@Composable
fun WorkoutDetailsPopup(workout: Workout, weightUnit: WeightUnit, onClose: () -> Unit) {
    val title = detailsTitle(stringResource(R.string.workout_title), workout.startedAt)
    val subtitle = stringResource(
        R.string.calendar_workout_details_subtitle,
        workout.name,
        formatStartTime(workout.startedAt),
    )

    DetailsPopup(title = title, onClose = onClose) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CompletedWorkoutDetails(workout = workout, weightUnit = weightUnit)
    }
}

/**
 * A finished run: "Run · Sunday, October 18", the start time, the distance in [distanceUnit] and a card with the
 * active time and average pace, laid out like the finished Run screen.
 */
@Composable
fun RunDetailsPopup(run: Run, distanceUnit: DistanceUnit, onClose: () -> Unit) {
    val title = detailsTitle(stringResource(R.string.run_title), run.startedAt)
    val unitLabel = if (distanceUnit == DistanceUnit.MILES) {
        stringResource(R.string.run_miles_short)
    } else {
        stringResource(R.string.run_km_short)
    }
    val paceLabel = if (distanceUnit == DistanceUnit.MILES) {
        stringResource(R.string.run_pace_miles)
    } else {
        stringResource(R.string.run_pace_km)
    }

    DetailsPopup(title = title, onClose = onClose) {
        Text(
            text = formatStartTime(run.startedAt),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.run_distance_label), style = MaterialTheme.typography.labelSmall)
            Text(
                text = formatRunDistance(run.distanceMeters, distanceUnit),
                style = MaterialTheme.typography.displayMedium,
            )
            Text(unitLabel, style = MaterialTheme.typography.bodyLarge)
        }
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.cardPadding),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                RunMetric(
                    label = stringResource(R.string.run_active_time),
                    value = formatRunDuration(run.activeDuration),
                    modifier = Modifier.weight(1f),
                )
                // formatRunPace shows "—" when there is no distance, so a 0 m run doesn't divide by zero.
                RunMetric(
                    label = paceLabel,
                    value = formatRunPace(run.distanceMeters, run.activeDuration, distanceUnit),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * The popup frame both details use: a wide dialog with [title], a scrolling body and a Close button.
 * Tapping outside or pressing Back also calls [onClose].
 */
@Composable
private fun DetailsPopup(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        // Wider than a normal dialog, so the set cards have the same room as on Workout Complete.
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = Dimens.screenMargin)
            .fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface,
        // AlertDialog makes its body text grey (onSurfaceVariant) by default; use the normal text colour so the
        // popup looks like the Run and Workout Complete screens.
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            // Only the body scrolls, so a long workout never pushes Close off the screen.
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                content = content,
            )
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.calendar_details_close)) }
        },
    )
}

/** "Workout · Sunday, October 18": the activity type and the day it started on. */
@Composable
private fun detailsTitle(type: String, startedAt: Instant): String {
    val day = startedAt.atZone(ZoneId.systemDefault()).toLocalDate()
    return stringResource(R.string.calendar_details_title, type, formatCalendarDay(day))
}

/**
 * The start time as 24-hour "17:05". Uses the phone's time zone, the same one the calendar uses to put the
 * activity on a day.
 */
private fun formatStartTime(startedAt: Instant): String {
    val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    return startedAt.atZone(ZoneId.systemDefault()).format(formatter)
}

@Preview(name = "Workout details", showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun WorkoutDetailsPopupPreview() {
    StrideSetTheme {
        WorkoutDetailsPopup(workout = previewCompletedWorkout(), weightUnit = WeightUnit.KILOGRAMS, onClose = {})
    }
}

@Preview(name = "Run details", showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun RunDetailsPopupPreview() {
    val finishedAt = Instant.now()
    val run = Run(
        id = 1,
        startedAt = finishedAt.minusSeconds(35 * 60),
        finishedAt = finishedAt,
        activeDuration = Duration.ofMinutes(32).plusSeconds(46),
        distanceMeters = 5240.0,
    )
    StrideSetTheme {
        RunDetailsPopup(run = run, distanceUnit = DistanceUnit.KILOMETERS, onClose = {})
    }
}
