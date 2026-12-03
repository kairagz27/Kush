package kz.kush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun ShazmCard(
    lang: Language, enabled: Boolean?, day: CheckIn?, feedbackAvailable: Boolean,
    onOpen: () -> Unit, onFeedback: (WorkoutFeeling) -> Unit,
) {
    val readiness = day?.answers?.readiness
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShazmFace()
                Column(Modifier.weight(1f)) {
                    Text("Shazm", style = MaterialTheme.typography.titleMedium)
                    Text(readiness?.title(lang) ?: lang.t("Бүгін өзіңді қалай сезінесің?",
                        "Как ты себя чувствуешь сегодня?", "How are you feeling today?"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (feedbackAvailable && day?.feeling == null) {
                Text(lang.t("Жаттығу қалай өтті?", "Как прошла тренировка?", "How was the workout?"))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WorkoutFeeling.entries.forEach { feeling ->
                        TextButton(onClick = { onFeedback(feeling) }, modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp)) { Text(feeling.label(lang)) }
                    }
                }
            } else {
                TextButton(onClick = onOpen) {
                    Text(when {
                        enabled == null -> lang.t("Қосу", "Включить", "Enable")
                        readiness != null -> lang.t("Бүгінгі кеңес", "Совет на сегодня", "Today's advice")
                        else -> lang.t("Жауап беру", "Ответить", "Check in")
                    })
                }
            }
        }
    }
}

@Composable
private fun ShazmFace() {
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.size(37.dp).background(scheme.primaryContainer, RoundedCornerShape(14.dp))) {
        val color = scheme.onPrimaryContainer
        drawCircle(color, size.width * .045f, Offset(size.width * .34f, size.height * .43f))
        drawCircle(color, size.width * .045f, Offset(size.width * .66f, size.height * .43f))
        drawLine(color, Offset(size.width * .42f, size.height * .66f),
            Offset(size.width * .58f, size.height * .66f), 2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
internal fun ShazmCheckInSheet(lang: Language, dismiss: () -> Unit, save: (CheckInAnswers) -> Boolean) {
    var hours by rememberSaveable { mutableStateOf("") }
    var rested by rememberSaveable { mutableStateOf<CheckInLevel?>(null) }
    var energy by rememberSaveable { mutableStateOf<CheckInLevel?>(null) }
    var soreness by rememberSaveable { mutableStateOf<CheckInLevel?>(null) }
    var mood by rememberSaveable { mutableStateOf<CheckInLevel?>(null) }
    var meal by rememberSaveable { mutableStateOf<MealStatus?>(null) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    val sleep = hours.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..24.0 }
    val answers = if (sleep != null && rested != null && energy != null && soreness != null && mood != null && meal != null)
        CheckInAnswers(sleep, checkNotNull(rested), checkNotNull(energy), checkNotNull(soreness), checkNotNull(mood), checkNotNull(meal))
    else null

    KushSheet("Shazm", onDismiss = dismiss) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShazmFace()
            Text(lang.t("Жаттығу алдында хал-жағдайыңды тексерейік.", "Давай сверим самочувствие перед тренировкой.",
                "Let's check how you feel before training."))
        }
        OutlinedTextField(hours, { hours = it.take(5) }, Modifier.fillMaxWidth().testTag("shazm-sleep-hours"), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = hours.isNotBlank() && sleep == null,
            label = { Text(lang.t("Қанша сағат ұйықтадың?", "Сколько часов ты спал?", "How many hours did you sleep?")) })
        val spectrum = listOf(lang.t("Төмен", "Низко", "Low"), lang.t("Орташа", "Средне", "Medium"), lang.t("Жоғары", "Высоко", "High"))
        ShazmChoices("rested", lang.t("Ұйқың қанды ма?", "Насколько ты выспался?", "How rested do you feel?"),
            listOf(lang.t("Жоқ", "Нет", "Not rested"), lang.t("Орташа", "Средне", "Somewhat"), lang.t("Иә", "Да", "Well rested")),
            rested?.ordinal) { rested = CheckInLevel.entries[it] }
        ShazmChoices("energy", lang.t("Күш-қуатың қалай?", "Как с энергией?", "How is your energy?"), spectrum, energy?.ordinal) {
            energy = CheckInLevel.entries[it]
        }
        ShazmChoices("soreness", lang.t("Бұлшықетің қаншалықты сырқырап тұр?", "Насколько сильно ноют мышцы?", "How sore are your muscles?"),
            listOf(lang.t("Сәл", "Слабо", "Little"), lang.t("Орташа", "Средне", "Moderate"), lang.t("Қатты", "Сильно", "Very")),
            soreness?.ordinal) { soreness = CheckInLevel.entries[it] }
        ShazmChoices("mood", lang.t("Көңіл күйің қалай?", "Как настроение?", "How's your mood?"), spectrum, mood?.ordinal) {
            mood = CheckInLevel.entries[it]
        }
        ShazmChoices("meal", lang.t("Тамақ іштің бе, жаттығуға қуатың жете ме?", "Ты поел и чувствуешь, что сил хватит?",
            "Have you eaten and feel fueled for training?"),
            listOf(lang.t("Иә", "Да", "Yes"), lang.t("Әлі жоқ", "Ещё нет", "Not yet"), lang.t("Білмеймін", "Не знаю", "Not sure")),
            meal?.ordinal) { meal = MealStatus.entries[it] }
        if (saveFailed) WorkoutSaveError(lang)
        Button(onClick = { answers?.let { saveFailed = !save(it) } }, enabled = answers != null, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Кеңесті көру", "Посмотреть совет", "See advice"))
        }
        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Бүгін өткізу", "Пропустить сегодня", "Skip today"))
        }
    }
}

