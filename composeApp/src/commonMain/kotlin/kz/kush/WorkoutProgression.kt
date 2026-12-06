package kz.kush

import kotlin.math.round

data class SetTarget(val weightKg: Double, val reps: Int) {
    init { require(weightKg in 0.0..2000.0 && reps in 1..1000) }

    internal fun matches(row: DraftSet): Boolean = read(row.weight, row.reps) == this

    internal companion object {
        fun read(weight: String, reps: String): SetTarget? {
            val kg = readWorkoutWeight(weight) ?: return null
            val count = readWorkoutReps(reps) ?: return null
            return SetTarget(kg, count)
        }
    }
}

internal data class ProgressionSuggestion(val targets: List<SetTarget>, val increasesLoad: Boolean)

internal data class WorkingSetHistory(val sets: List<LiftSet>, val plannedCount: Int?) {
    val complete: Boolean get() = plannedCount == sets.size
}

internal fun suggestProgression(
    previous: WorkingSetHistory, workingSetCount: Int, target: IntRange?, stepKg: Double, canIncreaseWeight: Boolean = true,
): ProgressionSuggestion? {
    val sets = previous.sets
    if (target == null || target.isEmpty() || target.first !in 1..1000 || target.last !in 1..1000 ||
        workingSetCount == 0 || sets.size != workingSetCount ||
        sets.any { it.type != SetType.WORKING || it.weightKg > 2000.0 } || stepKg !in 0.01..2000.0) return null

    val weight = sets.first().weightKg
    val higher = round((weight + stepKg) * 100) / 100
    val increase = canIncreaseWeight && previous.complete && weight > 0 && higher <= 2000.0 && higher > weight &&
        sets.all { it.weightKg == weight && it.reps >= target.last }
    val targets = sets.map { set ->
        if (increase) SetTarget(higher, target.first)
        else SetTarget(set.weightKg, (minOf(set.reps, target.last) + 1).coerceIn(target.first, target.last))
    }
    return ProgressionSuggestion(targets, increase)
}

internal fun latestWorkingSets(exerciseId: String, history: List<Workout>): WorkingSetHistory {
    val workout = history.filter { exerciseId in it.plannedWorkingSets || it.sets.any { set -> set.exerciseId == exerciseId } }
        .maxWithOrNull(compareBy<Workout> { it.finishedAt }.thenBy { it.id })
    val sets = workout?.sets.orEmpty().filter { it.exerciseId == exerciseId && it.type == SetType.WORKING }
    return WorkingSetHistory(sets, workout?.plannedWorkingSets?.get(exerciseId))
}

internal fun DraftExercise.workingTargets(suggestion: ProgressionSuggestion): Map<Int, SetTarget> =
    rows.filter { it.type == SetType.WORKING }.zip(suggestion.targets).associate { (row, target) -> row.key to target }

internal fun applyProgression(
    movement: DraftExercise, targets: Map<Int, SetTarget>, recordShazmTarget: Boolean = false,
): DraftExercise {
    if (movement.hasProgramPrescription) return movement
    return movement.copy(rows = movement.rows.map { row ->
        val target = targets[row.key]
        if (row.checked || row.type != SetType.WORKING || target == null) row
        else row.copy(
            weight = displayWeight(target.weightKg),
            reps = target.reps.toString(),
            shazmTarget = if (recordShazmTarget) target else row.shazmTarget,
        )
    })
}

internal fun defaultWeightStep(equipment: Equipment): Double = if (equipment == Equipment.DUMBBELL) 1.0 else 2.5
