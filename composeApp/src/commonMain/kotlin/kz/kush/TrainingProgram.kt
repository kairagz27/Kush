package kz.kush

import kotlin.math.round

internal const val maxProgramWeeks = 52

internal fun localTrainingDay(instant: Long, offset: Int): Long =
    instant.floorDiv(DayMs) + (instant.mod(DayMs) + offset).floorDiv(DayMs)

internal fun trainingDateIso(date: Long): String {
    // Convert the stored local date directly using Gregorian 400-year cycles.
    val marchBased = date + 719_468L
    val era = marchBased.floorDiv(146_097L)
    val dayOfEra = marchBased.mod(146_097L)
    val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100)
    val marchMonth = (5 * dayOfYear + 2) / 153
    val day = dayOfYear - (153 * marchMonth + 2) / 5 + 1
    val month = if (marchMonth < 10) marchMonth + 3 else marchMonth - 9
    val year = yearOfEra + era * 400 + if (month <= 2) 1 else 0
    return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
}

internal data class ProgramSlot(val week: Int, val day: Int) {
    val offset: Int get() = week * 7 + day
}

internal sealed interface ProgramLoad {
    data class Kilograms(val value: Double) : ProgramLoad
    data class Percent(val value: Double) : ProgramLoad
}

internal data class ProgramLift(
    val exerciseId: String, val sets: Int, val minReps: Int, val maxReps: Int, val load: ProgramLoad,
) {
    fun prescribe(maxima: Map<String, Double>): PresetLift? {
        val weight = when (val chosen = load) {
            is ProgramLoad.Kilograms -> chosen.value
            is ProgramLoad.Percent -> {
                if (chosen.value !in 1.0..100.0) return null
                val max = maxima[exerciseId]?.takeIf { it > 0.0 && validTemplateWeight(it) } ?: return null
                round(chosen.value * max) / 100.0
            }
        }
        return PresetLift(exerciseId, sets, minReps, maxReps, startingWeightKg = weight).takeIf(::validTemplateLift)
    }
}

internal data class ProgramDay(val title: String, val lifts: List<ProgramLift>) {
    fun prescribe(maxima: Map<String, Double>): List<PresetLift>? {
        if (lifts.isEmpty()) return null
        return lifts.map { it.prescribe(maxima) ?: return null }
    }
}

internal data class ProgramWeek(val days: Map<Int, ProgramDay> = emptyMap(), val deload: Boolean = false)

internal sealed interface ProgramChange {
    data object Skip : ProgramChange
    data class Move(val date: Long) : ProgramChange
}

internal data class ProgramWorkout(
    val occurrenceKey: String, val slot: ProgramSlot, val title: String, val lifts: List<PresetLift>,
) {
    val prescribedExerciseIds: Set<String> get() = lifts.map { it.exerciseId }.toSet()
}

