package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ExerciseProgressTest {
    @Test fun exercisesUseIdentityAndOnlyWorkingSetsCountForRecords() {
        val squat = exercises.first { it.id == "squat" }
        val complete = listOf(
            Workout(2, 200, listOf(LiftSet(squat.id, 70.0, 8), LiftSet(squat.id, 80.0, 5),
                LiftSet(squat.id, 110.0, 5, SetType.DROP), LiftSet(squat.id, 150.0, 5, SetType.WARMUP))),
            Workout(1, 100, listOf(LiftSet(squat.id, 60.0, 10), LiftSet("custom-squat", 300.0, 5))),
            Workout(3, 300, listOf(LiftSet("custom-squat", 400.0, 5))),
        )
        val progress = exerciseProgress(squat.id, complete)
        assertEquals(listOf(2L, 1L), progress.map { it.workoutId })
        assertEquals(listOf(80.0, 60.0), progress.map { it.bestWorkingWeight })
        assertEquals(1510.0, progress.first().volumeKg)
        assertEquals(80.0, repRecord(progress, 5))
        assertEquals(70.0, repRecord(progress, 8))
        assertEquals(60.0, repRecord(progress, 10))
        assertNull(repRecord(progress, 7))
        assertEquals(93.33333333333333, estimatedOneRepMax(squat, progress)!!, 0.00001)
        assertNull(estimatedOneRepMax(squat.copy(equipment = Equipment.BODYWEIGHT), progress))
    }

    @Test fun doubleProgressionUsesOnlyTheLastCompleteWorkingResult() {
        fun working(vararg reps: Int) = reps.map { LiftSet("squat", 60.0, it) }
        assertEquals(ProgressionSuggestion(60.0, listOf(11, 10, 9), false),
            suggestProgression(WorkingSetHistory(working(10, 9, 8), 3), 3, 8..12, 2.5))
        assertEquals(ProgressionSuggestion(62.5, listOf(8, 8, 8), true),
            suggestProgression(WorkingSetHistory(working(12, 12, 12), 3), 3, 8..12, 2.5))
        assertNull(suggestProgression(WorkingSetHistory(working(12, 12), 3), 3, 8..12, 2.5))
        val mixed = working(12, 12) + LiftSet("squat", 70.0, 12)
        assertNull(suggestProgression(WorkingSetHistory(mixed, 3), 3, 8..12, 2.5))
        assertEquals(emptyList(), latestWorkingSets("squat", listOf(
            Workout(1, 100, working(12, 12, 12)),
            Workout(2, 200, listOf(LiftSet("squat", 70.0, 8, SetType.WARMUP))),
        )).sets)
    }

    @Test fun persistedIntendedSetCountControlsProgressionAfterChangingTodaysSetCount() {
        val storage = Memory()
        val exercise = exercises.first { it.id == "squat" }
        val rows = List(4) { DraftSet(it + 1, "60", "12", checked = it < 3) }
        val previous = WorkoutDraft(exercises = listOf(DraftExercise(exercise, rows)))
        val log = WorkoutLog(storage)
        log.saveDraft(previous)
        assertNotNull(log.finishDraft(10L))
        val partial = latestWorkingSets(exercise.id, WorkoutLog(storage).history)
        assertEquals(4, partial.plannedCount)
        assertEquals(3, partial.sets.size)
        assertEquals(ProgressionSuggestion(60.0, listOf(12, 12, 12), false), suggestProgression(partial, 3, 8..12, 2.5))

        log.saveDraft(previous.copy(exercises = listOf(DraftExercise(exercise, rows.take(3)))))
        assertNotNull(log.finishDraft(20L))
        val complete = latestWorkingSets(exercise.id, WorkoutLog(storage).history)
        assertEquals(ProgressionSuggestion(62.5, listOf(8, 8, 8), true), suggestProgression(complete, 3, 8..12, 2.5))

        val bench = exercises.first { it.id == "bench" }
        log.saveDraft(WorkoutDraft(exercises = listOf(DraftExercise(exercise, rows.map { it.copy(checked = false) }),
            DraftExercise(bench, listOf(DraftSet(1, "50", "12", checked = true))))))
        assertNotNull(log.finishDraft(30L))
        val skipped = latestWorkingSets(exercise.id, WorkoutLog(storage).history)
        assertEquals(WorkingSetHistory(emptyList(), 4), skipped)
        assertNull(suggestProgression(skipped, 3, 8..12, 2.5))
    }

    @Test fun legacyJournalCombinesWithNewHistoryWithoutAssumingOldWorkoutWasComplete() {
        val untyped = List(3) { "squat,60.0,12" }.joinToString(";")
        val typed = List(3) { "squat,60.0,12,WORKING," }.joinToString(";")
        val fixtures = listOf("KUSH1\n1|10|$untyped", "KUSH2\n1|10|$untyped||", "KUSH3\n1|10|$typed|||")
        for (fixture in fixtures) {
            val storage = Memory(fixture)
            val log = WorkoutLog(storage)
            val old = latestWorkingSets("squat", log.history)
            assertNull(old.plannedCount)
            assertEquals(ProgressionSuggestion(60.0, listOf(12, 12, 12), false), suggestProgression(old, 3, 8..12, 2.5))
            val bench = exercises.first { it.id == "bench" }
            log.saveDraft(WorkoutDraft(exercises = listOf(DraftExercise(bench, listOf(DraftSet(1, "50", "12", checked = true))))))
            assertNotNull(log.finishDraft(20L))
            assertEquals(old, latestWorkingSets("squat", WorkoutLog(storage).history))
        }
    }

    @Test fun applyingAnEditedSuggestionKeepsCheckedRowsAndProgramPrescriptions() {
        val exercise = exercises.first { it.id == "squat" }
        val rows = listOf(DraftSet(1, "60", "8", true), DraftSet(2, "30", "5", type = SetType.WARMUP), DraftSet(3, "60", "8"))
        val movement = DraftExercise(exercise, rows)
        assertEquals(rows.take(2) + rows.last().copy(weight = "62.5", reps = "9"),
            applyProgression(movement, 62.5, listOf(8, 9)).rows)
        val prescribed = movement.copy(hasProgramPrescription = true)
        assertEquals(prescribed, applyProgression(prescribed, 62.5, listOf(8, 9)))
    }

    private class Memory(private var value: String? = null) : WorkoutStorage {
        override fun load() = value
        override fun save(value: String) { this.value = value }
    }
}
