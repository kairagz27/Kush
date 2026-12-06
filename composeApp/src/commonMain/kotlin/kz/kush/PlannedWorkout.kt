package kz.kush

internal sealed interface PlannedWorkoutSource {
    data class Weekly(val weekday: PlanWeekday, val ref: PlanRoutineRef) : PlannedWorkoutSource
    data class Program(val programId: Long, val slot: ProgramSlot) : PlannedWorkoutSource
}

internal data class PlannedWorkout(
    val occurrenceKey: String,
    val date: Long,
    val title: String,
    val lifts: List<PresetLift>,
    val source: PlannedWorkoutSource,
) {
    val prescribedExerciseIds: Set<String> get() =
        if (source is PlannedWorkoutSource.Program) lifts.mapTo(mutableSetOf()) { it.exerciseId } else emptySet()

    fun draft(inventory: List<Exercise>, previousSets: (String) -> List<LiftSet>): WorkoutDraft? =
        scheduledWorkoutDraft(lifts, title, inventory, previousSets)?.let { draft ->
            val prescribed = prescribedExerciseIds
            draft.copy(programOccurrenceKey = occurrenceKey, exercises = draft.exercises.map {
                it.copy(hasProgramPrescription = it.exercise.id in prescribed)
            })
        }
}

internal fun weeklyPlanWorkout(
    date: Long, plan: WeeklyPlan, records: List<LibraryEntry>, lang: Language,
): PlannedWorkout? {
    val weekday = planWeekday(date)
    val ref = plan[weekday] ?: return null
    return ref.resolve(records, lang)?.onDate(date, weekday, ref)
}

private fun ScheduledRoutine.onDate(date: Long, weekday: PlanWeekday, ref: PlanRoutineRef): PlannedWorkout =
    PlannedWorkout("weekly:$date:${ref.token()}", date, title, lifts, PlannedWorkoutSource.Weekly(weekday, ref))

internal fun programPlanWorkout(program: TrainingProgram, workout: ProgramWorkout): PlannedWorkout? =
    program.scheduledDate(workout.slot)?.let { date ->
        PlannedWorkout(workout.occurrenceKey, date, workout.title, workout.lifts,
            PlannedWorkoutSource.Program(program.id, workout.slot))
    }

private fun activeProgramWorkouts(
    programs: TrainingPrograms, today: Long, completedOccurrences: Set<String>, availableExerciseIds: Set<String>?,
): List<PlannedWorkout> {
    val active = programs.active ?: return emptyList()
    return active.slots.mapNotNull { slot ->
        val workout = active.workout(slot) ?: return@mapNotNull null
        if (workout.occurrenceKey in completedOccurrences ||
            availableExerciseIds?.containsAll(workout.prescribedExerciseIds) == false) return@mapNotNull null
        programPlanWorkout(active, workout)?.takeIf { it.date >= today }
    }
}

internal fun nextPlannedWorkout(
    today: Long, weeklyPlan: WeeklyPlan, trainingPrograms: TrainingPrograms, records: List<LibraryEntry>,
    lang: Language, completedOccurrences: Set<String>, availableExerciseIds: Set<String>? = null,
    exerciseId: String? = null,
): PlannedWorkout? {
    if (exerciseId != null && availableExerciseIds?.contains(exerciseId) == false) return null
    fun includesExercise(lifts: List<PresetLift>) = exerciseId == null || lifts.any { it.exerciseId == exerciseId }
    val program = activeProgramWorkouts(trainingPrograms, today, completedOccurrences, availableExerciseIds)
        .filter { includesExercise(it.lifts) }.minByOrNull { it.date }
    val weekly = weeklyPlan.assignments.mapNotNull { (weekday, ref) ->
        val routine = ref.resolve(records, lang) ?: return@mapNotNull null
        if (!includesExercise(routine.lifts) ||
            availableExerciseIds != null && routine.lifts.none { it.exerciseId in availableExerciseIds }) null
        else weekday to (ref to routine)
    }.toMap()
    if (weekly.isEmpty()) return program

    // The repeating plan resumes after the active program, including its rest days.
    val active = trainingPrograms.active
    val nextWeekly = generateSequence(today) { it + 1 }.takeWhile { program == null || it < program.date }
        .firstNotNullOfOrNull { date ->
            if (active?.currentWeek(date) != null) return@firstNotNullOfOrNull null
            val weekday = planWeekday(date)
            val (ref, routine) = weekly[weekday] ?: return@firstNotNullOfOrNull null
            routine.onDate(date, weekday, ref).takeUnless { it.occurrenceKey in completedOccurrences }
        }
    return nextWeekly ?: program
}

internal fun findPlannedWorkout(
    occurrenceKey: String, date: Long, today: Long, weeklyPlan: WeeklyPlan, trainingPrograms: TrainingPrograms,
    records: List<LibraryEntry>, lang: Language, completedOccurrences: Set<String>,
    availableExerciseIds: Set<String>? = null,
): PlannedWorkout? {
    if (occurrenceKey in completedOccurrences) return null
    if (!occurrenceKey.startsWith("weekly:")) return activeProgramWorkouts(trainingPrograms, today,
        completedOccurrences, availableExerciseIds).firstOrNull { it.occurrenceKey == occurrenceKey }
    if (date < today || trainingPrograms.active?.currentWeek(date) != null) return null
    return weeklyPlanWorkout(date, weeklyPlan, records, lang)?.takeIf { workout ->
        workout.occurrenceKey == occurrenceKey &&
            (availableExerciseIds == null || workout.lifts.any { it.exerciseId in availableExerciseIds })
    }
}
