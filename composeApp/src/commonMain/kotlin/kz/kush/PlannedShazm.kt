package kz.kush

internal data class PlannedShazmChange(
    val exerciseId: String,
    val setKey: Int,
    val setNumber: Int,
    val before: SetTarget,
    val after: SetTarget,
)

internal data class PlannedShazmProgression(
    val occurrenceKey: String,
    val date: Long,
    val title: String,
    val changes: List<PlannedShazmChange>,
    val signature: String,
) {
    // Moving an occurrence or renaming its routine does not change its training inputs.
    fun matches(current: PlannedShazmProgression?): Boolean = current != null &&
        occurrenceKey == current.occurrenceKey && signature == current.signature && changes == current.changes
}

internal enum class PlannedShazmReason { NO_HISTORY, PROGRAM_PRESCRIPTION, NO_INCREASE }

internal data class PlannedShazmPreview(
    val progression: PlannedShazmProgression? = null,
    val reason: PlannedShazmReason? = null,
)

internal fun plannedShazmPreview(
    workout: PlannedWorkout, draft: WorkoutDraft, history: List<Workout>,
): PlannedShazmPreview {
    val adjustable = draft.exercises.filterNot { it.hasProgramPrescription }
    if (adjustable.isEmpty()) return PlannedShazmPreview(reason = PlannedShazmReason.PROGRAM_PRESCRIPTION)
    val previous = adjustable.associate { it.exercise.id to latestWorkingSets(it.exercise.id, history) }
    val targets = shazmChanges(draft, history, Readiness.READY).associate { it.exercise.id to it.targets }
    val changes = adjustable.flatMap { movement ->
        val id = movement.exercise.id
        val suggested = targets[id] ?: return@flatMap emptyList()
        val lastSets = previous.getValue(id).sets
        movement.rows.filter { it.type == SetType.WORKING }.mapIndexedNotNull { index, row ->
            val after = suggested[row.key] ?: return@mapIndexedNotNull null
            val base = SetTarget.read(row.weight, row.reps) ?: return@mapIndexedNotNull null
            val recorded = lastSets[index]
            // Compare against the recorded working set, keeping a higher template target as the baseline.
            val before = base.copy(reps = maxOf(recorded.reps, base.reps))
            if (after.weightKg <= before.weightKg && after.reps <= before.reps) return@mapIndexedNotNull null
            PlannedShazmChange(id, row.key, index + 1, before, after)
        }
    }
    if (changes.isEmpty()) {
        val comparable = adjustable.any { movement ->
            val last = previous.getValue(movement.exercise.id)
            last.complete && last.sets.size == movement.rows.count { it.type == SetType.WORKING }
        }
        return PlannedShazmPreview(reason = if (comparable) PlannedShazmReason.NO_INCREASE else PlannedShazmReason.NO_HISTORY)
    }

    val signature = buildString {
        // Compare the ordered plan and the actual progression inputs on every start, without localized labels.
        for (lift in workout.lifts) {
            append(lift.exerciseId).append(',').append(lift.sets).append(',').append(lift.minReps).append(',')
                .append(lift.maxReps).append(',').append(lift.startingWeightKg).append(',')
                .append(lift.setWeightsKg.joinToString(":")).append(',').append(lift.setReps.joinToString(":")).append(',')
                .append(lift.supersetGroup).append(';')
        }
        for (movement in draft.exercises) {
            val id = movement.exercise.id
            val latest = previous[id]
            append(id).append(',').append(movement.exercise.equipment.name).append(',').append(latest?.plannedCount)
            latest?.sets?.forEach { set ->
                append(',').append(set.weightKg).append(':').append(set.reps).append(':').append(set.rir)
            }
            append(';')
        }
    }
    return PlannedShazmPreview(PlannedShazmProgression(workout.occurrenceKey, workout.date, workout.title, changes, signature))
}

internal fun applyPlannedShazmProgression(
    saved: PlannedShazmProgression?, workout: PlannedWorkout, draft: WorkoutDraft,
    history: List<Workout>, readiness: Readiness?,
): WorkoutDraft {
    if (saved == null || readiness != Readiness.READY || saved.occurrenceKey != workout.occurrenceKey ||
        !saved.matches(plannedShazmPreview(workout, draft, history).progression)) return draft
    val byExercise = saved.changes.groupBy { it.exerciseId }
    val changes = draft.exercises.mapNotNull { movement ->
        byExercise[movement.exercise.id]?.let { rows ->
            ShazmChange(movement.exercise, rows.associate { it.setKey to it.after })
        }
    }
    return applyShazmChanges(draft, changes)
}

internal const val plannedShazmMarker = "progression|"

internal fun serializePlannedShazmProgression(saved: PlannedShazmProgression): String = buildString {
    append(plannedShazmMarker).append(encodeWorkoutText(saved.occurrenceKey)).append('|').append(saved.date)
        .append('|').append(encodeWorkoutText(saved.title)).append('|').append(encodeWorkoutText(saved.signature)).append('|')
    append(saved.changes.joinToString(";") { change ->
        listOf(change.exerciseId, change.setKey, change.setNumber, change.before.weightKg, change.before.reps,
            change.after.weightKg, change.after.reps).joinToString(",")
    })
}

internal fun readPlannedShazmProgression(line: String): PlannedShazmProgression? = runCatching {
    val parts = line.removePrefix(plannedShazmMarker).split('|')
    require(parts.size == 5)
    val occurrenceKey = decodeWorkoutText(parts[0]).also { require(it.isNotBlank()) }
    val date = parts[1].toLong()
    val title = decodeWorkoutText(parts[2]).also { require(it.isNotBlank()) }
    val signature = decodeWorkoutText(parts[3]).also { require(it.isNotBlank()) }
    val changes = parts[4].split(';').map { raw ->
        val row = raw.split(',')
        require(row.size == 7 && row[0].matches(Regex("[a-z0-9-]+")))
        val setKey = row[1].toInt().also { require(it > 0) }
        val setNumber = row[2].toInt().also { require(it > 0) }
        val before = requireNotNull(SetTarget.read(row[3], row[4]))
        val after = requireNotNull(SetTarget.read(row[5], row[6]))
        PlannedShazmChange(row[0], setKey, setNumber, before, after)
    }
    require(changes.distinctBy { it.exerciseId to it.setKey }.size == changes.size)
    PlannedShazmProgression(occurrenceKey, date, title, changes, signature)
}.getOrNull()
