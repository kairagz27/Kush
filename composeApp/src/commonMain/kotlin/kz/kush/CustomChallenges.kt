package kz.kush

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun CustomChallenges(
    lang: Language, history: List<Workout>, challenges: List<CustomChallenge>,
    now: () -> Long, onCreate: (CustomChallenge) -> Unit,
) {
    var editor by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    var time by remember { mutableStateOf(now()) }
    LaunchedEffect(now) {
        while (true) {
            time = now()
            kotlinx.coroutines.delay(10_000)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(lang.words("Менің сынақтарым", "Мои челленджи", "My challenges"),
            fontFamily = KushHeadingFont, fontSize = 24.sp, lineHeight = 28.sp)
        if (challenges.isEmpty()) Text(lang.words(
            "Өзің мақсат қой: неше рет және қанша күнде жаттығу керек?",
            "Поставь свою цель: сколько тренировок и за какой срок?",
            "Set your own target: how many workouts and over how many days?",
        ), color = scheme.onSurfaceVariant, fontSize = 13.sp)
        challenges.sortedWith(compareByDescending<CustomChallenge> { it.createdAt }.thenByDescending { it.id }).forEach { challenge ->
            val progress = challenge.progress(history, time)
            val status = when {
                progress >= challenge.target -> lang.words("Орындалды", "Выполнен", "Completed")
                time >= challenge.deadline -> lang.words("Мерзімі аяқталды", "Срок истёк", "Ended")
                else -> lang.words("Белсенді", "Активен", "In progress")
            }
            Surface(color = scheme.surface, shape = RoundedCornerShape(20.dp)) {
                Column(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(
                        lerp(scheme.surface, scheme.onSurface, .08f), scheme.surface,
                    ))).padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(challenge.name, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(status, color = scheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    LinearProgressIndicator(progress = { progress.toFloat() / challenge.target }, modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = scheme.onSurface, trackColor = scheme.outline)
                    val deadline = formatWorkoutDate(challenge.deadline, lang)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$progress / ${challenge.target}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(lang.words("Мерзімі: $deadline", "До $deadline", "Until $deadline"),
                            color = scheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
        }
        OutlinedButton(onClick = { editor = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = CircleShape) {
            Text(lang.words("+ Өз сынағым", "+ Свой челлендж", "+ Custom challenge"), fontWeight = FontWeight.SemiBold)
        }
    }
    if (editor) CustomChallengeEditor(lang, challenges, now, onDismiss = { editor = false }) {
        onCreate(it)
        editor = false
    }
}

@Composable
private fun CustomChallengeEditor(
    lang: Language, entries: List<CustomChallenge>, now: () -> Long,
    onDismiss: () -> Unit, onCreate: (CustomChallenge) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    val validity = newCustomChallenge(entries, name, target.toIntOrNull() ?: 0, days.toIntOrNull() ?: 0, 0) != null
    KushSheet(lang.words("Өз сынағыңды жаса", "Новый челлендж", "New challenge"), onDismiss) {
        Text(lang.words(
            "Бүгіннен бастап осы мерзімде сақталған жаттығулар ғана есептеледі.",
            "Засчитываются только завершённые тренировки, сохранённые с момента создания до окончания срока.",
            "Only completed workouts saved between creation and the deadline count.",
        ), color = scheme.onSurfaceVariant, fontSize = 13.sp)
        OutlinedTextField(name, { if (it.length <= 64) name = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(lang.words("Атауы", "Название", "Name")) }, shape = RoundedCornerShape(14.dp))
        OutlinedTextField(target, { if (it.length <= 2 && it.all { c -> c in '0'..'9' }) target = it },
            Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text(lang.words("Жаттығу саны (1–99)", "Количество тренировок (1–99)", "Workouts (1–99)")) },
            shape = RoundedCornerShape(14.dp))
        OutlinedTextField(days, { if (it.length <= 3 && it.all { c -> c in '0'..'9' }) days = it },
            Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text(lang.words("Мерзімі, күн (1–365)", "Срок, дней (1–365)", "Duration, days (1–365)")) },
            shape = RoundedCornerShape(14.dp))
        Button(onClick = {
            newCustomChallenge(entries, name, target.toIntOrNull() ?: 0, days.toIntOrNull() ?: 0, now())?.let(onCreate)
        }, enabled = validity, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = CircleShape) {
            Text(lang.words("Жасау", "Создать", "Create"), fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(lang.words("Бас тарту", "Отмена", "Cancel"))
        }
    }
}
