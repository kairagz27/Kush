package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShazmTest {
    private val ready = CheckInAnswers(8.0, CheckInLevel.HIGH, CheckInLevel.HIGH,
        CheckInLevel.LOW, CheckInLevel.HIGH, MealStatus.READY)

    @Test fun readinessUsesDailyAnswersAndLowReadinessBlocksSuggestions() {
        assertEquals(Readiness.READY, ready.readiness)
        assertEquals(Readiness.EASY, ready.copy(sleepHours = 4.5).readiness)
        assertEquals(Readiness.EASY, ready.copy(soreness = CheckInLevel.HIGH).readiness)
        assertEquals(Readiness.STEADY, ready.copy(meal = MealStatus.NOT_YET).readiness)
        assertEquals(Readiness.STEADY, ready.copy(mood = CheckInLevel.LOW).readiness)
        assertTrue(shazmChanges(WorkoutDraft(), emptyList(), Readiness.EASY).isEmpty())
    }

    @Test fun persistsConsentSkippedDaysAndRatingsAndUsesOnlyPastComparableAnswers() {
        val days = (1L..4L).associateWith { CheckIn(it, ready, WorkoutFeeling.BETTER) }
        var state = ShazmState(enabled = true, days = days).record(5, CheckIn(5))
        assertNull(state.similarDays(6, Readiness.READY))
        state = state.record(6, CheckIn(6, ready, WorkoutFeeling.HARDER))
            .record(7, CheckIn(7, ready.copy(sleepHours = 4.0), WorkoutFeeling.BETTER))
            .record(8, CheckIn(8, ready, WorkoutFeeling.BETTER))
        assertEquals(CheckInHistory(4, 5), state.similarDays(8, Readiness.READY))
        assertEquals(state, readShazm(serializeShazm(state) + "\nnot|a|day"))
        assertEquals(state.copy(enabled = false), readShazm(serializeShazm(state.copy(enabled = false))))
        assertEquals(ShazmState(), readShazm(""))
    }

    @Test fun progressionPreviewsAndAppliesOnlyComparableUncheckedWorkingSets() {
        val exercise = exercises.first { it.id == "preacher-curl" }
        val rows = listOf(DraftSet(1, "24", "10", checked = true), DraftSet(2, "24", "8"),
            DraftSet(3, "16", "12"), DraftSet(4, "10", "5", type = SetType.WARMUP))
        val movement = DraftExercise(exercise, rows, targetReps = 8..12)
        val draft = WorkoutDraft(exercises = listOf(movement))
        val previous = Workout(1, 10, listOf(LiftSet(exercise.id, 24.0, 10), LiftSet(exercise.id, 24.0, 8),
            LiftSet(exercise.id, 16.0, 12)), null, emptyMap(), plannedWorkingSets = mapOf(exercise.id to 3))
        val changes = shazmChanges(draft, listOf(previous), Readiness.READY)
        assertEquals(listOf(ShazmChange(exercise, mapOf(2 to SetTarget(24.0, 9)))), changes)
        assertEquals(rows, draft.exercises.single().rows)
        val applied = applyShazmChanges(draft, changes)
        assertEquals(rows.toMutableList().apply { this[1] = this[1].copy(reps = "9", shazmTarget = SetTarget(24.0, 9)) }, applied.exercises.single().rows)
        assertTrue(shazmChanges(applied, listOf(previous), Readiness.READY).isEmpty())
        assertTrue(shazmChanges(draft, listOf(previous.copy(plannedWorkingSets = mapOf(exercise.id to 4))), Readiness.READY).isEmpty())
        val prescribed = WorkoutDraft(exercises = listOf(movement.copy(hasProgramPrescription = true)))
        assertTrue(shazmChanges(prescribed, listOf(previous), Readiness.READY).isEmpty())
    }
}
