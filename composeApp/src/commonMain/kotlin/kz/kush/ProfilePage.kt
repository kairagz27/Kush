package kz.kush

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

@Composable
internal fun ProfilePage(
    lang: Language, profile: LocalProfile?, history: List<Workout>, now: Long,
    onBack: () -> Unit, onSettings: () -> Unit, onEdit: () -> Unit, onHistory: () -> Unit,
) {
    val metrics = remember(now, history) { computeProfileMetrics(history, now) }
    val scheme = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = scheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 550.dp).fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                val back = lang.words("Артқа", "Назад", "Back")
                val settings = lang.words("Баптаулар", "Настройки", "Settings")
                IconButton(onBack, Modifier.semantics { contentDescription = back }) { Text("‹", fontSize = 31.sp) }
                Text(lang.words("Профиль", "Профиль", "Profile"), Modifier.weight(1f).semantics { heading() }, textAlign = TextAlign.Center,
                    fontFamily = KushHeadingFont, fontSize = 24.sp)
                IconButton(onSettings, Modifier.semantics { contentDescription = settings }) { ProfileGearIcon() }
            }
            Column(Modifier.widthIn(max = 550.dp).fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 17.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ProfileAvatar(profile, Modifier.size(90.dp))
                Text(
                    profile?.displayName?.takeIf { it.isNotBlank() } ?: lang.words("Менің профилім", "Мой профиль", "My profile"),
                    fontFamily = KushHeadingFont, fontSize = 30.sp, lineHeight = 35.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                    ProfileMetricCell(metrics.total, ProfileMetric.WORKOUTS, lang, Modifier.weight(1f))
                    VerticalDivider(Modifier.padding(vertical = 6.dp), color = scheme.outline)
                    ProfileMetricCell(metrics.total, ProfileMetric.VOLUME, lang, Modifier.weight(1f))
                    VerticalDivider(Modifier.padding(vertical = 6.dp), color = scheme.outline)
                    ProfileMetricCell(metrics.total, ProfileMetric.SETS, lang, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onEdit, Modifier.weight(1.2f).heightIn(min = 48.dp), shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                        Text(if (profile == null) lang.words("Профиль жасау", "Создать профиль", "Create profile")
                            else lang.words("Өзгерту", "Редактировать", "Edit profile"), textAlign = TextAlign.Center)
                    }
                    OutlinedButton(onHistory, Modifier.weight(1f).heightIn(min = 48.dp), shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                        Text(lang.words("Тарих", "История", "History"), textAlign = TextAlign.Center)
                    }
                }
                if (profile != null) Column(
                    Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(lang.words("Мақсат: ${profile.goal.title(lang)}", "Цель: ${profile.goal.title(lang)}", "Goal: ${profile.goal.title(lang)}"),
                        color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, fontSize = 13.sp)
                    if (profile.note.isNotBlank()) Text(profile.note, textAlign = TextAlign.Center, fontSize = 14.sp, lineHeight = 20.sp)
                }
                ProfileChart(lang, metrics.days)
            }
        }
    }
}

@Composable
private fun ProfileGearIcon() {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(21.dp)) {
        val gear = Path()
        for (index in 0 until 32) {
            val angle = (index - .5) * (2.0 * PI / 32) - PI / 2
            val radius = size.minDimension * if (index % 4 in 1..2) .46f else .37f
            val x = center.x + radius * cos(angle).toFloat()
            val y = center.y + radius * sin(angle).toFloat()
            if (index == 0) gear.moveTo(x, y) else gear.lineTo(x, y)
        }
        gear.close()
        val stroke = Stroke(1.45.dp.toPx(), cap = StrokeCap.Round)
        drawPath(gear, ink, style = stroke)
        drawCircle(ink, radius = size.minDimension * .158f, style = stroke)
    }
}

private fun profileNumber(value: Double, lang: Language): String {
    if (!value.isFinite()) return "∞"
    val rounded = value.roundToLong()
    if (value >= 1000.0 || value == rounded.toDouble()) return rounded.toString().reversed().chunked(3).joinToString(" ").reversed()
    val tenths = (value * 10).roundToLong()
    return if (tenths % 10 == 0L) (tenths / 10).toString()
        else "${tenths / 10}${lang.words(",", ",", ".")}${tenths % 10}"
}

