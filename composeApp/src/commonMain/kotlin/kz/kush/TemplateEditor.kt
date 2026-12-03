package kz.kush

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class TemplateSetRow(val key: Int, val kg: String = "", val reps: String = "")

private data class TemplateFieldRow(
    val exerciseId: String, val low: Int, val high: Int, val startingWeight: Double?,
    val sets: List<TemplateSetRow>, val nextKey: Int = sets.size + 1,
    val removingKeys: Set<Int> = emptySet(),
    val supersetGroup: Int? = null,
) {
    fun plan(): PresetLift? {
        val active = sets.filterNot { it.key in removingKeys }
        val weights = active.map { if (it.kg.isBlank()) null else parseTemplateWeight(it.kg) ?: return null }
        val reps = active.map { if (it.reps.isBlank()) null else it.reps.toIntOrNull()?.takeIf { count -> count in 1..999 } ?: return null }
        return PresetLift(exerciseId, active.size, low, high, startingWeight,
            setWeightsKg = weights.dropLastWhile { it == null }, setReps = reps.dropLastWhile { it == null },
            supersetGroup = supersetGroup)
            .takeIf(::validTemplateLift)
    }

    fun update(key: Int, change: (TemplateSetRow) -> TemplateSetRow) =
        copy(sets = sets.map { if (it.key == key) change(it) else it })
}

private fun PresetLift.fieldRow() = TemplateFieldRow(exerciseId, minReps, maxReps, startingWeightKg,
    List(sets) { i -> TemplateSetRow(i + 1, setWeightsKg.getOrNull(i)?.let(::displayWeight).orEmpty(), setReps.getOrNull(i)?.toString().orEmpty()) },
    supersetGroup = supersetGroup)

