package kz.kush

import kotlin.test.*

class WorkoutDraftTest {
    private val bench = exercises.first { it.id == "bench" }
    private val squat = exercises.first { it.id == "squat" }
    private class Memory(var stored: String? = null) : WorkoutStorage {
        override fun load() = stored
        override fun save(value: String) { stored = value }
    }

    @Test fun seedsThreeRowsAndPreviousByExactSetNumber() {
        val first = LiftSet(bench.id, 50.0, 5)
        val second = LiftSet(bench.id, 70.5, 3)
        val draft = draftExercise(bench, listOf(first, second))
        assertEquals(listOf("50", "70.5", ""), draft.rows.map { it.weight })
        assertEquals(listOf("5", "3", ""), draft.rows.map { it.reps })
        assertEquals(listOf(first, second), draft.previous)
        assertTrue(draft.rows.none { it.checked })
        assertEquals(0, draft.restSeconds)
    }

    @Test fun presetsKeepWeightsButSeedTargetRepsAndSetCount() {
        val card = draftExercise(bench, listOf(LiftSet(bench.id, 80.0, 1)), PresetLift(bench.id, 2, 6, 10))
        assertEquals(2, card.rows.size)
        assertEquals(6..10, card.targetReps)
        assertEquals(listOf("6", "6"), card.rows.map { it.reps })
        assertEquals("80", card.rows.first().weight)
        assertEquals(1, card.previous.first().reps)
    }

    @Test fun editsDuplicateAndRemoveKeepStableKeysAndSeparateCheckState() {
        val original = draftExercise(bench, emptyList())
        val row = original.rows[1].copy(weight = "45,5", reps = "8", checked = true)
        val updated = original.update(row).add(afterKey = row.key).remove(original.rows[0].key)
        assertEquals(listOf(2, 4, 3), updated.rows.map { it.key })
        assertEquals(listOf(true, false, false), updated.rows.map { it.checked })
        assertEquals("45,5", updated.rows[1].weight)
        assertEquals("8", updated.rows[1].reps)
        assertEquals(LiftSet(bench.id, 45.5, 8), updated.rows[0].validLift(bench.id))
        assertNull(DraftSet(99, "NaN", "2").validLift(bench.id))
        assertNull(DraftSet(99, "2", "0").validLift(bench.id))
    }

    @Test fun addsAreIdempotentAndOnlyCheckedRowsAndDetailsCount() {
        val benchCard = draftExercise(bench, emptyList()).let {
            it.update(it.rows.first().copy(weight = "80", reps = "5", checked = true))
                .update(it.rows.last().copy(weight = "99", reps = "9"))
                .copy(note = "  Smooth reps  ", restSeconds = 90)
        }
        val squatCard = draftExercise(squat, emptyList()).copy(note = "not performed")
        val workout = WorkoutDraft("Upper").add(benchCard).add(squatCard).add(benchCard)
        assertEquals(2, workout.exercises.size)
        assertEquals(listOf(LiftSet(bench.id, 80.0, 5)), workout.completedSets)
        assertEquals(400.0, workout.completedSets.sumOf { it.weightKg * it.reps })
        assertEquals(mapOf(bench.id to WorkoutExerciseDetail("Smooth reps", 90)), workout.exerciseDetails)
        assertTrue(workout.remove(bench.id).completedSets.isEmpty())
    }

    @Test fun upgradesKush1AndRoundTripsTitleNoteAndRestWithoutBreakingHistory() {
        val memory = Memory("KUSH1\n1|10|bench,61.5,7")
        val log = WorkoutLog(memory)
        assertEquals(listOf(LiftSet(bench.id, 61.5, 7)), log.lastSets(bench.id))
        val note = WorkoutExerciseDetail("Қазақша ; русский | comma,\nemoji 🏋", 120)
        log.finish(listOf(LiftSet(bench.id, 71.5, 8)), 20, "My | Day", mapOf(bench.id to note))
        val reopened = WorkoutLog(memory).history
        assertEquals(listOf(2L, 1L), reopened.map { it.id })
        assertEquals("My | Day", reopened.first().title)
        assertEquals(note, reopened.first().exerciseDetails[bench.id])
        assertEquals(listOf(LiftSet(bench.id, 61.5, 7)), reopened.last().sets)
        assertTrue(memory.stored.orEmpty().startsWith("KUSH2\n"))
        assertNull(reopened.last().title)
        assertEquals(emptyMap(), reopened.last().exerciseDetails)
    }
}
