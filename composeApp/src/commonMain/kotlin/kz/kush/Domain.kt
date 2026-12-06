package kz.kush

enum class Language { KK, RU, EN }

enum class MuscleGroup { CHEST, BACK, LEGS, SHOULDERS, ARMS, CORE, GLUTES, FULL_BODY }
enum class Equipment { BARBELL, DUMBBELL, MACHINE, BODYWEIGHT, CABLE, KETTLEBELL, BAND }

fun MuscleGroup.title(lang: Language): String = when (this) {
    MuscleGroup.CHEST -> lang.words("Кеуде", "Грудь", "Chest")
    MuscleGroup.BACK -> lang.words("Арқа", "Спина", "Back")
    MuscleGroup.LEGS -> lang.words("Аяқ", "Ноги", "Legs")
    MuscleGroup.SHOULDERS -> lang.words("Иық", "Плечи", "Shoulders")
    MuscleGroup.ARMS -> lang.words("Қол", "Руки", "Arms")
    MuscleGroup.CORE -> lang.words("Кор", "Кор", "Core")
    MuscleGroup.GLUTES -> lang.words("Бөксе", "Ягодицы", "Glutes")
    MuscleGroup.FULL_BODY -> lang.words("Бүкіл дене", "Всё тело", "Full body")
}

fun Equipment.title(lang: Language): String = when (this) {
    Equipment.BARBELL -> lang.words("Штанга", "Штанга", "Barbell")
    Equipment.DUMBBELL -> lang.words("Гантель", "Гантели", "Dumbbells")
    Equipment.MACHINE -> lang.words("Тренажер", "Тренажёр", "Machine")
    Equipment.BODYWEIGHT -> lang.words("Дене салмағы", "Свой вес", "Bodyweight")
    Equipment.CABLE -> lang.words("Блок", "Блок", "Cable")
    Equipment.BAND -> lang.words("Резеңке таспа", "Резинка", "Resistance band")
    Equipment.KETTLEBELL -> lang.words("Гір", "Гиря", "Kettlebell")
}

internal fun Language.words(kk: String, ru: String, en: String) = when (this) {
    Language.KK -> kk
    Language.RU -> ru
    Language.EN -> en
}

data class Exercise(val id: String, val kk: String, val ru: String, val en: String,
    val group: MuscleGroup = MuscleGroup.FULL_BODY, val equipment: Equipment = Equipment.BODYWEIGHT,
    val aliases: List<String> = emptyList()) {
    fun name(language: Language): String = when (language) {
        Language.KK -> kk
        Language.RU -> ru
        Language.EN -> en
    }
    fun matches(query: String): Boolean {
        val terms = searchText(query).split(' ').filter { it.isNotEmpty() }
        return (listOf(kk, ru, en) + aliases).any { label ->
            val words = searchText(label).split(' ')
            terms.all { term -> words.any { it.startsWith(term) } }
        }
    }

    private fun searchText(value: String): String =
        value.lowercase().replace('ё', 'е').map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").trim()
}