@Composable
private fun ShazmChoices(questionId: String, question: String, options: List<String>, selected: Int?, select: (Int) -> Unit) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(question, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { index, option ->
                FilterChip(selected = selected == index, onClick = {
                    focusManager.clearFocus()
                    select(index)
                },
                    modifier = Modifier.testTag("shazm-$questionId-$index"),
                    label = { Text(option) })
            }
        }
    }
}

@Composable
internal fun ShazmAdviceSheet(
    lang: Language, draft: WorkoutDraft?, readiness: Readiness, past: CheckInHistory?, changes: List<ShazmChange>,
    dismiss: () -> Unit, apply: () -> Boolean,
) {
    var saveFailed by remember { mutableStateOf(false) }
    KushSheet("Shazm", onDismiss = dismiss) {
        Text(readiness.title(lang), style = MaterialTheme.typography.titleLarge)
        Text(when (readiness) {
            Readiness.READY -> lang.t("Жауаптарың жақсы. Бүгінгі жаттығуда журналға сүйеніп, шағын қадам ұсынамын.",
                "По ответам ты готов. Если журнал это подтверждает, предложу небольшую прибавку.",
                "You sound ready. I'll suggest a small step where your log supports it.")
            Readiness.STEADY -> lang.t("Бүгін жоспармен жүр. Қызынудан кейін өзіңді бағала.",
                "Начни по плану и оцени самочувствие после разминки.",
                "Start with your plan and reassess after warming up.")
            Readiness.EASY -> lang.t("Бүгін асықпа. Қызынуды жеңіл бастап, өзіңді бақыла.",
                "Сегодня начни спокойнее и оцени ощущения на разминке.",
                "Take it easier at the start and see how the warm-up feels.")
        })
        Text(if (past == null) lang.t("Жеке болжам үшін ұқсас күндердегі жаттығуларды бағала.",
            "Оцени несколько тренировок в похожие дни для личного прогноза.",
            "Rate a few workouts on similar days for a personal estimate.")
        else lang.t("Ұқсас күндердегі ${past.total} жеке бақылауыңа сүйендім. ${past.normalOrBetter} жаттығу әдеттегідей не жақсы өтті.",
            "По твоим наблюдениям за ${past.total} тренировками в похожие дни. ${past.normalOrBetter} прошли как обычно или лучше.",
            "Based on your observations from ${past.total} workouts on similar days. ${past.normalOrBetter} felt normal or better."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (readiness == Readiness.READY && changes.isEmpty()) {
            Text(if (draft == null) lang.t("Ұсыныстарды көру үшін жаттығуды баста.",
                "Открой тренировку, чтобы посмотреть предложения.", "Start a workout to see suggestions.")
            else lang.t("Бүгін журнал жүктеме қосуды ұсынбайды.", "По журналу пока нет подходящей прибавки.",
                "Your log doesn't support an increase today."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        changes.forEach { change ->
            val rows = draft?.exercises?.firstOrNull { it.exercise.id == change.exercise.id }?.rows.orEmpty()
            Text(change.exercise.name(lang), style = MaterialTheme.typography.titleMedium)
            rows.forEachIndexed { index, row ->
                val target = change.targets[row.key] ?: return@forEachIndexed
                Text("${index + 1}. ${row.weight} × ${row.reps}  →  ${displayWeight(target.weightKg)} × ${target.reps}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (changes.isNotEmpty()) {
            if (saveFailed) WorkoutSaveError(lang)
            Button(onClick = { saveFailed = !apply() }, modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Қолдану", "Применить", "Apply"))
            }
        }
        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Жабу", "Закрыть", "Close"))
        }
    }
}

private fun Readiness.title(lang: Language) = when (this) {
    Readiness.READY -> lang.t("Шағын қадамға дайынсың", "Есть ресурс для небольшого шага", "Ready for a small step")
    Readiness.STEADY -> lang.t("Жоспармен жүр", "По плану", "Stick to the plan")
    Readiness.EASY -> lang.t("Баяуырақ баста", "Начни спокойнее", "Take an easy start")
}

private fun WorkoutFeeling.label(lang: Language) = when (this) {
    WorkoutFeeling.HARDER -> lang.t("Қиынырақ", "Тяжелее", "Harder")
    WorkoutFeeling.NORMAL -> lang.t("Әдеттегідей", "Как обычно", "As usual")
    WorkoutFeeling.BETTER -> lang.t("Жақсырақ", "Лучше", "Better")
}
