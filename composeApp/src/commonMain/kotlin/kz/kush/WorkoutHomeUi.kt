package kz.kush

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.round

private fun SetTarget.label(lang: Language): String =
    "${displayWeight(weightKg)} ${lang.t("кг", "кг", "kg")} × $reps"

private fun LiftSet.resultLabel(lang: Language): String =
    "${displayWeight(weightKg)} ${lang.t("кг", "кг", "kg")} × $reps"

@Composable
internal fun LiftGoalOnHome(
    lang: Language, goal: LiftGoal?, exercise: Exercise?, progress: LiftGoalProgress?, onEdit: () -> Unit,
) {
    val secondary = Color(0xFFCCCCCC)
    if (goal == null) {
        TextButton(onClick = onEdit, modifier = Modifier.testTag("lift-goal-edit"),
            colors = TextButtonDefaults.textButtonColors(contentColor = Color.White)) {
            Text(lang.t("Күш мақсатын қою", "Поставить силовую цель", "Set a strength goal"))
        }
        return
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(lang.t("Менің мақсатым", "Моя цель", "My goal"), color = secondary, style = MaterialTheme.typography.labelMedium)
            Text("${exercise?.name(lang) ?: goal.exerciseId} · ${goal.target.label(lang)}",
                color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onEdit, modifier = Modifier.testTag("lift-goal-edit"),
            colors = TextButtonDefaults.textButtonColors(contentColor = Color.White)) {
            Text(lang.t("Өзгерту", "Изменить", "Edit"))
        }
    }
    val recorded = progress?.last
    if (recorded != null) {
        val result = recorded.resultLabel(lang)
        Text(lang.t("Соңғы жаттығуда · $result", "На последней тренировке · $result", "Last workout · $result"),
            color = secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("lift-goal-last"))
    }
    val best = progress?.bestAtTargetReps
    val status = when {
        progress?.reached(goal) == true -> lang.t("Мақсат орындалды", "Цель достигнута", "Goal reached")
        best != null -> {
            val remaining = displayWeight(round((goal.target.weightKg - best.weightKg) * 1000) / 1000)
            val reps = goal.target.reps
            lang.t("Мақсатқа $remaining кг қалды · $reps немесе одан көп қайталауда",
                "До цели $remaining кг · для $reps повторов или больше",
                "$remaining kg to your goal · for $reps reps or more")
        }
        recorded != null -> {
            val reps = goal.target.reps
            lang.t("Мақсатқа кемінде $reps қайталауы бар тәсілдер есептеледі.",
                "Для цели учитываются подходы от $reps повторов.",
                "Sets of at least $reps reps count towards this goal.")
        }
        else -> lang.t("Жұмыс тәсілі сақталғанда ілгерілеу осында көрінеді.",
            "Прогресс появится после записи рабочего подхода.",
            "Your progress will appear after you log a working set.")
    }
    Text(status, color = Color.White, style = MaterialTheme.typography.bodySmall)
    HorizontalDivider(color = Color.White.copy(alpha = .20f))
}

