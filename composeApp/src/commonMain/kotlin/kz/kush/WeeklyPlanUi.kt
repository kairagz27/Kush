package kz.kush

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun weeklyPlanTitle(lang: Language) = lang.words("Апталық жоспар", "План на неделю", "Weekly plan")
private fun restTitle(lang: Language) = lang.words("Демалыс", "Отдых", "Rest day")
private fun todayLabel(lang: Language) = lang.words("Бүгін", "Сегодня", "Today")

/** Compact Monday–Sunday overview. The filled chips are training days, the ring is today. */
@Composable
internal fun WeeklyPlanTile(lang: Language, plan: WeeklyPlan, today: PlanWeekday, open: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val count = plan.assignments.size
    Surface(onClick = open, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        color = scheme.surface, border = BorderStroke(1.dp, scheme.outline.copy(alpha = .55f))) {
        Column(Modifier.padding(horizontal = 17.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(weeklyPlanTitle(lang), style = MaterialTheme.typography.titleLarge)
                    Text(if (count == 0) lang.words("Жаттығу күндерін таңда", "Выбери тренировочные дни", "Choose your training days")
                        else lang.words("Жаттығу күндері: $count / 7", "Тренировочных дней: $count из 7", "Training days: $count of 7"),
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Text("›", fontSize = 23.sp, color = scheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                PlanWeekday.entries.forEach { day ->
                    val active = plan[day] != null
                    Box(Modifier.weight(1f).heightIn(min = 27.dp)
                        .background(if (active) scheme.primary else scheme.surfaceVariant, CircleShape)
                        .then(if (day == today) Modifier.border(1.dp, scheme.onSurface, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center) {
                        Text(day.short.text(lang), style = MaterialTheme.typography.labelSmall,
                            color = if (active) scheme.onPrimary else scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeeklyPlanSheet(
    lang: Language, plan: WeeklyPlan, today: PlanWeekday, records: List<LibraryEntry>,
    day: PlanWeekday?, pickDay: (PlanWeekday?) -> Unit, dismiss: () -> Unit,
    assign: (PlanWeekday, PlanRoutineRef?) -> Unit, createRoutine: () -> Unit,
    savedProgression: PlannedShazmProgression? = null, progressionWeekday: PlanWeekday? = null,
    inventory: List<Exercise> = emptyList(),
) {
    val scheme = MaterialTheme.colorScheme
    var family by remember(day) { mutableStateOf<PresetProgram?>(null) }
    val group = family
    val scroll = key(day, group?.id) { rememberScrollState() }
    val back = {
        when {
            group != null -> family = null
            day != null -> pickDay(null)
            else -> dismiss()
        }
    }
    KushSheet(day?.full?.text(lang) ?: weeklyPlanTitle(lang), onDismiss = dismiss, scrollState = scroll) {
        if (day == null) {
            Text(lang.words("Жоспар әр апта сайын қайталанады. Жаттығуды белгілеу немесе өзгерту үшін күнді таңда.",
                "План повторяется каждую неделю. Нажми на день, чтобы выбрать или заменить тренировку.",
                "Your plan repeats each week. Tap a day to choose or change its workout."),
                color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            PlanWeekday.entries.forEach { weekday ->
                val routine = plan[weekday]?.resolve(records, lang)
                Surface(onClick = { pickDay(weekday) }, shape = RoundedCornerShape(15.dp), color = scheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                    border = if (weekday == today) BorderStroke(1.dp, scheme.outline) else null) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp).heightIn(min = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(35.dp).background(if (routine == null) scheme.surfaceVariant else scheme.primary,
                            CircleShape), contentAlignment = Alignment.Center) {
                            Text(weekday.short.text(lang), color = if (routine == null) scheme.onSurfaceVariant else scheme.onPrimary,
                                style = MaterialTheme.typography.labelMedium)
                        }
                        Column(Modifier.weight(1f)) {
                            val dayText = weekday.full.text(lang) + if (weekday == today) " · " + todayLabel(lang) else ""
                            Text(dayText, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                            Text(routine?.title ?: restTitle(lang), fontWeight = if (routine != null) FontWeight.SemiBold else FontWeight.Normal)
                            if (routine != null && weekday == progressionWeekday && savedProgression != null) {
                                Text("${shazmPlanTargetLabel(lang)} · ${trainingDateIso(savedProgression.date)}",
                                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                        }
                        Text("›", color = scheme.onSurfaceVariant, fontSize = 20.sp)
                    }
                }
            }
            TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) { Text(lang.words("Дайын", "Готово", "Done")) }
        } else {
            TextButton(onClick = back, contentPadding = PaddingValues(horizontal = 1.dp)) {
                Text(if (group == null) "‹ " + weeklyPlanTitle(lang)
                    else lang.words("‹ Тізімге оралу", "‹ К выбору тренировки", "‹ Back to workouts"))
            }
            if (group == null) {
                val current = plan[day]?.resolve(records, lang)
                if (current != null) {
                    Text(lang.words("Қазір: ${current.title}", "Сейчас: ${current.title}", "Scheduled: ${current.title}"),
                        fontWeight = FontWeight.SemiBold)
                    if (day == progressionWeekday && savedProgression != null) {
                        ShazmSavedPlanTargets(lang, savedProgression, inventory)
                    }
                    OutlinedButton(onClick = { assign(day, null) }, modifier = Modifier.fillMaxWidth()) {
                        Text(lang.words("Демалыс күні ету", "Сделать днём отдыха", "Make it a rest day"))
                    }
                }
                LibrarySheetRow(lang.words("+ Үлгі жасау", "+ Создать шаблон", "+ Create a routine"),
                    lang.words("Нөлден немесе дайын үлгіден", "С нуля или на основе готовой тренировки", "Start from scratch or adapt a preset"),
                    onClick = createRoutine)
                val saved = records.filter { it.kind == LibraryKind.ROUTINE && it.routinePlan().isNotEmpty() }
                    .sortedBy { exerciseOrderKey(it.visibleLabel(lang), lang) }
                if (saved.isNotEmpty()) {
                    PlanSubheading(lang.words("Менің үлгілерім", "Мои шаблоны", "My routines"))
                    saved.forEach { entry ->
                        val count = entry.routinePlan().size
                        LibrarySheetRow(entry.visibleLabel(lang), countText(lang, count)) {
                            assign(day, PlanRoutineRef.Saved(entry.id))
                        }
                    }
                }
                PlanSubheading(lang.words("Дайын бағдарламалар", "Готовые программы", "Preset programs"))
                presetPrograms.forEach { preset ->
                    LibrarySheetRow(preset.title.text(lang), preset.description.text(lang)) { family = preset }
                }
            } else {
                PlanSubheading(group.title.text(lang))
                templateDays(group).forEach { preset ->
                    LibrarySheetRow(preset.title.text(lang), countText(lang, preset.lifts.size)) {
                        assign(day, PlanRoutineRef.Preset(PresetTitleRef(group.id, preset.id)))
                    }
                }
            }
        }
    }
}

private fun countText(lang: Language, n: Int) = lang.words("Жаттығулар: $n", "Упражнений: $n", "Exercises: $n")

@Composable
private fun PlanSubheading(text: String) =
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() })
