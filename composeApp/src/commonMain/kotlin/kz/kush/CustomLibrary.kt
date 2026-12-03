package kz.kush

internal enum class LibraryKind { PROGRAM, ROUTINE, EXERCISE }
internal data class LibraryEntry(
    val id: String, val kind: LibraryKind, val label: String, val items: List<String> = emptyList(),
    val group: MuscleGroup = MuscleGroup.FULL_BODY, val equipment: Equipment = Equipment.BODYWEIGHT,
    val templateLifts: List<PresetLift> = emptyList(),
    val templateTitleRef: PresetTitleRef? = null,
    val personalTemplateTitle: Boolean = false,
) {
    fun routinePlan(): List<PresetLift> = if (kind != LibraryKind.ROUTINE) emptyList() else if (templateLifts.isNotEmpty()) templateLifts
        else items.map { PresetLift(it, 0, 0, 0) }

    fun exercise(): Exercise? = if (kind == LibraryKind.EXERCISE) Exercise(id, label, label, label, group, equipment) else null
}

internal fun serializeLibrary(entries: List<LibraryEntry>): String = entries.joinToString("\n") { e ->
    val base = "${e.id}|${e.kind.name}|${e.label}|${e.items.joinToString(",")}|${e.group.name}|${e.equipment.name}"
    val plan = e.templateLifts.joinToString(";") {
        val params = "${it.exerciseId},${it.sets},${it.minReps},${it.maxReps}"
        val kg = it.startingWeightKg
        if (it.setWeightsKg.isNotEmpty() || it.setReps.isNotEmpty() || it.supersetGroup != null) {
            val weights = it.setWeightsKg.joinToString(":") { value -> value?.toString() ?: "-" }
            val reps = it.setReps.joinToString(":") { value -> value?.toString() ?: "-" }
            val base = "$params,${kg?.toString().orEmpty()},$weights,$reps"
            it.supersetGroup?.let { group -> "$base,$group" } ?: base
        } else if (kg == null) params else "$params,$kg"
    }
    val titleToken = when {
        e.kind != LibraryKind.ROUTINE -> null
        e.personalTemplateTitle -> "personal"
        else -> e.templateTitleRef?.token()
    }
    when {
        titleToken != null -> "$base|$plan|$titleToken"
        plan.isNotEmpty() -> "$base|$plan"
        else -> base
    }
}

internal fun readLibrary(input: String): List<LibraryEntry> = input.lineSequence().mapNotNull { line ->
    val p = line.split('|')
    if (p.size !in 6..8 || !p[0].matches(Regex("local-[0-9]+")) || p[2].isBlank()) return@mapNotNull null
    runCatching {
        val kind = LibraryKind.valueOf(p[1])
        val items = p[3].split(',').filter { it.isNotBlank() }
        val plan = if (kind != LibraryKind.ROUTINE) emptyList() else p.getOrNull(6).orEmpty().split(';').mapNotNull rowMap@ { raw ->
            val row = raw.split(',')
            if (row.size !in 4..8) return@rowMap null
            val sets = row[1].toIntOrNull() ?: return@rowMap null
            val min = row[2].toIntOrNull() ?: return@rowMap null
            val max = row[3].toIntOrNull() ?: return@rowMap null
            val defaultWeight = row.getOrNull(4).orEmpty().let { text ->
                if (text.isBlank()) null else parseTemplateWeight(text) ?: return@rowMap null
            }
            val weights = decodeSetOverrides(row.getOrNull(5), sets, ::parseTemplateWeight)
            val reps = decodeSetOverrides(row.getOrNull(6), sets) { it.toIntOrNull()?.takeIf { n -> n in 1..999 } }
            val superset = row.getOrNull(7)?.toIntOrNull()?.takeIf { it > 0 }
            PresetLift(row[0], sets, min, max, defaultWeight, weights, reps, superset).takeIf(::validTemplateLift)
        }.distinctBy { it.exerciseId }
        val storedTitle = p.getOrNull(7)?.takeIf { kind == LibraryKind.ROUTINE && it.isNotBlank() }
        val titleRef = readPresetTitleRef(storedTitle)
        LibraryEntry(p[0], kind, p[2], if (plan.isEmpty()) items else plan.map { it.exerciseId },
            MuscleGroup.valueOf(p[4]), Equipment.valueOf(p[5]), plan,
            templateTitleRef = titleRef, personalTemplateTitle = storedTitle != null && titleRef == null)
    }.getOrNull()
}.distinctBy { it.id }.toList()

// Each ":" separated position belongs to that numbered row. "-" inherits the
// lift's original default. A malformed optional list never deletes the lift.
private fun <T : Any> decodeSetOverrides(text: String?, count: Int, parse: (String) -> T?): List<T?> {
    if (text.isNullOrEmpty() || count !in 1..99) return emptyList()
    val tokens = text.split(':')
    if (tokens.size > count) return emptyList()
    val output = mutableListOf<T?>()
    for (token in tokens) {
        if (token == "-") output += null else output += parse(token) ?: return emptyList()
    }
    return output
}

internal fun cleanLibraryName(input: String): String = input.replace('|', ' ').replace('\n', ' ').replace('\r', ' ').trim().take(64)

internal fun LibraryKind.title(lang: Language) = when (this) {
    LibraryKind.PROGRAM -> lang.t("Бағдарлама", "Программа", "Program")
    LibraryKind.ROUTINE -> lang.t("Үлгі", "Шаблон", "Routine")
    LibraryKind.EXERCISE -> lang.t("Жаттығу", "Упражнение", "Exercise")
}

internal fun LibraryKind.description(lang: Language) = when (this) {
    LibraryKind.PROGRAM -> lang.t("Бірнеше үлгіні бағдарламаға біріктір", "Собери программу из своих шаблонов", "Build a program from your routines")
    LibraryKind.ROUTINE -> lang.t("Жаттығуларды қайта қолданылатын үлгіге жина", "Сохрани упражнения для повторных тренировок", "Save exercises for repeat workouts")
    LibraryKind.EXERCISE -> lang.t("Каталогқа өз жаттығуыңды қос", "Добавь своё упражнение в каталог", "Add a custom exercise to the catalog")
}