@Composable
internal fun LiftGoalSheet(
    lang: Language, goal: LiftGoal?, inventory: List<Exercise>, close: () -> Unit, save: (LiftGoal?) -> Boolean,
) {
    var exerciseId by remember { mutableStateOf(goal?.exerciseId) }
    var weight by remember { mutableStateOf(goal?.target?.weightKg?.let(::displayWeight).orEmpty()) }
    var reps by remember { mutableStateOf(goal?.target?.reps?.toString() ?: "1") }
    var query by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(exerciseId == null) }
    var failed by remember { mutableStateOf(false) }
    val exercise = inventory.firstOrNull { it.id == exerciseId }
    val title = lang.t("Менің күш мақсатым", "Моя силовая цель", "My strength goal")
    val target = SetTarget.read(weight, reps)

    if (picking) {
        KushSheet(lang.t("Мақсатқа арналған жаттығу", "Упражнение для цели", "Exercise for your goal"),
            { if (exerciseId == null) close() else picking = false }) {
            KushSearchField(query, { query = it }, lang.t("Жаттығуды іздеу", "Найти упражнение", "Find an exercise"),
                lang.t("Тазалау", "Очистить", "Clear"), Modifier.testTag("lift-goal-search"))
            val results = inventory.filter { it.matches(query) }
            if (results.isEmpty()) Text(lang.t("Жаттығу табылмады.", "Упражнение не найдено.", "No exercise found."))
            results.forEach { item ->
                TextButton(onClick = {
                    exerciseId = item.id
                    picking = false
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("lift-goal-exercise-${item.id}")) {
                    Text(item.name(lang))
                }
            }
        }
    } else {
        KushSheet(title, close) {
            OutlinedButton(onClick = { query = ""; picking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(exercise?.name(lang) ?: lang.t("Басқа жаттығуды таңдау", "Выбрать упражнение", "Choose an exercise"))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(weight, { weight = it.take(8) }, Modifier.weight(1f).testTag("lift-goal-weight"),
                    label = { Text(lang.t("Салмақ, кг", "Вес, кг", "Weight, kg")) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = weight.isNotBlank() && readWorkoutWeight(weight) == null)
                OutlinedTextField(reps, { reps = it.take(4) }, Modifier.weight(1f).testTag("lift-goal-reps"),
                    label = { Text(lang.t("Қайталау", "Повторы", "Reps")) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = reps.isNotBlank() && readWorkoutReps(reps) == null)
            }
            if (failed) WorkoutSaveError(lang)
            Button(onClick = {
                if (exercise != null && target != null) {
                    if (save(LiftGoal(exercise.id, target))) close() else failed = true
                }
            }, enabled = exercise != null && target != null, modifier = Modifier.fillMaxWidth().testTag("lift-goal-save")) {
                Text(lang.t("Мақсатты сақтау", "Сохранить цель", "Save goal"))
            }
            if (goal != null) TextButton(onClick = { if (save(null)) close() else failed = true },
                modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Мақсатты алып тастау", "Убрать цель", "Remove goal"))
            }
        }
    }
}

@Composable
internal fun StarterWorkoutSheet(
    lang: Language, inventory: List<Exercise>, goalExerciseId: String?, close: () -> Unit, start: (PresetDay) -> Boolean,
) {
    val days = presetPrograms.mapNotNull { it.days.firstOrNull() }
    var selected by remember(goalExerciseId) {
        mutableStateOf(days.firstOrNull { day -> day.lifts.any { it.exerciseId == goalExerciseId } } ?: days.first())
    }
    var failed by remember { mutableStateOf(false) }
    KushSheet(lang.t("Жылдам бастау", "Быстрый старт", "Quick start"), close) {
        Text(lang.t("Бүгінге дайын жаттығуды таңдап, бірінші жұмыс тәсілін белгіле.",
            "Выбери готовую тренировку и запиши первый рабочий подход.",
            "Pick a ready-made workout and log your first working set."))
        days.forEach { day ->
            val preview = day.lifts.take(2).mapNotNull { lift -> inventory.firstOrNull { it.id == lift.exerciseId }?.name(lang) }
            val title = if (selected == day) "✓  ${day.title.text(lang)}" else day.title.text(lang)
            LibrarySheetRow(title, preview.joinToString(" · "), onClick = { selected = day })
        }
        if (failed) WorkoutSaveError(lang)
        Button(onClick = { if (start(selected)) close() else failed = true },
            modifier = Modifier.fillMaxWidth().testTag("start-starter-workout")) {
            Text(lang.t("Жаттығуды бастау", "Начать тренировку", "Start workout"))
        }
    }
}

@Composable
internal fun FirstWorkoutResult(lang: Language, workout: Workout, inventory: List<Exercise>, openPlan: () -> Unit) {
    val first = workout.sets.firstOrNull { it.type == SetType.WORKING } ?: return
    val exercise = inventory.firstOrNull { it.id == first.exerciseId }?.name(lang) ?: first.exerciseId
    Text(lang.t("Алғашқы жаттығу сақталды", "Первая тренировка сохранена", "First workout saved"),
        style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("first-workout-saved"))
    Text("$exercise · ${first.resultLabel(lang)}")
    Text(lang.t("Келесі жолы осы жаттығуда нәтижең «Алдыңғы» бағанында көрінеді.",
        "Когда снова откроешь это упражнение, результат будет в колонке «Прошлый».",
        "The next time you train this exercise, your result will be in the Previous column."),
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = openPlan) {
        Text(lang.t("Келесі жаттығуды жоспарлау", "Запланировать следующую", "Plan the next workout"))
    }
}

@Composable
internal fun ShazmWorkoutResult(
    lang: Language, workout: Workout, inventory: List<Exercise>, save: (ShazmEffort) -> Boolean,
) {
    val suggested = workout.sets.filter { it.shazmTarget != null }
    var saveFailed by remember(workout.id) { mutableStateOf(false) }
    Text(lang.t("Shazm кеңесінің нәтижесі", "Итог совета Shazm", "Shazm advice result"),
        style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("shazm-workout-result"))
    if (suggested.isNotEmpty()) {
        Text(lang.t("Ұсынылды → Орындалды", "Предложено → Получилось", "Suggested → Logged"),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        suggested.groupBy { it.exerciseId }.forEach { (id, sets) ->
            Text(inventory.firstOrNull { it.id == id }?.name(lang) ?: id, fontWeight = FontWeight.SemiBold)
            sets.forEach { lift ->
                lift.shazmTarget?.let { target ->
                    Text("${target.label(lang)} → ${lift.resultLabel(lang)}")
                }
            }
        }
    }
    if (workout.skippedShazmSets > 0) {
        val count = workout.skippedShazmSets
        Text(lang.t("Ұсынылған, бірақ белгіленбеген тәсілдер · $count", "Предложенные подходы без отметки · $count",
            "Suggested sets left unchecked · $count"), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (suggested.isNotEmpty()) {
        Text(lang.t("Жүктеме қалай сезілді?", "Как ощущалась нагрузка?", "How did the load feel?"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ShazmEffort.entries.forEach { effort ->
                val label = when (effort) {
                    ShazmEffort.EASY -> lang.t("Жеңіл", "Легко", "Easy")
                    ShazmEffort.RIGHT -> lang.t("Дәл өзі", "В самый раз", "About right")
                    ShazmEffort.HARD -> lang.t("Ауыр", "Тяжело", "Hard")
                }
                val selected = workout.shazmEffort == effort
                TextButton(onClick = { saveFailed = !save(effort) },
                    modifier = Modifier.weight(1f).testTag("shazm-effort-${effort.name.lowercase()}")) {
                    Text(if (selected) "✓ $label" else label)
                }
            }
        }
        if (saveFailed) WorkoutSaveError(lang)
    }
}
