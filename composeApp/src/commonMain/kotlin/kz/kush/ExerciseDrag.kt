package kz.kush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Only a preview during drag. No list is mutated before release; interruptions need no rollback. */
internal class ExerciseDrag {
    var source by mutableStateOf<String?>(null)
    var target by mutableStateOf<String?>(null)
    var badgeY by mutableFloatStateOf(0f)
    var rootY = 0f
    var moved = false
    var host: LayoutCoordinates? = null
    val cards = mutableMapOf<String, LayoutCoordinates>()

    fun viewport(): Rect? = host?.takeIf { it.isAttached }?.let { it.findRootCoordinates().localBoundingBoxOf(it) }
    fun slots(ids: List<String>): List<ExerciseSlot> = ids.mapNotNull { id ->
        cards[id]?.takeIf { it.isAttached }?.let {
            val top = it.positionInRoot().y
            ExerciseSlot(id, top, top + it.size.height)
        }
    }
    fun update(ids: List<String>, offset: Float, labelHeight: Float) {
        val view = viewport() ?: return
        val top = host?.positionInRoot()?.y ?: return
        // As the surrounding sheet scrolls, keep the picked-up label under the stationary finger.
        badgeY = (rootY - offset).coerceIn(view.top, maxOf(view.top, view.bottom - labelHeight)) - top
        if (moved) target = nearestExercise(slots(ids), rootY.coerceIn(view.top, maxOf(view.top, view.bottom))) ?: target
    }
    fun clear() { source = null; target = null; moved = false }
}