@Composable
internal fun TemplateEditor(
    lang: Language, inventory: List<Exercise>, initial: LibraryEntry?,
    scroll: ScrollState, submit: (String, List<PresetLift>, PresetTitleRef?) -> Unit, dismiss: () -> Unit,
) {
    var editing by remember(initial?.id) { mutableStateOf(initial != null) }
    var presetPicker by remember(initial?.id) { mutableStateOf(false) }
    var family by remember(initial?.id) { mutableStateOf<PresetProgram?>(null) }
    var titleRef by remember(initial?.id) { mutableStateOf(initial?.effectiveTemplateTitleRef()) }
    var name by remember(initial?.id) { mutableStateOf(initial?.visibleLabel(lang).orEmpty()) }
    var rows by remember(initial?.id) {
        mutableStateOf(initial?.routinePlan().orEmpty().map { lift ->
            (lift.takeIf(::validTemplateLift) ?: templateDefaults(lift.exerciseId)).fieldRow()
        })
    }
    var search by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var editingSupersetId by remember(initial?.id) { mutableStateOf<String?>(null) }
    val deletingIds = remember { mutableStateListOf<String>() }
    LaunchedEffect(editing, presetPicker, family?.id) { scroll.scrollTo(0) }

    if (!editing) {
        val p = family
        if (!presetPicker) {
            TemplateSourceOption(
                glyph = "▤",
                label = lang.t("Дайыннан", "Из готового", "From a preset"),
                description = lang.t("Дайын жаттығуды таңдап, өз мақсатыңа бейімде.",
                    "Выбери тренировку и настрой её под себя.", "Choose a workout and make it yours."),
                select = { presetPicker = true },
            )
            TemplateSourceOption(
                glyph = "+",
                label = lang.t("Нөлден", "С нуля", "From scratch"),
                description = lang.t("Жаттығулар мен тәсілдерді өзің қос.",
                    "Добавь упражнения и подходы сам.", "Add your own exercises and sets."),
                select = { titleRef = null; editing = true },
            )
        } else if (p == null) {
            TextButton(onClick = { presetPicker = false }, contentPadding = PaddingValues(horizontal = 2.dp)) {
                Text(lang.t("‹ Артқа", "‹ Назад", "‹ Back"))
            }
            Text(lang.t("Дайын бағдарламаны таңда", "Выбери готовую программу", "Choose a ready-made program"),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            presetPrograms.forEach { program ->
                LibrarySheetRow(program.title.text(lang), program.description.text(lang)) { family = program }
            }
        } else {
            TextButton(onClick = { family = null }, contentPadding = PaddingValues(horizontal = 2.dp)) {
                Text(lang.t("‹ Бағдарламалар", "‹ Программы", "‹ Programs"))
            }
            Text(p.title.text(lang), fontFamily = KushHeadingFont, fontSize = 23.sp)
            Text(lang.t("Жаттығу күнін таңда", "Выбери тренировку", "Choose a workout"))
            templateDays(p).forEach { day ->
                val count = day.lifts.size
                val alt = day !in p.days
                LibrarySheetRow(day.title.text(lang),
                    if (alt) lang.t("Балама · $count жаттығу", "Альтернатива · $count упражнений", "Alternative · $count exercises")
                    else lang.t("Жаттығулар: $count", "Упражнений: $count", "Exercises: $count")) {
                    name = day.title.text(lang)
                    titleRef = PresetTitleRef(p.id, day.id)
                    rows = day.lifts.map { it.fieldRow() }
                    editing = true
                }
            }
        }
        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Бас тарту", "Отмена", "Cancel"))
        }
        return
    }

    OutlinedTextField(name, { input ->
        val updated = input.take(64)
        if (updated != name) titleRef = null
        name = updated
    }, Modifier.fillMaxWidth(), singleLine = true,
        shape = RoundedCornerShape(14.dp), label = { Text(lang.t("Атауы", "Название", "Name")) })
    Text(lang.t("Жаттығулардың реті", "Порядок упражнений", "Exercise order"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Text(
        lang.t("Әр тәсілдің салмағы мен қайталауын өзгерт. Бос ұяшыққа әдепкі мән алынады.",
            "Настрой вес и повторы в каждом подходе. Пустая ячейка оставляет значение по умолчанию.",
            "Set each row’s weight and reps. Empty fields keep their defaults."),
        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val currentRows = rows.filterNot { it.exerciseId in deletingIds }
    val order = currentRows.map { it.exerciseId }
    val drag = remember(initial?.id) { ExerciseDrag() }
    fun move(from: String, to: String) { rows = rows.moveExercise(from, to) { it.exerciseId } }
    if (order.size > 1) ExerciseDragHint(lang)
    ExerciseDragArea(drag, order, scroll, { id -> inventory.firstOrNull { it.id == id }?.name(lang) ?: id }, ::move) {
        Column(Modifier.fillMaxWidth().animateContentSize(tween(180)), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            rows.forEachIndexed { index, row ->
                key(row.exerciseId) {
                    val deleting = row.exerciseId in deletingIds
                    val transition = remember { MutableTransitionState(false) }
                    transition.targetState = !deleting
                    LaunchedEffect(deleting, transition.isIdle) {
                        if (deleting && transition.isIdle && !transition.currentState) {
                            rows = rows.filterNot { it.exerciseId == row.exerciseId }
                            deletingIds.remove(row.exerciseId)
                        }
                    }
                    val label = inventory.firstOrNull { it.id == row.exerciseId }?.name(lang) ?: row.exerciseId
                    AnimatedVisibility(visibleState = transition,
                        modifier = Modifier.exerciseDragCard(drag, lang, order, row.exerciseId, label, ::move),
                        enter = fadeIn(tween(150)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(175))) {
                        val shape = RoundedCornerShape(17.dp)
                        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, shape).padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            fun update(change: (TemplateFieldRow) -> TemplateFieldRow) {
                                rows = rows.map { if (it.exerciseId == row.exerciseId) change(it) else it }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${index + 1}. $label", Modifier.weight(1f),
                                    fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                                if (order.size > 1) ExerciseGrip()
                            }
                            TemplateSetTable(lang, row, update = ::update)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (order.size > 1 || row.supersetGroup != null) {
                                    TextButton(onClick = {
                                        editingSupersetId = row.exerciseId.takeUnless { it == editingSupersetId }
                                    }, enabled = !deleting) {
                                        Text(row.supersetGroup?.let { supersetLabel(lang, it) }
                                            ?: lang.t("Суперсет", "Суперсет", "Superset"))
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { if (!deleting) deletingIds.add(row.exerciseId) }, enabled = !deleting) {
                                    Text(lang.t("Жою", "Убрать", "Remove"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (!deleting && editingSupersetId == row.exerciseId) {
                                val groups = currentRows.mapNotNull { movement -> movement.supersetGroup?.let { group ->
                                    group to (inventory.firstOrNull { it.id == movement.exerciseId }?.name(lang) ?: movement.exerciseId)
                                } }.groupBy({ it.first }, { it.second })
                                SupersetOptions(lang, row.supersetGroup, groups) { group ->
                                    update { it.copy(supersetGroup = group) }
                                    editingSupersetId = null
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    OutlinedButton(onClick = { adding = !adding; search = "" }, modifier = Modifier.fillMaxWidth()) {
        Text(if (adding) lang.t("Іздеуді жабу", "Закрыть поиск", "Close search")
            else lang.t("+ Жаттығу қосу", "+ Добавить упражнение", "+ Add exercise"))
    }
    AnimatedVisibility(adding, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KushSearchField(
            search, { search = it.take(90) },
            lang.t("Жаттығуды іздеу", "Найти упражнение", "Find exercise"),
            lang.t("Іздеуді тазалау", "Очистить поиск", "Clear search"),
        )
        val chosenIds = rows.map { it.exerciseId }.toSet()
        val matches = inventory.filter { it.id !in chosenIds && it.matches(search) }
        if (matches.isEmpty()) Text(lang.t("Ештеңе табылмады", "Ничего не найдено", "No matches"))
        else LazyColumn(Modifier.height(150.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(matches, key = { it.id }) { e ->
                LibrarySheetRow(e.name(lang), e.equipment.title(lang)) {
                    if (rows.none { it.exerciseId == e.id }) rows = rows + templateDefaults(e.id).fieldRow()
                    adding = false; search = ""
                }
            }
        }
        }
    }
    val parsed = currentRows.mapNotNull { it.plan() }
    if (parsed.size != currentRows.size) Text(lang.t("Салмақ: 0–2000 кг. Тәсілдер: 1–99. Қайталау: 1–999.",
        "Вес: 0–2000 кг. Подходов: 1–99. Повторов: 1–999.",
        "Weight: 0–2000 kg. Sets: 1–99. Reps: 1–999."),
        color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
    Button(onClick = { submit(cleanLibraryName(name), parsed, titleRef) },
        enabled = cleanLibraryName(name).isNotEmpty() && parsed.isNotEmpty() && parsed.size == currentRows.size,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(lang.t("Сақтау", "Сохранить", "Save"), fontWeight = FontWeight.SemiBold)
    }
    TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) { Text(lang.t("Бас тарту", "Отмена", "Cancel")) }
}

@Composable
private fun TemplateSourceOption(glyph: String, label: String, description: String, select: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(21.dp)
    Surface(onClick = select, shape = shape, color = colors.surface,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outline.copy(alpha = .62f), shape)) {
        Row(
            Modifier.fillMaxWidth().background(
                Brush.horizontalGradient(listOf(colors.surface, colors.surfaceVariant)), shape,
            ).padding(horizontal = 13.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(colors.surfaceVariant)
                    .border(1.dp, colors.outline.copy(alpha = .66f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(glyph, fontSize = 25.sp, fontWeight = FontWeight.Normal) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Text("›", fontSize = 25.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun TemplateSetTable(lang: Language, movement: TemplateFieldRow, update: ((TemplateFieldRow) -> TemplateFieldRow) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val remaining = movement.sets.count { it.key !in movement.removingKeys }
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        TemplateHeader(lang.t("Тәсіл", "Подх.", "Set"), Modifier.width(42.dp))
        TemplateHeader(lang.t("Кг", "Кг", "Kg"), Modifier.weight(1f))
        TemplateHeader(lang.t("Қайт.", "Повт.", "Reps"), Modifier.weight(1f))
        Spacer(Modifier.width(42.dp))
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        movement.sets.forEachIndexed { index, row ->
            key(row.key) {
                val deleting = row.key in movement.removingKeys
                val state = remember { MutableTransitionState(false) }
                state.targetState = !deleting
                LaunchedEffect(deleting, state.isIdle) {
                    if (deleting && state.isIdle && !state.currentState) {
                        update { current -> current.copy(sets = current.sets.filterNot { it.key == row.key },
                            removingKeys = current.removingKeys - row.key) }
                    }
                }
                AnimatedVisibility(state, enter = expandVertically(tween(170)) + fadeIn(tween(120)),
                    exit = shrinkVertically(tween(155)) + fadeOut(tween(100))) {
                    val n = index + 1
                    Row(Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (index % 2 == 1) colors.surfaceVariant.copy(alpha = .48f) else colors.surface)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(42.dp), contentAlignment = Alignment.Center) {
                            Text(n.toString(), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        TemplateNumber(row.kg, { value -> update { it.update(row.key) { current -> current.copy(kg = value) } } },
                            lang.t("Салмақ, $n-тәсіл", "Вес, подход $n", "Weight, set $n"), Modifier.weight(1f),
                            movement.startingWeight?.let(::displayWeight) ?: "—", decimal = true, enabled = !deleting)
                        TemplateNumber(row.reps, { value -> update { it.update(row.key) { current -> current.copy(reps = value) } } },
                            lang.t("Қайталау, $n-тәсіл", "Повторы, подход $n", "Reps, set $n"), Modifier.weight(1f),
                            movement.low.toString(), enabled = !deleting)
                        val removeLabel = lang.t("$n-тәсілді жою", "Удалить подход $n", "Remove set $n")
                        IconButton(
                            onClick = { update { current ->
                                if (current.sets.count { it.key !in current.removingKeys } > 1)
                                    current.copy(removingKeys = current.removingKeys + row.key) else current
                            } },
                            enabled = remaining > 1 && !deleting,
                            modifier = Modifier.width(42.dp).height(44.dp).semantics { contentDescription = removeLabel },
                        ) { Text("×", fontSize = 20.sp) }
                    }
                }
            }
        }
    }
    OutlinedButton(
        onClick = { update { current -> if (current.sets.size >= 99) current else
            current.copy(sets = current.sets + TemplateSetRow(current.nextKey), nextKey = current.nextKey + 1) } },
        enabled = movement.sets.size < 99,
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
    ) { Text(lang.t("+ Тәсіл қосу", "+ Добавить подход", "+ Add set"), fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun TemplateHeader(text: String, modifier: Modifier) {
    Text(text, modifier, textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TemplateNumber(
    value: String, set: (String) -> Unit, label: String, modifier: Modifier, placeholder: String,
    decimal: Boolean = false, enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val invalid = if (value.isBlank()) false else if (decimal) parseTemplateWeight(value) == null
        else value.toIntOrNull()?.let { it !in 1..999 } ?: true
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value, onValueChange = { changed ->
            val normalized = buildString { changed.forEach { c -> append(c.digitToIntOrNull()?.toString() ?: c.toString()) } }
            if (decimal) {
                if (normalized.length <= 8 && normalized.count { it == '.' || it == ',' } <= 1 &&
                    normalized.all { it in '0'..'9' || it == '.' || it == ',' }) set(normalized)
            } else if (normalized.length <= 3 && normalized.all { it in '0'..'9' }) set(normalized)
        },
        modifier = modifier.heightIn(min = 44.dp).semantics { contentDescription = label },
        enabled = enabled, singleLine = true, cursorBrush = SolidColor(colors.primary),
        textStyle = MaterialTheme.typography.labelLarge.copy(color = colors.onSurface, fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        decorationBox = { content ->
            Box(Modifier.heightIn(min = 44.dp).clip(shape).background(colors.surfaceVariant)
                .then(if (invalid) Modifier.border(1.dp, colors.error, shape) else Modifier)
                .padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Text(placeholder, color = colors.onSurfaceVariant.copy(alpha = .75f), fontSize = 15.sp)
                content()
            }
        },
    )
}

