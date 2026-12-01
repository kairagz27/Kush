package kz.kush

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.kush.ExerciseRegion.*

internal data class AnatomyTargets(val primary: Set<ExerciseRegion>, val supporting: Set<ExerciseRegion>, val shoulderSide: Boolean? = null)

// Restored from the original Kush target-muscle table, separate from browse categories.
private val anatomyOverrides = buildMap {
    fun mark(ids: String, primary: Set<ExerciseRegion>, vararg support: ExerciseRegion, rearShoulder: Boolean? = null) {
        ids.split(' ').forEach { put(it, AnatomyTargets(primary, support.toSet(), rearShoulder)) }
    }
    mark("bench incline-bench db-bench incline-db-bench machine-chest-press pushup chest-dip", setOf(CHEST), SHOULDERS, TRICEPS, rearShoulder = false)
    mark("close-grip-bench triceps-dip", setOf(TRICEPS), CHEST, SHOULDERS, rearShoulder = false)
    mark("pullup chinup assisted-pullup lat-pulldown", setOf(BACK), BICEPS)
    mark("db-row barbell-row tbar-row seated-cable-row machine-row inverted-row", setOf(BACK), BICEPS, SHOULDERS, rearShoulder = true)
    mark("back-extension", setOf(BACK), GLUTES, HAMSTRINGS)
    mark("overhead-press db-shoulder-press machine-shoulder-press arnold-press", setOf(SHOULDERS), TRICEPS)
    mark("reverse-db-fly reverse-pec-deck face-pull band-pull-apart", setOf(SHOULDERS), BACK, rearShoulder = true)
    mark("db-front-raise", setOf(SHOULDERS), rearShoulder = false)
    mark("squat front-squat goblet-squat air-squat hack-squat smith-squat leg-press", setOf(QUADS), GLUTES)
    mark("db-reverse-lunge walking-lunge bulgarian-split-squat db-step-up", setOf(QUADS, GLUTES))
    mark("rdl db-rdl single-leg-rdl", setOf(HAMSTRINGS, GLUTES), BACK)
    mark("barbell-hip-thrust glute-bridge single-leg-glute-bridge", setOf(GLUTES), HAMSTRINGS)
    mark("deadlift", setOf(GLUTES, HAMSTRINGS), QUADS, BACK)
    mark("sumo-deadlift", setOf(GLUTES, QUADS), HAMSTRINGS, BACK)
    mark("kb-swing", setOf(GLUTES, HAMSTRINGS))
    mark("kb-clean-press", setOf(GLUTES, SHOULDERS), QUADS, TRICEPS)
    mark("db-thruster", setOf(QUADS, GLUTES, SHOULDERS), TRICEPS)
    mark("burpee", setOf(QUADS, GLUTES))
}
internal fun exerciseAnatomy(e: Exercise): AnatomyTargets? = anatomyOverrides[e.id]
    ?: ExerciseRegion.of(e)?.takeUnless { it == FULL_BODY }?.let { AnatomyTargets(setOf(it), emptySet()) }

@Composable
internal fun ExerciseAnatomy(lang: Language, e: Exercise) {
    val target = exerciseAnatomy(e)
    Text(lang.t("Қатысатын бұлшықеттер", "Работающие мышцы", "Target muscles"),
        fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, fontSize = 22.sp)
    if (target == null) {
        Text(lang.t("Жүктеме жаттығу нұсқасына байланысты.", "Нагрузка зависит от варианта упражнения.", "Muscle emphasis depends on the exercise variation."))
        return
    }
    val lower = setOf(QUADS, HAMSTRINGS, GLUTES, CALVES)
    val all = target.primary + target.supporting
    val hasLower = all.any { it in lower }
    val hasUpper = all.any { it !in lower }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (rear in listOf(false, true)) {
            val render = { regions: Set<ExerciseRegion> -> if (target.shoulderSide != null && target.shoulderSide != rear) regions - SHOULDERS else regions }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasUpper) MuscleRegionArt(null, Modifier.fillMaxWidth().height(128.dp), render(target.primary), render(target.supporting), back = rear)
                if (hasLower) MuscleRegionArt(null, Modifier.fillMaxWidth().height(112.dp), render(target.primary), render(target.supporting), back = rear, lower = true)
                Text(if (rear) lang.t("Артынан", "Сзади", "Back") else lang.t("Алдынан", "Спереди", "Front"),
                    style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    fun name(r: ExerciseRegion): String = if (r == SHOULDERS && target.shoulderSide != null) {
        if (target.shoulderSide) lang.t("Артқы дельта", "Задние дельты", "Rear delts")
        else lang.t("Алдыңғы дельта", "Передние дельты", "Front delts")
    } else r.label(lang)
    AnatomyLegend(lang.t("Негізгі", "Основные", "Primary"), target.primary.map(::name), true)
    if (target.supporting.isNotEmpty()) AnatomyLegend(lang.t("Көмекші", "Вспомогательные", "Supporting"), target.supporting.map(::name), false)
    Text(lang.t("Жүктеме орындау тәсіліне байланысты.", "Нагрузка зависит от техники выполнения.", "Emphasis can vary with technique."),
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun AnatomyLegend(title: String, values: List<String>, primary: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val color = if (primary) scheme.onSurface else lerp(lerp(scheme.surfaceVariant, scheme.onSurface, .21f), scheme.onSurface, .63f)
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(top = 5.dp).size(10.dp).background(color, CircleShape))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(values.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
