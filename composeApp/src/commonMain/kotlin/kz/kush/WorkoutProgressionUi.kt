package kz.kush

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun WorkoutProgressionPanel(
    lang: Language, movement: DraftExercise, history: List<Workout>, onApply: (DraftExercise) -> Boolean,
) {
    if (movement.hasProgramPrescription) {
        Text(lang.t("Бүгінгі жүктеме бағдарламада белгіленген.", "Нагрузка на сегодня задана программой.",
            "Today's load is prescribed by your program."), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        return
    }
    val rows = movement.rows.filter { it.type == SetType.WORKING }
    val unchecked = rows.filterNot { it.checked }
    if (unchecked.isEmpty()) return
    val title = lang.t("Жүктеме ұсынысы", "Подсказка по нагрузке", "Load suggestion")
    var show by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { show = true }, modifier = Modifier.fillMaxWidth()) { Text(title) }
    if (!show) return

    val previous = remember(movement.exercise.id, history) { latestWorkingSets(movement.exercise.id, history) }
    var step by remember { mutableStateOf(displayWeight(defaultWeightStep(movement.exercise.equipment))) }
    val stepKg = step.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.01..2000.0 }
    val suggestion = stepKg?.let { suggestProgression(previous, rows.size, movement.targetReps, it) }
    val auto = suggestion?.let(movement::workingTargets).orEmpty()
    val edits = remember(auto, unchecked) {
        unchecked.map { row ->
            val target = auto[row.key]
            row.key to EditSetTarget(target?.let { displayWeight(it.weightKg) } ?: row.weight,
                target?.reps?.toString() ?: row.reps)
        }.toMutableStateMap()
    }
    val targets = edits.mapValues { (_, value) -> SetTarget.read(value.weight, value.reps) }
    var saveFailed by remember { mutableStateOf(false) }
    KushSheet(title, onDismiss = { show = false }) {
        Text(movement.exercise.name(lang), style = MaterialTheme.typography.titleLarge)
        if (movement.targetReps != null && previous.sets.size == rows.size &&
            previous.sets.firstOrNull()?.let { first -> previous.sets.all { it.weightKg == first.weightKg } } == true) {
            OutlinedTextField(value = step, onValueChange = { step = it.take(8) }, modifier = Modifier.fillMaxWidth(),
                label = { Text(lang.t("Салмақ қадамы, кг", "Шаг веса, кг", "Weight increment, kg")) },
                isError = stepKg == null, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        val reason = when {
            suggestion?.increasesLoad == true -> lang.t("Барлық жұмыс тәсілі мақсатқа жетті. Келесі салмақты байқап көр.",
                "Все рабочие подходы достигли верхней границы. Попробуй следующий вес.",
                "All working sets hit the top of the range. Try the next weight.")
            suggestion != null -> lang.t("Әр тәсілдің салмағын сақтап, қайталауды мақсат ауқымында арттыр.",
                "Сохрани вес каждого подхода и добавь повторения в пределах цели.",
                "Keep each set's weight and build reps within your target range.")
            else -> lang.t("Салмақ пен қайталауды өзің белгілей аласың.",
                "Ты можешь задать вес и повторы вручную.", "You can set the weight and reps yourself.")
        }
        Text(reason, color = MaterialTheme.colorScheme.onSurfaceVariant)
        unchecked.forEach { row ->
            val number = movement.rows.indexOf(row) + 1
            val edit = edits.getValue(row.key)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(edit.weight, { edits[row.key] = edit.copy(weight = it.take(8)) }, Modifier.weight(1f),
                    label = { Text(lang.t("№$number · кг", "№$number · кг", "#$number · kg")) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(edit.reps, { edits[row.key] = edit.copy(reps = it.take(4)) }, Modifier.weight(1f),
                    label = { Text(lang.t("Қайталау", "Повторы", "Reps")) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        if (saveFailed) WorkoutSaveError(lang)
        Button(onClick = {
            val next = applyProgression(movement, targets.mapNotNull { (key, target) -> target?.let { key to it } }.toMap())
            if (onApply(next)) show = false else saveFailed = true
        }, enabled = targets.values.all { it != null }, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Қолдану", "Применить", "Apply"))
        }
        TextButton(onClick = { show = false }, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Өткізу", "Пропустить", "Skip"))
        }
    }
}

private data class EditSetTarget(val weight: String, val reps: String)
