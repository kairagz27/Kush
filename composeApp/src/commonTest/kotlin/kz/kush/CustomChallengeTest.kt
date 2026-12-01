package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CustomChallengeTest {
    @Test fun validatesRangesSanitizesNamesAndCreatesStableIds() {
        val first = assertNotNull(newCustomChallenge(emptyList(), "  Грудь|трицепс\n ", 3, 7, 10))
        assertEquals("Грудь трицепс", first.name)
        val second = assertNotNull(newCustomChallenge(listOf(first), "Екі күн", 1, 2, 11))
        assertEquals(2L, second.id)
        assertEquals(listOf(first, second), readCustomChallenges(serializeCustomChallenges(listOf(first, second))))
        assertNull(newCustomChallenge(emptyList(), "|\t", 3, 7, 10))
        assertNull(newCustomChallenge(emptyList(), "Name", 0, 7, 10))
        assertNull(newCustomChallenge(emptyList(), "Name", 100, 7, 10))
        assertNull(newCustomChallenge(emptyList(), "Name", 3, 366, 10))
        assertNull(newCustomChallenge(emptyList(), "Name", 3, 7, Long.MAX_VALUE))
        assertEquals(emptyList(), readCustomChallenges("KUSH-C1\n1|10|9|0|Bad"))
    }

    @Test fun countsCompletedWorkoutsNotSetsAndHonorsTimeBounds() {
        val c = CustomChallenge(1, "7 days", 2, 7, 1_000)
        val set = LiftSet("bench", 60.0, 10)
        val before = Workout(1, c.createdAt - 1, listOf(set))
        val first = Workout(2, c.createdAt, listOf(set, set, set))
        val second = Workout(3, 2_000, listOf(set))
        val third = Workout(4, c.deadline - 1, listOf(set))
        val atDeadline = Workout(5, c.deadline, listOf(set))
        val empty = Workout(6, 1_400, emptyList())
        assertEquals(1, c.progress(listOf(before, first, first, second, third, atDeadline, empty), 1_500))
        assertEquals(1, c.progress(listOf(before, first, atDeadline), c.deadline))
        assertEquals(2, c.progress(listOf(first, second, third, atDeadline), c.deadline))
    }
}
