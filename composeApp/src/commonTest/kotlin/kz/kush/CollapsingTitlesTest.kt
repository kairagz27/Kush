package kz.kush

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CollapsingTitlesTest {
    @Test fun collapsesWithSustainedDownwardScrollAndReturnsOnReverse() {
        val title = TitleCollapse(20f)
        title.move(-9f, 0f)
        title.move(4f, 0f)
        title.move(-14f, 0f)
        assertFalse(title.collapsed)
        title.move(-2f, 0f)
        assertTrue(title.collapsed)
        title.move(11f, 0f)
        assertTrue(title.collapsed)
        title.move(9f, 0f)
        assertFalse(title.collapsed)
    }

    @Test fun emptyListRemainsExpandedAndDraggingPastStartRestoresTitle() {
        val title = TitleCollapse(20f)
        title.move(0f, -200f)
        assertFalse(title.collapsed)
        title.move(-200f, 0f)
        assertTrue(title.collapsed)
        title.move(1f, 5f)
        assertFalse(title.collapsed)
    }

    @Test fun resetClearsPendingDistanceAndCollapsedState() {
        val title = TitleCollapse(20f)
        title.move(-12f, 0f)
        title.reset()
        title.move(-12f, 0f)
        assertFalse(title.collapsed)
        title.move(-20f, 0f)
        assertTrue(title.collapsed)
        title.reset()
        assertFalse(title.collapsed)
    }
}
