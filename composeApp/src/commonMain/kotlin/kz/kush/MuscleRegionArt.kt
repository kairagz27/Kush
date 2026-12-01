package kz.kush
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

// Original Kush morphology restored from the previous app; no external illustration assets.
private data class Patch(val svg: String, val region: ExerciseRegion?, val paired: Boolean)
private val frontUpper = listOf(
    Patch("M43 7 C44 16 41 22 35 24 L23 28 Q17 30 14 39 L10 49 L13 62 L21 66 L27 61 Q31 74 33 85 L31 102 Q37 109 50 111 Q63 109 69 102 L67 85 Q69 74 73 61 L79 66 L87 62 L90 49 L86 39 Q83 30 77 28 L65 24 C59 22 56 16 57 7 Q50 10 43 7 Z", null, false),
    Patch("M17 38 Q9 47 8 57 L4 76 Q4 83 8 90 L15 99 Q20 91 20 80 L26 65 L27 48 Z", null, true),
    Patch("M47 29 Q38 24 29 30 Q23 36 24 44 Q31 52 42 50 L48 46 Q51 36 47 29 Z", ExerciseRegion.CHEST, true),
    Patch("M22 31 Q14 31 11 43 Q10 48 12 54 Q21 51 26 43 L27 34 Z", ExerciseRegion.SHOULDERS, true),
    Patch("M22 48 Q13 52 12 64 L13 71 Q21 69 25 59 Q27 52 22 48 Z", ExerciseRegion.BICEPS, true),
    Patch("M12 70 Q6 75 7 85 L12 93 Q17 84 18 73 Z", null, true),
    Patch("M28 48 Q33 51 38 52 L38 66 Q33 73 34 81 L30 76 Z", ExerciseRegion.ABS, true),
    Patch("M37 75 Q34 80 35 89 L32 101 Q36 102 43 105 L44 90 Z", ExerciseRegion.ABS, true),
    Patch("M42 53 Q46 51 49 54 L49 63 Q45 65 41 62 Z", ExerciseRegion.ABS, true),
    Patch("M41 65 Q45 67 49 65 L49 74 Q44 76 40 72 Z", ExerciseRegion.ABS, true),
    Patch("M40 75 Q44 78 49 76 L49 84 Q44 85 40 81 Z", ExerciseRegion.ABS, true),
    Patch("M44 85 Q47 86 49 85 L49 103 Q44 98 43 89 Z", ExerciseRegion.ABS, true),
)
private val rearUpper = listOf(
    Patch("M43 7 C44 16 41 22 35 24 L23 28 Q17 30 14 39 L10 49 L13 62 L21 66 L27 61 Q31 74 33 85 L31 102 Q37 109 50 111 Q63 109 69 102 L67 85 Q69 74 73 61 L79 66 L87 62 L90 49 L86 39 Q83 30 77 28 L65 24 C59 22 56 16 57 7 Q50 10 43 7 Z", null, false),
    Patch("M17 38 Q9 47 8 57 L4 76 Q4 83 8 90 L15 99 Q20 91 20 80 L26 65 L27 48 Z", null, true),
    Patch("M44 12 Q45 24 32 28 L22 32 Q32 34 37 44 L49 58 L49 18 Z", ExerciseRegion.BACK, true),
    Patch("M36 44 Q40 49 47 60 L47 88 Q44 97 39 103 L33 99 Q38 84 31 70 L24 54 Q28 48 36 44 Z", ExerciseRegion.BACK, true),
    Patch("M19 32 Q13 36 12 45 L14 50 Q24 46 27 40 L25 33 Z", ExerciseRegion.SHOULDERS, true),
    Patch("M15 48 Q10 53 10 63 L13 72 Q20 70 23 61 Q24 53 21 47 Q18 47 15 48 Z", ExerciseRegion.TRICEPS, true),
    Patch("M11 73 Q6 78 8 88 L14 94 Q18 87 18 74 Z", null, true),
    Patch("M43 18 Q43 21 42 25 L49 29 L49 23 Z", null, true),
)
private val frontLower = listOf(
    Patch("M29 8 Q49 4 71 8 Q76 22 76 35 Q78 53 71 70 L70 81 Q74 90 71 107 L69 114 L60 114 L56 105 L55 91 L53 79 Q48 72 49 59 Q44 71 46 77 L45 91 L44 104 L39 114 L30 114 L28 107 Q26 93 30 81 L29 70 Q22 53 24 34 Q24 19 29 8 Z", null, false),
    Patch("M28 23 Q35 25 41 36 Q45 47 46 56 Q43 68 40 74 Q34 71 33 64 Q26 54 26 39 Z", ExerciseRegion.QUADS, true),
    Patch("M34 29 Q42 31 46 40 Q47 48 46 57 Q42 54 40 44 Z", ExerciseRegion.QUADS, true),
    Patch("M33 74 Q38 72 42 76 L41 84 Q36 87 32 82 Z", null, true),
    Patch("M30 85 Q35 90 39 88 Q39 99 35 105 L31 107 Z", ExerciseRegion.CALVES, true),
)
private val rearLower = listOf(
    Patch("M29 8 Q49 4 71 8 Q76 22 76 35 Q78 53 71 70 L70 81 Q74 90 71 107 L69 114 L60 114 L56 105 L55 91 L53 79 Q48 72 49 59 Q44 71 46 77 L45 91 L44 104 L39 114 L30 114 L28 107 Q26 93 30 81 L29 70 Q22 53 24 34 Q24 19 29 8 Z", null, false),
    Patch("M27 17 Q35 11 46 16 Q52 24 48 34 Q44 44 35 44 Q29 41 25 34 Q24 26 27 17 Z", ExerciseRegion.GLUTES, true),
    Patch("M26 38 Q33 46 43 44 Q48 51 45 62 Q44 69 39 76 Q31 73 30 65 Q25 55 26 38 Z", ExerciseRegion.HAMSTRINGS, true),
    Patch("M35 45 Q37 48 38 55 L40 66 Q37 69 34 62 L30 52 Z", ExerciseRegion.HAMSTRINGS, true),
    Patch("M32 77 Q38 74 43 80 Q46 91 42 99 L36 109 Q32 104 31 99 Q27 88 32 77 Z", ExerciseRegion.CALVES, true),
)