// Names, aliases, equipment and muscle classifications from the exact Kush 0.1.7 release.
val exercises = listOf(
    Exercise("bench", "Жатып штанга көтеру", "Жим штанги лёжа", "Barbell bench press", MuscleGroup.CHEST, Equipment.BARBELL, listOf("жим лежа", "жим горизонтальный", "flat bench")),
    Exercise("squat", "Штангамен отырып тұру", "Присед со штангой", "Barbell squat", MuscleGroup.LEGS, Equipment.BARBELL, listOf("приседания со штангой", "back squat")),
    Exercise("deadlift", "Штанганы еденнен тарту", "Становая тяга", "Deadlift", MuscleGroup.FULL_BODY, Equipment.BARBELL, listOf("становая классика", "conventional deadlift")),
    Exercise("pullup", "Кермеге тартылу", "Подтягивания", "Pull-up", MuscleGroup.BACK, Equipment.BODYWEIGHT, listOf("турник", "тартылу", "pullup")),
    Exercise("db-curl", "Гантельмен қолды бүгу", "Сгибание рук с гантелями", "Dumbbell curl", MuscleGroup.ARMS, Equipment.DUMBBELL, listOf("подъём гантелей на бицепс", "db bicep curl")),
    Exercise("leg-press", "Аяқпен платформаны итеру", "Жим ногами", "Leg press", MuscleGroup.LEGS, Equipment.MACHINE, listOf("жим платформы")),
    Exercise("lat-pulldown", "Жоғарғы блокты тарту", "Тяга верхнего блока", "Lat pulldown", MuscleGroup.BACK, Equipment.CABLE, listOf("вертикальная тяга", "тяга блока к груди")),
    Exercise("db-row", "Гантельді белге тарту", "Тяга гантели к поясу", "Dumbbell row", MuscleGroup.BACK, Equipment.DUMBBELL, listOf("тяга гантели одной рукой", "one-arm db row")),
    Exercise("overhead-press", "Штанганы бастан жоғары көтеру", "Жим штанги стоя", "Barbell overhead press", MuscleGroup.SHOULDERS, Equipment.BARBELL, listOf("армейский жим", "OHP", "military press")),
    Exercise("pushup", "Еденнен қолды бүгіп-жазу", "Отжимания от пола", "Push-up", MuscleGroup.CHEST, Equipment.BODYWEIGHT, listOf("отжимания", "pushup")),
    Exercise("incline-bench", "Көлбеу орындықта жатып штанга көтеру", "Жим штанги на наклонной скамье", "Incline barbell bench press", MuscleGroup.CHEST, Equipment.BARBELL, listOf("жим на наклонной", "incline bench")),
    Exercise("db-bench", "Жатып гантель көтеру", "Жим гантелей лёжа", "Dumbbell bench press", MuscleGroup.CHEST, Equipment.DUMBBELL, listOf("горизонтальный жим гантелей", "flat dumbbell press")),
    Exercise("incline-db-bench", "Көлбеу орындықта жатып гантель көтеру", "Жим гантелей на наклонной скамье", "Incline dumbbell press", MuscleGroup.CHEST, Equipment.DUMBBELL, listOf("наклонный жим гантелей", "incline db press")),
    Exercise("db-fly", "Жатып гантельді екі жаққа ашу", "Разведение гантелей лёжа", "Dumbbell fly", MuscleGroup.CHEST, Equipment.DUMBBELL, listOf("разводка с гантелями", "db flye")),
    Exercise("cable-fly", "Кроссоверде қолды кеуде алдына жинау", "Сведение рук в кроссовере", "Cable fly", MuscleGroup.CHEST, Equipment.CABLE, listOf("кроссовер на грудь", "cable crossover")),
    Exercise("pec-deck", "Тренажёрда қолды кеуде алдына жинау", "Сведение рук в тренажёре", "Pec deck fly", MuscleGroup.CHEST, Equipment.MACHINE, listOf("бабочка на грудь", "machine fly")),
    Exercise("machine-chest-press", "Тренажёрда кеудеден итеру", "Жим от груди в тренажёре", "Machine chest press", MuscleGroup.CHEST, Equipment.MACHINE, listOf("жим в грудном тренажёре", "seated chest press")),
    Exercise("chest-dip", "Қоссырықта алға еңкейіп қолды бүгіп-жазу", "Отжимания на брусьях с наклоном", "Chest dip", MuscleGroup.CHEST, Equipment.BODYWEIGHT, listOf("брусья на грудь", "chest-biased dips")),
    Exercise("chinup", "Кермеге алақанды өзіңе қаратып тартылу", "Подтягивания обратным хватом", "Chin-up", MuscleGroup.BACK, Equipment.BODYWEIGHT, listOf("подтягивания снизу", "underhand pull-up", "chinup")),
    Exercise("assisted-pullup", "Қарсы салмақты тренажёрда кермеге тартылу", "Подтягивания в гравитроне", "Assisted pull-up", MuscleGroup.BACK, Equipment.MACHINE, listOf("гравитрон", "assisted chin machine")),
    Exercise("barbell-row", "Еңкейіп штанганы белге тарту", "Тяга штанги в наклоне", "Bent-over barbell row", MuscleGroup.BACK, Equipment.BARBELL, listOf("тяга штанги к поясу", "bent over row")),
    Exercise("tbar-row", "Т-грифті белге тарту", "Тяга Т-грифа", "T-bar row", MuscleGroup.BACK, Equipment.BARBELL, listOf("тяга т грифа", "landmine row")),
    Exercise("seated-cable-row", "Отырып төменгі блокты белге тарту", "Горизонтальная тяга блока сидя", "Seated cable row", MuscleGroup.BACK, Equipment.CABLE, listOf("тяга нижнего блока", "low pulley row")),
    Exercise("machine-row", "Тірекке кеудені тіреп тренажёр тұтқасын тарту", "Тяга в тренажёре с упором грудью", "Chest-supported machine row", MuscleGroup.BACK, Equipment.MACHINE, listOf("горизонтальная тяга в тренажёре", "machine chest supported row")),
    Exercise("straight-arm-pulldown", "Қолды бүкпей жоғарғы блокты төмен тарту", "Тяга верхнего блока прямыми руками", "Straight-arm pulldown", MuscleGroup.BACK, Equipment.CABLE, listOf("пуловер в кроссовере", "cable pullover")),
    Exercise("inverted-row", "Аласа кермеде жатып тартылу", "Австралийские подтягивания", "Inverted row", MuscleGroup.BACK, Equipment.BODYWEIGHT, listOf("горизонтальные подтягивания", "bodyweight row")),
    Exercise("back-extension", "Рим орындығында денені жазу", "Гиперэкстензия", "Back extension", MuscleGroup.BACK, Equipment.BODYWEIGHT, listOf("гиперы", "roman chair extension")),
    Exercise("db-shoulder-press", "Отырып гантельді бастан жоғары көтеру", "Жим гантелей сидя", "Seated dumbbell shoulder press", MuscleGroup.SHOULDERS, Equipment.DUMBBELL, listOf("жим гантелей над головой", "db overhead press")),
    Exercise("arnold-press", "Арнольд жимі", "Жим Арнольда", "Arnold press", MuscleGroup.SHOULDERS, Equipment.DUMBBELL, listOf("жим гантелей с поворотом")),
    Exercise("machine-shoulder-press", "Тренажёрда иықтан жоғары итеру", "Жим на плечи в тренажёре", "Machine shoulder press", MuscleGroup.SHOULDERS, Equipment.MACHINE, listOf("машинный жим сидя")),
    Exercise("db-lateral-raise", "Гантельді екі жаққа көтеру", "Подъём гантелей через стороны", "Dumbbell lateral raise", MuscleGroup.SHOULDERS, Equipment.DUMBBELL, listOf("махи гантелями в стороны", "side raises")),
    Exercise("cable-lateral-raise", "Төменгі блоктың тұтқасын бір жаққа көтеру", "Мах в сторону в кроссовере", "Cable lateral raise", MuscleGroup.SHOULDERS, Equipment.CABLE, listOf("отведение руки в блоке", "cable side raise")),
    Exercise("db-front-raise", "Гантельді алға көтеру", "Подъём гантелей перед собой", "Dumbbell front raise", MuscleGroup.SHOULDERS, Equipment.DUMBBELL, listOf("махи перед собой", "front delt raise")),
    Exercise("reverse-db-fly", "Еңкейіп гантельді екі жаққа көтеру", "Разведение гантелей в наклоне", "Dumbbell reverse fly", MuscleGroup.SHOULDERS, Equipment.DUMBBELL, listOf("махи на заднюю дельту", "rear delt fly")),
    Exercise("reverse-pec-deck", "Тренажёрда қолды артқа қарай ашу", "Обратная бабочка", "Reverse pec deck", MuscleGroup.SHOULDERS, Equipment.MACHINE, listOf("обратное разведение в тренажёре", "machine rear delt fly")),
    Exercise("face-pull", "Блоктағы арқанды бетке қарай тарту", "Тяга каната к лицу", "Face pull", MuscleGroup.SHOULDERS, Equipment.CABLE, listOf("фейс пул", "rope face pull")),
    Exercise("band-pull-apart", "Резеңке таспаны екі жаққа керу", "Разведение рук с резинкой перед собой", "Band pull-apart", MuscleGroup.SHOULDERS, Equipment.BAND, listOf("разведение с эспандером", "band pull apart")),
    Exercise("barbell-curl", "Штангамен қолды бүгу", "Сгибание рук со штангой", "Barbell curl", MuscleGroup.ARMS, Equipment.BARBELL, listOf("подъём штанги на бицепс", "barbell biceps curl")),
    Exercise("ez-curl", "EZ-грифпен қолды бүгу", "Сгибание рук с EZ-грифом", "EZ-bar curl", MuscleGroup.ARMS, Equipment.BARBELL, listOf("подъём изогнутого грифа на бицепс", "ez curl")),
    Exercise("hammer-curl", "Гантельді тік ұстап қолды бүгу", "Молотковые сгибания", "Hammer curl", MuscleGroup.ARMS, Equipment.DUMBBELL, listOf("молотки", "neutral grip curls")),
    Exercise("incline-db-curl", "Көлбеу орындықта отырып гантельмен қолды бүгу", "Сгибание рук с гантелями на наклонной скамье", "Incline dumbbell curl", MuscleGroup.ARMS, Equipment.DUMBBELL, listOf("бицепс на наклонной", "incline db curl")),
    Exercise("preacher-curl", "Скотт орындығында EZ-грифпен қолды бүгу", "Сгибание рук с EZ-грифом на скамье Скотта", "EZ-bar preacher curl", MuscleGroup.ARMS, Equipment.BARBELL, listOf("подъём на скамье Скотта", "scott curl")),
    Exercise("cable-curl", "Төменгі блокта қолды бүгу", "Сгибание рук на нижнем блоке", "Cable curl", MuscleGroup.ARMS, Equipment.CABLE, listOf("бицепс в кроссовере", "low cable biceps curl")),
    Exercise("rope-pushdown", "Арқан тұтқамен қолды төмен жазу", "Разгибание рук с канатом на блоке", "Rope triceps pushdown", MuscleGroup.ARMS, Equipment.CABLE, listOf("канат на трицепс", "rope pressdown")),
    Exercise("overhead-cable-extension", "Блоктағы арқанды желке тұсынан жоғары көтеріп қолды жазу", "Разгибание рук из-за головы с канатом", "Overhead cable triceps extension", MuscleGroup.ARMS, Equipment.CABLE, listOf("трицепс из-за головы в блоке", "overhead rope extension")),
    Exercise("skullcrusher", "Жатып EZ-грифпен қолды жазу", "Французский жим лёжа с EZ-грифом", "EZ-bar skull crusher", MuscleGroup.ARMS, Equipment.BARBELL, listOf("скалл крашер", "lying triceps extension")),
    Exercise("db-overhead-extension", "Гантельді желке тұсынан көтеріп қолды жазу", "Разгибание рук с гантелью из-за головы", "Overhead dumbbell triceps extension", MuscleGroup.ARMS, Equipment.DUMBBELL, listOf("французский жим с гантелью сидя", "dumbbell overhead extension")),
    Exercise("close-grip-bench", "Жатып штанганы тар ұстап көтеру", "Жим штанги лёжа узким хватом", "Close-grip bench press", MuscleGroup.ARMS, Equipment.BARBELL, listOf("узкий жим", "close grip bench")),
    Exercise("triceps-dip", "Қоссырықта денені тік ұстап қолды бүгіп-жазу", "Отжимания на брусьях на трицепс", "Triceps dip", MuscleGroup.ARMS, Equipment.BODYWEIGHT, listOf("брусья на трицепс", "upright dips")),
    Exercise("front-squat", "Штанганы иықтың алдына қойып отырып тұру", "Фронтальный присед со штангой", "Front squat", MuscleGroup.LEGS, Equipment.BARBELL, listOf("присед со штангой на груди")),
    Exercise("goblet-squat", "Гантельді кеуде алдында ұстап отырып тұру", "Гоблет-присед с гантелью", "Dumbbell goblet squat", MuscleGroup.LEGS, Equipment.DUMBBELL, listOf("кубковый присед", "goblet squat")),
    Exercise("air-squat", "Салмақсыз отырып тұру", "Приседания без веса", "Bodyweight squat", MuscleGroup.LEGS, Equipment.BODYWEIGHT, listOf("воздушный присед", "air squat")),
    Exercise("hack-squat", "Гакк-тренажёрда отырып тұру", "Гакк-присед", "Hack squat", MuscleGroup.LEGS, Equipment.MACHINE, listOf("гак машина", "hack machine")),
    Exercise("smith-squat", "Смит тренажёрында отырып тұру", "Присед в тренажёре Смита", "Smith machine squat", MuscleGroup.LEGS, Equipment.MACHINE, listOf("присед в смите")),
    Exercise("db-reverse-lunge", "Гантель ұстап артқа адымдау", "Обратные выпады с гантелями", "Dumbbell reverse lunge", MuscleGroup.LEGS, Equipment.DUMBBELL, listOf("выпады назад", "db backward lunge")),
    Exercise("walking-lunge", "Алға адымдап кезекпен тізе бүгу", "Ходьба выпадами без веса", "Bodyweight walking lunge", MuscleGroup.LEGS, Equipment.BODYWEIGHT, listOf("выпады в движении", "walking lunges")),
    Exercise("bulgarian-split-squat", "Артқы аяқты орындыққа қойып гантельмен отырып тұру", "Болгарские сплит-приседы с гантелями", "Dumbbell Bulgarian split squat", MuscleGroup.LEGS, Equipment.DUMBBELL, listOf("болгарские выпады", "rear foot elevated split squat", "RFESS")),
    Exercise("leg-extension", "Тренажёрда отырып тізені жазу", "Разгибание ног в тренажёре", "Leg extension", MuscleGroup.LEGS, Equipment.MACHINE, listOf("разгибание ног сидя")),
    Exercise("lying-leg-curl", "Тренажёрда жатып тізені бүгу", "Сгибание ног лёжа", "Lying leg curl", MuscleGroup.LEGS, Equipment.MACHINE, listOf("сгибание ног в тренажёре лёжа", "prone hamstring curl")),
    Exercise("seated-leg-curl", "Тренажёрда отырып тізені бүгу", "Сгибание ног сидя", "Seated leg curl", MuscleGroup.LEGS, Equipment.MACHINE, listOf("тренажёр на заднюю поверхность бедра сидя", "seated hamstring curl")),
    Exercise("rdl", "Штангамен румын тартуы", "Румынская тяга со штангой", "Barbell Romanian deadlift", MuscleGroup.LEGS, Equipment.BARBELL, listOf("RDL", "румынка", "румынская становая")),
    Exercise("db-rdl", "Гантельмен румын тартуы", "Румынская тяга с гантелями", "Dumbbell Romanian deadlift", MuscleGroup.LEGS, Equipment.DUMBBELL, listOf("db rdl", "румынка с гантелями")),
    Exercise("single-leg-rdl", "Бір аяқта тұрып гантельмен румын тартуы", "Румынская тяга на одной ноге с гантелью", "Single-leg dumbbell Romanian deadlift", MuscleGroup.LEGS, Equipment.DUMBBELL, listOf("одноногая румынская тяга", "single leg rdl")),
    Exercise("standing-calf-raise", "Тренажёрда тік тұрып аяқ ұшына көтерілу", "Подъём на носки стоя в тренажёре", "Standing machine calf raise", MuscleGroup.LEGS, Equipment.MACHINE, listOf("икры стоя", "standing calf press")),
    Exercise("seated-calf-raise", "Тренажёрда отырып өкшені көтеру", "Подъём на носки сидя в тренажёре", "Seated machine calf raise", MuscleGroup.LEGS, Equipment.MACHINE, listOf("икры сидя", "seated calf press")),
    Exercise("barbell-hip-thrust", "Жауырынды орындыққа тіреп, штангамен жамбасты көтеру", "Ягодичный мост со штангой с опорой", "Barbell hip thrust", MuscleGroup.GLUTES, Equipment.BARBELL, listOf("хип траст", "хиптраст", "hip thrust")),
    Exercise("glute-bridge", "Еденде жатып жамбасты көтеру", "Ягодичный мостик на полу", "Bodyweight glute bridge", MuscleGroup.GLUTES, Equipment.BODYWEIGHT, listOf("мост на ягодицы", "floor hip bridge")),
    Exercise("single-leg-glute-bridge", "Еденде жатып бір аяқпен жамбасты көтеру", "Ягодичный мостик на одной ноге", "Single-leg glute bridge", MuscleGroup.GLUTES, Equipment.BODYWEIGHT, listOf("односторонний ягодичный мост", "single leg hip bridge")),
    Exercise("cable-kickback", "Төменгі блокта аяқты артқа сермеу", "Отведение ноги назад в кроссовере", "Cable glute kickback", MuscleGroup.GLUTES, Equipment.CABLE, listOf("кикбэк на ягодицы", "cable kickback")),
    Exercise("hip-abduction", "Тренажёрда отырып тізені екі жаққа ашу", "Разведение ног в тренажёре", "Machine hip abduction", MuscleGroup.GLUTES, Equipment.MACHINE, listOf("тренажёр на отведение бёдер", "hip abductor")),
    Exercise("band-lateral-walk", "Резеңке таспамен жанға адымдау", "Боковые шаги с резинкой", "Lateral band walk", MuscleGroup.GLUTES, Equipment.BAND, listOf("краб с резинкой", "band side steps")),
    Exercise("db-step-up", "Гантель ұстап тұғырға көтерілу", "Зашагивания на тумбу с гантелями", "Dumbbell step-up", MuscleGroup.GLUTES, Equipment.DUMBBELL, listOf("подъём на опору с гантелями", "db box step-up")),
    Exercise("crunch", "Жатып жауырынды еденнен көтеру", "Скручивания на полу", "Crunch", MuscleGroup.CORE, Equipment.BODYWEIGHT, listOf("скручивания на пресс", "ab crunch")),
    Exercise("reverse-crunch", "Жатып тізені кеудеге қарай тартып жамбасты көтеру", "Обратные скручивания", "Reverse crunch", MuscleGroup.CORE, Equipment.BODYWEIGHT, listOf("обратный кранч")),
    Exercise("cable-crunch", "Тізерлеп, блоктағы арқанмен алға бүгілу", "Скручивания на верхнем блоке", "Cable crunch", MuscleGroup.CORE, Equipment.CABLE, listOf("молитва на блоке", "kneeling cable crunch")),
    Exercise("hanging-knee-raise", "Кермеге асылып тізені көтеру", "Подъём коленей в висе", "Hanging knee raise", MuscleGroup.CORE, Equipment.BODYWEIGHT, listOf("колени в висе")),
    Exercise("hanging-leg-raise", "Кермеге асылып тік аяқты көтеру", "Подъём прямых ног в висе", "Hanging leg raise", MuscleGroup.CORE, Equipment.BODYWEIGHT, listOf("подъём ног на турнике")),
    Exercise("bicycle-crunch", "Жатып шынтақты қарсы тізеге кезек тигізу", "Велосипед на пресс", "Bicycle crunch", MuscleGroup.CORE, Equipment.BODYWEIGHT, listOf("велосипедные скручивания")),
    Exercise("dead-bug", "Арқамен жатып қарсы қол мен аяқты кезек созу", "Мёртвый жук", "Dead bug", MuscleGroup.CORE, Equipment.BODYWEIGHT, listOf("мёртвый жук на пресс", "deadbug")),
    Exercise("pallof-press", "Жаннан тартқан блокты кеудеден алға итеру", "Жим Паллофа на блоке", "Cable Pallof press", MuscleGroup.CORE, Equipment.CABLE, listOf("антивращение на блоке", "pallof press")),
    Exercise("sumo-deadlift", "Аяқты кең қойып штанганы еденнен тарту", "Становая тяга сумо", "Sumo deadlift", MuscleGroup.FULL_BODY, Equipment.BARBELL, listOf("становая с широкой постановкой")),
    Exercise("kb-swing", "Гірді алға сермеу", "Махи гирей", "Kettlebell swing", MuscleGroup.FULL_BODY, Equipment.KETTLEBELL, listOf("свинг с гирей", "kb swing")),
    Exercise("kb-clean-press", "Гірді иыққа алып, бастан жоғары көтеру", "Взятие гири на грудь и жим", "Kettlebell clean and press", MuscleGroup.FULL_BODY, Equipment.KETTLEBELL, listOf("подъём гири на грудь с жимом", "kb clean and press")),
    Exercise("db-thruster", "Гантельмен отырып тұрып, бастан жоғары көтеру", "Трастеры с гантелями", "Dumbbell thruster", MuscleGroup.FULL_BODY, Equipment.DUMBBELL, listOf("выбросы гантелей", "db squat to press")),
    Exercise("burpee", "Тіреніп жатып тұрып секіру", "Бёрпи", "Burpee", MuscleGroup.FULL_BODY, Equipment.BODYWEIGHT, listOf("бурпи", "burpees")),
)

