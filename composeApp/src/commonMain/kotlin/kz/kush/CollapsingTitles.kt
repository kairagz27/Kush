package kz.kush

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

// Observe what the list actually moved. Track direction with a small dead zone so
// slight finger movement doesn't make the header flash, and never steal scroll.
@Stable
internal class TitleCollapse(private val threshold: Float) {
    var collapsed by mutableStateOf(false)
        private set
    private var movement = 0f

    fun reset() {
        movement = 0f
        collapsed = false
    }

    fun move(consumedY: Float, availableY: Float) {
        if (availableY > .5f) {
            reset() // A drag back past the start always unfolds the title.
            return
        }
        val delta = consumedY.takeIf { it.isFinite() && kotlin.math.abs(it) > .1f } ?: return
        val towardChange = if (collapsed) delta else -delta
        movement = (movement + towardChange).coerceAtLeast(0f)
        if (movement >= threshold) {
            collapsed = !collapsed
            movement = 0f
        }
    }

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput) move(consumed.y, available.y)
            return Offset.Zero
        }
    }
}

@Composable
internal fun rememberTitleCollapse(): TitleCollapse {
    val threshold = with(LocalDensity.current) { 20.dp.toPx() }
    return remember(threshold) { TitleCollapse(threshold) }
}

internal fun Modifier.collapseTitleOnScroll(state: TitleCollapse) = nestedScroll(state.connection)

@Composable
internal fun ScrollTitle(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(180), expandFrom = Alignment.Top) + fadeIn(tween(160)),
        exit = shrinkVertically(tween(180), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
    ) { content() }
}
