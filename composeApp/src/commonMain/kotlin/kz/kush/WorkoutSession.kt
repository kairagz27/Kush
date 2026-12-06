package kz.kush

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun WorkoutSaveError(lang: Language) {
    Text(lang.t("Сақталмады. Қайталап көр.", "Не удалось сохранить. Попробуй ещё раз.", "Couldn't save. Try again."),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun WorkoutSessionPage(
    lang: Language, draft: WorkoutDraft, onChange: (WorkoutDraft) -> Boolean,
    activeRest: ActiveRest?, remaining: Long, stopRest: () -> Unit, startRest: (String, Int, Int) -> Unit,
    addExercise: () -> Unit, finish: () -> Unit, back: () -> Unit, saveError: Boolean,
    addedExerciseMotionId: String? = null, onAddedExerciseAnimated: (String) -> Unit = {},
    progressionContent: @Composable (DraftExercise, (DraftExercise) -> Boolean) -> Unit = { _, _ -> },
    openShazm: (() -> Unit)? = null,
    previousSets: (String) -> List<LiftSet>,
    openHistory: () -> Unit,
    firstWorkout: Boolean = false,
) {
    val completed = draft.completedSets
    var restExerciseId by remember { mutableStateOf<String?>(null) }
    var setMenu by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var exerciseMenuId by remember { mutableStateOf<String?>(null) }
    var confirmExerciseId by remember { mutableStateOf<String?>(null) }
    var supersetExerciseId by remember { mutableStateOf<String?>(null) }
    var plateTarget by remember { mutableStateOf<String?>(null) }
    val scheme = MaterialTheme.colorScheme
    val sessionList = rememberLazyListState()
    LaunchedEffect(addedExerciseMotionId) {
        if (addedExerciseMotionId != null) {
            val index = draft.exercises.indexOfFirst { it.exercise.id == addedExerciseMotionId }
            if (index > 0) sessionList.scrollToItem(index + 1)
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 7.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val backLabel = lang.t("Жаттығудан шығу", "Выйти из тренировки", "Leave workout")
            IconButton(onClick = back, modifier = Modifier.semantics { contentDescription = backLabel }) {
                Text("⌄", fontSize = 31.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(draft.title ?: lang.t("Жаттығу", "Тренировка", "Workout"),
                Modifier.weight(1f), fontSize = 23.sp, lineHeight = 26.sp, fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Button(onClick = finish, enabled = completed.isNotEmpty(),
                modifier = Modifier.heightIn(min = 46.dp), contentPadding = PaddingValues(horizontal = 13.dp)) {
                Text(lang.t("Аяқтау", "Завершить", "Finish"), fontWeight = FontWeight.SemiBold)
            }
        }
        if (saveError) WorkoutSaveError(lang)
        val order = draft.exercises.map { it.exercise.id }
        val drag = remember { ExerciseDrag() }
        // The gesture spans recompositions, including edits/timer ticks and earlier drops.
        // Read the current draft on release, never a captured snapshot from a prior order.
        val currentDraft by rememberUpdatedState(draft)
        val changeDraft by rememberUpdatedState(onChange)
        val move: (String, String) -> Unit = { from, to ->
            val latest = currentDraft
            changeDraft(latest.copy(exercises = latest.exercises.moveExercise(from, to) { it.exercise.id }))
        }
        ExerciseDragArea(drag, order, sessionList,
            { id -> draft.exercises.firstOrNull { it.exercise.id == id }?.exercise?.name(lang) ?: id },
            move, modifier = Modifier.weight(1f)) {
            LazyColumn(state = sessionList, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 7.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
                item("workout-summary") {
                    WorkoutCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            WorkoutMetric(lang.t("Көлемі", "Объём", "Volume"),
                                "${displayWeight(completed.sumOf { it.trainingVolumeKg })} ${lang.t("кг", "кг", "kg")}", Modifier.weight(1f))
                            WorkoutMetric(lang.t("Тәсілдер", "Подходы", "Sets"), completed.size.toString(), Modifier.weight(1f))
                        }
                        if (firstWorkout) {
                            Text(if (completed.any { it.type == SetType.WORKING })
                                lang.t("Алғашқы жұмыс тәсілі белгіленді. Нәтиже үшін «Аяқтау» түймесін бас.",
                                    "Первый рабочий подход отмечен. Нажми «Завершить», чтобы сохранить результат.",
                                    "First working set checked. Tap Finish to save your result.")
                            else lang.t("Алғашқы жұмыс тәсіліне салмақ пен қайталауды жазып, оны белгіле.",
                                "Введи вес и повторы первого рабочего подхода и отметь его.",
                                "Enter your first working set's weight and reps, then check it off."),
                                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        } else Text(trainingVolumePolicy(lang), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { plateTarget = "" }) { Text(plateCalculatorTitle(lang)) }
                            TextButton(onClick = openHistory, modifier = Modifier.testTag("history-from-workout")) {
                                Text(lang.t("Тарих", "История", "History"))
                            }
                        }
                        if (openShazm != null) TextButton(onClick = openShazm) {
                            Text(lang.t("Shazm · Бүгінгі кеңес", "Shazm · Совет на сегодня", "Shazm · Today's advice"))
                        }
                        if (order.size > 1) ExerciseDragHint(lang)
                        if (activeRest != null && remaining > 0L) {
                            HorizontalDivider(color = scheme.outline)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                val clock = "${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}"
                                val movement = draft.exercises.firstOrNull { it.exercise.id == activeRest.exerciseId }?.exercise?.name(lang).orEmpty()
                                Column(Modifier.weight(1f)) {
                                    Text(lang.t("Демалыс · $clock", "Отдых · $clock", "Rest · $clock"), fontWeight = FontWeight.SemiBold)
                                    if (movement.isNotBlank()) Text(movement, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                                }
                                TextButton(onClick = stopRest) { Text(lang.t("Өткізу", "Пропустить", "Skip")) }
                            }
                        }
                    }
                }
                items(draft.exercises, key = { it.exercise.id }) { movement ->
                    val exerciseId = movement.exercise.id
                    fun update(next: DraftExercise): Boolean = changeDraft(currentDraft.update(next))
                    val added = addedExerciseMotionId == exerciseId
                    val transition = remember(exerciseId) { MutableTransitionState(!added).apply { targetState = true } }
                    LaunchedEffect(added, transition.isIdle, transition.currentState) {
                        if (added && transition.isIdle && transition.currentState) onAddedExerciseAnimated(exerciseId)
                    }
                    AnimatedVisibility(
                        visibleState = transition,
                        modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = tween(175))
                            .exerciseDragCard(drag, lang, order, exerciseId, movement.exercise.name(lang), move),
                        enter = setGrowEnter,
                    ) {
                        WorkoutExerciseCard(
                            lang, movement, reorderable = order.size > 1, onChange = ::update,
                            previousSets = previousSets(exerciseId),
                            onToggle = { row ->
                                val before = currentDraft
                                val current = before.exercises.firstOrNull { it.exercise.id == exerciseId }
                                val live = current?.rows?.firstOrNull { it.key == row.key }
                                if (current != null && live != null && (live.checked || live.validLift(exerciseId) != null)) {
                                    val next = before.update(current.update(live.copy(checked = !live.checked)))
                                    if (changeDraft(next)) {
                                        if (live.checked) {
                                            if (activeRest != null && before.setSharesRestRound(exerciseId, live.key, activeRest)) stopRest()
                                        } else {
                                            val seconds = next.restAfterSet(exerciseId, live.key)
                                            if (seconds > 0) startRest(exerciseId, live.key, seconds)
                                        }
                                    }
                                }
                            },
                            activeRest = activeRest?.takeIf { it.exerciseId == exerciseId }?.let { remaining } ?: 0,
                            restSettings = { restExerciseId = exerciseId },
                            exerciseActions = { exerciseMenuId = exerciseId },
                            setActions = { setMenu = exerciseId to it },
                            progressionContent = progressionContent,
                        )
                    }
                }
                item("workout-add-exercise") {
                    OutlinedButton(onClick = addExercise, modifier = Modifier.fillMaxWidth().heightIn(min = 49.dp)) {
                        Text(lang.t("+ Жаттығу қосу", "+ Добавить упражнение", "+ Add exercise"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    restExerciseId?.let { id ->
        draft.exercises.firstOrNull { it.exercise.id == id }?.let { movement ->
            KushSheet(lang.t("Тәсілдер арасындағы демалыс", "Отдых между подходами", "Rest between sets"), { restExerciseId = null }) {
                Text(movement.exercise.name(lang), color = scheme.onSurfaceVariant)
                if (movement.supersetGroup != null) Text(lang.t(
                    "Айналым аяқталғанда тізімдегі соңғы қатысқан жаттығудың таймері қолданылады.",
                    "После круга используется таймер последнего в списке упражнения, которое вошло в этот круг.",
                    "After a round, the timer uses the setting of the last listed exercise in that round.",
                ), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                listOf(0, 30, 60, 90, 120, 180).forEach { seconds ->
                    val label = if (seconds == 0) lang.t("Өшірулі", "Выключен", "Off") else "$seconds ${lang.t("сек", "сек", "sec")}"
                    TextButton(onClick = {
                        val saved = onChange(draft.update(movement.copy(restSeconds = seconds)))
                        if (saved && activeRest?.exerciseId == id && seconds == 0) stopRest()
                        restExerciseId = null
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (seconds == movement.restSeconds) "✓  $label" else label)
                    }
                }
            }
        }
    }
    setMenu?.let { (id, key) ->
        draft.exercises.firstOrNull { it.exercise.id == id }?.let movement@ { movement ->
            val row = movement.rows.firstOrNull { it.key == key } ?: return@movement
            KushSheet(lang.t("Тәсіл", "Подход", "Set"), { setMenu = null }) {
                WorkoutSetDetails(lang, row) { changed ->
                    if (onChange(draft.update(movement.update(changed)))) {
                        if (changed.type != row.type && activeRest != null && draft.setSharesRestRound(id, key, activeRest)) stopRest()
                        setMenu = null
                    }
                }
                TextButton(onClick = { onChange(draft.update(movement.add(afterKey = key))); setMenu = null },
                    modifier = Modifier.fillMaxWidth()) { Text(lang.t("Тәсілді көшіру", "Дублировать подход", "Duplicate set")) }
                TextButton(onClick = {
                    val saved = onChange(draft.update(movement.remove(key)))
                    if (saved && activeRest != null && draft.setSharesRestRound(id, key, activeRest)) stopRest()
                    setMenu = null
                }, modifier = Modifier.fillMaxWidth()) { Text(lang.t("Тәсілді жою", "Удалить подход", "Remove set"), color = scheme.error) }
            }
        }
    }
    exerciseMenuId?.let { id ->
        draft.exercises.firstOrNull { it.exercise.id == id }?.let { movement ->
            KushSheet(movement.exercise.name(lang), { exerciseMenuId = null }) {
                TextButton(onClick = { exerciseMenuId = null; restExerciseId = id }, modifier = Modifier.fillMaxWidth()) {
                    Text(lang.t("Демалысты баптау", "Настроить отдых", "Configure rest"))
                }
                if (draft.exercises.size > 1 || movement.supersetGroup != null) {
                    TextButton(onClick = { exerciseMenuId = null; supersetExerciseId = id }, modifier = Modifier.fillMaxWidth()) {
                        Text(lang.t("Суперсетті баптау", "Настроить суперсет", "Configure superset"))
                    }
                }
                if (movement.exercise.equipment == Equipment.BARBELL) {
                    TextButton(onClick = {
                        exerciseMenuId = null
                        plateTarget = movement.rows.firstNotNullOfOrNull { row -> row.weight.takeIf { parsePlateWeight(it) != null } }.orEmpty()
                    }, modifier = Modifier.fillMaxWidth()) { Text(plateCalculatorTitle(lang)) }
                }
                TextButton(onClick = { exerciseMenuId = null; confirmExerciseId = id }, modifier = Modifier.fillMaxWidth()) {
                    Text(lang.t("Жаттығуды алып тастау", "Убрать упражнение", "Remove exercise"), color = scheme.error)
                }
            }
        }
    }
    supersetExerciseId?.let { id ->
        val movement = draft.exercises.firstOrNull { it.exercise.id == id } ?: return@let
        val groups = draft.exercises.mapNotNull { other -> other.supersetGroup?.let { it to other.exercise.name(lang) } }
            .groupBy({ it.first }, { it.second })
        SupersetPickerSheet(lang, movement.supersetGroup, groups, { supersetExerciseId = null }) { group ->
            if (onChange(draft.update(movement.assignSuperset(group)))) {
                if (group != movement.supersetGroup && activeRest != null) stopRest()
                supersetExerciseId = null
            }
        }
    }
    plateTarget?.let { PlateCalculatorSheet(lang, it, dismiss = { plateTarget = null }) }
    confirmExerciseId?.let { id ->
        KushSheet(lang.t("Жаттығуды алып тастау?", "Убрать упражнение?", "Remove this exercise?"), { confirmExerciseId = null }) {
            Text(lang.t("Осы жаттығудың тәсілдері ағымдағы жазбадан өшеді.", "Все подходы этого упражнения будут удалены из текущей тренировки.", "Its sets will be removed from this workout."))
            TextButton(onClick = {
                val saved = onChange(draft.remove(id))
                if (saved && activeRest?.exerciseId == id) stopRest()
                confirmExerciseId = null
            }, modifier = Modifier.fillMaxWidth()) { Text(lang.t("Алып тастау", "Убрать", "Remove"), color = scheme.error) }
            TextButton(onClick = { confirmExerciseId = null }, modifier = Modifier.fillMaxWidth()) { Text(lang.t("Бас тарту", "Отмена", "Cancel")) }
        }
    }
}

@Composable
private fun WorkoutMetric(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WorkoutCard(content: @Composable ColumnScope.() -> Unit) {
    val s = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(s.surface).border(1.dp, s.outline, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
    )
}

@Composable
private fun WorkoutExerciseCard(
    lang: Language, movement: DraftExercise, reorderable: Boolean, onChange: (DraftExercise) -> Boolean, onToggle: (DraftSet) -> Unit,
    activeRest: Long, restSettings: () -> Unit, exerciseActions: () -> Unit, setActions: (Int) -> Unit,
    progressionContent: @Composable (DraftExercise, (DraftExercise) -> Boolean) -> Unit,
    previousSets: List<LiftSet>,
) {
    val s = MaterialTheme.colorScheme
    WorkoutCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ExerciseArtwork(lang, movement.exercise, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text(movement.exercise.name(lang), fontSize = 19.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
                Text(movement.exercise.equipment.title(lang), color = s.onSurfaceVariant, fontSize = 13.sp)
                movement.supersetGroup?.let { Text(supersetLabel(lang, it), color = s.primary, fontSize = 13.sp) }
            }
            if (reorderable) ExerciseGrip()
            val options = lang.t("Жаттығу әрекеттері", "Действия с упражнением", "Exercise actions")
            IconButton(onClick = exerciseActions, modifier = Modifier.semantics { contentDescription = options }) { Text("⋮", fontSize = 23.sp) }
        }
        OutlinedTextField(
            value = movement.note, onValueChange = { if (it.length <= 500) onChange(movement.copy(note = it)) },
            placeholder = { Text(lang.t("Жазба қосу…", "Добавить заметку…", "Add a note…"), fontSize = 14.sp) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = s.onSurface, fontSize = 14.sp),
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), minLines = 1, maxLines = 3,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = restSettings, contentPadding = PaddingValues(horizontal = 5.dp)) {
                val value = when {
                    activeRest > 0 -> "${activeRest / 60}:${(activeRest % 60).toString().padStart(2, '0')}"
                    movement.restSeconds > 0 -> "${movement.restSeconds} ${lang.t("с", "с", "s")}"
                    else -> lang.t("өшір.", "выкл.", "off")
                }
                Text(lang.t("Демалыс: $value", "Отдых: $value", "Rest: $value"), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            movement.targetReps?.let { range ->
                Text(lang.t("Мақсат: ${range.first}–${range.last}", "Цель: ${range.first}–${range.last}", "Target: ${range.first}–${range.last}"),
                    fontSize = 12.sp, color = s.onSurfaceVariant)
            }
        }
        progressionContent(movement, onChange)
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            SetColumn(lang.t("Тәсіл", "Подх.", "Set"), Modifier.weight(.76f))
            SetColumn(lang.t("Алдыңғы", "Прошлый", "Previous"), Modifier.weight(1.55f))
            SetColumn(lang.t("Кг", "Кг", "Kg"), Modifier.weight(1.15f))
            SetColumn(lang.t("Қайт.", "Повт.", "Reps"), Modifier.weight(1.15f))
            Spacer(Modifier.width(44.dp))
        }
        AnimatedSetRows(movement.rows) { index, row, isLive ->
                val shape = RoundedCornerShape(11.dp)
                val fill by animateColorAsState(
                    if (row.checked) s.secondaryContainer.copy(alpha = .20f)
                    else if (index % 2 == 1) s.surfaceVariant.copy(alpha = .62f) else s.surface,
                    animationSpec = tween(150), label = "set highlight",
                )
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(fill).padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    val actions = lang.t("Тәсіл ${index + 1} әрекеттері", "Действия: подход ${index + 1}", "Set ${index + 1} actions")
                    val labelDetails = listOfNotNull(row.type.title(lang), row.rir?.let { "RIR $it" }).joinToString(" · ")
                    Box(Modifier.weight(.76f).heightIn(min = 44.dp)
                        .clickable(enabled = isLive, role = Role.Button) { setActions(row.key) }.semantics {
                            contentDescription = actions
                            stateDescription = labelDetails
                        }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${index + 1}", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            setTypeBadge(lang, row.type)?.let { Text(it, fontSize = 10.sp, color = s.primary) }
                            row.rir?.let { Text("RIR $it", fontSize = 8.sp, color = s.onSurfaceVariant, maxLines = 1) }
                        }
                    }
                    val workingIndex = if (row.type == SetType.WORKING) movement.rows.take(index).count { it.type == SetType.WORKING } else -1
                    val prior = previousSets.getOrNull(workingIndex)
                    val previous = prior?.let { "${displayWeight(it.weightKg)} × ${it.reps}" } ?: "—"
                    Text(previous, Modifier.weight(1.55f), textAlign = TextAlign.Center, color = s.onSurfaceVariant,
                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    SessionNumber(row.weight, lang.t("Салмақ, тәсіл ${index + 1}", "Вес, подход ${index + 1}", "Weight, set ${index + 1}"),
                        KeyboardType.Decimal, Modifier.weight(1.15f).testTag("workout-${movement.exercise.id}-${row.key}-weight"), isLive && !row.checked) {
                        if (it.length <= 8) onChange(movement.update(row.copy(weight = it)))
                    }
                    SessionNumber(row.reps, lang.t("Қайталау, тәсіл ${index + 1}", "Повторы, подход ${index + 1}", "Reps, set ${index + 1}"),
                        KeyboardType.Number, Modifier.weight(1.15f).testTag("workout-${movement.exercise.id}-${row.key}-reps"), isLive && !row.checked) {
                        if (it.length <= 4) onChange(movement.update(row.copy(reps = it)))
                    }
                    val label = if (row.checked) lang.t("Тәсіл ${index + 1} белгісін алып тастау", "Снять отметку: подход ${index + 1}", "Uncheck set ${index + 1}")
                        else lang.t("Тәсіл ${index + 1} белгілеу", "Отметить подход ${index + 1}", "Check set ${index + 1}")
                    val enabled = isLive && (row.checked || row.validLift(movement.exercise.id) != null)
                    Surface(
                        onClick = { onToggle(row) }, enabled = enabled, shape = RoundedCornerShape(11.dp),
                        color = if (row.checked) s.primary else s.surfaceVariant,
                        contentColor = if (row.checked) s.onPrimary else s.onSurface,
                        modifier = Modifier.size(44.dp).testTag("workout-${movement.exercise.id}-${row.key}-check").semantics {
                            contentDescription = label
                            stateDescription = if (row.checked) lang.t("Аяқталды", "Записан", "Logged") else lang.t("Белгісіз", "Не записан", "Not logged")
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("✓", color = if (row.checked) s.onPrimary else if (enabled) s.onSurface else s.onSurfaceVariant.copy(alpha = .45f),
                                fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
        }
        OutlinedButton(onClick = { onChange(movement.add()) }, modifier = Modifier.fillMaxWidth().heightIn(min = 45.dp)) {
            Text(lang.t("+ Тәсіл қосу", "+ Добавить подход", "+ Add set"), fontWeight = FontWeight.SemiBold)
        }
    }
}

private val setGrowEnter = fadeIn(tween(190)) + expandVertically(tween(210), expandFrom = Alignment.Top)
private val setShrinkExit = fadeOut(tween(140)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Top)
private data class LeavingRow(val index: Int, val row: DraftSet)

// Rows stay keyed by draft IDs. Keep a removed row only until its exit animation ends;
// remaining rows retain their text-field identity and focus when indices shift.
@Composable
private fun AnimatedSetRows(rows: List<DraftSet>, rowContent: @Composable (Int, DraftSet, Boolean) -> Unit) {
    var prior by remember { mutableStateOf(rows) }
    var pendingExit by remember { mutableStateOf(emptyList<LeavingRow>()) }
    val liveKeys = rows.map { it.key }.toSet()
    val newlyRemoved = prior.mapIndexedNotNull { index, row ->
        if (row.key in liveKeys) null else LeavingRow(index, row)
    }
    val exiting = (pendingExit + newlyRemoved).distinctBy { it.row.key }.filterNot { it.row.key in liveKeys }
    val displayed = rows.toMutableList().apply {
        exiting.sortedBy { it.index }.forEach { removal -> add(removal.index.coerceIn(0, size), removal.row) }
    }
    val currentIndices = rows.mapIndexed { i, row -> row.key to i }.toMap()
    val oldKeys = prior.map { it.key }.toSet()
    SideEffect {
        if (prior != rows) prior = rows
        if (exiting != pendingExit) pendingExit = exiting
    }
    displayed.forEachIndexed { index, row ->
        key(row.key) {
            val isLive = row.key in liveKeys
            val transition = remember { MutableTransitionState(row.key in oldKeys || !isLive) }
            transition.targetState = isLive
            LaunchedEffect(isLive, transition.isIdle, transition.currentState) {
                if (!isLive && transition.isIdle && !transition.currentState)
                    pendingExit = pendingExit.filterNot { it.row.key == row.key }
            }
            AnimatedVisibility(transition, enter = setGrowEnter, exit = setShrinkExit) {
                rowContent(currentIndices[row.key] ?: index, row, isLive)
            }
        }
    }
}

@Composable
private fun SetColumn(label: String, modifier: Modifier) {
    Text(label, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun SessionNumber(value: String, label: String, keyboard: KeyboardType, modifier: Modifier, enabled: Boolean, update: (String) -> Unit) {
    val s = MaterialTheme.colorScheme
    BasicTextField(
        value = value, onValueChange = update, enabled = enabled, singleLine = true,
        textStyle = MaterialTheme.typography.labelLarge.copy(color = s.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        cursorBrush = SolidColor(s.primary), modifier = modifier.heightIn(min = 42.dp).semantics { contentDescription = label },
        decorationBox = { content ->
            Box(Modifier.heightIn(min = 42.dp).clip(RoundedCornerShape(10.dp)).background(s.surfaceVariant).padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Text("—", color = s.onSurfaceVariant, fontSize = 14.sp)
                content()
            }
        }
    )
}
