package ee.ut.cs.mad.strideset.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.model.ExercisePerformance
import ee.ut.cs.mad.strideset.data.model.DistanceUnit
import ee.ut.cs.mad.strideset.data.model.UnitSettings
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.data.model.WorkoutSet
import ee.ut.cs.mad.strideset.data.model.WorkoutPlan
import ee.ut.cs.mad.strideset.data.model.Run
import ee.ut.cs.mad.strideset.ui.calendar.CalendarActivityDetails
import ee.ut.cs.mad.strideset.ui.calendar.CalendarScreen
import ee.ut.cs.mad.strideset.ui.calendar.calendarActivitiesFrom
import ee.ut.cs.mad.strideset.ui.calendar.calendarGridDays
import ee.ut.cs.mad.strideset.ui.components.ScreenLayout
import ee.ut.cs.mad.strideset.ui.home.HomeBottomBar
import ee.ut.cs.mad.strideset.ui.home.HomeScreen
import ee.ut.cs.mad.strideset.ui.home.HomeTab
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private const val TAG = "StrideSetApp"

private enum class AppDestination(
    @param:StringRes val title: Int,
    val tab: HomeTab? = null
) {
    Home(R.string.app_name, HomeTab.Start),
    ChooseWorkout(R.string.choose_workout_title),
    Workout(R.string.workout_title),
    WorkoutComplete(R.string.workout_complete_title),
    PlanEditor(R.string.new_plan_title),
    Run(R.string.run_title),
    Calendar(R.string.nav_calendar, HomeTab.Calendar),
    Settings(R.string.nav_settings, HomeTab.Settings)
}