@Composable
internal fun MuscleRegionArt(
    region: ExerciseRegion?, modifier: Modifier = Modifier,
    primary: Set<ExerciseRegion> = emptySet(), supporting: Set<ExerciseRegion> = emptySet(), back: Boolean? = null,
    lower: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val patches = if (lower) { if (back == true) rearLower else frontLower } else when (region) {
        ExerciseRegion.QUADS -> frontLower
        ExerciseRegion.GLUTES, ExerciseRegion.HAMSTRINGS, ExerciseRegion.CALVES -> rearLower
        ExerciseRegion.BACK, ExerciseRegion.TRICEPS -> rearUpper
        else -> if (back == true) rearUpper else frontUpper
    }.let {
        when {
            back == false && it === rearLower -> frontLower
            back == true && it === frontLower -> rearLower
            back == false && it === rearUpper -> frontUpper
            else -> it
        }
    }
    val paths = remember(patches) { patches.map { it to PathParser().parsePathString(it.svg).toPath() } }
    Canvas(modifier) {
        val factor = minOf(size.width / 100f, size.height / 118f)
        withTransform({
            translate((size.width - 100f * factor) / 2f, (size.height - 118f * factor) / 2f)
            scale(factor, factor, pivot = Offset.Zero)
        }) {
            val base = lerp(scheme.surfaceVariant, scheme.onSurface, .21f)
            val line = lerp(scheme.surfaceVariant, scheme.onSurface, .34f)
            for ((patch, path) in paths) {
                val active = patch.region != null && (patch.region == region || region == ExerciseRegion.FULL_BODY || patch.region in primary)
                val assisted = patch.region != null && patch.region in supporting
                val ink = when {
                    active -> scheme.onSurface
                    assisted -> lerp(base, scheme.onSurface, .63f)
                    patch.region == null -> base
                    else -> lerp(base, scheme.onSurface, .14f)
                }
                drawPath(path, ink)
                drawPath(path, if (active) lerp(ink, line, .28f) else line, style = Stroke(.85f))
                if (patch.paired) withTransform({ scale(-1f, 1f, pivot = Offset(50f, 0f)) }) {
                    drawPath(path, ink)
                    drawPath(path, if (active) lerp(ink, line, .28f) else line, style = Stroke(.85f))
                }
            }
        }
    }
}
