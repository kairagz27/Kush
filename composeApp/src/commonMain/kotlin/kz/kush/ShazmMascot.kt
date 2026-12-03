package kz.kush

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kz.kush.resources.Res
import kz.kush.resources.shazm_celebrate
import kz.kush.resources.shazm_idle
import kz.kush.resources.shazm_portrait
import kz.kush.resources.shazm_portrait_blink
import kz.kush.resources.shazm_ready
import kz.kush.resources.shazm_sleepy
import kz.kush.resources.shazm_star
import kz.kush.resources.shazm_wave
import org.jetbrains.compose.resources.painterResource

internal enum class ShazmPose { IDLE, WAVE, SLEEPY, READY, CELEBRATE }

internal data class ShazmMotion(val foreground: Boolean, val reduced: Boolean)

@Composable
internal expect fun rememberShazmMotion(): ShazmMotion

@Composable
internal fun ShazmMascot(
    pose: ShazmPose,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    animationVisible: Boolean = true,
    celebrationKey: String? = null,
    onCelebrationShown: (String) -> Unit = {},
) {
    var inViewport by remember { mutableStateOf(false) }
    Box(
        modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            inViewport = bounds.width > 0f && bounds.height > 0f
        },
        contentAlignment = Alignment.Center,
    ) {
        val hasMotion = compact || pose == ShazmPose.WAVE || celebrationKey != null
        val motion = if (hasMotion && animationVisible && inViewport) {
            rememberShazmMotion()
        } else {
            ShazmMotion(foreground = false, reduced = true)
        }

        when {
            compact -> ShazmPortrait(animate = motion.foreground && !motion.reduced)
            pose == ShazmPose.WAVE -> ShazmWave(motion)
            else -> {
                val sprite = when (pose) {
                    ShazmPose.IDLE, ShazmPose.WAVE -> Res.drawable.shazm_idle
                    ShazmPose.SLEEPY -> Res.drawable.shazm_sleepy
                    ShazmPose.READY -> Res.drawable.shazm_ready
                    ShazmPose.CELEBRATE -> Res.drawable.shazm_celebrate
                }
                MascotImage(painterResource(sprite))
            }
        }
        if (!compact && celebrationKey != null) {
            ShazmSparkle(
                celebrationKey, motion, onCelebrationShown,
                Modifier.align(Alignment.TopEnd).offset(x = (-2).dp, y = 23.dp).size(38.dp),
            )
        }
    }
}

@Composable
private fun ShazmPortrait(animate: Boolean) {
    val open = painterResource(Res.drawable.shazm_portrait)
    if (!animate) {
        MascotImage(open)
        return
    }

    val closed = painterResource(Res.drawable.shazm_portrait_blink)
    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val blinkIntervals = listOf(3800L, 5700L, 4600L)
        while (true) {
            for (interval in blinkIntervals) {
                delay(interval)
                blinking = true
                delay(125L)
                blinking = false
            }
        }
    }
    val transition = rememberInfiniteTransition(label = "Shazm breathing")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Breath",
    )
    MascotImage(
        if (blinking) closed else open,
        Modifier.graphicsLayer {
            scaleX = 1f + 0.012f * breath
            scaleY = 1f + 0.04f * breath
            translationY = (-0.65).dp.toPx() * breath
            transformOrigin = TransformOrigin(pivotFractionX = .5f, pivotFractionY = .88f)
        },
    )
}

@Composable
private fun ShazmWave(motion: ShazmMotion) {
    var greeted by rememberSaveable { mutableStateOf(false) }
    val armAngle = remember { Animatable(0f) }
    LaunchedEffect(motion) {
        armAngle.snapTo(0f)
        if (!motion.foreground || greeted) return@LaunchedEffect
        if (!motion.reduced) delay(160L)
        greeted = true
        if (!motion.reduced) {
            armAngle.animateTo(0f, keyframes {
                durationMillis = 960
                15f at 160 using FastOutSlowInEasing
                -12f at 360 using FastOutSlowInEasing
                13f at 550 using FastOutSlowInEasing
                -8f at 750 using FastOutSlowInEasing
            })
        }
    }
    val sprite = painterResource(Res.drawable.shazm_wave)
    if (motion.foreground && !motion.reduced && armAngle.isRunning) {
        MascotImage(sprite, Modifier.graphicsLayer {
            transformOrigin = TransformOrigin(pivotFractionX = .318f, pivotFractionY = .645f)
            rotationZ = armAngle.value
        }.waveLayer(arm = true))
        MascotImage(sprite, Modifier.waveLayer(arm = false))
    } else {
        MascotImage(sprite)
    }
}

