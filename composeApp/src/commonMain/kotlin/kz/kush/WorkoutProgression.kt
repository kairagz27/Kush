package kz.kush

import kotlin.math.round

internal data class ProgressionSuggestion(val weightKg: Double, val reps: List<Int>, val increasesLoad: Boolean)

internal data class WorkingSetHistory(val sets: List<LiftSet>, val plannedCount: Int?) {
    val complete: Boolean get() = plannedCount == sets.size
}

internal fun suggestProgression(
    previous: WorkingSetHistory,
    workingSetCount: Int,
    target: IntRange?,
    stepKg: Double,
): ProgressionSuggestion? {
    val previousWorkingSets = previous.sets
    if (target == null || target.isEmpty() || workingSetCount < 1 || previousWorkingSets.size != workingSetCount ||
        !stepKg.isFinite() || stepKg !in 0.01..2000.0) return null
    val weight = previousWorkingSets.first().weightKg
    if (previousWorkingSets.any { it.type != SetType.WORKING || it.weightKg != weight }) return null
    val higher = round((weight + stepKg) * 100) / 100
    val increase = previous.complete && weight > 0 && higher in weight..2000.0 && higher > weight &&
        previousWorkingSets.all { it.reps >= target.last }
    val reps = if (increase) List(workingSetCount) { target.first } else previousWorkingSets.map {
        (it.reps + 1).coerceIn(target.first, target.last)
    }
    return ProgressionSuggestion(if (increase) higher else weight, reps, increase)
}

internal fun latestWorkingSets(exerciseId: String, history: List<Workout>): WorkingSetHistory {
    val workout = history.filter { exerciseId in it.plannedWorkingSets || it.sets.any { set -> set.exerciseId == exerciseId } }
        .maxWithOrNull(compareBy<Workout> { it.finishedAt }.thenBy { it.id })
    val sets = workout?.sets.orEmpty().filter { it.exerciseId == exerciseId && it.type == SetType.WORKING }
    return WorkingSetHistory(sets, workout?.plannedWorkingSets?.get(exerciseId))
}

internal fun applyProgression(movement: DraftExercise, weightKg: Double, reps: List<Int>): DraftExercise {
    if (movement.hasProgramPrescription) return movement
    var workingIndex = 0
    return movement.copy(rows = movement.rows.map { row ->
        if (row.type != SetType.WORKING) row else {
            val rowReps = reps.getOrNull(workingIndex++)
            if (row.checked || rowReps == null) row else row.copy(weight = displayWeight(weightKg), reps = rowReps.toString())
        }
    })
}
