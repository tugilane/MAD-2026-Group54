package ee.ut.cs.mad.strideset.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.data.model.Exercise
import ee.ut.cs.mad.strideset.data.model.ExercisePerformance
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.Workout
import ee.ut.cs.mad.strideset.data.model.WorkoutExercise
import ee.ut.cs.mad.strideset.data.model.WorkoutSet
import ee.ut.cs.mad.strideset.data.model.toKg
import ee.ut.cs.mad.strideset.data.model.hasInvalidCompletedSets
import ee.ut.cs.mad.strideset.data.model.hasValidCompletedSet
import ee.ut.cs.mad.strideset.data.model.isValidForCompletion
import ee.ut.cs.mad.strideset.ui.components.ExercisePickerPopup
import ee.ut.cs.mad.strideset.ui.components.PrimaryButton
import ee.ut.cs.mad.strideset.ui.components.ScreenLayout
import ee.ut.cs.mad.strideset.ui.components.SecondaryButton
import ee.ut.cs.mad.strideset.ui.theme.Dimens
import ee.ut.cs.mad.strideset.ui.theme.StrideSetTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

/**
 * Displays an active workout.
 * Receives workout data and sends user actions through callbacks.
 * This composable does not create or store workouts itself.
 * [weightUnit] comes from Settings: weights are shown and typed in it, but stored in kg.
 */
