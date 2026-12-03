package kz.kush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun ExerciseArtwork(lang: Language, exercise: Exercise, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val thumbnail = exerciseThumbnail(exercise.id)
    val graphic = exerciseGraphics[exercise.id]
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(colors.surfaceVariant), contentAlignment = Alignment.Center) {
        when {
            thumbnail != null -> Image(painterResource(thumbnail), contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            graphic != null -> Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                drawExerciseGraphic(graphic, colors.onSurface, colors.primary, colors.onSurfaceVariant)
            }
            else -> {
                val initials = exercise.name(lang).split(' ', '-').filter { it.isNotBlank() }
                    .joinToString("") { it.take(1) }.take(2).uppercase()
                val hue = exercise.id.hashCode().mod(360).toFloat()
                Box(Modifier.fillMaxSize().background(lerp(colors.surfaceVariant, Color.hsl(hue, .46f, .5f), .24f)),
                    contentAlignment = Alignment.Center) {
                    Text(initials, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

private fun DrawScope.drawExerciseGraphic(graphic: ExerciseGraphic, body: Color, load: Color, frame: Color) {
    val scale = size.minDimension / 100
    val origin = Offset((size.width - 100 * scale) / 2, (size.height - 100 * scale) / 2)
    fun point(p: Joint) = origin + Offset(p.x * scale, p.y * scale)
    fun line(from: Joint, to: Joint, color: Color, width: Float) {
        drawLine(color, point(from), point(to), width * scale, StrokeCap.Round)
    }
    fun path(color: Color, width: Float, vararg points: Joint) {
        points.asList().zipWithNext { from, to -> line(from, to, color, width) }
    }
    fun support(x1: Int, y1: Int, x2: Int, y2: Int) = line(j(x1, y1), j(x2, y2), frame, 3f)
    val pose = graphic.pose
    val arms = graphic.arms
    when (graphic.station) {
        Station.NONE -> Unit
        Station.FLAT_BENCH -> { support(15, 62, 66, 62); support(20, 62, 20, 84); support(62, 62, 62, 84) }
        Station.INCLINE -> { support(27, 36, 55, 65); support(55, 65, 70, 65); support(37, 47, 37, 85); support(64, 65, 64, 85) }
        Station.SEAT -> { support(32, 65, 68, 65); support(47, 65, 47, 86) }
        Station.PREACHER -> { support(17, 64, 49, 64); support(34, 64, 34, 85); support(55, 41, 73, 58); support(71, 54, 71, 85) }
        Station.BARS -> { support(21, 40, 82, 40); support(24, 42, 24, 84); support(79, 42, 79, 84) }
        Station.HIGH_BAR -> { support(16, 12, 84, 12); support(17, 12, 17, 84); support(83, 12, 83, 84) }
        Station.ASSISTED_BAR -> {
            support(16, 10, 83, 10); support(17, 10, 17, 86); support(83, 10, 83, 86)
            support(39, 70, 67, 70); support(65, 70, 65, 84)
        }
        Station.LOW_BAR -> { support(21, 31, 77, 31); support(25, 31, 25, 85); support(75, 31, 75, 85) }
        Station.PULLEY_HIGH, Station.PULLEY_LOW, Station.PULLEY_MID -> {
            val y = when (graphic.station) { Station.PULLEY_HIGH -> 12; Station.PULLEY_LOW -> 80; else -> 42 }
            support(88, 13, 88, 87)
            line(j(88, y), arms.hand, frame, 1.8f)
        }
        Station.LEG_MACHINE -> { support(26, 56, 63, 70); support(63, 70, 63, 84); support(69, 83, 88, 62) }
        Station.CHEST_SUPPORT -> { support(52, 41, 66, 64); support(65, 61, 65, 85); support(29, 63, 53, 63) }
        Station.BACK_REST -> { support(32, 24, 32, 64); support(32, 64, 64, 64); support(55, 64, 55, 85) }
        Station.RACK -> { support(14, 14, 14, 86); support(86, 14, 86, 86); support(14, 20, 26, 20); support(74, 20, 86, 20) }
        Station.HACK -> { support(27, 21, 57, 69); support(20, 25, 50, 75); support(49, 83, 82, 83) }
        Station.BOX -> { support(54, 66, 85, 66); support(85, 66, 85, 87); support(54, 66, 54, 87) }
        Station.HIP_PAD -> { support(16, 50, 40, 50); support(20, 50, 20, 85); support(36, 50, 36, 85) }
        Station.ROMAN -> { support(39, 53, 63, 53); support(58, 53, 68, 85); support(62, 71, 80, 71) }
        Station.BAND -> line(pose.knee, pose.otherKnee ?: pose.foot, load, 2.4f)
    }

    val shadow = body.copy(alpha = .55f)
    if (pose.otherKnee != null && pose.otherFoot != null) path(shadow, 3.8f, pose.hip, pose.otherKnee, pose.otherFoot)
    if (arms.otherElbow != null && arms.otherHand != null) path(shadow, 3.6f, pose.shoulder, arms.otherElbow, arms.otherHand)
    path(body, 4.6f, pose.shoulder, pose.hip, pose.knee, pose.foot)
    path(body, 4f, pose.shoulder, arms.elbow, arms.hand)
    drawCircle(body, 5.5f * scale, point(pose.head))

    when (graphic.load) {
        Load.NONE -> Unit
        Load.BAR, Load.EZ -> {
            val p = arms.hand
            if (graphic.load == Load.EZ) path(load, 2.2f, j(p.x - 14, p.y + 1), j(p.x - 5, p.y + 1),
                j(p.x, p.y - 3), j(p.x + 6, p.y + 1), j(p.x + 14, p.y + 1))
            else line(j(p.x - 14, p.y), j(p.x + 14, p.y), load, 2.5f)
            line(j(p.x - 10, p.y - 5), j(p.x - 10, p.y + 5), load, 3.5f)
            line(j(p.x + 10, p.y - 5), j(p.x + 10, p.y + 5), load, 3.5f)
        }
        Load.DUMBBELL -> {
            listOfNotNull(arms.hand, arms.otherHand).forEach { p ->
                line(j(p.x - 5, p.y), j(p.x + 5, p.y), load, 2.5f)
                line(j(p.x - 5, p.y - 3), j(p.x - 5, p.y + 3), load, 3.4f)
                line(j(p.x + 5, p.y - 3), j(p.x + 5, p.y + 3), load, 3.4f)
            }
        }
        Load.KETTLEBELL -> drawCircle(load, 5f * scale, point(j(arms.hand.x, arms.hand.y + 5)))
        Load.CABLE -> drawCircle(load, 3.2f * scale, point(arms.hand))
        Load.BAND -> arms.otherHand?.let { line(it, arms.hand, load, 3f) }
    }
}

private data class Joint(val x: Int, val y: Int)
private fun j(x: Int, y: Int) = Joint(x, y)

private enum class Pose(
    val head: Joint, val shoulder: Joint, val hip: Joint, val knee: Joint, val foot: Joint,
    val otherKnee: Joint? = null, val otherFoot: Joint? = null,
) {
    STAND(j(48, 17), j(48, 30), j(49, 56), j(52, 70), j(51, 88), j(43, 72), j(40, 88)),
    SEATED(j(44, 23), j(44, 36), j(47, 62), j(68, 65), j(70, 86), j(57, 67), j(57, 86)),
    PREACHER(j(50, 22), j(49, 35), j(40, 62), j(58, 67), j(60, 86)),
    INCLINED(j(26, 28), j(34, 37), j(54, 61), j(70, 66), j(73, 86)),
    SUPINE(j(24, 53), j(36, 55), j(57, 59), j(72, 67), j(77, 84)),
    SQUAT(j(53, 29), j(48, 41), j(38, 62), j(59, 67), j(58, 87), j(48, 66), j(40, 87)),
    HACK(j(38, 31), j(42, 43), j(55, 65), j(73, 67), j(75, 86)),
    LUNGE(j(48, 22), j(49, 35), j(50, 59), j(72, 67), j(72, 87), j(34, 75), j(21, 86)),
    WIDE(j(50, 19), j(50, 33), j(50, 58), j(66, 69), j(79, 86), j(35, 69), j(22, 86)),
    HINGE(j(68, 33), j(57, 40), j(36, 56), j(44, 68), j(44, 88), j(37, 71), j(33, 88)),
    SINGLE_HINGE(j(72, 38), j(59, 43), j(40, 53), j(47, 70), j(45, 87), j(26, 56), j(15, 62)),
    HANG(j(49, 30), j(49, 41), j(48, 62), j(55, 73), j(54, 87), j(41, 74), j(42, 86)),
    KNEE_RAISE(j(48, 28), j(48, 40), j(48, 62), j(68, 60), j(65, 79)),
    LEG_RAISE(j(48, 28), j(48, 40), j(48, 62), j(66, 59), j(83, 57)),
    PLANK(j(71, 44), j(61, 51), j(40, 60), j(30, 68), j(17, 82)),
    INVERTED(j(66, 51), j(55, 55), j(42, 65), j(29, 72), j(17, 83)),
    EXTENSION(j(73, 37), j(61, 42), j(48, 52), j(36, 60), j(22, 70)),
    PRONE(j(22, 58), j(34, 62), j(54, 64), j(71, 62), j(75, 40)),
    DIP(j(54, 22), j(48, 36), j(47, 58), j(49, 73), j(36, 82)),
    DIP_UPRIGHT(j(50, 21), j(50, 35), j(50, 62), j(53, 74), j(42, 85)),
    KNEEL(j(58, 32), j(53, 45), j(43, 61), j(47, 79), j(32, 81)),
    BRIDGE(j(24, 75), j(35, 76), j(55, 60), j(70, 53), j(78, 83)),
    BRIDGE_SINGLE(j(24, 75), j(35, 76), j(55, 59), j(70, 52), j(78, 83), j(65, 41), j(78, 31)),
    HIP_THRUST(j(24, 40), j(35, 48), j(56, 51), j(70, 52), j(75, 83)),
    KICKBACK(j(64, 20), j(59, 33), j(49, 51), j(55, 69), j(57, 87), j(31, 59), j(18, 66)),
    STEP(j(52, 19), j(51, 33), j(47, 55), j(66, 53), j(67, 65), j(38, 70), j(30, 88)),
    CRUNCH(j(33, 63), j(42, 69), j(58, 80), j(71, 61), j(82, 83)),
    REVERSE_CRUNCH(j(24, 76), j(35, 78), j(54, 74), j(61, 55), j(76, 59)),
    BIKE(j(28, 66), j(39, 71), j(55, 79), j(60, 59), j(75, 62), j(71, 77), j(86, 72)),
    DEAD_BUG(j(24, 79), j(36, 79), j(57, 80), j(65, 58), j(80, 58), j(73, 73), j(87, 70)),
}

private enum class Arms(
    val elbow: Joint, val hand: Joint, val otherElbow: Joint? = null, val otherHand: Joint? = null,
) {
    DOWN(j(51, 48), j(53, 62), j(42, 47), j(41, 61)),
    CURL(j(55, 47), j(65, 35)),
    TWO_CURL(j(52, 47), j(64, 35), j(44, 47), j(53, 36)),
    PREACHER(j(61, 51), j(65, 36)),
    INCLINE_CURL(j(39, 55), j(49, 48), j(29, 54), j(38, 46)),
    SEATED_REACH(j(55, 46), j(71, 42)),
    PRESS(j(52, 38), j(55, 18)),
    BOTH_PRESS(j(55, 34), j(58, 15), j(38, 32), j(37, 14)),
    ARNOLD(j(58, 40), j(57, 20), j(32, 41), j(39, 27)),
    SUPINE_PRESS(j(42, 39), j(44, 24)),
    SUPINE_PAIRED(j(45, 40), j(50, 24), j(35, 41), j(35, 26)),
    INCLINE_PRESS(j(44, 34), j(53, 21)),
    INCLINE_PAIRED(j(45, 35), j(55, 24), j(35, 31), j(44, 18)),
    FLY(j(49, 40), j(62, 33), j(28, 46), j(18, 41)),
    CROSSOVER(j(57, 45), j(67, 45), j(48, 45), j(64, 49)),
    SIDE(j(63, 35), j(77, 35), j(34, 35), j(20, 36)),
    SIDE_ONE(j(66, 37), j(80, 32), j(43, 44), j(43, 55)),
    FRONT(j(61, 36), j(77, 38), j(58, 40), j(73, 43)),
    REVERSE(j(57, 36), j(41, 27), j(66, 47), j(83, 45)),
    BACK_ROW(j(46, 46), j(54, 59)),
    LOW_ROW(j(48, 49), j(60, 49)),
    T_ROW(j(47, 44), j(59, 58), j(48, 47), j(54, 58)),
    MACHINE_ROW(j(46, 44), j(67, 45)),
    PULLUP(j(31, 30), j(30, 12), j(67, 30), j(69, 12)),
    CHIN(j(40, 27), j(41, 12), j(59, 27), j(58, 12)),
    ASSISTED(j(36, 29), j(32, 10), j(65, 26), j(68, 10)),
    PULLDOWN(j(61, 37), j(62, 25), j(31, 38), j(34, 27)),
    STRAIGHT_PULL(j(61, 44), j(70, 56)),
    FACE(j(61, 36), j(55, 25), j(58, 42), j(52, 30)),
    BENT_LONG(j(62, 57), j(66, 69), j(53, 53), j(54, 66)),
    DEADLIFT(j(57, 56), j(60, 72)),
    SQUAT_BAR(j(60, 48), j(44, 39), j(39, 49), j(37, 40)),
    SQUAT_FRONT(j(63, 47), j(56, 38), j(57, 47), j(53, 38)),
    GOBLET(j(55, 52), j(57, 43)),
    DIP(j(40, 43), j(53, 40)),
    DIP_UPRIGHT(j(39, 42), j(47, 40)),
    FOLD(j(44, 44), j(53, 39)),
    PUSHUP(j(65, 63), j(67, 79), j(58, 65), j(60, 81)),
    INVERTED(j(55, 44), j(64, 32)),
    PUSH_DOWN(j(55, 44), j(64, 64)),
    OVERHEAD_CABLE(j(51, 22), j(67, 27)),
    OVERHEAD_EXTENSION(j(53, 19), j(47, 13)),
    CRUSHER(j(46, 30), j(34, 36)),
    BURPEE(j(66, 66), j(72, 84), j(57, 64), j(60, 85)),
    GROUND(j(44, 74), j(55, 79)),
    HIP_BAR(j(44, 50), j(57, 49)),
    CRUNCH(j(43, 62), j(37, 60)),
    ROPE_CRUNCH(j(62, 40), j(60, 28)),
    BIKE(j(40, 62), j(32, 60)),
    DEAD_BUG(j(41, 59), j(45, 48), j(33, 68), j(27, 59)),
    PALLOF(j(59, 35), j(75, 39), j(62, 43), j(75, 41)),
    SWING(j(68, 45), j(80, 46)),
    CLEAN(j(54, 36), j(57, 15)),
    STEP(j(55, 48), j(56, 64), j(44, 47), j(43, 61)),
    LEG_MACHINE(j(44, 58), j(53, 64)),
    PRONE(j(37, 70), j(30, 74)),
}

private enum class Station {
    NONE, FLAT_BENCH, INCLINE, SEAT, PREACHER, BARS, HIGH_BAR, ASSISTED_BAR, LOW_BAR,
    PULLEY_HIGH, PULLEY_LOW, PULLEY_MID, LEG_MACHINE, CHEST_SUPPORT, BACK_REST, RACK, HACK, BOX, HIP_PAD, ROMAN, BAND
}
private enum class Load { NONE, BAR, EZ, DUMBBELL, KETTLEBELL, CABLE, BAND }
private data class ExerciseGraphic(val pose: Pose, val arms: Arms, val station: Station = Station.NONE, val load: Load = Load.NONE)

private val exerciseGraphics = mapOf(
    "bench" to ExerciseGraphic(Pose.SUPINE, Arms.SUPINE_PRESS, Station.FLAT_BENCH, Load.BAR),
    "squat" to ExerciseGraphic(Pose.SQUAT, Arms.SQUAT_BAR, load = Load.BAR),
    "deadlift" to ExerciseGraphic(Pose.HINGE, Arms.DEADLIFT, load = Load.BAR),
    "pullup" to ExerciseGraphic(Pose.HANG, Arms.PULLUP, Station.HIGH_BAR),
    "db-curl" to ExerciseGraphic(Pose.STAND, Arms.TWO_CURL, load = Load.DUMBBELL),
    "leg-press" to ExerciseGraphic(Pose.HACK, Arms.LEG_MACHINE, Station.LEG_MACHINE),
    "lat-pulldown" to ExerciseGraphic(Pose.SEATED, Arms.PULLDOWN, Station.PULLEY_HIGH, Load.CABLE),
    "db-row" to ExerciseGraphic(Pose.HINGE, Arms.BACK_ROW, Station.FLAT_BENCH, Load.DUMBBELL),
    "overhead-press" to ExerciseGraphic(Pose.STAND, Arms.PRESS, load = Load.BAR),
    "pushup" to ExerciseGraphic(Pose.PLANK, Arms.PUSHUP),
    "incline-bench" to ExerciseGraphic(Pose.INCLINED, Arms.INCLINE_PRESS, Station.INCLINE, Load.BAR),
    "db-bench" to ExerciseGraphic(Pose.SUPINE, Arms.SUPINE_PAIRED, Station.FLAT_BENCH, Load.DUMBBELL),
    "incline-db-bench" to ExerciseGraphic(Pose.INCLINED, Arms.INCLINE_PAIRED, Station.INCLINE, Load.DUMBBELL),
    "db-fly" to ExerciseGraphic(Pose.SUPINE, Arms.FLY, Station.FLAT_BENCH, Load.DUMBBELL),
    "cable-fly" to ExerciseGraphic(Pose.STAND, Arms.CROSSOVER, Station.PULLEY_MID, Load.CABLE),
    "pec-deck" to ExerciseGraphic(Pose.SEATED, Arms.CROSSOVER, Station.BACK_REST),
    "machine-chest-press" to ExerciseGraphic(Pose.SEATED, Arms.SEATED_REACH, Station.BACK_REST),
    "chest-dip" to ExerciseGraphic(Pose.DIP, Arms.DIP, Station.BARS),
    "chinup" to ExerciseGraphic(Pose.HANG, Arms.CHIN, Station.HIGH_BAR),
    "assisted-pullup" to ExerciseGraphic(Pose.KNEE_RAISE, Arms.ASSISTED, Station.ASSISTED_BAR),
    "barbell-row" to ExerciseGraphic(Pose.HINGE, Arms.BACK_ROW, load = Load.BAR),
    "tbar-row" to ExerciseGraphic(Pose.HINGE, Arms.T_ROW, Station.LOW_BAR, Load.BAR),
    "seated-cable-row" to ExerciseGraphic(Pose.SEATED, Arms.LOW_ROW, Station.PULLEY_LOW, Load.CABLE),
    "machine-row" to ExerciseGraphic(Pose.PREACHER, Arms.MACHINE_ROW, Station.CHEST_SUPPORT),
    "straight-arm-pulldown" to ExerciseGraphic(Pose.STAND, Arms.STRAIGHT_PULL, Station.PULLEY_HIGH, Load.CABLE),
    "inverted-row" to ExerciseGraphic(Pose.INVERTED, Arms.INVERTED, Station.LOW_BAR),
    "back-extension" to ExerciseGraphic(Pose.EXTENSION, Arms.FOLD, Station.ROMAN),
    "db-shoulder-press" to ExerciseGraphic(Pose.SEATED, Arms.BOTH_PRESS, Station.SEAT, Load.DUMBBELL),
    "arnold-press" to ExerciseGraphic(Pose.SEATED, Arms.ARNOLD, Station.SEAT, Load.DUMBBELL),
    "machine-shoulder-press" to ExerciseGraphic(Pose.SEATED, Arms.BOTH_PRESS, Station.BACK_REST),
    "db-lateral-raise" to ExerciseGraphic(Pose.STAND, Arms.SIDE, load = Load.DUMBBELL),
    "cable-lateral-raise" to ExerciseGraphic(Pose.STAND, Arms.SIDE_ONE, Station.PULLEY_LOW, Load.CABLE),
    "db-front-raise" to ExerciseGraphic(Pose.STAND, Arms.FRONT, load = Load.DUMBBELL),
    "reverse-db-fly" to ExerciseGraphic(Pose.HINGE, Arms.REVERSE, load = Load.DUMBBELL),
    "reverse-pec-deck" to ExerciseGraphic(Pose.PREACHER, Arms.REVERSE, Station.CHEST_SUPPORT),
    "face-pull" to ExerciseGraphic(Pose.STAND, Arms.FACE, Station.PULLEY_HIGH, Load.CABLE),
    "band-pull-apart" to ExerciseGraphic(Pose.STAND, Arms.SIDE, load = Load.BAND),
    "barbell-curl" to ExerciseGraphic(Pose.STAND, Arms.CURL, load = Load.BAR),
    "ez-curl" to ExerciseGraphic(Pose.STAND, Arms.CURL, load = Load.EZ),
    "hammer-curl" to ExerciseGraphic(Pose.STAND, Arms.CURL, load = Load.DUMBBELL),
    "incline-db-curl" to ExerciseGraphic(Pose.INCLINED, Arms.INCLINE_CURL, Station.INCLINE, Load.DUMBBELL),
    "preacher-curl" to ExerciseGraphic(Pose.PREACHER, Arms.PREACHER, Station.PREACHER, Load.EZ),
    "cable-curl" to ExerciseGraphic(Pose.STAND, Arms.CURL, Station.PULLEY_LOW, Load.CABLE),
    "rope-pushdown" to ExerciseGraphic(Pose.STAND, Arms.PUSH_DOWN, Station.PULLEY_HIGH, Load.CABLE),
    "overhead-cable-extension" to ExerciseGraphic(Pose.LUNGE, Arms.OVERHEAD_CABLE, Station.PULLEY_LOW, Load.CABLE),
    "skullcrusher" to ExerciseGraphic(Pose.SUPINE, Arms.CRUSHER, Station.FLAT_BENCH, Load.EZ),
    "db-overhead-extension" to ExerciseGraphic(Pose.SEATED, Arms.OVERHEAD_EXTENSION, Station.SEAT, Load.DUMBBELL),
    "close-grip-bench" to ExerciseGraphic(Pose.SUPINE, Arms.SUPINE_PRESS, Station.RACK, Load.BAR),
    "triceps-dip" to ExerciseGraphic(Pose.DIP_UPRIGHT, Arms.DIP_UPRIGHT, Station.BARS),
    "front-squat" to ExerciseGraphic(Pose.SQUAT, Arms.SQUAT_FRONT, load = Load.BAR),
    "goblet-squat" to ExerciseGraphic(Pose.SQUAT, Arms.GOBLET, load = Load.DUMBBELL),
    "air-squat" to ExerciseGraphic(Pose.SQUAT, Arms.FRONT),
    "hack-squat" to ExerciseGraphic(Pose.HACK, Arms.SQUAT_BAR, Station.HACK),
    "smith-squat" to ExerciseGraphic(Pose.SQUAT, Arms.SQUAT_BAR, Station.RACK, Load.BAR),
    "db-reverse-lunge" to ExerciseGraphic(Pose.LUNGE, Arms.DOWN, load = Load.DUMBBELL),
    "walking-lunge" to ExerciseGraphic(Pose.LUNGE, Arms.DOWN),
    "bulgarian-split-squat" to ExerciseGraphic(Pose.LUNGE, Arms.DOWN, Station.FLAT_BENCH, Load.DUMBBELL),
    "leg-extension" to ExerciseGraphic(Pose.SEATED, Arms.LEG_MACHINE, Station.LEG_MACHINE),
    "lying-leg-curl" to ExerciseGraphic(Pose.PRONE, Arms.PRONE, Station.FLAT_BENCH),
    "seated-leg-curl" to ExerciseGraphic(Pose.SEATED, Arms.LEG_MACHINE, Station.BACK_REST),
    "rdl" to ExerciseGraphic(Pose.HINGE, Arms.BENT_LONG, load = Load.BAR),
    "db-rdl" to ExerciseGraphic(Pose.HINGE, Arms.BENT_LONG, load = Load.DUMBBELL),
    "single-leg-rdl" to ExerciseGraphic(Pose.SINGLE_HINGE, Arms.BENT_LONG, load = Load.DUMBBELL),
    "standing-calf-raise" to ExerciseGraphic(Pose.STAND, Arms.FOLD, Station.RACK),
    "seated-calf-raise" to ExerciseGraphic(Pose.SEATED, Arms.LEG_MACHINE, Station.CHEST_SUPPORT),
    "barbell-hip-thrust" to ExerciseGraphic(Pose.HIP_THRUST, Arms.HIP_BAR, Station.HIP_PAD, Load.BAR),
    "glute-bridge" to ExerciseGraphic(Pose.BRIDGE, Arms.GROUND),
    "single-leg-glute-bridge" to ExerciseGraphic(Pose.BRIDGE_SINGLE, Arms.GROUND),
    "cable-kickback" to ExerciseGraphic(Pose.KICKBACK, Arms.SEATED_REACH, Station.PULLEY_LOW),
    "hip-abduction" to ExerciseGraphic(Pose.SEATED, Arms.FLY, Station.LEG_MACHINE),
    "band-lateral-walk" to ExerciseGraphic(Pose.WIDE, Arms.GOBLET, Station.BAND),
    "db-step-up" to ExerciseGraphic(Pose.STEP, Arms.STEP, Station.BOX, Load.DUMBBELL),
    "crunch" to ExerciseGraphic(Pose.CRUNCH, Arms.CRUNCH),
    "reverse-crunch" to ExerciseGraphic(Pose.REVERSE_CRUNCH, Arms.GROUND),
    "cable-crunch" to ExerciseGraphic(Pose.KNEEL, Arms.ROPE_CRUNCH, Station.PULLEY_HIGH, Load.CABLE),
    "hanging-knee-raise" to ExerciseGraphic(Pose.KNEE_RAISE, Arms.PULLUP, Station.HIGH_BAR),
    "hanging-leg-raise" to ExerciseGraphic(Pose.LEG_RAISE, Arms.PULLUP, Station.HIGH_BAR),
    "bicycle-crunch" to ExerciseGraphic(Pose.BIKE, Arms.BIKE),
    "dead-bug" to ExerciseGraphic(Pose.DEAD_BUG, Arms.DEAD_BUG),
    "pallof-press" to ExerciseGraphic(Pose.STAND, Arms.PALLOF, Station.PULLEY_MID, Load.CABLE),
    "sumo-deadlift" to ExerciseGraphic(Pose.WIDE, Arms.DEADLIFT, load = Load.BAR),
    "kb-swing" to ExerciseGraphic(Pose.HINGE, Arms.SWING, load = Load.KETTLEBELL),
    "kb-clean-press" to ExerciseGraphic(Pose.STAND, Arms.CLEAN, load = Load.KETTLEBELL),
    "db-thruster" to ExerciseGraphic(Pose.SQUAT, Arms.BOTH_PRESS, load = Load.DUMBBELL),
    "burpee" to ExerciseGraphic(Pose.PLANK, Arms.BURPEE),
)
