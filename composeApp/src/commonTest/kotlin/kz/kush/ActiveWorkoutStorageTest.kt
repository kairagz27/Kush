package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ActiveWorkoutStorageTest {
    private val bench = exercises.first { it.id == "bench" }
    private val previous = LiftSet(bench.id, 61.5, 7)

    @Test fun scheduledWorkoutResumesAfterRestartAndIsJournaledOnce() {
        val store = Memory("KUSH1\n1|10|bench,61.5,7")
        val before = WorkoutLog(store)
        val custom = LibraryEntry("local-1", LibraryKind.EXERCISE, "Өз қимылым 🏋", group = MuscleGroup.ARMS)
        val routine = LibraryEntry("local-2", LibraryKind.ROUTINE, "Тренировка A",
            templateLifts = listOf(PresetLift(bench.id, 2, 6, 8), PresetLift(custom.id, 1, 12, 12)))
        val plan = WeeklyPlan().assign(PlanWeekday.MON, PlanRoutineRef.Saved(routine.id))
        val library = listOf(custom, routine)
        val planned = assertNotNull(readWeeklyPlan(serializeWeeklyPlan(plan), library)[PlanWeekday.MON]
            ?.resolve(library, Language.RU))
        val started = assertNotNull(scheduledWorkoutDraft(planned.lifts, planned.title,
            exercises + assertNotNull(custom.exercise()), before::lastSets))
        before.saveDraft(started)
        assertEquals(started, WorkoutLog(store).activeDraft)

        val movement = started.exercises.first()
        val firstRow = movement.rows[0].copy(weight = "72,5", reps = "8", checked = true)
        val editedMovement = movement.update(firstRow).add(afterKey = firstRow.key).remove(movement.rows[1].key)
            .copy(note = "Қазақша | ; %\nemoji 🏋", restSeconds = 90)
        val edited = started.update(editedMovement).copy(exercises = listOf(started.exercises[1], editedMovement))
        before.saveDraft(edited)

        val resumed = WorkoutLog(store)
        val restored = assertNotNull(resumed.activeDraft)
        assertEquals(edited, restored)
        assertEquals(listOf(previous), restored.exercises.last().previous)
        assertEquals(listOf(1, 3), restored.exercises.last().rows.map { it.key })
        assertEquals(4, restored.exercises.last().nextKey)
        val nextRow = restored.exercises.last().rows[1].copy(reps = "6", checked = true)
        resumed.saveDraft(restored.update(restored.exercises.last().update(nextRow)))
        val finished = assertNotNull(resumed.finishDraft(20L))
        assertEquals(planned.title, finished.title)
        assertEquals(listOf(LiftSet(bench.id, 72.5, 8), LiftSet(bench.id, 72.5, 6)), finished.sets)
        assertEquals(WorkoutExerciseDetail(editedMovement.note, 90), finished.exerciseDetails[bench.id])
        assertNull(resumed.finishDraft(21L))

        val relaunched = WorkoutLog(store)
        assertNull(relaunched.activeDraft)
        assertNull(relaunched.finishDraft(22L))
        assertEquals(listOf(2L, 1L), relaunched.history.map { it.id })
        assertEquals(finished, relaunched.history.first())
        assertEquals(listOf(previous), relaunched.history.last().sets)
        assertEquals(1, store.completions)
    }

    @Test fun failedWriteKeepsDraftAndHistoryAvailableForRetry() {
        val originalHistory = "KUSH2\n1|10|bench,61.5,7||"
        val store = Memory(originalHistory)
        val log = WorkoutLog(store)
        val movement = draftExercise(bench, emptyList())
        val blank = WorkoutDraft("Press day", listOf(movement))
        log.saveDraft(blank)
        assertNull(log.finishDraft(20L))

        val completed = blank.update(movement.update(DraftSet(1, "75", "5", checked = true)))
        store.failWrites = true
        assertFailsWith<IllegalStateException> { log.saveDraft(completed) }
        assertEquals(blank, log.activeDraft)
        assertEquals(blank, WorkoutLog(store).activeDraft)

        store.failWrites = false
        log.saveDraft(completed)
        store.failWrites = true
        assertFailsWith<IllegalStateException> { log.finishDraft(20L) }
        assertFailsWith<IllegalStateException> { log.saveDraft(null) }
        assertEquals(completed, log.activeDraft)
        assertEquals(completed, WorkoutLog(store).activeDraft)
        assertEquals(listOf(previous), log.history.single().sets)
        assertEquals(originalHistory, store.load())

        store.failWrites = false
        assertEquals(2L, log.finishDraft(20L)?.id)
        assertNull(WorkoutLog(store).activeDraft)
        assertEquals(listOf(2L, 1L), WorkoutLog(store).history.map { it.id })
    }

    @Test fun discardedWorkoutStaysGoneAfterRestart() {
        val store = Memory()
        val log = WorkoutLog(store)
        log.saveDraft(WorkoutDraft(exercises = listOf(draftExercise(bench, emptyList()))))
        assertNotNull(WorkoutLog(store).activeDraft)
        log.saveDraft(null)
        val reopened = WorkoutLog(store)
        assertNull(reopened.activeDraft)
        assertEquals(emptyList(), reopened.history)
    }

    private class Memory(initialHistory: String? = null) : ActiveWorkoutStorage {
        private var history = initialHistory
        private var draft: String? = null
        var failWrites = false
        var completions = 0
            private set

        override fun load(): String? = history
        override fun loadDraft(): String? = draft
        override fun save(value: String) {
            check(!failWrites)
            history = value
        }
        override fun saveDraft(value: String?) {
            check(!failWrites)
            draft = value
        }
        override fun saveCompletedDraft(history: String) {
            check(!failWrites)
            this.history = history
            draft = null
            completions++
        }
    }
}
