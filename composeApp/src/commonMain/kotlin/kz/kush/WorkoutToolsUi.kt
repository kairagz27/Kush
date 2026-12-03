package kz.kush

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

internal fun supersetLabel(lang: Language, group: Int?): String = if (group == null) {
    lang.t("Суперсетсіз", "Без суперсета", "No superset")
} else lang.t("Суперсет $group", "Суперсет $group", "Superset $group")

internal fun setTypeBadge(lang: Language, type: SetType): String? = when (type) {
    SetType.WORKING -> null
    SetType.WARMUP -> lang.t("Қ", "Р", "WU")
    SetType.DROP -> lang.t("Д", "Д", "D")
}

@Composable
internal fun SupersetPickerSheet(
    lang: Language, current: Int?, groups: Map<Int, List<String>>, dismiss: () -> Unit, choose: (Int?) -> Unit,
) {
    KushSheet(lang.t("Суперсет", "Суперсет", "Superset"), dismiss) {
        SupersetOptions(lang, current, groups, choose)
    }
}

@Composable
internal fun SupersetOptions(lang: Language, current: Int?, groups: Map<Int, List<String>>, choose: (Int?) -> Unit) {
    Text(lang.t(
        "Бір суперсетті кемінде екі жаттығуға тағайында. Демалыс айналымдағы соңғы жұмыс тәсілінен кейін басталады.",
        "Назначь один суперсет минимум двум упражнениям. Отдых начинается после последнего рабочего подхода круга.",
        "Assign the same superset to at least two exercises. Rest starts after the last working set of the round.",
    ), style = MaterialTheme.typography.bodyMedium)
    LibrarySheetRow(supersetLabel(lang, null), if (current == null) "✓" else "") { choose(null) }
    for ((id, members) in groups.entries.sortedBy { it.key }) {
        val names = members.joinToString(", ")
        LibrarySheetRow(supersetLabel(lang, id), if (current == id) "✓ $names" else names) { choose(id) }
    }
    val next = nextSupersetGroup(groups.keys)
    LibrarySheetRow(lang.t("Жаңа суперсет", "Новый суперсет", "New superset"), supersetLabel(lang, next)) { choose(next) }
}

@Composable
internal fun WorkoutSetDetails(lang: Language, row: DraftSet, save: (DraftSet) -> Unit) {
    var type by remember(row.key) { mutableStateOf(row.type) }
    var rir by remember(row.key) { mutableStateOf(row.rir?.toString().orEmpty()) }
    Text(lang.t("Тәсіл түрі", "Тип подхода", "Set type"), style = MaterialTheme.typography.titleMedium)
    for (option in SetType.entries) {
        LibrarySheetRow(option.title(lang), if (type == option) "✓" else "") { type = option }
    }
    OutlinedTextField(rir, { input -> if (input.length <= 2 && input.all { it in '0'..'9' }) rir = input },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        label = { Text(lang.t("Қайталау қоры (міндетті емес)", "RIR (необязательно)", "RIR (optional)")) },
        supportingText = { Text(lang.t("Қанша қайталау жасай алар едің", "Сколько повторов оставалось в запасе", "Reps you could still have done")) },
    )
    Button(onClick = { save(row.copy(type = type, rir = rir.toIntOrNull())) }, modifier = Modifier.fillMaxWidth()) {
        Text(lang.t("Сақтау", "Сохранить", "Save"))
    }
}

internal fun plateCalculatorTitle(lang: Language) = lang.t("Диск калькуляторы", "Калькулятор блинов", "Plate calculator")

private val initialPlateStock = listOf(
    PlateStock(25.0, 1), PlateStock(20.0, 2), PlateStock(15.0, 1), PlateStock(10.0, 1),
    PlateStock(5.0, 1), PlateStock(2.5, 1), PlateStock(1.25, 1), PlateStock(0.5, 0), PlateStock(0.25, 0),
)