fun filterExercises(query: String, group: MuscleGroup?, equipment: Equipment?, favoriteOnly: Boolean, favorites: Set<String>, inventory: List<Exercise> = exercises): List<Exercise> =
    inventory.filter { it.matches(query) && (group == null || it.group == group) &&
        (equipment == null || it.equipment == equipment) && (!favoriteOnly || it.id in favorites) }

internal const val DayMs = 86_400_000L

internal fun volumeSeries(history: List<Workout>, now: Long, days: Int): List<Double> {
    require(days > 0)
    val today = now / DayMs
    val earliest = today - (days - 1)
    val values = DoubleArray(days)
    history.forEach { workout ->
        val index = workout.finishedAt / DayMs - earliest
        if (index in 0L until days.toLong() && workout.finishedAt <= now) {
            values[index.toInt()] += workout.sets.sumOf { it.trainingVolumeKg }
        }
    }
    return values.toList()
}

enum class SetType { WORKING, WARMUP, DROP }

data class LiftSet(
    val exerciseId: String, val weightKg: Double, val reps: Int,
    val type: SetType = SetType.WORKING, val rir: Int? = null, val shazmTarget: SetTarget? = null,
) {
    init {
        require(exerciseId.matches(Regex("[a-z0-9-]+")))
        require(weightKg.isFinite() && weightKg >= 0)
        require(reps > 0)
        require(rir == null || rir in 0..99)
        require(shazmTarget == null || type == SetType.WORKING)
    }

    internal val trainingVolumeKg: Double get() = if (type == SetType.WARMUP) 0.0 else weightKg * reps
}

