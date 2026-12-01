package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileMetricsTest {
    @Test fun usesActualCompletedWorkoutsTotalSetsAndExternalLoadTimesReps() {
        val now = 12 * DayMs + 1_500
        val bench = LiftSet("bench", 80.5, 6)
        val pushup = LiftSet("pushup", 0.0, 8)
        val history = listOf(
            Workout(1, 6 * DayMs, listOf(bench)),
            Workout(2, 5 * DayMs, listOf(bench)),
            Workout(3, now, listOf(bench, pushup)),
            Workout(3, now, listOf(bench, pushup)),
            Workout(4, now + 1, listOf(bench)),
            Workout(5, 11 * DayMs, emptyList()),
        )
        val metrics = computeProfileMetrics(history, now)
        assertEquals(ProfileTotals(1449.0, 3, 4), metrics.total)
        assertEquals(7, metrics.days.size)
        assertEquals(ProfileTotals(483.0, 1, 1), metrics.days.first())
        assertEquals(ProfileTotals(483.0, 1, 2), metrics.days.last())
        assertEquals(ProfileTotals(), metrics.days[5])
    }

    @Test fun emptyHistoryReturnsZeroInAllSevenBuckets() {
        assertEquals(ProfileMetrics(ProfileTotals(), List(7) { ProfileTotals() }), computeProfileMetrics(emptyList(), DayMs))
    }
}
