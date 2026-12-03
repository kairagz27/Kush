package kz.kush

internal data class ProgramLabel(val kk:String, val ru:String, val en:String) {
    fun text(language: Language): String = language.words(kk, ru, en)
}
internal data class PresetLift(
    val exerciseId: String, val sets: Int, val minReps: Int, val maxReps: Int,
    val startingWeightKg: Double? = null,
    val setWeightsKg: List<Double?> = emptyList(),
    val setReps: List<Int?> = emptyList(),
    val supersetGroup: Int? = null,
)
internal data class PresetDay(val id:String, val title:ProgramLabel, val lifts:List<PresetLift>)
internal data class PresetProgram(val id:String, val title:ProgramLabel, val description: ProgramLabel, val days:List<PresetDay>)
internal val presetPrograms = listOf(
    PresetProgram("full-body", ProgramLabel("Бүкіл дене", "На всё тело", "Full Body"), ProgramLabel("Әр жаттығуда дененің жоғарғы және төменгі бөлігіне жүктеме түседі.", "Верх и низ тела в каждой тренировке.", "Train both upper and lower body in each session."), listOf(
        PresetDay("a", ProgramLabel("Бүкіл дене A", "Всё тело A", "Full Body A"), listOf(
            PresetLift("squat", 3, 6, 10),
            PresetLift("db-bench", 3, 8, 12),
            PresetLift("seated-cable-row", 3, 8, 12),
            PresetLift("lying-leg-curl", 2, 10, 15),
            PresetLift("cable-crunch", 2, 10, 15),
        )),
        PresetDay("b", ProgramLabel("Бүкіл дене B", "Всё тело B", "Full Body B"), listOf(
            PresetLift("db-rdl", 3, 8, 12),
            PresetLift("db-shoulder-press", 3, 8, 12),
            PresetLift("lat-pulldown", 3, 8, 12),
            PresetLift("leg-press", 2, 10, 15),
            PresetLift("standing-calf-raise", 2, 10, 15),
        )),
        PresetDay("c", ProgramLabel("Бүкіл дене C", "Всё тело C", "Full Body C"), listOf(
            PresetLift("goblet-squat", 3, 8, 12),
            PresetLift("incline-db-bench", 3, 8, 12),
            PresetLift("machine-row", 3, 8, 12),
            PresetLift("seated-leg-curl", 2, 10, 15),
            PresetLift("reverse-crunch", 2, 10, 15),
        )),
    )),
    PresetProgram("upper-lower", ProgramLabel("Жоғарғы / төменгі дене", "Верх / низ", "Upper / Lower"), ProgramLabel("Жоғарғы және төменгі денеге арналған жаттығулар кезектеседі.", "Чередование тренировок на верх и низ тела.", "Alternate upper- and lower-body sessions."), listOf(
        PresetDay("upper-a", ProgramLabel("Жоғарғы дене A", "Верх A", "Upper A"), listOf(
            PresetLift("bench", 3, 6, 10),
            PresetLift("seated-cable-row", 3, 8, 12),
            PresetLift("lat-pulldown", 3, 8, 12),
            PresetLift("db-lateral-raise", 2, 12, 15),
            PresetLift("rope-pushdown", 2, 10, 15),
        )),
        PresetDay("lower-a", ProgramLabel("Төменгі дене A", "Низ A", "Lower A"), listOf(
            PresetLift("squat", 3, 6, 10),
            PresetLift("db-rdl", 3, 8, 12),
            PresetLift("leg-extension", 2, 10, 15),
            PresetLift("standing-calf-raise", 2, 10, 15),
            PresetLift("reverse-crunch", 2, 10, 15),
        )),
        PresetDay("upper-b", ProgramLabel("Жоғарғы дене B", "Верх B", "Upper B"), listOf(
            PresetLift("incline-db-bench", 3, 8, 12),
            PresetLift("db-shoulder-press", 2, 8, 12),
            PresetLift("machine-row", 3, 8, 12),
            PresetLift("assisted-pullup", 2, 8, 12),
            PresetLift("db-curl", 2, 10, 15),
        )),
        PresetDay("lower-b", ProgramLabel("Төменгі дене B", "Низ B", "Lower B"), listOf(
            PresetLift("leg-press", 3, 8, 12),
            PresetLift("barbell-hip-thrust", 3, 8, 12),
            PresetLift("seated-leg-curl", 3, 10, 15),
            PresetLift("seated-calf-raise", 2, 10, 15),
            PresetLift("cable-crunch", 2, 10, 15),
        )),
    )),
    PresetProgram("ppl", ProgramLabel("PPL · Push / Pull / Legs", "PPL · Push / Pull / Legs", "PPL · Push / Pull / Legs"), ProgramLabel("Итеру, тарту және аяққа арналған үш бөлек жаттығу.", "Три отдельные тренировки: жимы, тяги и ноги.", "Three separate sessions for pushing, pulling and legs."), listOf(
        PresetDay("push", ProgramLabel("Итеру", "Жимы", "Push"), listOf(
            PresetLift("bench", 3, 6, 10),
            PresetLift("incline-db-bench", 3, 8, 12),
            PresetLift("db-shoulder-press", 2, 8, 12),
            PresetLift("db-lateral-raise", 3, 12, 15),
            PresetLift("rope-pushdown", 3, 10, 15),
        )),
        PresetDay("pull", ProgramLabel("Тарту", "Тяги", "Pull"), listOf(
            PresetLift("lat-pulldown", 3, 8, 12),
            PresetLift("machine-row", 3, 8, 12),
            PresetLift("db-row", 2, 10, 12),
            PresetLift("reverse-pec-deck", 3, 12, 15),
            PresetLift("db-curl", 3, 10, 15),
        )),
        PresetDay("legs", ProgramLabel("Аяқ", "Ноги", "Legs"), listOf(
            PresetLift("squat", 3, 6, 10),
            PresetLift("rdl", 3, 8, 12),
            PresetLift("leg-press", 2, 8, 12),
            PresetLift("seated-leg-curl", 2, 10, 15),
            PresetLift("standing-calf-raise", 3, 10, 15),
            PresetLift("cable-crunch", 2, 10, 15),
        )),
    )),
    PresetProgram("classic-split", ProgramLabel("Бұлшықет топтары", "Сплит по мышцам", "Classic Split"), ProgramLabel("Төрт күн: кеуде мен трицепс, арқа мен бицепс, аяқ және иық.", "Четыре дня: грудь и трицепс, спина и бицепс, ноги и плечи.", "Four days: chest and triceps, back and biceps, legs, and shoulders."), listOf(
        PresetDay("chest-triceps", ProgramLabel("Кеуде және трицепс", "Грудь и трицепс", "Chest & Triceps"), listOf(
            PresetLift("bench", 3, 6, 10),
            PresetLift("incline-db-bench", 3, 8, 12),
            PresetLift("cable-fly", 2, 12, 15),
            PresetLift("rope-pushdown", 2, 10, 15),
            PresetLift("db-overhead-extension", 2, 10, 15),
        )),
        PresetDay("back-biceps", ProgramLabel("Арқа және бицепс", "Спина и бицепс", "Back & Biceps"), listOf(
            PresetLift("lat-pulldown", 3, 8, 12),
            PresetLift("seated-cable-row", 3, 8, 12),
            PresetLift("db-row", 2, 10, 12),
            PresetLift("db-curl", 3, 10, 15),
            PresetLift("hammer-curl", 2, 10, 15),
        )),
        PresetDay("legs", ProgramLabel("Аяқ", "Ноги", "Legs"), listOf(
            PresetLift("squat", 3, 6, 10),
            PresetLift("rdl", 3, 8, 12),
            PresetLift("leg-press", 2, 8, 12),
            PresetLift("lying-leg-curl", 2, 10, 15),
            PresetLift("seated-calf-raise", 3, 10, 15),
        )),
        PresetDay("shoulders", ProgramLabel("Иық және дене өзегі", "Плечи и кор", "Shoulders & Core"), listOf(
            PresetLift("db-shoulder-press", 3, 8, 12),
            PresetLift("db-lateral-raise", 3, 12, 15),
            PresetLift("reverse-pec-deck", 3, 12, 15),
            PresetLift("cable-crunch", 2, 10, 15),
            PresetLift("reverse-crunch", 2, 10, 15),
        )),
    )),
)