data class Workout internal constructor(
    val id: Long, val finishedAt: Long, val sets: List<LiftSet>,
    internal val title: String?, internal val exerciseDetails: Map<String, WorkoutExerciseDetail>,
    internal val programOccurrenceKey: String? = null,
    internal val plannedWorkingSets: Map<String, Int> = emptyMap(),
    internal val skippedShazmSets: Int = 0,
    internal val shazmEffort: ShazmEffort? = null,
) {
    internal val hasShazmResult get() = skippedShazmSets > 0 || sets.any { it.shazmTarget != null }

    constructor(id: Long, finishedAt: Long, sets: List<LiftSet>) : this(id, finishedAt, sets, null, emptyMap())
}

interface WorkoutStorage {
    fun load(): String?
    fun save(value: String)
}

class WorkoutLog(private val storage: WorkoutStorage) {
    private data class StoredHistory(val workouts: List<Workout>, val lastId: Long)

    private val draftStorage = storage as? ActiveWorkoutStorage
    private var published = decode(storage.load())
    private val workouts get() = published.workouts
    val history: List<Workout> get() = workouts.map { it.copy(sets = it.sets.toList()) }

    internal var activeDraft = readWorkoutDraft(draftStorage?.loadDraft())
        private set

    internal fun reloadFromStorage() {
        val nextHistory = decode(storage.load())
        val nextDraft = readWorkoutDraft(draftStorage?.loadDraft())
        published = nextHistory
        activeDraft = nextDraft
    }

