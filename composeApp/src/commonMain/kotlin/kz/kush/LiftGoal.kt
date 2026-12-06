package kz.kush

internal data class LiftGoal(val exerciseId: String, val target: SetTarget)

internal data class LiftGoalProgress(val last: LiftSet?, val bestAtTargetReps: LiftSet?) {
    fun reached(goal: LiftGoal): Boolean = bestAtTargetReps?.let { it.weightKg >= goal.target.weightKg } == true
}

internal fun LiftGoal.progress(history: List<Workout>): LiftGoalProgress {
    val sessions = exerciseProgress(exerciseId, history)
    val order = compareBy<LiftSet> { it.weightKg }.thenBy { it.reps }
    val last = sessions.firstOrNull { session -> session.sets.any { it.type == SetType.WORKING } }
        ?.sets?.filter { it.type == SetType.WORKING }?.maxWithOrNull(order)
    val best = sessions.asSequence().flatMap { it.sets.asSequence() }
        .filter { it.type == SetType.WORKING && it.reps >= target.reps }.maxWithOrNull(order)
    return LiftGoalProgress(last, best)
}

internal fun serializeLiftGoal(goal: LiftGoal?): String =
    goal?.let { "${it.exerciseId}|${it.target.weightKg}|${it.target.reps}" }.orEmpty()

internal fun readLiftGoal(value: String): LiftGoal? {
    val parts = value.split('|')
    if (parts.size != 3 || !parts[0].matches(Regex("[a-z0-9-]+"))) return null
    val target = SetTarget.read(parts[1], parts[2]) ?: return null
    return LiftGoal(parts[0], target)
}
