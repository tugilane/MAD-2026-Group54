package ee.ut.cs.mad.strideset.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.ui.components.SecondaryButton
import ee.ut.cs.mad.strideset.ui.theme.Dimens
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One row in the calendar's day list. The UI's own model, so the screen doesn't depend on Workout/Run. */
data class CalendarActivity(
    val date: LocalDate,
    val title: String,      // "Full body workout"
    val detail: String,     // "42 min · 4 exercises"
    val isRun: Boolean,     // picks the icon, and says whether [id] is a run's or a workout's id
    // The workout's or run's database id, used to open its details. Workouts and runs are stored in separate
    // tables, so the same number can be both a workout and a run: always use it together with [isRun].
    val id: Long,
    val startedAt: Instant,
)

/** A day as the calendar shows it, e.g. "Sunday, October 18". Used by the day header and the details popups. */
fun formatCalendarDay(date: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
    return date.format(formatter)
}

/** The selected day with the number of activities on the right. */
@Composable
fun SelectedDayHeader(
    date: LocalDate,
    activityCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // weight(1f): a long date wraps at a space, so the count keeps the width it needs.
        Text(
            text = formatCalendarDay(date),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium
        )

        // Only show the count when there is something to count; the empty text says the rest.
        if (activityCount > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.calendar_activity_count,
                    activityCount,
                    activityCount
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * One workout or run: icon tile, title, a short summary and a › on the right.
 * Tapping the row calls [onClick], which opens the activity's details.
 */
@Composable
fun ActivityRow(
    activity: CalendarActivity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconRes = if (activity.isRun) R.drawable.ic_run else R.drawable.ic_workout

    Row(
        modifier = modifier
            .fillMaxWidth()
            // At least 48 dp tall so the row is easy to tap (the icon tile alone is only 38 dp).
            .heightIn(min = Dimens.minTouchTarget)
            // Role.Button and the label tell screen readers "Button, double-tap to open details".
            .clickable(
                onClickLabel = stringResource(R.string.calendar_open_details),
                role = Role.Button,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.activityIconTileSize)
                .background(
                    MaterialTheme.colorScheme.surfaceContainer,
                    RoundedCornerShape(Dimens.cornerRadius)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(Dimens.smallIconSize),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = activity.title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = activity.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // The › only hints that the row opens; the row itself is the button, so no description here.
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(Dimens.smallIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * The selected day's header and its workouts and runs, or a message when there are none.
 * [onActivityClick] is called with the row that was tapped.
 */
@Composable
fun DayActivities(
    date: LocalDate,
    activities: List<CalendarActivity>,
    onActivityClick: (CalendarActivity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
    ) {
        SelectedDayHeader(date = date, activityCount = activities.size)

        if (activities.isEmpty()) {
            Text(
                text = stringResource(R.string.calendar_no_activities),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            for (activity in activities.sortedBy { it.startedAt }) {
                ActivityRow(activity = activity, onClick = { onActivityClick(activity) })
            }
        }
    }
}

/** Shown instead of the day list when the activities can't be read. [onRetry] should read them again. */
@Composable
fun CalendarLoadError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
    ) {
        Text(
            text = stringResource(R.string.calendar_load_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        SecondaryButton(label = R.string.retry, onClick = onRetry)
    }
}

private val previewDate = LocalDate.of(2026, 10, 18)
private val previewActivities = listOf(
    CalendarActivity(
        previewDate,
        "Full body workout",
        "42 min · 4 exercises",
        isRun = false,
        id = 1,
        startedAt = Instant.parse("2026-10-18T09:00:00Z"),
    ),
    CalendarActivity(
        previewDate,
        "Easy run",
        "5.24 km · 32:46",
        isRun = true,
        id = 1,
        startedAt = Instant.parse("2026-10-18T10:00:00Z"),
    ),
)

@Preview(showBackground = true)
@Composable
private fun DayActivitiesPreview() {
    StrideSetTheme {
        DayActivities(date = previewDate, activities = previewActivities, onActivityClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun DayActivitiesEmptyPreview() {
    StrideSetTheme {
        DayActivities(date = previewDate, activities = emptyList(), onActivityClick = {})
    }
}