@Composable
internal fun PlateCalculatorSheet(lang: Language, initialTarget: String, dismiss: () -> Unit) {
    var bar by remember { mutableStateOf("20") }
    var target by remember { mutableStateOf(initialTarget) }
    var stock by remember { mutableStateOf(initialPlateStock) }
    var newSize by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<PlateLoads?>(null) }
    val barWeight = parsePlateWeight(bar)
    val targetWeight = parsePlateWeight(target)
    KushSheet(plateCalculatorTitle(lang), dismiss) {
        val onInput = { result = null }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlateWeightField(bar, lang.t("Гриф, кг", "Гриф, кг", "Bar, kg"), Modifier.weight(1f)) { bar = it; onInput() }
            PlateWeightField(target, lang.t("Мақсат, кг", "Цель, кг", "Target, kg"), Modifier.weight(1f)) { target = it; onInput() }
        }
        Text(lang.t("Бір жаққа қолжетімді дискілер", "Доступные блины на одну сторону", "Available plates per side"),
            style = MaterialTheme.typography.titleMedium)
        Text(lang.t("Екі жаққа бірдей дискілер қойылады.", "На обе стороны ставятся одинаковые блины.", "Both sides use matching plates."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        for (plate in stock) {
            PlateCountRow(lang, plate.weightKg, plate.countPerSide) { count ->
                stock = stock.map { if (it.weightKg == plate.weightKg) it.copy(countPerSide = count) else it }
                onInput()
            }
        }
        if (stock.size < 20) {
            val custom = parsePlateWeight(newSize)?.takeIf { size -> size > 0 && stock.none { it.weightKg == size } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PlateWeightField(newSize, lang.t("Диск салмағы, кг", "Вес блина, кг", "Plate size, kg"), Modifier.weight(1f)) { newSize = it }
                Button(onClick = {
                    if (custom != null) {
                        stock = (stock + PlateStock(custom, 1)).sortedByDescending { it.weightKg }
                        newSize = ""
                        onInput()
                    }
                }, enabled = custom != null) { Text(lang.t("Қосу", "Добавить", "Add size")) }
            }
        }
        Button(
            onClick = {
                if (barWeight != null && targetWeight != null) {
                    result = calculatePlateLoads(barWeight, targetWeight, stock)
                }
            }, enabled = barWeight != null && targetWeight != null, modifier = Modifier.fillMaxWidth(),
        ) { Text(lang.t("Есептеу", "Рассчитать", "Calculate")) }
        result?.let { loads ->
            if (loads.exact != null) PlateLoadOption(lang, lang.t("Дәл салмақ", "Точный вес", "Exact weight"), loads.exact)
            else {
                Text(lang.t("Дәл салмақ жиналмайды.", "Точный вес не собрать.", "The target weight is unavailable."),
                    style = MaterialTheme.typography.bodyMedium)
                loads.below?.let { PlateLoadOption(lang, lang.t("Төменгі нұсқа", "Ближайший меньший", "Nearest lower"), it) }
                loads.above?.let { PlateLoadOption(lang, lang.t("Жоғарғы нұсқа", "Ближайший больший", "Nearest higher"), it) }
            }
        }
    }
}

@Composable
private fun PlateWeightField(value: String, label: String, modifier: Modifier, change: (String) -> Unit) {
    OutlinedTextField(value, { if (it.length <= 8) change(it) }, modifier = modifier,
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        isError = value.isNotBlank() && parsePlateWeight(value) == null)
}

@Composable
private fun PlateCountRow(lang: Language, weight: Double, count: Int, change: (Int) -> Unit) {
    val weightLabel = "${displayWeight(weight)} ${lang.t("кг", "кг", "kg")}"
    val remove = lang.t("$weightLabel дискін азайту", "Уменьшить число блинов $weightLabel", "Remove a $weightLabel plate")
    val add = lang.t("$weightLabel дискін қосу", "Добавить блин $weightLabel", "Add a $weightLabel plate")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(weightLabel, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        FilledTonalIconButton(onClick = { change(count - 1) }, enabled = count > 0,
            modifier = Modifier.size(44.dp).semantics { contentDescription = remove }) { Text("−") }
        Text(count.toString())
        FilledTonalIconButton(onClick = { change(count + 1) }, enabled = count < 20,
            modifier = Modifier.size(44.dp).semantics { contentDescription = add }) { Text("+") }
    }
}

@Composable
private fun PlateLoadOption(lang: Language, label: String, load: BarbellLoad) {
    val kg = lang.t("кг", "кг", "kg")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label · ${displayWeight(load.totalKg)} $kg", fontWeight = FontWeight.SemiBold)
        if (load.platesPerSide.isEmpty()) Text(lang.t("Тек гриф", "Только гриф", "Bar only"))
        else {
            Text(lang.t("Бір жағы, грифтің ортасынан сыртқа", "Одна сторона, от центра грифа к краю", "One side, from the centre out"),
                style = MaterialTheme.typography.bodySmall)
            load.platesPerSide.forEachIndexed { index, plate ->
                Text("${index + 1}. ${plate.countPerSide} × ${displayWeight(plate.weightKg)} $kg")
            }
        }
    }
}
