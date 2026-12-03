package kz.kush

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun ProgramDayEditor(
    lang: Language, program: TrainingProgram, slot: ProgramSlot, inventory: List<Exercise>,
    save: (ProgramDay, Map<String, Double>) -> Unit, remove: () -> Unit,
) {
    val existing = program[slot]
    var title by remember { mutableStateOf(existing?.title ?: programDayLabel(lang, slot.day)) }
    var rows by remember { mutableStateOf(existing?.lifts.orEmpty().map { it.fields(program.maxima) }) }
    var adding by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    OutlinedTextField(title, { title = it.take(64) }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(lang.words("Жаттығу атауы", "Название тренировки", "Workout name")) })
    for (row in rows) {
        key(row.exerciseId) {
            val name = inventory.firstOrNull { it.id == row.exerciseId }?.name(lang) ?: row.exerciseId
            ProgramLiftEditor(lang, name, row, change = { updated ->
                rows = rows.map { if (it.exerciseId == updated.exerciseId) updated else it }
            }, remove = { rows = rows.filterNot { it.exerciseId == row.exerciseId } })
        }
    }
    OutlinedButton(onClick = { search = ""; adding = !adding }, modifier = Modifier.fillMaxWidth()) {
        Text(if (adding) lang.words("Іздеуді жабу", "Закрыть поиск", "Close search")
            else lang.words("Жаттығу қосу", "Добавить упражнение", "Add exercise"))
    }
    if (adding) {
        OutlinedTextField(search, { search = it.take(100) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(lang.words("Жаттығуды іздеу", "Найти упражнение", "Find exercise")) })
        val results = inventory.asSequence().filter { exercise ->
            rows.none { it.exerciseId == exercise.id } && (search.isBlank() || exercise.matches(search))
        }.sortedBy { exerciseOrderKey(it.name(lang), lang) }.take(12).toList()
        if (results.isEmpty()) Text(lang.words("Жаттығу табылмады", "Упражнения не найдены", "No exercises found"))
        for (item in results) {
            LibrarySheetRow(item.name(lang), item.equipment.title(lang)) {
                rows = rows + ProgramLiftFields(item.id, kilograms = if (item.equipment == Equipment.BODYWEIGHT) "0" else "",
                    maximum = program.maxima[item.id]?.let(::displayWeight).orEmpty())
                adding = false
            }
        }
    }
    val programmed = rows.mapNotNull { it.prescription() }
    val maxima = program.maxima + rows.filter { it.usePercent }.mapNotNull { row ->
        row.parsedMaximum()?.let { row.exerciseId to it }
    }.toMap()
    val valid = title.isNotBlank() && programmed.isNotEmpty() && programmed.size == rows.size &&
        programmed.all { it.prescribe(maxima) != null }
    if (!valid && rows.isNotEmpty()) {
        Text(lang.words("Тәсілдерді, қайталау ауқымын және салмақты тексер. Пайыз үшін өз 1RM мәніңді енгіз.",
            "Проверь подходы, диапазон повторений и вес. Для процентов введи свой 1ПМ.",
            "Check the sets, rep range, and weight. For percentages, enter your own 1RM."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Button(onClick = { save(ProgramDay(title.trim(), programmed), maxima) }, enabled = valid, modifier = Modifier.fillMaxWidth()) {
        Text(lang.words("Жаттығуды сақтау", "Сохранить тренировку", "Save workout"))
    }
    if (existing != null) {
        TextButton(onClick = remove, modifier = Modifier.fillMaxWidth()) {
            Text(lang.words("Осы күнді демалыс күні ету", "Сделать этот день днём отдыха", "Make this a rest day"),
                color = MaterialTheme.colorScheme.error)
        }
    }
}

private data class ProgramLiftFields(
    val exerciseId: String, val sets: String = "3", val minReps: String = "8", val maxReps: String = "12",
    val usePercent: Boolean = false, val kilograms: String = "", val percent: String = "", val maximum: String = "",
) {
    fun parsedMaximum(): Double? = parseTemplateWeight(maximum)?.takeIf { it > 0.0 }

    fun prescription(): ProgramLift? {
        val setCount = sets.toIntOrNull()?.takeIf { it in 1..99 } ?: return null
        val lower = minReps.toIntOrNull()?.takeIf { it in 1..999 } ?: return null
        val upper = maxReps.toIntOrNull()?.takeIf { it in lower..999 } ?: return null
        val load = if (usePercent) {
            val value = parseTemplateWeight(percent)?.takeIf { it in 1.0..100.0 } ?: return null
            if (parsedMaximum() == null) return null
            ProgramLoad.Percent(value)
        } else ProgramLoad.Kilograms(parseTemplateWeight(kilograms) ?: return null)
        return ProgramLift(exerciseId, setCount, lower, upper, load)
    }
}

private fun ProgramLift.fields(maxima: Map<String, Double>): ProgramLiftFields {
    val kg = (load as? ProgramLoad.Kilograms)?.value?.let(::displayWeight).orEmpty()
    val percent = (load as? ProgramLoad.Percent)?.value?.let(::displayWeight).orEmpty()
    val maximum = maxima[exerciseId]?.let(::displayWeight).orEmpty()
    return ProgramLiftFields(exerciseId, sets.toString(), minReps.toString(), maxReps.toString(), load is ProgramLoad.Percent,
        kg, percent, maximum)
}

@Composable
private fun ProgramLiftEditor(
    lang: Language, name: String, row: ProgramLiftFields, change: (ProgramLiftFields) -> Unit, remove: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ProgramNumber(row.sets, lang.words("Тәсіл", "Подх.", "Sets"), { change(row.copy(sets = it)) }, Modifier.weight(1f), decimal = false)
                ProgramNumber(row.minReps, lang.words("Мин. қайт.", "Мин. повт.", "Min reps"), { change(row.copy(minReps = it)) }, Modifier.weight(1f), decimal = false)
                ProgramNumber(row.maxReps, lang.words("Макс. қайт.", "Макс. повт.", "Max reps"), { change(row.copy(maxReps = it)) }, Modifier.weight(1f), decimal = false)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FilterChip(selected = !row.usePercent, onClick = { change(row.copy(usePercent = false)) },
                    label = { Text(lang.words("Салмақ", "Вес", "Weight")) })
                FilterChip(selected = row.usePercent, onClick = { change(row.copy(usePercent = true)) },
                    label = { Text(lang.words("1RM пайызы", "% от 1ПМ", "% of 1RM")) })
            }
            if (row.usePercent) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ProgramNumber(row.percent, lang.words("Пайыз", "Процент", "Percent"), { change(row.copy(percent = it)) }, Modifier.weight(1f))
                    ProgramNumber(row.maximum, lang.words("1RM, кг", "1ПМ, кг", "1RM, kg"), { change(row.copy(maximum = it)) }, Modifier.weight(1f))
                }
                Text(lang.words("Бұл 1RM бағдарламадағы осы жаттығуға ортақ.", "Этот 1ПМ используется для упражнения во всей программе.",
                    "This 1RM applies to this exercise throughout the program."), style = MaterialTheme.typography.bodySmall)
            } else {
                ProgramNumber(row.kilograms, lang.words("Салмақ, кг", "Вес, кг", "Weight, kg"),
                    { change(row.copy(kilograms = it)) }, Modifier.fillMaxWidth())
            }
            TextButton(onClick = remove) {
                Text(lang.words("Жаттығуды алып тастау", "Убрать упражнение", "Remove exercise"), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ProgramNumber(
    value: String, label: String, update: (String) -> Unit, modifier: Modifier, decimal: Boolean = true,
) {
    OutlinedTextField(value, { update(it.take(if (decimal) 8 else 3)) }, modifier, singleLine = true,
        label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number))
}