@Composable
fun StrideSetApp(
    settings: UnitSettings,
    savedPlans: Flow<List<WorkoutPlan>>,
    availableExercises: Flow<List<Exercise>> = emptyFlow(),
    onSavePlan: (suspend (WorkoutPlan) -> Unit)? = null,
    /** Deletes the plan with this id. Returns false if that failed, and the user then stays in the editor. */
    onDeletePlan: suspend (Long) -> Boolean = { false },
    activeWorkoutFlow: Flow<Workout?>,
    onStartWorkout: suspend (Long?) -> Boolean,
    onDiscardWorkout: suspend (Long) -> Boolean,
    onUpdateWorkoutSet: suspend (WorkoutSet) -> Unit,
    onAddWorkoutExercise: suspend (Long, Exercise) -> Boolean,
    onAddWorkoutSet: suspend (Long) -> Unit,
    onFinishWorkout: suspend (Long) -> Workout?,
    /** Loads a finished workout by id, or null if that fails. Reopens the summary after e.g. a rotation. */
    loadWorkout: suspend (Long) -> Workout? = { null },
    onDistanceUnitSelected: (DistanceUnit) -> Unit,
    onWeightUnitSelected: (WeightUnit) -> Unit,
    openRunRequest: Int = 0,
    runContent: @Composable (() -> Unit) -> Unit = { back ->
        PlaceholderScreen(title = R.string.run_title, onBack = back)
    },
    finishedWorkouts: (LocalDate, LocalDate) -> Flow<List<Workout>> = { _, _ -> emptyFlow() },
    finishedRuns: (LocalDate, LocalDate) -> Flow<List<Run>> = { _, _ -> emptyFlow() },
    /** The unfinished run, or null. Home shows "Resume run" while there is one. */
    activeRunFlow: Flow<Run?> = emptyFlow(),
    /** Last time's completed sets for one exercise (by exercise id), or null if never done. Shown as "Last: …". */
    loadLastPerformance: suspend (Long) -> ExercisePerformance? = { null },
) {
    var destination by rememberSaveable { mutableStateOf(AppDestination.Home) }

    var selectedPlanId by rememberSaveable { mutableStateOf<Long?>(null) }
    var completedWorkout by remember { mutableStateOf<Workout?>(null) }
    // Only the id survives the screen being recreated; the workout is then loaded again.
    var completedWorkoutId by rememberSaveable { mutableStateOf<Long?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val activeWorkout by activeWorkoutFlow.collectAsState(initial = null)
    val activeRun by activeRunFlow.collectAsState(initial = null)

    LaunchedEffect(openRunRequest) {
        if (openRunRequest > 0) destination = AppDestination.Run
    }

    val goBack = {
        destination = when (destination) {
            AppDestination.Workout, AppDestination.PlanEditor -> AppDestination.ChooseWorkout
            else -> AppDestination.Home
        }
        selectedPlanId = null
    }
    BackHandler(
        enabled = destination != AppDestination.Home && destination != AppDestination.Run &&
            !(destination == AppDestination.Workout && activeWorkout != null),
    ) {
        goBack()
    }

    StrideSetScaffold(
        selectedTab = destination.tab,
        onTabSelected = { tab ->
            destination = AppDestination.entries.first { it.tab == tab }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (destination == AppDestination.Home) {
                HomeScreen(
                    hasActiveWorkout = activeWorkout != null,
                    hasActiveRun = activeRun != null,
                    onWorkoutClick = {
                        // An unfinished workout is resumed directly. Going through Choose workout would let the
                        // user pick a plan that is then silently ignored, because only one workout can be active.
                        if (activeWorkout != null) {
                            destination = AppDestination.Workout
                        } else {
                            destination = AppDestination.ChooseWorkout
                        }
                    },
                    onRunClick = { destination = AppDestination.Run }
                )
            } else if (destination == AppDestination.Settings) {
                SettingsScreen(
                    settings = settings,
                    onDistanceUnitSelected = onDistanceUnitSelected,
                    onWeightUnitSelected = onWeightUnitSelected
                )
            } else if (destination == AppDestination.ChooseWorkout) {
                // null until Room has answered, so the "no plans" message does not flash while loading.
                val plans: List<WorkoutPlan>? by savedPlans.collectAsState(initial = null)
                ChooseWorkoutScreen(
                    plans = plans?.map { WorkoutPlanChoice(it.id, it.name, it.exercises.size) },
                    onBack = goBack,
                    onStartWorkout = { planId ->
                        coroutineScope.launch {
                            if (onStartWorkout(planId)) {
                                selectedPlanId = planId
                                completedWorkout = null
                                destination = AppDestination.Workout
                            }
                        }
                    },
                    onEditPlan = { planId ->
                        selectedPlanId = planId
                        destination = AppDestination.PlanEditor
                    },
                )
            } else if (destination == AppDestination.Workout) {
                val workout = activeWorkout
                if (workout == null) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else {
                    // Last time's result for each exercise in this workout. The ids are the key, so adding an
                    // exercise mid-workout loads its result too.
                    val exerciseIds = workout.exercises.map { it.exercise.id }
                    var lastPerformance by remember(workout.id) {
                        mutableStateOf<Map<Long, ExercisePerformance>>(emptyMap())
                    }
                    LaunchedEffect(workout.id, exerciseIds) {
                        val loaded = mutableMapOf<Long, ExercisePerformance>()
                        for (exerciseId in exerciseIds) {
                            val performance = loadLastPerformance(exerciseId)
                            if (performance != null) {
                                loaded[exerciseId] = performance
                            }
                        }
                        lastPerformance = loaded
                    }
                    WorkoutScreen(
                        workout = workout,
                        lastPerformance = lastPerformance,
                        weightUnit = settings.weightUnit,
                        exercises = availableExercises.collectAsState(initial = emptyList()).value,
                        onAddExercise = { exercise ->
                            coroutineScope.launch { onAddWorkoutExercise(workout.id, exercise) }
                        },
                        onAddSet = { exerciseEntryId ->
                            coroutineScope.launch { onAddWorkoutSet(exerciseEntryId) }
                        },
                        onSetChanged = onUpdateWorkoutSet,
                        onFinishWorkout = {
                            // Saving makes activeWorkout null, which removes WorkoutScreen and cancels its
                            // coroutines. Finish in this scope instead, so the summary always opens.
                            coroutineScope.launch {
                                onFinishWorkout(workout.id)?.let { finished ->
                                    completedWorkout = finished
                                    completedWorkoutId = finished.id
                                    destination = AppDestination.WorkoutComplete
                                }
                            }.join()
                        },
                        onDiscardWorkout = {
                            coroutineScope.launch {
                                if (onDiscardWorkout(workout.id)) {
                                    destination = AppDestination.Home
                                    selectedPlanId = null
                                }
                            }
                        },
                        // Home then shows "Resume workout", so the user sees the workout is still running.
                        onMinimize = { destination = AppDestination.Home },
                    )
                }
            } else if (destination == AppDestination.WorkoutComplete) {
                val workout = completedWorkout
                if (workout == null) {
                    // Android recreated the screen (e.g. on rotation): load the saved workout again. If that
                    // fails, go Home instead of loading forever.
                    LaunchedEffect(Unit) {
                        completedWorkout = completedWorkoutId?.let { loadWorkout(it) }
                        if (completedWorkout == null) destination = AppDestination.Home
                    }
                } else {
                    WorkoutCompleteScreen(
                        workout = workout,
                        weightUnit = settings.weightUnit,
                        onViewCalendar = { destination = AppDestination.Calendar },
                        onDone = {
                            completedWorkout = null
                            destination = AppDestination.Home
                        },
                    )
                }
            } else if (destination == AppDestination.PlanEditor) {
                val exercises by availableExercises.collectAsState(initial = emptyList())
                val planId = selectedPlanId
                if (planId == null) {
                    PlanEditorScreen(plan = null, weightUnit = settings.weightUnit, exercises = exercises, onBack = goBack, onSave = onSavePlan)
                } else {
                    val plans: List<WorkoutPlan>? by savedPlans.collectAsState(initial = null)
                    val plan = plans?.firstOrNull { it.id == planId }
                    if (plan != null) {
                        PlanEditorScreen(
                            plan = plan,
                            weightUnit = settings.weightUnit,
                            exercises = exercises,
                            onBack = goBack,
                            onSave = onSavePlan,
                            onDelete = {
                                // Deleting makes this plan null, which removes the editor and cancels its
                                // coroutines. Run it in this scope instead, so we always get back to the list.
                                coroutineScope.launch {
                                    if (onDeletePlan(planId)) {
                                        // Not goBack(): if the user already left the editor, that would go Home.
                                        selectedPlanId = null
                                        destination = AppDestination.ChooseWorkout
                                    }
                                }
                            },
                        )
                    } else {
                        ScreenLayout(
                            title = stringResource(R.string.edit_plan_title),
                            onBack = goBack,
                        ) {
                            Text(stringResource(if (plans == null) R.string.plan_loading else R.string.plan_unavailable))
                        }
                    }
                }
            } else if (destination == AppDestination.Calendar) {
                var calendarMonth by rememberSaveable { mutableStateOf(YearMonth.now()) }

                val gridDays = calendarGridDays(calendarMonth)
                val firstDay = gridDays[0]
                val lastDay = gridDays[gridDays.size - 1]

                // Retry adds 1. The attempt is a remember key below, so a new attempt clears the error and
                // creates new flows, which reads the database again. Changing the month does the same.
                var loadAttempt by remember { mutableIntStateOf(0) }
                var loadFailed by remember(calendarMonth, loadAttempt) { mutableStateOf(false) }

                // A flow that throws while it is collected would crash the app, so catch the error (E9).
                val workoutsFlow = remember(calendarMonth, loadAttempt) {
                    finishedWorkouts(firstDay, lastDay).catch { error ->
                        Log.e(TAG, "Could not load the calendar's workouts", error)
                        loadFailed = true
                    }
                }
                val runsFlow = remember(calendarMonth, loadAttempt) {
                    finishedRuns(firstDay, lastDay).catch { error ->
                        Log.e(TAG, "Could not load the calendar's runs", error)
                        loadFailed = true
                    }
                }
                val workouts by workoutsFlow.collectAsState(initial = emptyList())
                val runs by runsFlow.collectAsState(initial = emptyList())

                val activities = calendarActivitiesFrom(
                    workouts = workouts,
                    runs = runs,
                    distanceUnit = settings.distanceUnit,
                    resources = LocalContext.current.resources
                )
                // The opened details popup: the workout's or run's id plus which of the two it is, because workouts
                // and runs are stored in separate tables and can share an id. rememberSaveable keeps the popup
                // open when the phone is rotated. null = no popup.
                var openedActivityId by rememberSaveable { mutableStateOf<Long?>(null) }
                var openedActivityIsRun by rememberSaveable { mutableStateOf(false) }

                CalendarScreen(
                    shownMonth = calendarMonth,
                    onMonthChange = { newMonth -> calendarMonth = newMonth },
                    activities = activities,
                    onActivityClick = { activity ->
                        openedActivityId = activity.id
                        openedActivityIsRun = activity.isRun
                    },
                    loadFailed = loadFailed,
                    onRetry = { loadAttempt++ },
                )
                CalendarActivityDetails(
                    openedId = openedActivityId,
                    openedIsRun = openedActivityIsRun,
                    workouts = workouts,
                    runs = runs,
                    weightUnit = settings.weightUnit,
                    distanceUnit = settings.distanceUnit,
                    onClose = { openedActivityId = null },
                )
            } else if (destination == AppDestination.Run) {
                runContent(goBack)
            } else {
                PlaceholderScreen(
                    title = destination.title,
                    onBack = if (destination.tab == null) goBack else null,
                )
            }
        }
    }
}

@Composable
internal fun StrideSetScaffold(
    selectedTab: HomeTab?,
    onTabSelected: (HomeTab) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            if (selectedTab != null) {
                HomeBottomBar(selectedTab = selectedTab, onTabSelected = onTabSelected)
            }
        },
        content = content
    )
}

@Preview(name = "App navigation", showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun StrideSetAppPreview() {
    StrideSetTheme {
        StrideSetApp(
            settings = UnitSettings(),
            savedPlans = emptyFlow(),
            activeWorkoutFlow = emptyFlow(),
            onStartWorkout = { true },
            onDiscardWorkout = { true },
            onUpdateWorkoutSet = {},
            onAddWorkoutExercise = { _, _ -> true },
            onAddWorkoutSet = {},
            onFinishWorkout = { null },
            onDistanceUnitSelected = {},
            onWeightUnitSelected = {}
        )
    }
}