@Composable
internal fun ExerciseDragHint(lang: Language) {
    Text(lang.t("Ретін өзгерту үшін карточканы басып тұрып, сүйре.",
        "Чтобы изменить порядок, зажми карточку и перетащи.", "Touch and hold a card, then drag to reorder."),
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun ExerciseGrip() {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .7f)
    Canvas(Modifier.size(16.dp, 21.dp)) {
        for (x in listOf(.34f, .66f)) for (y in listOf(.28f, .5f, .72f)) {
            drawCircle(ink, 1.35.dp.toPx(), Offset(size.width * x, size.height * y))
        }
    }
}

/**
 * The gesture belongs to the stable container (not a lazy item which may leave composition).
 * A normal swipe is left to the scroll parent, a tap to the original input/button. Once held,
 * consume on the initial pass so the release cannot toggle a set, trigger Remove or dismiss a sheet.
 */
@Composable
internal fun ExerciseDragArea(
    drag: ExerciseDrag, ids: List<String>, scroll: ScrollableState, label: (String) -> String,
    move: (String, String) -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit,
) {
    val currentIds by rememberUpdatedState(ids)
    val currentMove by rememberUpdatedState(move)
    // A lazy container can retain attached coordinates for an item that has already scrolled away.
    // Only on-screen item keys may supply a source/target; the editor's regular Column is not lazy.
    fun visibleIds(): List<String> {
        if (scroll !is LazyListState) return currentIds
        val visible = scroll.layoutInfo.visibleItemsInfo.mapTo(mutableSetOf()) { it.key }
        return currentIds.filter { it in visible }
    }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val band = with(density) { 66.dp.toPx() }
    val speed = with(density) { 880.dp.toPx() }
    val labelOffset = with(density) { 49.dp.toPx() }
    val labelHeight = with(density) { 38.dp.toPx() }

    LaunchedEffect(drag.source, scroll, band, speed) {
        if (drag.source == null) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (drag.source != null) {
            val now = withFrameNanos { it }
            val dt = ((now - previous) / 1_000_000_000f).coerceIn(0f, .05f)
            previous = now
            val view = drag.viewport()
            if (drag.moved && view != null && view.height > 0f) {
                val velocity = dragScrollVelocity(drag.rootY, view.top, view.bottom, band, speed)
                if (velocity != 0f) scroll.scrollBy(velocity * dt)
                drag.update(visibleIds(), labelOffset, labelHeight)
            }
        }
    }
    Box(modifier.fillMaxWidth().onGloballyPositioned { drag.host = it }
        .pointerInput(drag, haptic, density, scroll) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (currentIds.size < 2) return@awaitEachGesture
                val layout = drag.host?.takeIf { it.isAttached } ?: return@awaitEachGesture
                val initial = layout.localToRoot(down.position)
                val id = drag.slots(visibleIds()).firstOrNull { it.contains(initial.y) }?.id ?: return@awaitEachGesture
                val row = drag.cards[id] ?: return@awaitEachGesture
                val left = row.positionInRoot().x
                if (initial.x !in left..(left + row.size.width)) return@awaitEachGesture
                var finger = initial
                // A child may consume the initial DOWN (e.g. a button). Ignore that DOWN only.
                val aborted = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val change = event.changes.singleOrNull() ?: return@withTimeoutOrNull true
                        if (!change.pressed || change.id != down.id || !layout.isAttached) return@withTimeoutOrNull true
                        finger = layout.localToRoot(change.position)
                        if ((finger - initial).getDistance() > viewConfiguration.touchSlop ||
                            (change.isConsumed && change.position != change.previousPosition)) return@withTimeoutOrNull true
                    }
                    @Suppress("UNREACHABLE_CODE")
                    false
                }
                if (aborted == true || id !in currentIds) return@awaitEachGesture
                drag.source = id; drag.target = id; drag.rootY = finger.y
                drag.update(visibleIds(), labelOffset, labelHeight)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull() ?: break
                        if (change.id != down.id || change.isConsumed || !layout.isAttached || id !in currentIds) break
                        finger = layout.localToRoot(change.position)
                        // Commit the on-screen preview on UP. Platforms may synthesize a final position
                        // from an earlier move after auto-scroll. Do not re-hit-test that stale sample.
                        if (change.pressed) {
                            drag.rootY = finger.y
                            drag.moved = drag.moved || kotlin.math.abs(finger.y - initial.y) > viewConfiguration.touchSlop
                            drag.update(visibleIds(), labelOffset, labelHeight)
                        }
                        change.consume()
                        if (!change.pressed) {
                            val dest = drag.target
                            if (drag.moved && dest != null && dest != id && dest in currentIds) currentMove(id, dest)
                            break
                        }
                    }
                } finally { drag.clear() }
            }
        }) {
        content()
        drag.source?.let { id ->
            val pos = ids.indexOf(drag.target)
            Surface(modifier = Modifier.offset { IntOffset(0, drag.badgeY.roundToInt()) }
                .padding(horizontal = 10.dp).clearAndSetSemantics { },
                shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface, shadowElevation = 5.dp) {
                Text("${pos + 1}.  ${label(id)}", modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Non-merged card semantics leave the controls and fields below a card independently accessible. */
@Composable
internal fun Modifier.exerciseDragCard(
    drag: ExerciseDrag, lang: Language, ids: List<String>, id: String, name: String,
    move: (String, String) -> Unit,
): Modifier {
    DisposableEffect(drag, id) { onDispose { drag.cards.remove(id) } }
    val index = ids.indexOf(id)
    if (index < 0 || ids.size < 2) return this
    fun shift(delta: Int): Boolean {
        val dest = ids.getOrNull(index + delta) ?: return false
        move(id, dest)
        return true
    }
    val up = lang.t("Жоғары жылжыту", "Переместить выше", "Move up")
    val down = lang.t("Төмен жылжыту", "Переместить ниже", "Move down")
    val line = MaterialTheme.colorScheme.primary
    val picked = drag.source == id
    val target = drag.source != null && !picked && drag.target == id
    val after = target && ids.indexOf(drag.source) < index
    return this.onGloballyPositioned { drag.cards[id] = it }
        .graphicsLayer { alpha = if (picked) .61f else 1f }
        .drawWithContent {
            drawContent()
            if (target) {
                val thickness = 4.dp.toPx()
                val y = if (after) size.height - thickness / 2 else thickness / 2
                drawLine(line, Offset(3.dp.toPx(), y), Offset(size.width - 3.dp.toPx(), y), thickness)
            }
        }.semantics {
            contentDescription = name
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction(up) { shift(-1) })
                if (index < ids.lastIndex) add(CustomAccessibilityAction(down) { shift(1) })
            }
        }.onKeyEvent {
            if (it.type != KeyEventType.KeyDown || !it.isAltPressed) false
            else when (it.key) { Key.DirectionUp -> shift(-1); Key.DirectionDown -> shift(1); else -> false }
        }.focusable()
}
