package ee.ut.cs.mad.strideset.ui

import ee.ut.cs.mad.strideset.R
import ee.ut.cs.mad.strideset.data.model.ExerciseType
import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.toLb

internal fun exerciseTypeLabel(type: ExerciseType): Int = when (type) {
    ExerciseType.BARBELL -> R.string.exercise_type_barbell
    ExerciseType.DUMBBELL -> R.string.exercise_type_dumbbell
    ExerciseType.MACHINE -> R.string.exercise_type_machine
    ExerciseType.CABLE -> R.string.exercise_type_cable
    ExerciseType.BODYWEIGHT -> R.string.exercise_type_bodyweight
    ExerciseType.OTHER -> R.string.exercise_type_other
}

/**
 * Turns a weight into display text with at most two decimal places, e.g. 20.0 -> "20",
 * 1.25 -> "1.25", 44.0924524... -> "44.09". Works for kg and lb alike.
 */
internal fun formatWeight(weight: Double): String {
    // Converting kg to lb gives long decimals (20 kg = 44.0924524... lb).
    // Real plates go down to 0.5 lb or 1.25 kg, so two decimals are enough.
    val rounded = Math.round(weight * 100) / 100.0
    // Show whole numbers without ".0". The result always uses "." so toDouble() can read it back.
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

/**
 * Turns a stored kg value into display text in the user's unit, e.g. 20 kg -> "44.09" in pounds.
 * Weights are always stored in kg, so every screen that shows one should go through here.
 */
internal fun formatDisplayWeight(weightKg: Double, unit: WeightUnit): String =
    formatWeight(unit.toLb(weightKg))

/** The string resource for the short unit label next to a weight: "kg" or "lb". */
internal fun weightUnitSymbol(unit: WeightUnit): Int = when (unit) {
    WeightUnit.KILOGRAMS -> R.string.kilogram_symbol
    WeightUnit.POUNDS -> R.string.pound_symbol
}

/**
 * Checks text typed into a weight field: only digits and one ".", with at most two digits after it
 * (real plates go down to 0.5 lb / 1.25 kg). Empty text is allowed so the field can be cleared while typing.
 * Weight fields ignore a keystroke when this returns false.
 */
internal fun isValidWeightInput(text: String): Boolean {
    for (char in text) {
        if (char !in '0'..'9' && char != '.') return false
    }
    val parts = text.split('.')
    // More than one "." gives more than two parts, e.g. "1.2.3".
    if (parts.size > 2) return false
    // parts[1] is everything after the ".".
    if (parts.size == 2 && parts[1].length > 2) return false
    return true
}

internal fun formatElapsedTime(seconds: Long): String {
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainingSeconds = seconds % 60
    return "%02d:%02d:%02d".format(hours, minutes, remainingSeconds)
}
