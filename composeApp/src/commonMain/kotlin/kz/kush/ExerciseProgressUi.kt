package kz.kush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.round

@Composable
internal fun ExerciseProgressButton(lang: Language, exercise: Exercise, history: List<Workout>) {
    var open by remember(exercise.id) { mutableStateOf(false) }
    val title = lang.t("Жаттығу ілгерілеуі", "Прогресс упражнения", "Exercise progress")
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(title) }
    if (open) {
        val sessions = remember(exercise.id, history) { exerciseProgress(exercise.id, history) }
        KushSheet(title, onDismiss = { open = false }) {
            Text(exercise.name(lang), style = MaterialTheme.typography.titleLarge, fontFamily = KushHeadingFont)
            if (sessions.isEmpty()) {
                Text(lang.t("Бұл жаттығуға әзірге жазылған тәсіл жоқ.", "У этого упражнения ещё нет записанных подходов.",
                    "No sets have been logged for this exercise yet."))
            } else {
                ExerciseProgressDetails(lang, exercise, sessions)
            }
        }
    }
}

@Composable
private fun ExerciseProgressDetails(lang: Language, exercise: Exercise, sessions: List<ExerciseProgressSession>) {
    var repetitions by rememberSaveable { mutableIntStateOf(5) }
    var visibleCount by rememberSaveable { mutableIntStateOf(20) }
    val chart = remember(sessions) {
        sessions.mapNotNull { it.bestWorkingWeight }.take(36).asReversed()
    }
    val volume = remember(sessions) { sessions.sumOf { it.volumeKg } }
    val max = remember(exercise, sessions) { estimatedOneRepMax(exercise, sessions) }
    val latestRecord = remember(sessions, repetitions) { repRecord(sessions, repetitions) }
    val kg = lang.t("кг", "кг", "kg")
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Text(lang.t("Үздік жұмыс салмағы", "Лучший рабочий вес", "Best working weight"),
        style = MaterialTheme.typography.titleMedium)
    if (chart.isEmpty()) {
        Text(lang.t("Жұмыс тәсілдері әлі жоқ.", "Рабочих подходов пока нет.", "No working sets yet."), color = muted)
    } else {
        ExerciseWeightChart(lang, chart, kg)
    }
    Text(lang.t("Жалпы көлем: ${progressWeight(volume)} $kg", "Общий объём: ${progressWeight(volume)} $kg",
        "Total volume: ${progressWeight(volume)} $kg"))
    Text(lang.t("Қайталау рекордтары", "Рекорды по повторениям", "Rep records"), style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(5, 8, 10).forEach { count ->
            val label = lang.t("$count рет", "$count повт.", "$count reps")
            FilterChip(selected = repetitions == count, onClick = { repetitions = count }, label = { Text(label) })
        }
    }
    if (latestRecord == null) {
        Text(lang.t("Осы қайталау санына рекорд жоқ.", "Для этого числа повторений пока нет рекорда.",
            "No record at this rep count yet."), color = muted)
    } else {
        Text("${progressWeight(latestRecord)} $kg × $repetitions")
    }
    max?.let {
        Text(lang.t("1 ретке есептік максимум: ${progressWeight(it)} $kg", "Оценка 1ПМ: ${progressWeight(it)} $kg",
            "Estimated 1RM: ${progressWeight(it)} $kg"))
    }
    HorizontalDivider()
    Text(lang.t("Тәсілдер тарихы", "История подходов", "Set history"), style = MaterialTheme.typography.titleMedium)
    sessions.take(visibleCount).forEach { session ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(formatWorkoutDate(session.finishedAt, lang), style = MaterialTheme.typography.titleSmall)
                Text(session.sets.joinToString(" · ") { it.historyLabel(lang) }, color = muted)
                Text(lang.t("Көлем: ${progressWeight(session.volumeKg)} $kg", "Объём: ${progressWeight(session.volumeKg)} $kg",
                    "Volume: ${progressWeight(session.volumeKg)} $kg"), color = muted)
            }
        }
    }
    if (visibleCount < sessions.size) {
        OutlinedButton(onClick = { visibleCount += 20 }, modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("Тағы көрсету", "Показать ещё", "Show more"))
        }
    }
}

@Composable
private fun ExerciseWeightChart(lang: Language, values: List<Double>, unit: String) {
    val scheme = MaterialTheme.colorScheme
    val peak = values.maxOrNull()?.coerceAtLeast(1.0) ?: return
    val summary = lang.t("Соңғы ${values.size} жаттығу. Соңғы жұмыс салмағы ${progressWeight(values.last())} $unit.",
        "Последние ${values.size} тренировок. Последний рабочий вес ${progressWeight(values.last())} $unit.",
        "Last ${values.size} workouts. Latest working weight ${progressWeight(values.last())} $unit.")
    Text(summary, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = summary }) {
        val inset = 7.dp.toPx()
        val width = size.width - inset * 2
        val height = size.height - inset * 2
        repeat(4) { index ->
            val y = inset + height * index / 3
            drawLine(scheme.outline, Offset(inset, y), Offset(size.width - inset, y), 1.dp.toPx())
        }
        val points = values.mapIndexed { index, value ->
            val x = if (values.size == 1) size.width / 2 else inset + width * index / values.lastIndex
            Offset(x, size.height - inset - (height * value / peak).toFloat())
        }
        points.zipWithNext().forEach { (first, second) -> drawLine(scheme.primary, first, second, 2.dp.toPx()) }
        points.forEach { drawCircle(scheme.primary, 3.dp.toPx(), it) }
    }
}

private fun progressWeight(value: Double): String = displayWeight(round(value * 10) / 10)
