package kz.kush

internal enum class PlanWeekday(val full: ProgramLabel, val short: ProgramLabel) {
    MON(ProgramLabel("Дүйсенбі", "Понедельник", "Monday"), ProgramLabel("Дс", "Пн", "Mo")),
    TUE(ProgramLabel("Сейсенбі", "Вторник", "Tuesday"), ProgramLabel("Сс", "Вт", "Tu")),
    WED(ProgramLabel("Сәрсенбі", "Среда", "Wednesday"), ProgramLabel("Ср", "Ср", "We")),
    THU(ProgramLabel("Бейсенбі", "Четверг", "Thursday"), ProgramLabel("Бс", "Чт", "Th")),
    FRI(ProgramLabel("Жұма", "Пятница", "Friday"), ProgramLabel("Жм", "Пт", "Fr")),
    SAT(ProgramLabel("Сенбі", "Суббота", "Saturday"), ProgramLabel("Сб", "Сб", "Sa")),
    SUN(ProgramLabel("Жексенбі", "Воскресенье", "Sunday"), ProgramLabel("Жс", "Вс", "Su")),
}

internal fun localPlanDay(epochMillis: Long, utcOffsetMillis: Int): PlanWeekday {
    // 1970-01-01 was a Thursday. floorDiv also covers dates west of UTC on day zero.
    val localDays = epochMillis.floorDiv(DayMs) + (epochMillis.mod(DayMs) + utcOffsetMillis).floorDiv(DayMs)
    return PlanWeekday.entries[(localDays + 3L).mod(7L).toInt()]
}

internal sealed interface PlanRoutineRef {
    data class Saved(val id: String) : PlanRoutineRef
    data class Preset(val source: PresetTitleRef) : PlanRoutineRef
}

internal data class ScheduledRoutine(val title: String, val lifts: List<PresetLift>)

internal fun PlanRoutineRef.resolve(records: List<LibraryEntry>, lang: Language): ScheduledRoutine? = when (this) {
    is PlanRoutineRef.Saved -> records.firstOrNull { it.id == id && it.kind == LibraryKind.ROUTINE }
        ?.let { ScheduledRoutine(it.visibleLabel(lang), it.routinePlan()) }
    is PlanRoutineRef.Preset -> presetPrograms.firstOrNull { it.id == source.familyId }?.let { family ->
        templateDays(family).firstOrNull { it.id == source.dayId }
    }?.let { ScheduledRoutine(it.title.text(lang), it.lifts) }
}?.takeIf { it.lifts.isNotEmpty() }

internal data class WeeklyPlan(val assignments: Map<PlanWeekday, PlanRoutineRef> = emptyMap()) {
    operator fun get(day: PlanWeekday) = assignments[day]
    fun assign(day: PlanWeekday, routine: PlanRoutineRef?) =
        WeeklyPlan(if (routine == null) assignments - day else assignments + (day to routine))
    fun withoutTemplate(id: String) = WeeklyPlan(assignments.filterValues { it != PlanRoutineRef.Saved(id) })
}

// Isolated from workout history and the pre-existing library format. Store only stable IDs;
// scheduled routines always use the latest title, ordering and per-set overrides from the library.
internal fun serializeWeeklyPlan(plan: WeeklyPlan): String = PlanWeekday.entries.mapNotNull { day ->
    val ref = plan[day] ?: return@mapNotNull null
    val token = when (ref) {
        is PlanRoutineRef.Saved -> "saved:${ref.id}"
        is PlanRoutineRef.Preset -> "preset:${ref.source.token()}"
    }
    "${day.name}|$token"
}.joinToString("\n")

internal fun readWeeklyPlan(raw: String, records: List<LibraryEntry>): WeeklyPlan {
    val result = mutableMapOf<PlanWeekday, PlanRoutineRef>()
    val available = records.filter { it.kind == LibraryKind.ROUTINE && it.routinePlan().isNotEmpty() }.map { it.id }.toSet()
    for (line in raw.lineSequence()) {
        val parts = line.split('|')
        if (parts.size != 2) continue
        val day = PlanWeekday.entries.firstOrNull { it.name == parts[0] } ?: continue
        val token = parts[1]
        val routine = when {
            token.startsWith("saved:") -> token.removePrefix("saved:").takeIf { it in available }?.let { PlanRoutineRef.Saved(it) }
            token.startsWith("preset:") -> readPresetTitleRef(token.removePrefix("preset:"))?.let { PlanRoutineRef.Preset(it) }
            else -> null
        }
        if (routine != null) result[day] = routine
    }
    return WeeklyPlan(result.toMap())
}