@Composable
internal fun WorkoutScreen(
    workout: Workout,
    weightUnit: WeightUnit,
    exercises: List<Exercise> = emptyList(),
    onAddExercise: (Exercise) -> Unit,
    onAddSet: (Long) -> Unit,
    onSetChanged: suspend (WorkoutSet) -> Unit,
    onFinishWorkout: suspend () -> Unit,
    onDiscardWorkout: () -> Unit,
    onMinimize: () -> Unit,
    initialNow: Instant = Instant.now(),
    lastPerformance: Map<Long, ExercisePerformance> = emptyMap(),
) {
    var now by remember(workout.id, workout.startedAt) { mutableStateOf(initialNow) }
    var showDiscardDialog by remember(workout.id) { mutableStateOf(false) }
    var showBackDialog by remember(workout.id) { mutableStateOf(false) }
    var showExercisePicker by remember(workout.id) { mutableStateOf(false) }
    var finishValidationMessage by remember(workout.id) { mutableStateOf<Int?>(null) }
    val editedSetsState = remember(workout.id) { mutableStateOf<Map<Long, WorkoutSet>>(emptyMap()) }
    var editedSets by editedSetsState
    val lastSetUpdateJobState = remember(workout.id) { mutableStateOf<Job?>(null) }
    var lastSetUpdateJob by lastSetUpdateJobState
    var finishInProgress by remember(workout.id) { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val latestWorkout by rememberUpdatedState(workout)

    fun validationMessage(candidate: Workout): Int? = when {
        candidate.hasInvalidCompletedSets() -> R.string.workout_finish_invalid_completed_set
        !candidate.hasValidCompletedSet() -> R.string.workout_finish_requires_completed_set
        else -> null
    }

    fun saveSet(set: WorkoutSet) {
        if (finishInProgress) return
        editedSets = editedSets + (set.id to set)
        val previousUpdate = lastSetUpdateJob
        lastSetUpdateJob = coroutineScope.launch {
            previousUpdate?.join()
            onSetChanged(set)
        }
    }

    fun attemptFinish(): Boolean {
        val message = validationMessage(workout.withSetDrafts(editedSets))
        finishValidationMessage = message
        if (message != null || finishInProgress) return false

        finishInProgress = true
        coroutineScope.launch {
            try {
                while (true) {
                    val pendingUpdate = lastSetUpdateJobState.value
                    pendingUpdate?.join()
                    if (pendingUpdate === lastSetUpdateJobState.value) break
                }

                val latestMessage = validationMessage(latestWorkout.withSetDrafts(editedSetsState.value))
                finishValidationMessage = latestMessage
                if (latestMessage == null) onFinishWorkout()
            } finally {
                finishInProgress = false
            }
        }
        return true
    }

    BackHandler(enabled = !finishInProgress) { showBackDialog = true }

    LaunchedEffect(workout.id, workout.startedAt, workout.finishedAt) {
        while (!workout.isFinished) {
            delay(1_000)
            now = Instant.now()
        }
    }
    LaunchedEffect(workout, editedSets) {
        val currentWorkout = workout.withSetDrafts(editedSets)
        if (currentWorkout.hasValidCompletedSet() && !currentWorkout.hasInvalidCompletedSets()) {
            finishValidationMessage = null
        }
    }

    val displayedWorkout = workout.withSetDrafts(editedSets)

    Box(Modifier.fillMaxSize()) {
        ScreenLayout(
            title = stringResource(R.string.workout_title),
            onBack = { if (!finishInProgress) showBackDialog = true },
            actions = {
                Text(
                    text = pluralStringResource(
                        R.plurals.workout_exercise_count,
                        workout.exercises.size,
                        workout.exercises.size,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXSmall)) {
                    Text(
                        text = stringResource(R.string.elapsed_time),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatElapsedTime(workout.duration(now).seconds.coerceAtLeast(0)),
                        style = MaterialTheme.typography.displaySmall,
                    )
                }

                if (displayedWorkout.exercises.isEmpty()) {
                    EmptyWorkoutCard()
                } else {
                    displayedWorkout.exercises.forEach { exercise ->
                        WorkoutExerciseCard(
                            exercise = exercise,
                            weightUnit = weightUnit,
                            lastPerformance = lastPerformance[exercise.exercise.id],
                            finishInProgress = finishInProgress,
                            onSetChanged = ::saveSet,
                            onAddSet = { onAddSet(exercise.id) },
                        )
                    }
                }

                SecondaryButton(
                    R.string.add_exercise,
                    onClick = { showExercisePicker = true },
                    enabled = !finishInProgress,
                )

                finishValidationMessage?.let { message ->
                    Text(
                        text = stringResource(message),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                PrimaryButton(
                    R.string.finish_workout,
                    onClick = { attemptFinish() },
                    enabled = !finishInProgress,
                )
                SecondaryButton(
                    R.string.discard_workout,
                    onClick = { showDiscardDialog = true },
                    enabled = !finishInProgress,
                )
            }
        }

        if (showDiscardDialog) {
            WorkoutModal {
                Text(stringResource(R.string.discard_workout_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.discard_workout_message), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showDiscardDialog = false }, enabled = !finishInProgress) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(onClick = {
                        showDiscardDialog = false
                        onDiscardWorkout()
                    }, enabled = !finishInProgress) { Text(stringResource(R.string.confirm_discard)) }
                }
            }
        }

        if (showBackDialog) {
            WorkoutModal {
                Text(stringResource(R.string.workout_leave_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.workout_leave_message), style = MaterialTheme.typography.bodyMedium)
                finishValidationMessage?.let { message ->
                    Text(
                        text = stringResource(message),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TextButton(onClick = {
                    if (attemptFinish()) showBackDialog = false
                }, enabled = !finishInProgress, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.finish_and_save)) }
                TextButton(onClick = {
                    showBackDialog = false
                    onMinimize()
                }, enabled = !finishInProgress, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.workout_background)) }
                TextButton(onClick = {
                    showBackDialog = false
                    showDiscardDialog = true
                }, enabled = !finishInProgress, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.discard_workout)) }
                TextButton(onClick = { showBackDialog = false }, enabled = !finishInProgress, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.continue_workout))
                }
            }
        }

        if (showExercisePicker) {
            ExercisePickerPopup(
                exercises = exercises,
                onSelect = { exercise ->
                    showExercisePicker = false
                    onAddExercise(exercise)
                },
                onDismiss = { showExercisePicker = false },
            )
        }
    }
}

@Composable
private fun EmptyWorkoutCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = Dimens.spacingLarge,
                vertical = Dimens.spacingXLarge,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.empty_workout_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.empty_workout_message),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun WorkoutModal(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
            .clickable(onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 400.dp).padding(Dimens.spacingLarge),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                content = content,
            )
        }
    }
}

private fun Workout.withSetDrafts(drafts: Map<Long, WorkoutSet>): Workout = copy(
    exercises = exercises.map { exercise ->
        exercise.copy(sets = exercise.sets.map { drafts[it.id] ?: it })
    },
)

