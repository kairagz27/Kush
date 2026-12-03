package kz.kush

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun ShazmCard(
    lang: Language, enabled: Boolean?, day: CheckIn?, feedbackAvailable: Boolean,
    onOpen: () -> Unit, onFeedback: (WorkoutFeeling) -> Unit,
    animationVisible: Boolean = true, progressionWaitingToday: Boolean = false,
) {
    val readiness = day?.answers?.readiness
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShazmMascot(ShazmPose.IDLE, Modifier.size(52.dp), compact = true, animationVisible = animationVisible)
                Column(Modifier.weight(1f)) {
                    Text("Shazm", style = MaterialTheme.typography.titleMedium)
                    Text(if (progressionWaitingToday) lang.t("Сақталған мақсаттар бүгінгі жауаптарыңды күтуде.",
                        "Сохранённые цели ждут сегодняшней оценки.", "Your saved targets are waiting for today's check-in.")
                    else readiness?.title(lang) ?: lang.t("Бүгін өзіңді қалай сезінесің?",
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
            }
            TextButton(onClick = onOpen, modifier = Modifier.testTag("shazm-home-open")) {
                Text(when {
                    enabled == null -> lang.t("Қосу", "Включить", "Enable")
                    readiness != null || progressionWaitingToday ->
                        lang.t("Бүгінгі кеңес", "Совет на сегодня", "Today's advice")
                    else -> lang.t("Жауап беру", "Ответить", "Check in")
                })
            }
        }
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
            ShazmMascot(ShazmPose.WAVE, Modifier.size(102.dp))
            Text(lang.t("Жаттығу алдында хал-жағдайыңды тексерейік.", "Давай сверим самочувствие перед тренировкой.",
                "Let's check how you feel before training."), modifier = Modifier.weight(1f))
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
        Button(onClick = { answers?.let { saveFailed = !save(it) } }, enabled = answers != null,
            modifier = Modifier.fillMaxWidth().testTag("shazm-see-advice")) {
            Text(lang.t("Кеңесті көру", "Посмотреть совет", "See advice"))
        }
        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Бүгін өткізу", "Пропустить сегодня", "Skip today"))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShazmChoices(questionId: String, question: String, options: List<String>, selected: Int?, select: (Int) -> Unit) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(question, style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
    var applied by remember { mutableStateOf(false) }
    var celebrationKey by remember { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(celebrationKey) {
        if (celebrationKey != null) scroll.scrollTo(0)
    }
    KushSheet("Shazm", onDismiss = dismiss, scrollState = scroll) {
        ShazmAdviceIntro(
            lang, readiness, past, saved = applied, celebrationKey = celebrationKey,
            onCelebrationShown = { if (celebrationKey == it) celebrationKey = null },
        )
        if (applied) {
            Text(
                lang.t(
                    "Прогрессия ағымдағы жаттығуға қосылды.",
                    "Прогрессия добавлена в текущую тренировку.",
                    "Progression applied to your current workout.",
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("shazm-active-progression-applied"),
            )
        } else if (readiness == Readiness.READY && changes.isEmpty()) {
            Text(
                lang.t("Бүгін журнал жүктеме қосуды ұсынбайды.", "По журналу пока нет подходящей прибавки.",
                    "Your log doesn't support an increase today."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!applied && changes.isNotEmpty()) {
            changes.forEach { change ->
                val rows = draft?.exercises?.firstOrNull { it.exercise.id == change.exercise.id }?.rows.orEmpty()
                Text(change.exercise.name(lang), style = MaterialTheme.typography.titleMedium)
                rows.forEachIndexed { index, row ->
                    val target = change.targets[row.key] ?: return@forEachIndexed
                    Text("${index + 1}. ${row.weight} × ${row.reps}  →  ${displayWeight(target.weightKg)} × ${target.reps}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (saveFailed) WorkoutSaveError(lang)
            Button(onClick = {
                if (!applied) {
                    applied = apply()
                    saveFailed = !applied
                    if (applied) celebrationKey = "active-workout"
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Қолдану", "Применить", "Apply"))
            }
        }
        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Жабу", "Закрыть", "Close"))
        }
    }
}

@Composable
internal fun ShazmPlannedAdviceSheet(
    lang: Language, today: Long, readiness: Readiness?, past: CheckInHistory?,
    workout: PlannedWorkout?, progression: PlannedShazmProgression?, saved: Boolean,
    reason: PlannedShazmReason?, needsNewSuggestion: Boolean, inventory: List<Exercise>,
    dismiss: () -> Unit, openPlan: () -> Unit, save: () -> Boolean, cancel: () -> Boolean,
    checkIn: () -> Unit,
    otherSaved: PlannedShazmProgression? = null,
    openSavedPlan: () -> Unit = openPlan,
    canCancel: Boolean = saved,
) {
    var saveFailed by remember { mutableStateOf(false) }
    var celebrationKey by remember { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val confirmed = progression?.takeIf { saved }
    val nearestOffer = progression?.takeIf { !saved && readiness == Readiness.READY }
    val offered = nearestOffer?.takeIf { otherSaved == null }
    LaunchedEffect(celebrationKey) {
        if (celebrationKey != null) scroll.scrollTo(0)
    }
    KushSheet("Shazm", onDismiss = dismiss, scrollState = scroll) {
        ShazmAdviceIntro(lang, readiness, past, planned = true, saved = confirmed != null,
            celebrationKey = celebrationKey, onCelebrationShown = { if (celebrationKey == it) celebrationKey = null })

        if (needsNewSuggestion) {
            Text(lang.t("Жоспар өзгерді. Жаңа ұсыныс қажет.",
                "План изменился. Нужна новая подсказка.", "The plan changed. You'll need a new suggestion."),
                modifier = Modifier.testTag("shazm-outdated-planned-progression"))
        }
        if (workout == null) {
            Text(lang.t("Алда жоспарланған жаттығу жоқ.", "В расписании нет предстоящих тренировок.",
                "There are no upcoming workouts in your plan."))
            Button(onClick = openPlan, modifier = Modifier.fillMaxWidth().testTag("shazm-open-plan")) {
                Text(lang.t("Жоспарды ашу", "Открыть план", "Open plan"))
            }
        } else {
            ShazmPlannedWorkoutCard(
                lang, today, workout.title, workout.date, confirmed != null, confirmed ?: offered, inventory,
                Modifier.testTag("shazm-planned-workout"),
            )

            val message = when {
                confirmed != null && workout.date > today -> lang.t(
                    "Осы мақсаттарды қолдану үшін жаттығу күні қайта жауап бер.",
                    "Чтобы использовать эти цели, пройди опрос в день тренировки.",
                    "Check in on the workout day to use these targets.")
                confirmed != null && readiness == null -> lang.t(
                    "Сақталған мақсаттар бүгінгі жауаптарды күтуде. Жаттығуды жоспар бойынша да бастай аласың.",
                    "Сохранённые цели ждут сегодняшней оценки. Можно начать по плану.",
                    "Your saved targets are waiting for today's check-in. You can start with your planned targets.")
                confirmed != null && readiness != Readiness.READY -> lang.t(
                    "Бүгінгі жауаптарыңа сай бастапқы жоспар қолданылады.",
                    "По сегодняшним ответам тренировка начнётся с исходными целями.",
                    "Today's check-in calls for your original planned targets.")
                otherSaved != null && nearestOffer != null -> lang.t(
                    "Жаңасын қосу үшін сақталған прогрессияны болдырма.",
                    "Чтобы добавить новую прогрессию, отмени сохранённую.",
                    "Cancel the saved progression to add a new one.")
                !saved && readiness == Readiness.READY && nearestOffer == null -> reason?.message(lang)
                else -> null
            }
            if (message != null) {
                Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
            if (offered != null) {
                Button(onClick = {
                    if (celebrationKey == null) {
                        saveFailed = !save()
                        if (!saveFailed) celebrationKey = offered.occurrenceKey
                    }
                }, modifier = Modifier.fillMaxWidth().testTag("shazm-save-planned-progression")) {
                    Text(lang.t("Прогрессияны қосу", "Добавить прогрессию", "Add progression"))
                }
            }
            if (readiness == null && (confirmed == null || workout.date == today)) {
                Button(onClick = checkIn, modifier = Modifier.fillMaxWidth().testTag("shazm-refresh-check-in")) {
                    Text(lang.t("Бүгінгі сұрақтарға жауап беру", "Пройти сегодняшний опрос", "Check in today"))
                }
            }
            if (confirmed != null) {
                OutlinedButton(onClick = openPlan, modifier = Modifier.fillMaxWidth().testTag("shazm-view-in-plan")) {
                    Text(lang.t("Жоспардан көру", "Посмотреть в плане", "View in plan"))
                }
            }
        }
        if (otherSaved != null) {
            ShazmPlannedWorkoutCard(
                lang, today, otherSaved.title, otherSaved.date, true, otherSaved, inventory,
                Modifier.testTag("shazm-other-saved-progression"),
            )
            OutlinedButton(onClick = openSavedPlan, modifier = Modifier.fillMaxWidth().testTag("shazm-view-in-plan")) {
                Text(lang.t("Жоспардан көру", "Посмотреть в плане", "View in plan"))
            }
        }
        if (saveFailed) WorkoutSaveError(lang)
        if (canCancel || otherSaved != null) {
            TextButton(onClick = {
                saveFailed = !cancel()
                if (!saveFailed) celebrationKey = null
            }, modifier = Modifier.fillMaxWidth().testTag("shazm-cancel-planned-progression")) {
                Text(lang.t("Прогрессияны болдырмау", "Отменить прогрессию", "Cancel progression"))
            }
        }
        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Жабу", "Закрыть", "Close"))
        }
    }
}

@Composable
private fun ShazmPlannedWorkoutCard(
    lang: Language, today: Long, title: String, workoutDate: Long, saved: Boolean,
    progression: PlannedShazmProgression?, inventory: List<Exercise>, modifier: Modifier = Modifier,
) {
    val date = shazmRelativeDate(workoutDate, today, lang)
    val exactDate = trainingDateIso(workoutDate)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (saved) {
                Text(lang.t("$title жаттығуына қосылды · $date", "Добавлено в $title · $date", "Added to $title · $date"),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("shazm-planned-progression-added"))
                if (date != exactDate) Text(exactDate, style = MaterialTheme.typography.bodySmall)
            } else {
                Text(lang.t("Келесі жаттығу", "Ближайшая тренировка", "Next planned workout"),
                    style = MaterialTheme.typography.labelMedium)
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(if (date == exactDate) exactDate else "$date · $exactDate",
                    style = MaterialTheme.typography.bodySmall)
            }
            progression?.let { ShazmProgressionRows(lang, it, inventory) }
        }
    }
}

@Composable
private fun ShazmAdviceIntro(
    lang: Language, readiness: Readiness?, past: CheckInHistory?, planned: Boolean = false,
    saved: Boolean = false, celebrationKey: String? = null, onCelebrationShown: (String) -> Unit = {},
) {
    val pose = when {
        celebrationKey != null -> ShazmPose.CELEBRATE
        readiness == Readiness.READY -> ShazmPose.READY
        else -> ShazmPose.SLEEPY
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ShazmMascot(pose, Modifier.size(104.dp), celebrationKey = celebrationKey, onCelebrationShown = onCelebrationShown)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(readiness?.title(lang) ?: lang.t("Жаттығуға дайындығың", "Готовность к тренировке", "Your training readiness"),
                style = MaterialTheme.typography.titleLarge)
            val advice = if (saved && readiness == Readiness.READY) null else when (readiness) {
                Readiness.READY -> if (planned) lang.t(
                    "Келесі жаттығуға шағын қадам ұсыну үшін журналыңа қараймын.",
                    "Посмотрю в журнале, где можно немного прибавить в ближайшей тренировке.",
                    "I'll look for a small step your log supports in your next workout.")
                else lang.t(
                    "Жауаптарың жақсы. Бүгінгі жаттығуда журналға сүйеніп, шағын қадам ұсынамын.",
                    "По ответам ты готов. Если журнал это подтверждает, предложу небольшую прибавку.",
                    "You sound ready. I'll suggest a small step where your log supports it.")
                Readiness.STEADY -> lang.t("Бүгін жоспармен жүр. Қызынудан кейін өзіңді бағала.",
                    "Начни по плану и оцени самочувствие после разминки.",
                    "Start with your plan and reassess after warming up.")
                Readiness.EASY -> lang.t("Бүгін асықпа. Қызынуды жеңіл бастап, өзіңді бақыла.",
                    "Сегодня начни спокойнее и оцени ощущения на разминке.",
                    "Take it easier at the start and see how the warm-up feels.")
                null -> null
            }
            if (advice != null) Text(advice, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (readiness != null) {
        Text(if (past == null) lang.t("Жеке болжам үшін ұқсас күндердегі жаттығуларды бағала.",
            "Оцени несколько тренировок в похожие дни для личного прогноза.",
            "Rate a few workouts on similar days for a personal estimate.")
        else lang.t("Ұқсас күндердегі ${past.total} жеке бақылауыңа сүйендім. ${past.normalOrBetter} жаттығу әдеттегідей не жақсы өтті.",
            "По твоим наблюдениям за ${past.total} тренировками в похожие дни. ${past.normalOrBetter} прошли как обычно или лучше.",
            "Based on your observations from ${past.total} workouts on similar days. ${past.normalOrBetter} felt normal or better."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun ShazmSavedPlanTargets(lang: Language, progression: PlannedShazmProgression, inventory: List<Exercise>) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("shazm-registered-plan-progression"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(shazmPlanTargetLabel(lang), style = MaterialTheme.typography.titleSmall)
            Text(trainingDateIso(progression.date), style = MaterialTheme.typography.bodySmall)
            ShazmProgressionRows(lang, progression, inventory)
        }
    }
}

internal fun shazmPlanTargetLabel(lang: Language) =
    lang.t("Shazm прогрессиясы", "Прогрессия Shazm", "Shazm progression")

@Composable
private fun ShazmProgressionRows(lang: Language, progression: PlannedShazmProgression, inventory: List<Exercise>) {
    val kg = lang.t("кг", "кг", "kg")
    for ((exerciseId, rows) in progression.changes.groupBy { it.exerciseId }) {
        val name = inventory.firstOrNull { it.id == exerciseId }?.name(lang) ?: exerciseId
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            for (row in rows) {
                val set = lang.t("${row.setNumber}-тәсіл", "Подход ${row.setNumber}", "Set ${row.setNumber}")
                val before = "${displayWeight(row.before.weightKg)} $kg × ${row.before.reps}"
                val after = "${displayWeight(row.after.weightKg)} $kg × ${row.after.reps}"
                Text("$set · $before → $after", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun shazmRelativeDate(date: Long, today: Long, lang: Language) = when (date) {
    today -> lang.t("бүгін", "сегодня", "today")
    today + 1 -> lang.t("ертең", "завтра", "tomorrow")
    else -> trainingDateIso(date)
}

private fun PlannedShazmReason.message(lang: Language) = when (this) {
    PlannedShazmReason.NO_HISTORY -> lang.t("Жұмыс тәсілдерінің тарихы керек.", "Нужна история рабочих подходов.",
        "Shazm needs a work-set history.")
    PlannedShazmReason.PROGRAM_PRESCRIPTION -> lang.t("Бұл жаттығудың жүктемесін бағдарлама белгілейді.",
        "Нагрузка на эту тренировку задана программой.", "Your program sets the load for this workout.")
    PlannedShazmReason.NO_INCREASE -> lang.t("Журнал бойынша әзірге лайықты қосымша жүктеме жоқ.",
        "По журналу пока нет подходящей прибавки.", "Your log doesn't support an increase yet.")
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
