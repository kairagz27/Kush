package kz.kush

internal data class ExerciseProgressSession(val finishedAt: Long, val workoutId: Long, val sets: List<LiftSet>) {
    val bestWorkingWeight: Double? get() = sets.filter { it.type == SetType.WORKING }.maxOfOrNull { it.weightKg }
    val volumeKg: Double get() = sets.sumOf { it.trainingVolumeKg }
}

internal fun exerciseProgress(exerciseId: String, history: List<Workout>): List<ExerciseProgressSession> =
    history.mapNotNull { workout ->
        val sets = workout.sets.filter { it.exerciseId == exerciseId }
        if (sets.isEmpty()) null else ExerciseProgressSession(workout.finishedAt, workout.id, sets)
    }.sortedWith(compareByDescending<ExerciseProgressSession> { it.finishedAt }.thenByDescending { it.workoutId })

internal fun repRecord(sessions: List<ExerciseProgressSession>, reps: Int): Double? = sessions.asSequence()
    .flatMap { it.sets.asSequence() }
    .filter { it.type == SetType.WORKING && it.reps == reps }
    .maxOfOrNull { it.weightKg }

internal fun estimatedOneRepMax(exercise: Exercise, sessions: List<ExerciseProgressSession>): Double? {
    if (exercise.equipment !in setOf(Equipment.BARBELL, Equipment.DUMBBELL, Equipment.KETTLEBELL, Equipment.MACHINE) ||
        exercise.id == "kb-swing") return null
    return sessions.asSequence().flatMap { it.sets.asSequence() }
        .filter { it.type == SetType.WORKING && it.weightKg > 0 && it.reps in 1..10 }
        .maxOfOrNull { if (it.reps == 1) it.weightKg else it.weightKg * (1 + it.reps / 30.0) }
}