    internal fun saveDraft(draft: WorkoutDraft?) {
        if (draft == activeDraft) return
        draftStorage?.saveDraft(draft?.let(::serializeWorkoutDraft))
        activeDraft = draft
    }

    internal fun finishDraft(now: Long): Workout? {
        val draft = activeDraft ?: return null
        val sets = draft.completedSets
        if (sets.isEmpty()) return null
        val save = draftStorage?.let { it::saveCompletedDraft } ?: storage::save
        val workout = finish(sets, now, draft.title, draft.exerciseDetails, draft.programOccurrenceKey,
            draft.plannedWorkingSets, draft.skippedShazmSets, save)
        activeDraft = null
        return workout
    }

    fun lastSets(exerciseId: String): List<LiftSet> =
        workouts.firstOrNull { workout -> workout.sets.any { it.exerciseId == exerciseId && it.type == SetType.WORKING } }
            ?.sets.orEmpty().filter { it.exerciseId == exerciseId && it.type == SetType.WORKING }
            .map { if (it.shazmTarget == null) it else it.copy(shazmTarget = null) }

    fun finish(sets: List<LiftSet>, now: Long): Workout = finish(sets, now, null, emptyMap())

    internal fun finish(sets: List<LiftSet>, now: Long, title: String?, details: Map<String, WorkoutExerciseDetail>): Workout =
        finish(sets, now, title, details, null, emptyMap(), 0, storage::save)