@Composable
private fun WorkoutExerciseCard(
    exercise: WorkoutExercise,
    weightUnit: WeightUnit,
    lastPerformance: ExercisePerformance?,
    finishInProgress: Boolean,
    onSetChanged: (WorkoutSet) -> Unit,
    onAddSet: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(Dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = exercise.exercise.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(exerciseTypeLabel(exercise.exercise.type)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            exercise.sets.forEachIndexed { index, set ->
                WorkoutSetRow(
                    setNumber = index + 1,
                    set = set,
                    weightUnit = weightUnit,
                    previousSet = lastPerformance?.sets?.getOrNull(index),
                    bodyweight = exercise.exercise.type == ExerciseType.BODYWEIGHT,
                    exerciseType = exercise.exercise.type,
                    editable = !finishInProgress,
                    onSetChanged = onSetChanged,
                )
            }
            SecondaryButton(R.string.add_set, onAddSet, enabled = !finishInProgress)
        }
    }
}

@Composable
private fun WorkoutSetRow(
    setNumber: Int,
    set: WorkoutSet,
    weightUnit: WeightUnit,
    previousSet: WorkoutSet?,
    bodyweight: Boolean,
    exerciseType: ExerciseType,
    editable: Boolean,
    onSetChanged: (WorkoutSet) -> Unit,
) {
    var repsText by remember(set.id, set.reps) { mutableStateOf(set.reps.toString()) }
    // The field shows the weight in the user's unit; the database always keeps kg.
    var weightText by remember(set.id, set.weightKg, weightUnit) {
        mutableStateOf(formatDisplayWeight(set.weightKg, weightUnit))
    }
    var validationMessage by remember(set.id) { mutableStateOf<Int?>(null) }

    val reps = repsText.toIntOrNull() ?: 0
    val weightInSelectedUnit = weightText.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    val weightKg = if (bodyweight) set.weightKg else weightUnit.toKg(weightInSelectedUnit)
    val draftSet = set.copy(reps = reps, weightKg = weightKg)
    val validCompleted = draftSet.isValidForCompletion(exerciseType)

    val weightUnitLabel = stringResource(weightUnitSymbol(weightUnit))


    LaunchedEffect(set.id, set.isCompleted, validCompleted) {
        if (set.isCompleted && !validCompleted) {
            validationMessage = if (draftSet.reps <= 0) {
                R.string.workout_set_reps_required
            } else {
                R.string.workout_set_weight_required
            }
            onSetChanged(draftSet.copy(isCompleted = false))
        }
    }

    fun reportEditedSet(reps: Int, weightKg: Double) {
        val updated = set.copy(reps = reps, weightKg = weightKg)
        if (set.isCompleted && !updated.isValidForCompletion(exerciseType)) {
            validationMessage = if (reps <= 0) {
                R.string.workout_set_reps_required
            } else {
                R.string.workout_set_weight_required
            }
            onSetChanged(updated.copy(isCompleted = false))
        } else {
            onSetChanged(updated)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Dimens.spacingMedium, vertical = Dimens.spacingSmall),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingXSmall),
        ) {
            // The fields move below the label when both don't fit on one line.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.padding(end = Dimens.spacingSmall),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXSmall),
                ) {
                    Text(
                        text = stringResource(R.string.workout_set_label, setNumber),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    previousSet?.let {
                        val previousPerformance = if (bodyweight) {
                            stringResource(R.string.last_performance_bodyweight, it.reps)
                        } else {
                            stringResource(
                                R.string.last_performance_weighted,
                                it.reps,
                                formatDisplayWeight(it.weightKg, weightUnit),
                                weightUnitLabel
                            )
                        }
                        Text(
                            text = stringResource(R.string.last_performance_label, previousPerformance),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactNumberField(
                        value = repsText,
                        description = stringResource(R.string.set_reps_description, setNumber),
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.width(48.dp),
                        enabled = editable,
                        onValueChange = { value ->
                            if (editable && value.all { it in '0'..'9' }) {
                                repsText = value
                                reportEditedSet(
                                    value.toIntOrNull() ?: 0,
                                    weightKg
                                )
                            }
                        },
                    )
                    Text("×", style = MaterialTheme.typography.bodyMedium)
                    if (bodyweight) {
                        Text(
                            text = stringResource(R.string.reps_unit),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        CompactNumberField(
                            value = weightText,
                            description = stringResource(R.string.set_weight_description, setNumber),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.width(72.dp),
                            enabled = editable,
                            onValueChange = { value ->
                                // Ignore invalid weight text, including more than two decimal places.
                                if (editable && isValidWeightInput(value)) {
                                    weightText = value
                                    val enteredWeight = value.toDoubleOrNull()
                                        ?.takeIf { it.isFinite() }
                                    // isFinite() guards against a huge number of digits becoming Infinity.
                                    if (enteredWeight != null) {
                                        // The user types in their own unit; sets are stored in kg.
                                        reportEditedSet(
                                            reps,
                                            weightUnit.toKg(enteredWeight),
                                        )
                                    }
                                }
                            },
                        )
                        Text(
                            text = weightUnitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    val isChecked = draftSet.isCompleted && validCompleted
                    val completionDescription = stringResource(
                        if (isChecked) {
                            R.string.mark_set_incomplete
                        } else {
                            R.string.mark_set_complete
                        },
                        setNumber,
                    )
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                validationMessage = null
                                onSetChanged(draftSet.copy(isCompleted = false))
                            } else if (draftSet.isValidForCompletion(exerciseType)) {
                                validationMessage = null
                                onSetChanged(draftSet.copy(isCompleted = true))
                            } else {
                                validationMessage = if (reps <= 0) {
                                    R.string.workout_set_reps_required
                                } else {
                                    R.string.workout_set_weight_required
                                }
                            }
                        },
                        modifier = Modifier
                            .size(Dimens.minTouchTarget)
                            .semantics {
                                contentDescription = completionDescription
                            },
                        enabled = editable,
                    )
                }
            }

            validationMessage?.let { message ->
                Text(
                    text = stringResource(message),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun CompactNumberField(
    value: String,
    description: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit,
) {
    Surface(
        modifier = modifier
            .heightIn(min = Dimens.minTouchTarget)
            .semantics { contentDescription = description },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.background,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingXSmall, vertical = Dimens.spacingXSmall),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            ),
            // Centre the number vertically in the field.
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) { innerTextField() }
            },
        )
    }
}

