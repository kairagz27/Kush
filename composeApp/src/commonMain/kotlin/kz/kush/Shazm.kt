package kz.kush

internal enum class CheckInLevel { LOW, MEDIUM, HIGH }
internal enum class MealStatus { READY, NOT_YET, UNSURE }
internal enum class Readiness { EASY, STEADY, READY }
internal enum class WorkoutFeeling { HARDER, NORMAL, BETTER }

internal data class CheckInAnswers(
    val sleepHours: Double, val rested: CheckInLevel, val energy: CheckInLevel,
    val soreness: CheckInLevel, val mood: CheckInLevel, val meal: MealStatus,
) {
    init { require(sleepHours in 0.0..24.0) }

    // Conservative product rules. The journal, not this check-in, determines the proposed load.
    val readiness: Readiness get() = when {
        sleepHours <= 5 || rested == CheckInLevel.LOW || energy == CheckInLevel.LOW || soreness == CheckInLevel.HIGH ->
            Readiness.EASY
        rested == CheckInLevel.HIGH && energy == CheckInLevel.HIGH && soreness == CheckInLevel.LOW &&
            mood != CheckInLevel.LOW && meal == MealStatus.READY -> Readiness.READY
        else -> Readiness.STEADY
    }
}

internal data class CheckIn(
    val at: Long, val answers: CheckInAnswers? = null, val feeling: WorkoutFeeling? = null,
)

internal data class ShazmState(
    val enabled: Boolean? = null, val days: Map<Long, CheckIn> = emptyMap(),
    val plannedProgression: PlannedShazmProgression? = null,
) {
    fun record(day: Long, checkIn: CheckIn): ShazmState =
        copy(days = (days + (day to checkIn)).entries.sortedBy { it.key }.takeLast(90).associate { it.toPair() })

    fun savePlanned(progression: PlannedShazmProgression): ShazmState =
        if (plannedProgression == progression) this else copy(plannedProgression = progression)

    fun removePlanned(occurrenceKey: String): ShazmState =
        if (plannedProgression?.occurrenceKey == occurrenceKey) copy(plannedProgression = null) else this

    fun similarDays(day: Long, readiness: Readiness): CheckInHistory? {
        val outcomes = days.filter { (date, checkIn) -> date < day && checkIn.answers?.readiness == readiness }
            .values.mapNotNull { it.feeling }
        if (outcomes.size < 5) return null
        return CheckInHistory(outcomes.count { it != WorkoutFeeling.HARDER }, outcomes.size)
    }
}

internal data class CheckInHistory(val normalOrBetter: Int, val total: Int)

internal fun serializeShazm(state: ShazmState): String = buildString {
    append("KUSH-SHAZM1|").append(state.enabled?.toString().orEmpty())
    for ((day, checkIn) in state.days.toList().sortedBy { it.first }) {
        append('\n').append(day).append('|').append(checkIn.at)
        val answers = checkIn.answers ?: continue
        append('|').append(answers.sleepHours).append('|').append(answers.rested.name)
        append('|').append(answers.energy.name).append('|').append(answers.soreness.name)
        append('|').append(answers.mood.name).append('|').append(answers.meal.name)
        append('|').append(checkIn.feeling?.name.orEmpty())
    }
    state.plannedProgression?.let { append('\n').append(serializePlannedShazmProgression(it)) }
}

internal fun readShazm(raw: String): ShazmState {
    val lines = raw.lineSequence().iterator()
    if (!lines.hasNext()) return ShazmState()
    val header = lines.next().split('|')
    if (header.size != 2 || header[0] != "KUSH-SHAZM1") return ShazmState()
    var state = ShazmState(header[1].toBooleanStrictOrNull())
    for (line in lines) {
        if (line.startsWith(plannedShazmMarker)) {
            readPlannedShazmProgression(line)?.let { state = state.savePlanned(it) }
            continue
        }
        val row = line.split('|')
        if (row.size != 2 && row.size != 9) continue
        val day = row[0].toLongOrNull() ?: continue
        val at = row[1].toLongOrNull()?.takeIf { it >= 0 } ?: continue
        val checkIn = if (row.size == 2) CheckIn(at) else {
            val sleep = row[2].toDoubleOrNull()?.takeIf { it in 0.0..24.0 } ?: continue
            val rested = CheckInLevel.entries.firstOrNull { it.name == row[3] } ?: continue
            val energy = CheckInLevel.entries.firstOrNull { it.name == row[4] } ?: continue
            val soreness = CheckInLevel.entries.firstOrNull { it.name == row[5] } ?: continue
            val mood = CheckInLevel.entries.firstOrNull { it.name == row[6] } ?: continue
            val meal = MealStatus.entries.firstOrNull { it.name == row[7] } ?: continue
            val feeling = WorkoutFeeling.entries.firstOrNull { it.name == row[8] }
            CheckIn(at, CheckInAnswers(sleep, rested, energy, soreness, mood, meal), feeling)
        }
        state = state.record(day, checkIn)
    }
    return state
}

internal data class ShazmChange(
    val exercise: Exercise, val targets: Map<Int, SetTarget>,
)

internal fun shazmChanges(draft: WorkoutDraft, history: List<Workout>, readiness: Readiness): List<ShazmChange> {
    if (readiness != Readiness.READY) return emptyList()
    return draft.exercises.mapNotNull { movement ->
        if (movement.hasProgramPrescription) return@mapNotNull null
        val rows = movement.rows.filter { it.type == SetType.WORKING }
        val previous = latestWorkingSets(movement.exercise.id, history)
        if (!previous.complete) return@mapNotNull null
        val suggestion = suggestProgression(previous, rows.size, movement.targetReps,
            defaultWeightStep(movement.exercise.equipment), canIncreaseWeight =
                movement.exercise.equipment != Equipment.BODYWEIGHT &&
                    movement.exercise.id != "assisted-pullup" && previous.sets.none { it.rir == 0 })
            ?: return@mapNotNull null

        // Preserve custom weights and completed sets. Propose changes only against a comparable prior set.
        val targets = rows.zip(previous.sets.zip(suggestion.targets)).mapNotNull { (row, planned) ->
            if (row.checked) return@mapNotNull null
            val current = SetTarget.read(row.weight, row.reps) ?: return@mapNotNull null
            val (past, target) = planned
            val improves = current.weightKg == past.weightKg &&
                (target.weightKg > current.weightKg || target.weightKg == current.weightKg && target.reps > current.reps)
            if (improves) row.key to target else null
        }.toMap()
        if (targets.isEmpty()) null else ShazmChange(movement.exercise, targets)
    }
}

internal fun applyShazmChanges(draft: WorkoutDraft, changes: List<ShazmChange>): WorkoutDraft {
    val byExercise = changes.associateBy { it.exercise.id }
    return draft.copy(exercises = draft.exercises.map { movement ->
        val targets = byExercise[movement.exercise.id]?.targets
        if (targets == null) movement else applyProgression(movement, targets, recordShazmTarget = true)
    })
}