    internal fun updateWorkout(id: Long, title: String?, finishedAt: Long, sets: List<LiftSet>): Workout? {
        val original = workouts.firstOrNull { it.id == id } ?: return null
        require(finishedAt >= 0 && sets.isNotEmpty())
        require(title == null || title.length <= 100)
        val exerciseIds = sets.mapTo(mutableSetOf()) { it.exerciseId }
        val updated = original.copy(
            finishedAt = finishedAt,
            title = title?.trim()?.takeIf(String::isNotEmpty),
            sets = sets.toList(),
            exerciseDetails = original.exerciseDetails.filterKeys { it in exerciseIds },
            shazmEffort = original.shazmEffort.takeIf { sets.any { lift -> lift.shazmTarget != null } },
        )
        if (updated != original) {
            val next = workouts.map { if (it.id == id) updated else it }
            saveHistory(next, published.lastId, storage::save)
        }
        return updated
    }

    internal fun rateShazm(id: Long, effort: ShazmEffort): Boolean {
        val workout = workouts.firstOrNull { it.id == id && it.sets.any { set -> set.shazmTarget != null } }
            ?: return false
        if (workout.shazmEffort == effort) return true
        val next = workouts.map { if (it.id == id) it.copy(shazmEffort = effort) else it }
        saveHistory(next, published.lastId, storage::save)
        return true
    }

