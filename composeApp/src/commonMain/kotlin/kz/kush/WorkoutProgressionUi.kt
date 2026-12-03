package kz.kush

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

@Composable
internal fun WorkoutProgressionPanel(
    lang: Language,
    movement: DraftExercise,
    history: List<Workout>,
    onApply: (DraftExercise) -> Unit,
) {
    if (movement.hasProgramPrescription) {
        Text(lang.t("Бүгінгі жүктеме бағдарламада белгіленген.", "Нагрузка на сегодня задана программой.",
            "Today's load is prescribed by your program."), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        return
    }
    val rows = movement.rows.filter { it.type == SetType.WORKING }
    if (rows.none { !it.checked }) return
    val title = lang.t("Жүктеме ұсынысы", "Подсказка по нагрузке", "Load suggestion")
    var show by remember(movement.exercise.id) { mutableStateOf(false) }
    OutlinedButton(onClick = { show = true }, modifier = Modifier.fillMaxWidth()) { Text(title) }
    if (!show) return

    var step by rememberSaveable(movement.exercise.id) {
        mutableStateOf(if (movement.exercise.equipment == Equipment.DUMBBELL) "1" else "2.5")
    }
    val previous = remember(movement.exercise.id, history) { latestWorkingSets(movement.exercise.id, history) }
    val stepKg = step.inputKg()?.takeIf { it >= 0.01 }
    val suggestion = stepKg?.let { suggestProgression(previous, rows.size, movement.targetReps, it) }
    KushSheet(title, onDismiss = { show = false }) {
        Text(movement.exercise.name(lang), style = MaterialTheme.typography.titleLarge)
        if (movement.targetReps != null) {
            OutlinedTextField(value = step, onValueChange = { step = it.take(8) }, modifier = Modifier.fillMaxWidth(),
                label = { Text(lang.t("Салмақ қадамы, кг", "Шаг веса, кг", "Weight increment, kg")) },
                isError = stepKg == null, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        if (suggestion == null) {
            val reason = when {
                movement.targetReps == null -> lang.t("Үлгіде қайталау ауқымын белгілеңіз.",
                    "Задайте диапазон повторений в шаблоне.", "Set a target rep range in the routine.")
                stepKg == null -> lang.t("0,01–2000 кг аралығындағы қадамды енгізіңіз.",
                    "Введите шаг от 0,01 до 2000 кг.", "Enter an increment from 0.01 to 2000 kg.")
                else -> lang.t("Соңғы жаттығудағы барлық жұмыс тәсілдері бір салмақпен жазылуы керек.",
                    "Нужна полная запись рабочих подходов с одинаковым весом в последней тренировке.",
                    "The last workout needs a complete set of working sets at one weight.")
            }
            Text(reason, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            var weight by remember(suggestion) { mutableStateOf(displayWeight(suggestion.weightKg)) }
            var reps by remember(suggestion) { mutableStateOf(suggestion.reps.joinToString("/")) }
            val editedWeight = weight.inputKg()
            val editedReps = reps.inputReps(rows.size)
            Text(when {
                suggestion.increasesLoad -> lang.t("Барлық жұмыс тәсілі мақсатқа жетті. Келесі салмақты қолданып көріңіз.",
                    "Во всех рабочих подходах достигнут верх диапазона. Попробуйте следующий вес.",
                    "Every working set reached the top of the range. Try the next weight.")
                !previous.complete -> lang.t("Алдыңғы жұмыс тәсілдерінің толықтығы расталмады, салмақты сақтаңыз.",
                    "Полнота прошлых рабочих подходов не подтверждена, сохраните текущий вес.",
                    "Keep the weight because the previous working set count could not be confirmed.")
                else -> lang.t("Салмақты сақтап, мақсат ауқымында қайталауды қосыңыз.",
                    "Сохраните вес и добавьте повторения в пределах целевого диапазона.",
                    "Keep the weight and build reps within your target range.")
            }, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = weight, onValueChange = { weight = it.take(8) }, modifier = Modifier.fillMaxWidth(),
                label = { Text(lang.t("Салмақ, кг", "Вес, кг", "Weight, kg")) }, isError = editedWeight == null,
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(value = reps, onValueChange = { reps = it.take(rows.size * 5) }, modifier = Modifier.fillMaxWidth(),
                label = { Text(lang.t("Тәсілдегі қайталаулар", "Повторения по подходам", "Reps by set")) },
                supportingText = { Text(lang.t("Бір сан немесе / арқылы тізім", "Одно число или список через /",
                    "One number or a /-separated list")) }, isError = editedReps == null, singleLine = true)
            Button(onClick = {
                if (editedWeight != null && editedReps != null) {
                    onApply(applyProgression(movement, editedWeight, editedReps))
                    show = false
                }
            }, enabled = editedWeight != null && editedReps != null, modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Орындалмаған тәсілдерге қолдану", "Применить к неотмеченным подходам", "Apply to unchecked sets"))
            }
        }
        TextButton(onClick = { show = false }, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Өткізу", "Пропустить", "Skip"))
        }
    }
}

private fun String.inputKg(): Double? = trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..2000.0 }

private fun String.inputReps(setCount: Int): List<Int>? {
    val counts = split('/').map { it.trim().toIntOrNull()?.takeIf { value -> value in 1..1000 } ?: return null }
    return when (counts.size) {
        1 -> List(setCount) { counts.single() }
        setCount -> counts
        else -> null
    }
}
