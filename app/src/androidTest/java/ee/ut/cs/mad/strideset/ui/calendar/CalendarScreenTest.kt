package ee.ut.cs.mad.strideset.ui.calendar

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Checks that the Calendar's day list rows can be tapped to open an activity's details (#51, AC6). */
class CalendarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val day = LocalDate.of(2026, 10, 18)

    // Two activities on the same day, so tapping the second one proves each row reports its own activity.
    private val activities = listOf(
        CalendarActivity(day, "Legs", "45 min · 4 exercises", isRun = false, id = 1, startedAt = Instant.parse("2026-10-18T09:00:00Z")),
        CalendarActivity(day, "Run", "5.00 km · 25:00", isRun = true, id = 7, startedAt = Instant.parse("2026-10-18T10:00:00Z")),
    )

    /** Shows the calendar on October 2026 with [day] selected. */
    private fun showCalendar(onActivityClick: (CalendarActivity) -> Unit) {
        compose.setContent {
            StrideSetTheme {
                CalendarScreen(
                    shownMonth = YearMonth.of(2026, 10),
                    onMonthChange = {},
                    activities = activities,
                    onActivityClick = onActivityClick,
                    today = day,
                )
            }
        }
    }

    @Test
    fun tappingTheSecondRowOfADayReportsThatActivity() {
        var clicked: CalendarActivity? = null
        showCalendar(onActivityClick = { clicked = it })

        compose.onNodeWithText("Run").performClick()

        assertEquals(7L, clicked!!.id)
        assertTrue(clicked!!.isRun)
    }

    @Test
    fun rowsAreButtonsWithAnOpenDetailsLabel() {
        showCalendar(onActivityClick = {})

        val hasOpenDetailsLabel = SemanticsMatcher("click label is \"Open details\"") { node ->
            node.config.getOrNull(SemanticsActions.OnClick)?.label == "Open details"
        }
        compose.onNodeWithText("Legs")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasOpenDetailsLabel)
    }

    @Test
    fun rowsAreAtLeastATouchTargetTall() {
        showCalendar(onActivityClick = {})

        // 48 dp is the smallest area that can be tapped reliably (Dimens.minTouchTarget).
        compose.onNodeWithText("Legs").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun sameDayRowsAreOrderedByStartTimeAcrossWorkoutsAndRuns() {
        compose.setContent {
            StrideSetTheme {
                CalendarScreen(
                    shownMonth = YearMonth.of(2026, 10),
                    onMonthChange = {},
                    activities = listOf(
                        CalendarActivity(
                            day,
                            "Later workout",
                            "45 min · 4 exercises",
                            isRun = false,
                            id = 1,
                            startedAt = Instant.parse("2026-10-18T10:00:00Z"),
                        ),
                        CalendarActivity(
                            day,
                            "Earlier run",
                            "5.00 km · 25:00",
                            isRun = true,
                            id = 7,
                            startedAt = Instant.parse("2026-10-18T09:00:00Z"),
                        ),
                    ),
                    onActivityClick = {},
                    today = day,
                )
            }
        }

        val runTop = compose.onNodeWithText("Earlier run").fetchSemanticsNode().boundsInRoot.top
        val workoutTop = compose.onNodeWithText("Later workout").fetchSemanticsNode().boundsInRoot.top

        assertTrue("Earlier activity should appear above the later one", runTop < workoutTop)
    }
}