    internal fun deleteWorkout(id: Long): Boolean {
        val next = workouts.filterNot { it.id == id }
        if (next.size == workouts.size) return false
        saveHistory(next, published.lastId, storage::save)
        return true
    }

    private fun finish(
        sets: List<LiftSet>, now: Long, title: String?, details: Map<String, WorkoutExerciseDetail>,
        programOccurrenceKey: String?, plannedWorkingSets: Map<String, Int>, skippedShazmSets: Int,
        save: (String) -> Unit,
    ): Workout {
        require(now >= 0)
        require(sets.isNotEmpty())
        check(published.lastId < Long.MAX_VALUE)
        val ids = sets.map { it.exerciseId }.toSet()
        require(details.keys.all(ids::contains))
        val workout = Workout(published.lastId + 1L, now, sets.toList(), title?.take(100), details.toMap(),
            programOccurrenceKey, plannedWorkingSets, skippedShazmSets)
        saveHistory(workouts + workout, workout.id, save)
        return workout.copy(sets = workout.sets.toList())
    }

    private fun saveHistory(items: List<Workout>, lastId: Long, save: (String) -> Unit) {
        val ordered = items.sortedWith(compareByDescending<Workout> { it.finishedAt }.thenByDescending { it.id })
        save(encode(ordered, lastId))
        published = StoredHistory(ordered, lastId)
    }

    fun challengeProgress(sinceMillis: Long, untilMillis: Long, goal: Int): Int {
        require(sinceMillis <= untilMillis)
        require(goal > 0)
        return workouts.count { it.finishedAt >= sinceMillis && it.finishedAt < untilMillis }.coerceAtMost(goal)
    }

    fun bestSet(exerciseId: String): LiftSet? = workouts.asSequence().flatMap { it.sets.asSequence() }
        .filter { it.exerciseId == exerciseId && it.type == SetType.WORKING }
        .maxWithOrNull(compareBy<LiftSet> { it.weightKg }.thenBy { it.reps })

