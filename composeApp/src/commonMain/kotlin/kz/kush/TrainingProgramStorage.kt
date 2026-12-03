package kz.kush

private const val trainingProgramVersion = "KUSH-TP1"

internal fun serializeTrainingPrograms(state: TrainingPrograms): String = buildString {
    appendLine(trainingProgramVersion)
    append(state.activeId?.toString().orEmpty())
    for (program in state.programs) {
        val maxima = program.maxima.entries.joinToString(";") { (id, weight) -> "$id,$weight" }
        append("\nP|${program.id}|${encodeWorkoutText(program.name)}|${program.startsOn?.toString().orEmpty()}|$maxima")
        for (week in program.weeks) {
            append("\nW|${week.deload}")
            for ((slot, day) in week.days.toSortedEntries()) {
                val lifts = day.lifts.joinToString(";") { lift ->
                    val load = when (val value = lift.load) {
                        is ProgramLoad.Kilograms -> "kg,${value.value}"
                        is ProgramLoad.Percent -> "pct,${value.value}"
                    }
                    "${lift.exerciseId},${lift.sets},${lift.minReps},${lift.maxReps},$load"
                }
                append("\nD|$slot|${encodeWorkoutText(day.title)}|$lifts")
            }
        }
        for ((slot, change) in program.changes.entries.sortedBy { it.key.offset }) {
            val target = when (change) {
                ProgramChange.Skip -> "skip"
                is ProgramChange.Move -> change.date.toString()
            }
            append("\nC|${slot.week}|${slot.day}|$target")
        }
    }
}

internal fun readTrainingPrograms(value: String): TrainingPrograms {
    val programs = value.split("\nP|")
    val header = programs.first().split('\n')
    if (header.size != 2 || header.first() != trainingProgramVersion) return TrainingPrograms()
    val loaded = programs.drop(1).mapNotNull { runCatching { readTrainingProgram(it) }.getOrNull() }.distinctBy { it.id }
    return TrainingPrograms(loaded, header[1].toLongOrNull()?.takeIf { id -> loaded.any { it.id == id } })
}

private fun readTrainingProgram(value: String): TrainingProgram {
    val lines = value.split('\n')
    val header = lines.first().split('|')
    require(header.size == 4)
    val id = header[0].toLong().also { require(it in 1 until Long.MAX_VALUE) }
    val name = decodeWorkoutText(header[1]).also { require(it.isNotBlank() && it.length <= 64) }
    val start = header[2].takeIf(String::isNotEmpty)?.toLong()?.also { require(it in -4_000_000L..4_000_000L) }
    val maxima = header[3].split(';').filter(String::isNotEmpty).associate { raw ->
        val parts = raw.split(',')
        require(parts.size == 2 && parts[0].matches(Regex("[a-z0-9-]+")))
        parts[0] to parts[1].toDouble().also { require(it > 0.0 && validTemplateWeight(it)) }
    }
    val weeks = mutableListOf<ProgramWeek>()
    val changes = mutableMapOf<ProgramSlot, ProgramChange>()
    for (line in lines.drop(1)) {
        val parts = line.split('|')
        when (parts.first()) {
            "W" -> {
                require(parts.size == 2 && weeks.size < maxProgramWeeks)
                weeks += ProgramWeek(deload = parts[1].toBooleanStrict())
            }
            "D" -> {
                require(parts.size == 4 && weeks.isNotEmpty())
                val day = parts[1].toInt()
                val week = weeks.last()
                require(day in 0..6 && day !in week.days)
                val title = decodeWorkoutText(parts[2]).also { require(it.isNotBlank() && it.length <= 64) }
                val lifts = parts[3].split(';').map { line -> readProgramLift(line, maxima) }
                require(lifts.distinctBy { it.exerciseId }.size == lifts.size)
                weeks[weeks.lastIndex] = week.copy(days = week.days + (day to ProgramDay(title, lifts)))
            }
            "C" -> {
                require(parts.size == 4 && start != null)
                val slot = ProgramSlot(parts[1].toInt(), parts[2].toInt())
                require(weeks.getOrNull(slot.week)?.days?.containsKey(slot.day) == true && slot !in changes)
                changes[slot] = if (parts[3] == "skip") ProgramChange.Skip
                else ProgramChange.Move(parts[3].toLong().also { require(it in start until (start + weeks.size * 7)) })
            }
            else -> error("Unknown training program record")
        }
    }
    require(weeks.isNotEmpty())
    val program = TrainingProgram(id, name, weeks, maxima, start, changes)
    val dates = program.slots.mapNotNull(program::scheduledDate)
    require(dates.distinct().size == dates.size)
    return program
}

private fun readProgramLift(value: String, maxima: Map<String, Double>): ProgramLift {
    val fields = value.split(',')
    require(fields.size == 6)
    val weight = fields[5].toDouble()
    val load = when (fields[4]) {
        "kg" -> ProgramLoad.Kilograms(weight)
        "pct" -> ProgramLoad.Percent(weight)
        else -> error("Unknown training program load")
    }
    val lift = ProgramLift(fields[0], fields[1].toInt(), fields[2].toInt(), fields[3].toInt(), load)
    require(lift.prescribe(maxima) != null)
    return lift
}

private fun <T> Map<Int, T>.toSortedEntries() = entries.sortedBy { it.key }