// This cut follows the edge of the raised arm in the square wave artwork. The two layers
// overlap at the shoulder, so the joint stays covered when the arm rotates behind the head.
private fun Modifier.waveLayer(arm: Boolean) = drawWithCache {
    val width = size.width
    val height = size.height
    val overlap = if (arm) .019f else 0f
    val armOutline = Path().apply {
        moveTo(0f, height * .42f)
        lineTo(width * .185f, height * .42f)
        cubicTo(width * .190f, height * .463f, width * .195f, height * .482f, width * .220f, height * .502f)
        cubicTo(
            width * .255f, height * .527f, width * .277f, height * .574f,
            width * (.319f + overlap), height * .608f,
        )
        cubicTo(
            width * (.350f + overlap), height * .637f, width * (.337f + overlap), height * .666f,
            width * .284f, height * .692f,
        )
        lineTo(0f, height * .76f)
        close()
    }
    onDrawWithContent {
        clipPath(armOutline, if (arm) ClipOp.Intersect else ClipOp.Difference) {
            this@onDrawWithContent.drawContent()
        }
    }
}

@Composable
private fun ShazmSparkle(
    eventKey: String,
    motion: ShazmMotion,
    onShown: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var played by remember(eventKey) { mutableStateOf(false) }
    var shown by remember(eventKey) { mutableStateOf(false) }
    val progress = remember(eventKey) { Animatable(0f) }
    val finish by rememberUpdatedState(onShown)
    LaunchedEffect(eventKey, motion) {
        if (!played && motion.foreground) {
            played = true
            shown = true
            if (motion.reduced) {
                delay(1580)
            } else {
                progress.animateTo(1f, tween(1580, easing = LinearEasing))
            }
        }
        if (played) {
            shown = false
            finish(eventKey)
        }
    }
    if (shown && motion.foreground) {
        val star = painterResource(Res.drawable.shazm_star)
        if (motion.reduced) {
            Image(star, contentDescription = null, modifier = modifier)
        } else {
            Image(
                star,
                contentDescription = null,
                modifier = modifier.graphicsLayer {
                    val phase = progress.value
                    alpha = minOf(phase * 12f, (1f - phase) * 5f, 1f)
                    val rise = phase.coerceAtMost(.20f) / .20f
                    scaleX = .7f + .3f * rise
                    scaleY = scaleX
                    rotationY = -38f + 83f * phase
                    rotationZ = -11f + 22f * phase
                    translationY = (-8).dp.toPx() * phase
                    cameraDistance = 10.dp.toPx()
                    compositingStrategy = CompositingStrategy.Offscreen
                }.drawWithContent {
                    drawContent()
                    val x = size.width * (1.85f * progress.value - .40f)
                    val bandWidth = size.width * .50f
                    drawRect(
                        brush = Brush.linearGradient(
                            0f to Color.Transparent,
                            .43f to Color(0x38EEDCFF),
                            .52f to Color(0xDDFDF4FF),
                            .63f to Color(0x35EEDCFF),
                            1f to Color.Transparent,
                            start = Offset(x - bandWidth, size.height * .15f),
                            end = Offset(x + bandWidth, size.height * .72f),
                        ),
                        blendMode = BlendMode.SrcAtop,
                    )
                },
            )
        }
    }
}

@Composable
private fun MascotImage(painter: Painter, modifier: Modifier = Modifier) {
    Image(painter, contentDescription = null, modifier = modifier.fillMaxSize())
}
