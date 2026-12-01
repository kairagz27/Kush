package kz.kush

internal interface ActiveWorkoutStorage : WorkoutStorage {
    fun loadDraft(): String?
    fun saveDraft(value: String?)
    fun saveCompletedDraft(history: String)
}

private const val draftVersion = "KUSH-D1"

internal fun serializeWorkoutDraft(draft: WorkoutDraft): String = buildString {
    appendLine(draftVersion)
    append(draft.title?.let(::encodeWorkoutText) ?: "-")
    for (movement in draft.exercises) {
        val exercise = movement.exercise
        val aliases = exercise.aliases.takeIf { it.isNotEmpty() }?.joinToString(";", transform = ::encodeWorkoutText)
        val targets = movement.targetReps?.let { "${it.first},${it.last}" }.orEmpty()
        val previous = movement.previous.joinToString(";") { "${it.weightKg},${it.reps}" }
        val rows = movement.rows.joinToString(";") { row ->
            "${row.key},${encodeWorkoutText(row.weight)},${encodeWorkoutText(row.reps)},${row.checked}"
        }
        append('\n')
        append(listOf(exercise.id, encodeWorkoutText(exercise.kk), encodeWorkoutText(exercise.ru),
            encodeWorkoutText(exercise.en), exercise.group.name, exercise.equipment.name, aliases ?: "-",
            encodeWorkoutText(movement.note), movement.restSeconds, targets, movement.nextKey, previous, rows,
        ).joinToString("|"))
    }
}

internal fun readWorkoutDraft(value: String?): WorkoutDraft? {
    if (value.isNullOrEmpty()) return null
    return runCatching {
        val lines = value.split('\n')
        require(lines.size >= 2 && lines[0] == draftVersion)
        val title = lines[1].takeUnless { it == "-" }?.let(::decodeWorkoutText)
        val movements = lines.drop(2).map(::readDraftExercise)
        require(movements.distinctBy { it.exercise.id }.size == movements.size)
        WorkoutDraft(title, movements)
    }.getOrNull()
}

private fun readDraftExercise(value: String): DraftExercise {
    val fields = value.split('|')
    require(fields.size == 13)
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
        require(parts.size == 2)
        LiftSet(id, parts[0].toDouble(), parts[1].toInt())
    }
    val rows = fields[12].split(';').filter(String::isNotEmpty).map { entry ->
        val parts = entry.split(',')
        require(parts.size == 4)
        DraftSet(parts[0].toInt(), decodeWorkoutText(parts[1]), decodeWorkoutText(parts[2]), parts[3].toBooleanStrict())
    }
    require(nextKey > 0 && rows.all { it.key in 1 until nextKey } && rows.distinctBy { it.key }.size == rows.size)
    return DraftExercise(exercise, rows, previous, note, rest, targets, nextKey)
}

internal fun encodeWorkoutText(text: String): String = text.map { it.code.toString(16).padStart(4, '0') }.joinToString("")

internal fun decodeWorkoutText(encoded: String): String {
    require(encoded.length % 4 == 0)
    return encoded.chunked(4).map { it.toInt(16).toChar() }.joinToString("")
}
