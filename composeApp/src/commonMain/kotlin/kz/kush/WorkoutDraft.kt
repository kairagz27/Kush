package kz.kush

internal data class DraftSet(
    val key: Int, val weight: String, val reps: String, val checked: Boolean = false,
    val type: SetType = SetType.WORKING, val rir: Int? = null, val shazmTarget: SetTarget? = null,
) {
    init { require(rir == null || rir in 0..99) }

    fun validLift(exerciseId: String): LiftSet? {
        val kg = readWorkoutWeight(weight) ?: return null
        val count = readWorkoutReps(reps) ?: return null
        return LiftSet(exerciseId, kg, count, type, rir, shazmTarget.takeIf { type == SetType.WORKING })
    }
}

internal fun readWorkoutWeight(value: String): Double? =
    value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..2000.0 }

internal fun readWorkoutReps(value: String): Int? =
    value.trim().toIntOrNull()?.takeIf { it in 1..1000 }

internal data class DraftExercise(
    val exercise: Exercise,
    val rows: List<DraftSet>,
    val previous: List<LiftSet> = emptyList(),
    val note: String = "",
    val restSeconds: Int = 0,
    val targetReps: IntRange? = null,
    val nextKey: Int = rows.size + 1,
    val supersetGroup: Int? = null,
    val hasProgramPrescription: Boolean = false,
) {
    fun update(row: DraftSet): DraftExercise = copy(rows = rows.map { if (it.key == row.key) row else it })
    fun add(afterKey: Int? = null): DraftExercise {
        val index = if (afterKey == null) rows.lastIndex else rows.indexOfFirst { it.key == afterKey }
        val origin = rows.getOrNull(index)
        val new = if (afterKey != null && origin != null) origin.copy(key = nextKey, checked = false, shazmTarget = null)
            else DraftSet(nextKey, origin?.weight ?: "", origin?.reps ?: targetReps?.first?.toString().orEmpty())
        return copy(rows = rows.toMutableList().apply { add(index + 1, new) }, nextKey = nextKey + 1)
    }
    fun remove(key: Int) = copy(rows = rows.filterNot { it.key == key })
}

internal data class WorkoutDraft(
    val title: String? = null, val exercises: List<DraftExercise> = emptyList(),
    val programOccurrenceKey: String? = null,
) {
    val completedSets: List<LiftSet> get() = exercises.flatMap { e -> e.rows.mapNotNull { row ->
        row.takeIf { it.checked }?.validLift(e.exercise.id)
    } }
    val exerciseDetails: Map<String, WorkoutExerciseDetail> get() = exercises.filter { e ->
        e.rows.any { it.checked && it.validLift(e.exercise.id) != null } && (e.note.isNotBlank() || e.restSeconds > 0)
    }.associate { e -> e.exercise.id to WorkoutExerciseDetail(e.note.trim(), e.restSeconds) }
    val plannedWorkingSets: Map<String, Int> get() = exercises.mapNotNull { movement ->
        movement.rows.count { it.type == SetType.WORKING }.takeIf { it > 0 }?.let { movement.exercise.id to it }
    }.toMap()

    val skippedShazmSets: Int get() = exercises.sumOf { movement ->
        movement.rows.count { it.type == SetType.WORKING && it.shazmTarget != null &&
            (!it.checked || it.validLift(movement.exercise.id) == null) }
    }

    fun add(item: DraftExercise): WorkoutDraft = if (exercises.any { it.exercise.id == item.exercise.id }) this else copy(exercises = exercises + item)
    fun update(item: DraftExercise): WorkoutDraft =
        copy(exercises = exercises.map { if (it.exercise.id == item.exercise.id) item else it })
    fun remove(exerciseId: String): WorkoutDraft = copy(exercises = exercises.filterNot { it.exercise.id == exerciseId })
}

internal data class WorkoutExerciseDetail(val note: String = "", val restSeconds: Int = 0) {
    init { require(note.length <= 500 && restSeconds in 0..3600) }
}

internal data class ActiveRest(val exerciseId: String, val rowKey: Int, val until: Long)

internal fun scheduledWorkoutDraft(
    plan: List<PresetLift>, title: String, inventory: List<Exercise>, previousSets: (String) -> List<LiftSet>,
): WorkoutDraft? {
    val movements = plan.mapNotNull { lift ->
        inventory.firstOrNull { it.id == lift.exerciseId }?.let { draftExercise(it, previousSets(it.id), lift) }
    }.distinctBy { it.exercise.id }
    return movements.takeIf { it.isNotEmpty() }?.let { WorkoutDraft(title, it) }
}

internal fun draftExercise(e: Exercise, previous: List<LiftSet>, preset: PresetLift? = null): DraftExercise {
    val range = preset?.takeIf { it.minReps > 0 && it.maxReps >= it.minReps }?.let { it.minReps..it.maxReps }
    val count = preset?.sets?.takeIf { it > 0 } ?: 3
    return DraftExercise(e, List(count) { index ->
        val past = previous.getOrNull(index)
        val configured = preset?.setWeightsKg?.getOrNull(index) ?: preset?.startingWeightKg
        val weight = (configured ?: past?.weightKg)?.let(::displayWeight) ?: if (e.equipment == Equipment.BODYWEIGHT) "0" else ""
        val reps = preset?.setReps?.getOrNull(index) ?: range?.first ?: past?.reps
        DraftSet(index + 1, weight, reps?.toString().orEmpty())
    }, previous, targetReps = range,
        supersetGroup = preset?.supersetGroup, restSeconds = if (preset?.supersetGroup != null) defaultSupersetRestSeconds else 0)
}

internal fun displayWeight(kg: Double): String =
    if (kg % 1.0 == 0.0) kg.toLong().toString() else kg.toString()
