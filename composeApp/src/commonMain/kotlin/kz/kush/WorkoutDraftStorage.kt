package kz.kush

internal interface ActiveWorkoutStorage : WorkoutStorage {
    fun loadDraft(): String?
    fun saveDraft(value: String?)
    fun saveCompletedDraft(history: String)
}

private const val firstDraftVersion = "KUSH-D1"
private const val typedDraftVersion = "KUSH-D2"
private const val shazmDraftVersion = "KUSH-D3"

internal fun serializeWorkoutDraft(draft: WorkoutDraft): String = buildString {
    val tracked = draft.exercises.any { movement -> movement.rows.any { it.shazmTarget != null } }
    val extended = tracked || draft.programOccurrenceKey != null || draft.exercises.any { movement ->
        movement.supersetGroup != null || movement.hasProgramPrescription ||
            movement.previous.any { it.type != SetType.WORKING || it.rir != null } ||
            movement.rows.any { it.type != SetType.WORKING || it.rir != null }
    }
    appendLine(when {
        tracked -> shazmDraftVersion
        extended -> typedDraftVersion
        else -> firstDraftVersion
    })
    append(draft.title?.let(::encodeWorkoutText) ?: "-")
    if (extended) append('\n').append(draft.programOccurrenceKey?.let(::encodeWorkoutText) ?: "-")
    for (movement in draft.exercises) {
        val exercise = movement.exercise
        val aliases = exercise.aliases.takeIf { it.isNotEmpty() }?.joinToString(";", transform = ::encodeWorkoutText)
        val targets = movement.targetReps?.let { "${it.first},${it.last}" }.orEmpty()
        val previous = movement.previous.joinToString(";") { set ->
            val base = "${set.weightKg},${set.reps}"
            if (extended) "$base,${set.type.name},${set.rir?.toString().orEmpty()}" else base
        }
        val rows = movement.rows.joinToString(";") { row ->
            val base = "${row.key},${encodeWorkoutText(row.weight)},${encodeWorkoutText(row.reps)},${row.checked}"
            val typed = if (extended) "$base,${row.type.name},${row.rir?.toString().orEmpty()}" else base
            if (tracked) "$typed,${row.shazmTarget?.weightKg ?: ""},${row.shazmTarget?.reps ?: ""}" else typed
        }
        append('\n')
        append(listOf(exercise.id, encodeWorkoutText(exercise.kk), encodeWorkoutText(exercise.ru),
            encodeWorkoutText(exercise.en), exercise.group.name, exercise.equipment.name, aliases ?: "-",
            encodeWorkoutText(movement.note), movement.restSeconds, targets, movement.nextKey, previous, rows,
        ).joinToString("|"))
        if (extended) append('|').append(movement.supersetGroup?.toString().orEmpty())
            .append('|').append(movement.hasProgramPrescription)
    }
}

internal fun readWorkoutDraft(value: String?): WorkoutDraft? {
    if (value.isNullOrEmpty()) return null
    return runCatching {
        val lines = value.split('\n')
        val tracked = lines[0] == shazmDraftVersion
        val extended = tracked || lines[0] == typedDraftVersion
        require((extended || lines[0] == firstDraftVersion) && lines.size >= if (extended) 3 else 2)
        val title = lines[1].takeUnless { it == "-" }?.let(::decodeWorkoutText)
        val occurrence = if (extended) lines[2].takeUnless { it == "-" }?.let(::decodeWorkoutText) else null
        val movements = lines.drop(if (extended) 3 else 2).map { readDraftExercise(it, extended, tracked) }
        require(movements.distinctBy { it.exercise.id }.size == movements.size)
        WorkoutDraft(title, movements, occurrence)
    }.getOrNull()
}

private fun readDraftExercise(value: String, extended: Boolean, tracked: Boolean): DraftExercise {
    val fields = value.split('|')
    require(fields.size == if (extended) 15 else 13)
    val id = fields[0]
    require(id.matches(Regex("[a-z0-9-]+")))
    val aliases = fields[6].takeUnless { it == "-" }?.split(';')?.map(::decodeWorkoutText).orEmpty()
    val exercise = Exercise(id, decodeWorkoutText(fields[1]), decodeWorkoutText(fields[2]),
        decodeWorkoutText(fields[3]), MuscleGroup.valueOf(fields[4]), Equipment.valueOf(fields[5]), aliases)
    val note = decodeWorkoutText(fields[7])
    val rest = fields[8].toInt()
    require(note.length <= 500 && rest in 0..3600)
    val targets = fields[9].takeIf { it.isNotEmpty() }?.let { text ->
        val bounds = text.split(',')
        require(bounds.size == 2)
        val min = bounds[0].toInt()
        val max = bounds[1].toInt()
        require(min > 0 && max >= min)
        min..max
    }
    val nextKey = fields[10].toInt()
    val previous = fields[11].split(';').filter(String::isNotEmpty).map { entry ->
        val parts = entry.split(',')
        require(parts.size == if (extended) 4 else 2)
        val type = if (extended) SetType.valueOf(parts[2]) else SetType.WORKING
        val rir = if (extended) parts[3].takeIf(String::isNotEmpty)?.toInt() else null
        LiftSet(id, parts[0].toDouble(), parts[1].toInt(), type, rir)
    }
    val rows = fields[12].split(';').filter(String::isNotEmpty).map { entry ->
        val parts = entry.split(',')
        require(parts.size == if (tracked) 8 else if (extended) 6 else 4)
        val type = if (extended) SetType.valueOf(parts[4]) else SetType.WORKING
        val rir = if (extended) parts[5].takeIf(String::isNotEmpty)?.toInt() else null
        val target = if (tracked) readStoredSetTarget(parts[6], parts[7]) else null
        DraftSet(parts[0].toInt(), decodeWorkoutText(parts[1]), decodeWorkoutText(parts[2]),
            parts[3].toBooleanStrict(), type, rir, target)
    }
    require(nextKey > 0 && rows.all { it.key in 1 until nextKey } && rows.distinctBy { it.key }.size == rows.size)
    val group = if (extended) fields[13].takeIf(String::isNotEmpty)?.toInt() else null
    require(group == null || group > 0)
    val prescribed = extended && fields[14].toBooleanStrict()
    return DraftExercise(exercise, rows, previous, note, rest, targets, nextKey, group, prescribed)
}

internal fun encodeWorkoutText(text: String): String = text.map { it.code.toString(16).padStart(4, '0') }.joinToString("")

internal fun decodeWorkoutText(encoded: String): String {
    require(encoded.length % 4 == 0)
    return encoded.chunked(4).map { it.toInt(16).toChar() }.joinToString("")
}
