package kz.kush

import kotlin.test.*

class ExerciseReorderTest {
    @Test fun dropsAcrossSeveralExercisesAndBackWithoutChangingSetsOrNotes() {
        val cards = listOf("bench", "squat", "deadlift").mapIndexed { index, id ->
            val card = draftExercise(exercises.first { it.id == id }, emptyList())
            card.copy(rows = listOf(DraftSet(7, "${50 + index}", "5", true), DraftSet(11, "", "8", false)),
                nextKey = 12, restSeconds = 60 + index, note = "note-$id")
        }
        val down = cards.moveExercise("bench", "deadlift") { it.exercise.id }
        assertEquals(listOf("squat", "deadlift", "bench"), down.map { it.exercise.id })
        assertSame(cards.first(), down.last())
        assertEquals(listOf(7, 11), down.last().rows.map { it.key })
        assertEquals(listOf(true, false), down.last().rows.map { it.checked })
        assertEquals(cards, down.moveExercise("bench", "squat") { it.exercise.id })
        assertEquals(listOf("squat", "deadlift", "bench"), WorkoutDraft(exercises = down).completedSets.map { it.exerciseId })
    }

    @Test fun noChangeWhenDroppedOnSelfOrAStaleId() {
        val order = listOf("one", "two")
        assertSame(order, order.moveExercise("two", "two") { it })
        assertSame(order, order.moveExercise("two", "removed") { it })
        assertSame(order, order.moveExercise("removed", "one") { it })
    }

    @Test fun hitTestingAccountsForScrollingVariableHeightAndGaps() {
        val visible = listOf(ExerciseSlot("one", -300f, 110f), ExerciseSlot("two", 130f, 400f),
            ExerciseSlot("three", 420f, 990f))
        assertEquals("one", nearestExercise(visible, -12f))
        assertEquals("one", nearestExercise(visible, 118f))
        assertEquals("two", nearestExercise(visible, 125f))
        assertEquals("three", nearestExercise(visible, 421f))
        assertEquals("three", nearestExercise(visible, 1200f))
        assertNull(nearestExercise(emptyList(), 20f))
    }

    @Test fun autoscrollIsOnlyNearEdgesWithIncreasingBoundedSpeed() {
        fun speed(y: Float) = dragScrollVelocity(y, 100f, 600f, 60f, 900f)
        assertEquals(0f, speed(250f))
        assertTrue(speed(582f) > speed(555f) && speed(555f) > 0f)
        assertTrue(speed(110f) < speed(139f) && speed(139f) < 0f)
        assertEquals(-900f, speed(-200f))
        assertEquals(900f, speed(900f))
        assertEquals(0f, dragScrollVelocity(10f, 0f, 0f, 60f, 900f))
    }
}