internal data class TrainingProgram(
    val id: Long, val name: String, val weeks: List<ProgramWeek> = listOf(ProgramWeek()),
    val maxima: Map<String, Double> = emptyMap(), val startsOn: Long? = null,
    val changes: Map<ProgramSlot, ProgramChange> = emptyMap(),
) {
    val slots: List<ProgramSlot> get() = weeks.flatMapIndexed { week, schedule ->
        schedule.days.keys.sorted().map { day -> ProgramSlot(week, day) }
    }

    operator fun get(slot: ProgramSlot): ProgramDay? = weeks.getOrNull(slot.week)?.days?.get(slot.day)

    fun currentWeek(today: Long): Int? = startsOn?.let { start ->
        if (today >= start && today <= start + weeks.size * 7 - 1) ((today - start) / 7).toInt() else null
    }

    fun originalDate(slot: ProgramSlot): Long? = startsOn?.plus(slot.offset)

    fun scheduledDate(slot: ProgramSlot): Long? = when (val change = changes[slot]) {
        ProgramChange.Skip -> null
        is ProgramChange.Move -> change.date
        null -> originalDate(slot)
    }.takeIf { this[slot] != null }

    fun occurrenceKey(slot: ProgramSlot): String? = startsOn?.let { "$id:$it:${slot.week}:${slot.day}" }

    fun workout(slot: ProgramSlot): ProgramWorkout? {
        val occurrence = occurrenceKey(slot) ?: return null
        val day = this[slot] ?: return null
        val lifts = day.prescribe(maxima) ?: return null
        return ProgramWorkout(occurrence, slot, day.title, lifts)
    }

    fun workoutsOn(date: Long, completedOccurrences: Set<String> = emptySet()): List<ProgramWorkout> =
        slots.filter { scheduledDate(it) == date }.mapNotNull(::workout).filterNot { it.occurrenceKey in completedOccurrences }

    fun canStart(): Boolean = slots.isNotEmpty() && slots.all { this[it]?.prescribe(maxima) != null }

    fun canAddDay(slot: ProgramSlot): Boolean {
        val date = originalDate(slot) ?: return true
        return this[slot] != null || slots.none { scheduledDate(it) == date }
    }

    fun editDay(slot: ProgramSlot, day: ProgramDay?, updatedMaxima: Map<String, Double> = maxima): TrainingProgram {
        val week = weeks.getOrNull(slot.week) ?: return this
        if (slot.day !in 0..6 || (day != null && !canAddDay(slot))) return this
        val days = if (day == null) week.days - slot.day else week.days + (slot.day to day)
        return copy(weeks = weeks.mapIndexed { index, old -> if (index == slot.week) week.copy(days = days) else old },
            maxima = updatedMaxima, changes = if (day == null) changes - slot else changes)
    }

    fun appendWeek(from: Int? = null): TrainingProgram {
        if (weeks.size >= maxProgramWeeks) return this
        val next = if (from == null) ProgramWeek() else weeks.getOrNull(from) ?: return this
        return copy(weeks = weeks + next)
    }

    fun canMove(slot: ProgramSlot, date: Long, completedOccurrences: Set<String> = emptySet()): Boolean {
        val first = startsOn ?: return false
        val occurrence = occurrenceKey(slot) ?: return false
        return this[slot] != null && date in first until (first + weeks.size * 7) &&
            occurrence !in completedOccurrences &&
            slots.none { it != slot && scheduledDate(it) == date }
    }

    fun move(slot: ProgramSlot, date: Long, completedOccurrences: Set<String> = emptySet()): TrainingProgram {
        if (!canMove(slot, date, completedOccurrences)) return this
        return copy(changes = if (date == originalDate(slot)) changes - slot else changes + (slot to ProgramChange.Move(date)))
    }

    fun skip(slot: ProgramSlot, completedOccurrences: Set<String> = emptySet()): TrainingProgram {
        val occurrence = occurrenceKey(slot) ?: return this
        if (this[slot] == null || occurrence in completedOccurrences) return this
        return copy(changes = changes + (slot to ProgramChange.Skip))
    }
}

internal data class TrainingPrograms(
    val programs: List<TrainingProgram> = emptyList(), val activeId: Long? = null,
) {
    val active: TrainingProgram? get() = programs.firstOrNull { it.id == activeId }
    val nextId: Long get() = (programs.maxOfOrNull { it.id } ?: 0L) + 1L

    fun save(program: TrainingProgram): TrainingPrograms = copy(programs =
        if (programs.any { it.id == program.id }) programs.map { if (it.id == program.id) program else it }
        else programs + program)

    fun start(program: TrainingProgram, today: Long): TrainingPrograms =
        if (!program.canStart()) this else save(program.copy(startsOn = program.startsOn ?: today)).copy(activeId = program.id)

    fun stop(): TrainingPrograms = copy(activeId = null)
}

internal fun exampleTrainingProgram(id: Long, lang: Language): TrainingProgram {
    fun day(title: String, sets: Int, firstKg: Double, secondKg: Double, first: String, second: String) =
        ProgramDay(title, listOf(ProgramLift(first, sets, 6, 8, ProgramLoad.Kilograms(firstKg)),
            ProgramLift(second, sets, 8, 10, ProgramLoad.Kilograms(secondKg))))
    val main = lang.words("Отыру және жатып көтеру", "Присед и жим", "Squat and bench")
    val pull = lang.words("Тарту және үстіңгі блок", "Тяга и верхний блок", "Deadlift and pulldown")
    val weeks = List(6) { week ->
        val deload = week == 5
        val sets = if (deload) 2 else 3
        val increment = if (deload) -5.0 else week * 2.5
        ProgramWeek(mapOf(0 to day(main, sets, 35 + increment, 25 + increment, "squat", "bench"),
            3 to day(pull, sets, 40 + increment, 30 + increment, "deadlift", "lat-pulldown")), deload)
    }
    return TrainingProgram(id, lang.words("Алты апталық күш бағдарламасы", "Шесть недель силы", "Six weeks of strength"), weeks)
}
