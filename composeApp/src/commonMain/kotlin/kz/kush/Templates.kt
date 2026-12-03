package kz.kush

internal fun validTemplateLift(row: PresetLift): Boolean =
    row.exerciseId.matches(Regex("[a-z0-9-]+")) && row.sets in 1..99 &&
        row.minReps in 1..999 && row.maxReps in row.minReps..999 &&
        (row.startingWeightKg == null || validTemplateWeight(row.startingWeightKg)) &&
        row.setWeightsKg.size <= row.sets && row.setWeightsKg.all { it == null || validTemplateWeight(it) } &&
        row.setReps.size <= row.sets && row.setReps.all { it == null || it in 1..999 } &&
        (row.supersetGroup == null || row.supersetGroup > 0)

internal fun validTemplateWeight(kg: Double): Boolean = kg.isFinite() && kg in 0.0..2000.0

internal fun parseTemplateWeight(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf(::validTemplateWeight)

internal fun templateDefaults(exerciseId: String) = PresetLift(exerciseId, 3, 8, 12)

internal fun templateAlternatives(program: PresetProgram): List<PresetDay> {
    if (program.id != "classic-split") return emptyList()
    val chest = program.days.first { it.id == "chest-triceps" }
    val back = program.days.first { it.id == "back-biceps" }
    return listOf(
        PresetDay("chest-biceps", ProgramLabel("Кеуде және бицепс", "Грудь и бицепс", "Chest & Biceps"), chest.lifts.take(3) + listOf(
            PresetLift("db-curl", 3, 10, 15),
            PresetLift("hammer-curl", 2, 10, 15),
        )),
        PresetDay("back-triceps", ProgramLabel("Арқа және трицепс", "Спина и трицепс", "Back & Triceps"), back.lifts.take(3) + listOf(
            PresetLift("rope-pushdown", 3, 10, 15),
            PresetLift("db-overhead-extension", 2, 10, 15),
        )),
    )
}

internal fun templateDays(program: PresetProgram): List<PresetDay> = program.days + templateAlternatives(program)