@Preview(name = "Empty workout", showBackground = true)
@Composable
private fun WorkoutScreenEmptyPreview() {
    StrideSetTheme {
        WorkoutScreen(
            workout = Workout(name = "Workout", startedAt = Instant.now()),
            weightUnit = WeightUnit.KILOGRAMS,
            onAddExercise = {},
            onAddSet = {},
            onSetChanged = {},
            onFinishWorkout = {},
            onDiscardWorkout = {},
            onMinimize = {},
        )
    }
}

@Preview(name = "Workout with exercises", showBackground = true)
@Composable
private fun WorkoutScreenPopulatedPreview() {
    StrideSetTheme {
        WorkoutScreen(
            workout = previewWorkout(),
            weightUnit = WeightUnit.KILOGRAMS,
            onAddExercise = {},
            onAddSet = {},
            onSetChanged = {},
            onFinishWorkout = {},
            onDiscardWorkout = {},
            onMinimize = {},
            lastPerformance = previewLastPerformance(),
        )
    }
}

private fun previewWorkout() = Workout(
    name = "Leg day",
    startedAt = Instant.now().minus(Duration.ofMinutes(24)),
    exercises = listOf(
        WorkoutExercise(
            id = 1,
            exercise = ee.ut.cs.mad.strideset.data.model.Exercise(
                id = 1,
                name = "Back squat",
                type = ExerciseType.BARBELL,
            ),
            sets = listOf(
                WorkoutSet(id = 1, reps = 8, weightKg = 80.0, isCompleted = true),
                WorkoutSet(id = 2, reps = 8, weightKg = 80.0),
                WorkoutSet(id = 3, reps = 6, weightKg = 87.5),
            ),
        ),
        WorkoutExercise(
            id = 2,
            exercise = ee.ut.cs.mad.strideset.data.model.Exercise(
                id = 2,
                name = "Pull-up",
                type = ExerciseType.BODYWEIGHT,
            ),
            sets = listOf(
                WorkoutSet(id = 4, reps = 8, weightKg = 0.0),
                WorkoutSet(id = 5, reps = 7, weightKg = 0.0),
            ),
        ),
    ),
)

private fun previewLastPerformance() = mapOf(
    1L to ExercisePerformance(
        exerciseId = 1,
        performedAt = Instant.now().minus(Duration.ofDays(7)),
        sets = listOf(
            WorkoutSet(reps = 8, weightKg = 80.0),
            WorkoutSet(reps = 8, weightKg = 80.0),
            WorkoutSet(reps = 6, weightKg = 85.0),
        ),
    ),
    2L to ExercisePerformance(
        exerciseId = 2,
        performedAt = Instant.now().minus(Duration.ofDays(3)),
        sets = listOf(
            WorkoutSet(reps = 8, weightKg = 0.0),
            WorkoutSet(reps = 7, weightKg = 0.0),
        ),
    ),
)
