package kz.kush

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun NewLibraryMenu(lang: Language, pick: (LibraryKind) -> Unit) {
    LibraryKind.entries.forEachIndexed { index, kind ->
        Surface(
            onClick = { pick(kind) }, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) {
                    Text(listOf("▱", "▤", "↔")[index], fontSize = 25.sp)
                }
                Column {
                    Text(kind.title(lang), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text(kind.description(lang), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
internal fun LibraryEditor(
    lang: Language, kind: LibraryKind, inventory: List<Exercise>, records: List<LibraryEntry>,
    submit: (String, List<String>, MuscleGroup, Equipment) -> Unit, dismiss: () -> Unit,
) {
    var name by remember(kind) { mutableStateOf("") }
    var search by remember(kind) { mutableStateOf("") }
    var selected by remember(kind) { mutableStateOf(emptyList<String>()) }
    var muscle by remember(kind) { mutableStateOf(MuscleGroup.FULL_BODY) }
    var gear by remember(kind) { mutableStateOf(Equipment.BODYWEIGHT) }
    OutlinedTextField(name, { if (it.length <= 64) name = it }, Modifier.fillMaxWidth(), singleLine = true,
        shape = RoundedCornerShape(14.dp), label = { Text(lang.t("Атауы", "Название", "Name")) })
    when (kind) {
        LibraryKind.EXERCISE -> {
            Text(lang.t("Бұлшықеттер", "Мышцы", "Muscles"), fontWeight = FontWeight.SemiBold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MuscleGroup.entries.forEach { m -> FilterChip(muscle == m, { muscle = m }, { Text(m.title(lang)) }) }
            }
            Text(lang.t("Жабдық", "Оборудование", "Equipment"), fontWeight = FontWeight.SemiBold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Equipment.entries.forEach { g -> FilterChip(gear == g, { gear = g }, { Text(g.title(lang)) }) }
            }
        }
        LibraryKind.PROGRAM, LibraryKind.ROUTINE -> {
            if (kind == LibraryKind.ROUTINE) {
                OutlinedTextField(search, { search = it.take(90) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(lang.t("Жаттығуды іздеу", "Найти упражнение", "Find exercise")) })
            }
            val choices = if (kind == LibraryKind.ROUTINE) inventory.filter { it.matches(search) }.map { it.id to it.name(lang) }
                else records.filter { it.kind == LibraryKind.ROUTINE }.map { it.id to it.visibleLabel(lang) }
            if (choices.isEmpty()) {
                Text(if (kind == LibraryKind.PROGRAM) lang.t("Алдымен үлгі жаса", "Сначала создай шаблон", "Create a routine first")
                    else lang.t("Ештеңе табылмады", "Ничего не найдено", "No matches"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(Modifier.height(170.dp)) {
                    items(choices, key = { it.first }) { (id, label) ->
                        val checked = id in selected
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Checkbox) {
                                selected = if (checked) selected - id else selected + id
                            }.padding(vertical = 6.dp, horizontal = 4.dp).heightIn(min = 42.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, Modifier.weight(1f), fontSize = 14.sp)
                            Checkbox(checked, onCheckedChange = null)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .35f))
                    }
                }
            }
        }
    }
    Button(
        onClick = { submit(cleanLibraryName(name), selected, muscle, gear) },
        enabled = cleanLibraryName(name).isNotEmpty() && (kind == LibraryKind.EXERCISE || selected.isNotEmpty()),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text(lang.t("Сақтау", "Сохранить", "Save"), fontWeight = FontWeight.SemiBold) }
    TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) { Text(lang.t("Бас тарту", "Отмена", "Cancel")) }
}

@Composable
internal fun LibraryHeading(
    lang: Language, section: LibraryKind, select: (LibraryKind) -> Unit, openMenu: () -> Unit,
    titleVisible: Boolean = true,
) {
    Column(Modifier.padding(horizontal = 18.dp)) {
        ScrollTitle(titleVisible) {
            Text(lang.t("Менің кітапханам", "Моя библиотека", "Your library"),
                Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 3.dp).semantics { heading() },
                fontSize = 29.sp, fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, lineHeight = 34.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.weight(1f).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val scheme = MaterialTheme.colorScheme
                val measure = rememberTextMeasurer()
                LibraryKind.entries.forEach { kind ->
                    val title = when (kind) {
                        LibraryKind.PROGRAM -> lang.t("Бағдарламалар", "Программы", "Programs")
                        LibraryKind.ROUTINE -> lang.t("Үлгілер", "Шаблоны", "Routines")
                        LibraryKind.EXERCISE -> lang.t("Жаттығулар", "Упражнения", "Exercises")
                    }
                    val chosen = section == kind
                    val pill = RoundedCornerShape(60.dp)
                    BoxWithConstraints(Modifier.weight(1f).height(48.dp).clip(pill)
                        .selectable(selected = chosen, role = Role.Tab, onClick = { select(kind) }),
                        contentAlignment = Alignment.Center) {
                        val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        val width = with(LocalDensity.current) { (maxWidth - 6.dp).coerceAtLeast(0.dp).roundToPx() }
                        val fitted = listOf(12.sp, 11.sp, 10.sp, 9.sp).firstOrNull {
                            measure.measure(title, style.copy(fontSize = it), maxLines = 1, softWrap = false).size.width <= width
                        } ?: 9.sp
                        Box(Modifier.fillMaxWidth().height(32.dp).background(
                            if (chosen) scheme.primary else scheme.background, pill,
                        ).border(1.dp, if (chosen) scheme.primary else scheme.outline, pill),
                            contentAlignment = Alignment.Center) {
                            Text(title, color = if (chosen) scheme.onPrimary else scheme.onSurfaceVariant,
                                style = style, fontSize = fitted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            val addLabel = lang.t("Кітапханаға қосу", "Добавить в библиотеку", "Add to library")
            IconButton(onClick = openMenu, modifier = Modifier.semantics { contentDescription = addLabel }) {
                Text("+", fontSize = 30.sp, fontWeight = FontWeight.Light)
            }
        }
    }
}

@Composable
internal fun LibraryCollections(
    lang: Language, section: LibraryKind, records: List<LibraryEntry>,
    showPreset: (PresetProgram) -> Unit, showCustom: (LibraryEntry) -> Unit,
    showDay: (PresetDay) -> Unit, onCreateRoutine: () -> Unit,
    onRequestRemoveTemplate: (LibraryEntry) -> Unit,
    weeklyPlanTile: @Composable () -> Unit,
) {
    var order by remember(section) { mutableStateOf(ExerciseOrder.NAME) }
    val applicable = records.filter { it.kind == section }
    val saved = if (order == ExerciseOrder.NAME) applicable.sortedBy { exerciseOrderKey(it.visibleLabel(lang), lang) }
        else applicable.sortedByDescending { it.id.removePrefix("local-").toLongOrNull() ?: Long.MIN_VALUE }
    LazyColumn(
        contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (section == LibraryKind.PROGRAM) {
            item("weekly-plan") { weeklyPlanTile() }
            item { Text(lang.t("Дайын бағдарламалар", "Готовые программы", "Preset programs"), fontSize = 19.sp, fontWeight = FontWeight.SemiBold) }
            items(presetPrograms, key = { it.id }) { p -> LibrarySheetRow(p.title.text(lang), p.description.text(lang)) { showPreset(p) } }
        }
        item {
            Text(if (section == LibraryKind.PROGRAM) lang.t("Менің бағдарламаларым", "Мои программы", "My programs")
                else lang.t("Менің үлгілерім", "Мои шаблоны", "My routines"), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            if (saved.isEmpty()) Text(lang.t("Жаңа жазба қосу үшін + бас", "Нажми +, чтобы добавить", "Tap + to add an item"),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            else ExerciseOrderMenu(lang, order, { order = it }, recentAdded = true)
        }
        items(saved, key = { it.id }) { entry ->
            val count = entry.items.size
            val subtitle = if (section == LibraryKind.PROGRAM) lang.t("Үлгілер: $count", "Шаблонов: $count", "Routines: $count")
                else lang.t("Жаттығулар: $count", "Упражнений: $count", "Exercises: $count")
            if (section == LibraryKind.ROUTINE) {
                val action = lang.t("Үлгіні жою", "Удалить шаблон", "Remove template")
                LibrarySheetRow(
                    entry.visibleLabel(lang), subtitle, modifier = Modifier.animateItem(),
                    manageLabel = action, onManage = { onRequestRemoveTemplate(entry) },
                ) { showCustom(entry) }
            } else LibrarySheetRow(entry.visibleLabel(lang), subtitle) { showCustom(entry) }
        }
        if (section == LibraryKind.ROUTINE) {
            item {
                OutlinedButton(onClick = onCreateRoutine, modifier = Modifier.fillMaxWidth()) {
                    Text(lang.t("+ Үлгі жасау", "+ Создать шаблон", "+ Create template"))
                }
            }
            item {
                Spacer(Modifier.height(5.dp))
                Text(lang.t("Дайын жаттығулар", "Готовые тренировки", "Ready-made workouts"),
                    fontSize = 21.sp, fontFamily = KushHeadingFont)
            }
            presetPrograms.forEach { p ->
                item("group-${p.id}") {
                    Text(p.title.text(lang), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                }
                items(templateDays(p), key = { day -> "ready-${p.id}-${day.id}" }) { day ->
                    val count = day.lifts.size
                    LibrarySheetRow(day.title.text(lang),
                        if (day in p.days) lang.t("Жаттығулар: $count", "Упражнений: $count", "Exercises: $count")
                        else lang.t("Балама · $count жаттығу", "Альтернатива · $count упражнений", "Alternative · $count exercises")) { showDay(day) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibrarySheetRow(
    title: String, detail: String,
    modifier: Modifier = Modifier, manageLabel: String? = null, onManage: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    if (onManage == null) {
        Surface(
            onClick = onClick, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
            modifier = modifier.fillMaxWidth(),
        ) { LibraryRowContent(title, detail) }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).combinedClickable(
                    role = Role.Button, onClick = onClick, onLongClickLabel = manageLabel, onLongClick = onManage,
                )) { LibraryRowContent(title, detail, chevron = false) }
                IconButton(onClick = onManage, modifier = Modifier.padding(end = 5.dp).semantics {
                    contentDescription = listOfNotNull(manageLabel, title).joinToString(": ")
                }) { Text("⋯", fontSize = 24.sp) }
            }
        }
    }
}

@Composable
private fun LibraryRowContent(title: String, detail: String, chevron: Boolean = true) {
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        if (chevron) Text("›", fontSize = 22.sp, modifier = Modifier.padding(start = 8.dp))
    }
}
