package kz.kush

// Browsing regions from Kush 0.1.7, separate from the stored workout/catalog schema.
internal enum class ExerciseRegion(val kk: String, val ru: String, val en: String) {
    CHEST("Кеуде", "Грудь", "Chest"),
    BICEPS("Бицепс", "Бицепс", "Biceps"),
    TRICEPS("Трицепс", "Трицепс", "Triceps"),
    BACK("Арқа", "Спина", "Back"),
    SHOULDERS("Иық", "Плечи", "Shoulders"),
    ABS("Іш бұлшықеттері", "Пресс", "Abs"),
    QUADS("Санның алдыңғы бөлігі", "Квадрицепсы", "Quads"),
    HAMSTRINGS("Санның артқы бөлігі", "Задняя часть бедра", "Hamstrings"),
    GLUTES("Бөксе", "Ягодицы", "Glutes"),
    CALVES("Балтыр", "Икры", "Calves"),
    FULL_BODY("Бүкіл дене", "Всё тело", "Full body");

    fun label(lang: Language) = lang.words(kk, ru, en)

    companion object {
        private val biceps = setOf("db-curl", "barbell-curl", "ez-curl", "hammer-curl", "incline-db-curl", "preacher-curl", "cable-curl")
        private val hamstrings = setOf("lying-leg-curl", "seated-leg-curl", "rdl", "db-rdl", "single-leg-rdl")
        private val calves = setOf("standing-calf-raise", "seated-calf-raise")

        fun of(e: Exercise): ExerciseRegion? = when (e.group) {
            MuscleGroup.CHEST -> CHEST
            MuscleGroup.BACK -> BACK
            MuscleGroup.SHOULDERS -> SHOULDERS
            MuscleGroup.CORE -> ABS
            MuscleGroup.GLUTES -> GLUTES
            MuscleGroup.FULL_BODY -> FULL_BODY
            MuscleGroup.LEGS -> when {
                e.id in hamstrings -> HAMSTRINGS
                e.id in calves -> CALVES
                e.id.startsWith("local-") -> null
                else -> QUADS
            }
            MuscleGroup.ARMS -> when {
                e.id in biceps -> BICEPS
                e.id.startsWith("local-") -> null
                else -> TRICEPS
            }
        }
    }
}

internal enum class ExerciseOrder {
    NAME, RECENT;
    fun label(lang: Language): String = when (this) {
        NAME -> lang.words("Атауы бойынша", "По названию", "By name")
        RECENT -> lang.words("Жақында орындалған", "Недавние", "Recent")
    }
}

private fun alphabetKey(label: String, lang: Language): String {
    val alphabet = when (lang) {
        Language.RU -> "абвгдеёжзийклмнопрстуфхцчшщъыьэюя"
        Language.KK -> "аәбвгғдеёжзийкқлмнңоөпрстуұүфхһцчшщъыіьэюя"
        Language.EN -> "abcdefghijklmnopqrstuvwxyz"
    }
    return label.lowercase().map { c ->
        val index = alphabet.indexOf(c)
        if (index >= 0) ('a'.code + index).toChar() else if (c.isLetter()) ('\u0100'.code + c.code % 128).toChar() else c
    }.joinToString("")
}

internal fun exerciseOrderKey(label: String, lang: Language): String = alphabetKey(label, lang)

internal fun browseExercises(
    inventory: List<Exercise>, query: String, region: ExerciseRegion?, equipment: Equipment?, onlyFavorites: Boolean,
    favorites: Set<String>, order: ExerciseOrder, lang: Language, history: List<Workout>,
): List<Exercise> {
    val recentRank = if (order == ExerciseOrder.RECENT)
        history.sortedByDescending { it.finishedAt }.flatMap { it.sets.asReversed() }
            .map { it.exerciseId }.distinct().withIndex().associate { it.value to it.index }
    else emptyMap()
    return filterExercises(query, null, equipment, onlyFavorites, favorites, inventory)
        .asSequence().filter { region == null || ExerciseRegion.of(it) == region }
        .sortedWith(compareBy<Exercise> { recentRank[it.id] ?: Int.MAX_VALUE }
            .thenBy { alphabetKey(it.name(lang), lang) }.thenBy { it.id }).toList()
}