    private fun encode(items: List<Workout>, lastId: Long): String {
        val keepLastId = lastId > (items.maxOfOrNull { it.id } ?: 0L)
        val tracked = items.any { it.hasShazmResult }
        val counted = tracked || keepLastId || items.any { it.plannedWorkingSets.isNotEmpty() }
        val typed = counted || items.any { workout -> workout.programOccurrenceKey != null ||
            workout.sets.any { it.type != SetType.WORKING || it.rir != null } }
        val version = when {
            tracked -> "KUSH6|$lastId"
            keepLastId -> "KUSH5|$lastId"
            counted -> "KUSH4"
            typed -> "KUSH3"
            else -> "KUSH2"
        }
        return items.joinToString("\n", prefix = "$version\n") { workout ->
            val sets = workout.sets.joinToString(";") { set ->
                val base = "${set.exerciseId},${set.weightKg},${set.reps}"
                val typedSet = if (typed) "$base,${set.type.name},${set.rir?.toString().orEmpty()}" else base
                if (tracked) "$typedSet,${set.shazmTarget?.weightKg ?: ""},${set.shazmTarget?.reps ?: ""}" else typedSet
            }
            val details = workout.exerciseDetails.entries.joinToString(";") { (id, info) ->
                "$id,${info.restSeconds},${encodeWorkoutText(info.note)}"
            }
            val base = "${workout.id}|${workout.finishedAt}|$sets|${encodeWorkoutText(workout.title.orEmpty())}|$details"
            val occurrence = if (typed) "|${encodeWorkoutText(workout.programOccurrenceKey.orEmpty())}" else ""
            val counts = if (counted) workout.plannedWorkingSets.entries.joinToString(";", prefix = "|") { (id, count) -> "$id,$count" } else ""
            val review = if (tracked) "|${workout.skippedShazmSets},${workout.shazmEffort?.name.orEmpty()}" else ""
            "$base$occurrence$counts$review"
        }
    }

    private fun decode(blob: String?): StoredHistory {
        if (blob.isNullOrEmpty()) return StoredHistory(emptyList(), 0L)
        val lines = blob.lines()
        val header = lines.first().split('|')
        val fieldCount = when (header.first()) {
            "KUSH1" -> 3
            "KUSH2" -> 5
            "KUSH3" -> 6
            "KUSH4", "KUSH5" -> 7
            "KUSH6" -> 8
            else -> throw IllegalArgumentException("Unrecognized workout data format")
        }
        val tracked = header.first() == "KUSH6"
        val lastId = if (tracked || header.first() == "KUSH5") {
            require(header.size == 2)
            header[1].toLong().also { require(it > 0L) }
        } else {
            require(header.size == 1)
            null
        }
        val typed = fieldCount >= 6
        val seen = mutableSetOf<Long>()
        val decoded = lines.drop(1).filter { it.isNotEmpty() }.map { line ->
            val fields = line.split('|')
            require(fields.size == fieldCount)
            val id = fields[0].toLong()
            val time = fields[1].toLong()
            require(id > 0 && time >= 0 && seen.add(id))
            val sets = fields[2].split(';').map { item ->
                val set = item.split(',')
                require(set.size == if (tracked) 7 else if (typed) 5 else 3)
                val type = if (typed) SetType.valueOf(set[3]) else SetType.WORKING
                val rir = if (typed) set[4].takeIf(String::isNotEmpty)?.toInt() else null
                val target = if (tracked) readStoredSetTarget(set[5], set[6]) else null
                LiftSet(set[0], set[1].toDouble(), set[2].toInt(), type, rir, target)
            }
            if (fieldCount == 3) Workout(id, time, sets) else {
                val details = fields[4].split(';').filter { it.isNotEmpty() }.associate { entry ->
                    val p = entry.split(',', limit = 3)
                    require(p.size == 3 && sets.any { it.exerciseId == p[0] })
                    p[0] to WorkoutExerciseDetail(decodeWorkoutText(p[2]), p[1].toInt())
                }
                val occurrence = if (typed) decodeWorkoutText(fields[5]).ifEmpty { null } else null
                val plannedSets = if (fieldCount >= 7) fields[6].split(';').filter(String::isNotEmpty).associate { entry ->
                    val parts = entry.split(',')
                    require(parts.size == 2 && parts[0].matches(Regex("[a-z0-9-]+")))
                    parts[0] to parts[1].toInt().also { require(it > 0) }
                } else emptyMap()
                val review = if (tracked) fields[7].split(',').also { require(it.size == 2) } else null
                val skipped = review?.first()?.toInt()?.also { require(it >= 0) } ?: 0
                val effort = review?.get(1)?.takeIf(String::isNotEmpty)?.let(ShazmEffort::valueOf)
                require(effort == null || sets.any { it.shazmTarget != null })
                Workout(id, time, sets, decodeWorkoutText(fields[3]).ifBlank { null }, details,
                    occurrence, plannedSets, skipped, effort)
            }
        }.sortedWith(compareByDescending<Workout> { it.finishedAt }.thenByDescending { it.id })
        val highestId = decoded.maxOfOrNull { it.id } ?: 0L
        require(lastId == null || lastId >= highestId)
        return StoredHistory(decoded, lastId ?: highestId)
    }
}