@Composable
private fun ProfileMetricCell(totals: ProfileTotals, metric: ProfileMetric, lang: Language, modifier: Modifier) {
    Column(modifier.padding(horizontal = 3.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(profileNumber(totals.value(metric), lang) + if (metric == ProfileMetric.VOLUME) lang.words(" кг", " кг", " kg") else "",
            fontWeight = FontWeight.SemiBold, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
        Text(metric.title(lang), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp,
            textAlign = TextAlign.Center, lineHeight = 14.sp)
    }
}

@Composable
private fun ProfileChart(lang: Language, days: List<ProfileTotals>) {
    var selectedName by rememberSaveable { mutableStateOf(ProfileMetric.VOLUME.name) }
    val current = ProfileMetric.entries.first { it.name == selectedName }
    val values = days.map { it.value(current) }
    val peak = values.filter(Double::isFinite).maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val heights = values.map { value ->
        animateFloatAsState(if (value.isFinite()) (value / peak).toFloat() else 1f,
            tween(durationMillis = 260), label = "profile-chart").value
    }
    val scheme = MaterialTheme.colorScheme
    val unit = if (current == ProfileMetric.VOLUME) lang.words(" кг", " кг", " kg") else ""
    val labels = (6 downTo 0).map { offset -> if (offset == 0) lang.words("Бүгін", "Сегодня", "Today") else "−$offset" }
    val noData = values.all { it == 0.0 }
    val title = lang.words("Соңғы 7 күн", "Последние 7 дней", "Last 7 days")
    val summary = "$title. ${current.title(lang)}. " +
        values.mapIndexed { i, value -> "${labels[i]}: ${profileNumber(value, lang)}$unit" }.joinToString(". ")
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = scheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, fontFamily = KushHeadingFont, fontSize = 22.sp)
            Text(profileNumber(values.sum(), lang) + unit, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            Canvas(Modifier.fillMaxWidth().height(108.dp).semantics { contentDescription = summary }) {
                val inset = 10.dp.toPx()
                val bottom = size.height - inset
                val trackHeight = size.height - 2 * inset
                val points = heights.mapIndexed { i, y -> Offset(inset + i * (size.width - 2 * inset) / 6f, bottom - y * trackHeight) }
                repeat(4) { i ->
                    val y = inset + i * trackHeight / 3f
                    drawLine(scheme.outline.copy(alpha = .4f), Offset(inset, y), Offset(size.width-inset, y), 1.dp.toPx())
                }
                val line = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
                val fill = Path().apply {
                    addPath(line); lineTo(points.last().x, bottom); lineTo(points.first().x, bottom); close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(scheme.onSurface.copy(alpha=.23f), scheme.surface.copy(alpha=0f))))
                drawPath(line, scheme.onSurface, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round))
                points.forEachIndexed { i, p ->
                    val radius = if (i == points.lastIndex) 4.dp.toPx() else 2.8.dp.toPx()
                    drawCircle(scheme.surface, radius, p)
                    drawCircle(scheme.onSurface, radius, p, style = Stroke(1.2.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEach { Text(it, color = scheme.onSurfaceVariant, fontSize = 10.sp) }
            }
            if (noData) Text(lang.words("Бұл көрсеткішке дерек жоқ.", "За этот период нет данных.", "No data for this period."),
                color = scheme.onSurfaceVariant, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ProfileMetric.entries.forEach { metric ->
                    OutlinedButton(
                        onClick = { selectedName = metric.name },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { selected = current == metric },
                        shape = CircleShape, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (current == metric) scheme.onSurface else scheme.surface,
                            contentColor = if (current == metric) scheme.surface else scheme.onSurface,
                        ),
                    ) { Text(metric.title(lang), textAlign = TextAlign.Center, fontSize = 11.sp, lineHeight = 13.sp) }
                }
            }
        }
    }
}
