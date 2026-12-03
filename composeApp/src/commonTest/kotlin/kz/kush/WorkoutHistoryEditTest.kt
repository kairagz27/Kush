package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutHistoryEditTest {
    private val squat = exercises.first { it.id == "squat" }

    @Test fun correctionRefreshesRecordsChartsAndSuggestionAndPreservesAnotherOpenDraft() {
        val store = Store()
        val log = store.open()
        val finishedSet = LiftSet(squat.id, 60.0, 8)
        log.saveDraft(WorkoutDraft("Strength", listOf(
            DraftExercise(squat, listOf(DraftSet(1, "60", "8", checked = true))),
        )))
        val finished = assertNotNull(log.finishDraft(4 * DayMs))
        val activeDraft = WorkoutDraft("In progress", listOf(
            DraftExercise(squat, listOf(DraftSet(1, "72,5", "5", checked = true, rir = 2)), previous = listOf(finishedSet)),
        ))
        log.saveDraft(activeDraft)

        fun suggestion() = suggestProgression(latestWorkingSets(squat.id, log.history), 1, 6..8, 2.5)
        val originalProgress = exerciseProgress(squat.id, log.history)
        assertEquals(60.0, repRecord(originalProgress, 8))
        assertEquals(480.0, originalProgress.single().volumeKg)
        assertEquals(listOf(SetTarget(62.5, 6)), suggestion()?.targets)
        assertEquals(listOf(480.0, 0.0), volumeSeries(log.history, 5 * DayMs, 2))

        val corrected = finishedSet.copy(reps = 6)
        assertNotNull(log.updateWorkout(finished.id, "Corrected", 5 * DayMs, listOf(corrected)))
        val progress = exerciseProgress(squat.id, log.history)
        assertNull(repRecord(progress, 8))
        assertEquals(60.0, repRecord(progress, 6))
        assertEquals(60.0, progress.single().bestWorkingWeight)
        assertEquals(360.0, progress.single().volumeKg)
        assertEquals(listOf(0.0, 360.0), volumeSeries(log.history, 5 * DayMs, 2))
        assertEquals(72.0, estimatedOneRepMax(squat, progress))
        assertEquals(listOf(SetTarget(60.0, 7)), suggestion()?.targets)
        assertEquals(corrected, log.bestSet(squat.id))
        assertEquals(listOf(corrected), log.lastSets(squat.id))

        val reopened = store.open()
        assertEquals(finished.id, reopened.history.single().id)
        assertEquals(5 * DayMs, reopened.history.single().finishedAt)
        assertEquals("Corrected", reopened.history.single().title)
        assertEquals(corrected, reopened.history.single().sets.single())
        assertEquals(activeDraft, reopened.activeDraft)
        assertEquals(72.5, reopened.activeDraft?.completedSets?.single()?.weightKg)
    }

    @Test fun failedEditAndDeleteDoNotPublishAndDeletedIdsAreNotReused() {
        val store = Store("KUSH1\n1|100|squat,60.0,8")
        val log = store.open()
        val draft = WorkoutDraft(exercises = listOf(draftExercise(squat, log.lastSets(squat.id))))
        log.saveDraft(draft)
        val oldSnapshot = store.snapshot
        val original = log.history

        store.failWrite = true
        assertFailsWith<IllegalStateException> { log.updateWorkout(1, "New", 200, listOf(LiftSet(squat.id, 60.0, 6))) }
        assertFailsWith<IllegalStateException> { log.deleteWorkout(1) }
        assertEquals(original, log.history)
        assertEquals(oldSnapshot, store.snapshot)
        assertEquals(draft, store.open().activeDraft)
        assertEquals(original, store.open().history)

        store.failWrite = false
        assertTrue(log.deleteWorkout(1))
        assertFalse(log.deleteWorkout(1))
        val reopened = store.open()
        assertEquals(emptyList(), reopened.history)
        assertEquals(draft, reopened.activeDraft)
        assertEquals(2L, reopened.finish(listOf(LiftSet(squat.id, 25.0, 12)), 300).id)
    }

    @Test fun scheduledDayRemainsCreditedAfterCorrectionAndReopensAfterDeletion() {
        val store = Store()
        val log = store.open()
        val program = exampleTrainingProgram(1L, Language.EN).copy(startsOn = 100L)
        val planned = program.workoutsOn(100).single()
        log.saveDraft(WorkoutDraft(
            title = planned.title,
            exercises = listOf(DraftExercise(squat, listOf(DraftSet(1, "60", "8", checked = true)))),
            programOccurrenceKey = planned.occurrenceKey,
        ))
        val completed = assertNotNull(log.finishDraft(100 * DayMs))
        val corrected = listOf(LiftSet(squat.id, 60.0, 6))
        assertNotNull(log.updateWorkout(completed.id, "Corrected", 101 * DayMs, corrected))
        val occurrences = store.open().history.mapNotNull { it.programOccurrenceKey }.toSet()
        assertTrue(program.workoutsOn(100, occurrences).isEmpty())

        assertTrue(log.deleteWorkout(completed.id))
        val afterDelete = store.open().history.mapNotNull { it.programOccurrenceKey }.toSet()
        assertEquals(planned, program.workoutsOn(100, afterDelete).single())
    }

    @Test fun changingExerciseAndSetTypeDerivesNewRecordsWithoutOrphaningDetails() {
        val store = Store()
        val log = store.open()
        val original = log.finish(listOf(LiftSet("squat", 40.0, 9), LiftSet("bench", 20.0, 10)), 100,
            "Sample", mapOf("squat" to WorkoutExerciseDetail(note = "Squat only")))
        val corrected = listOf(LiftSet("bench", 45.5, 7, SetType.DROP, 2))
        assertNotNull(log.updateWorkout(original.id, "Fixed", 120, corrected))
        val reopened = store.open()
        assertEquals(corrected, reopened.history.single().sets)
        assertTrue(reopened.history.single().exerciseDetails.isEmpty())
        assertNull(reopened.bestSet("squat"))
        assertNull(reopened.bestSet("bench"))
        assertEquals(318.5, exerciseProgress("bench", reopened.history).single().volumeKg)
    }

    @Test fun dateCorrectionAcceptsLocalCalendarDatesAndPreservesLocalTimeAcrossOffsetChanges() {
        val leapDay = assertNotNull(parseHistoryDate("2024-02-29"))
        assertEquals("2024-02-29", trainingDateIso(leapDay))
        assertNull(parseHistoryDate("2023-02-29"))
        assertNull(parseHistoryDate("2024-04-31"))
        assertNull(parseHistoryDate("2024-13-01"))

        val hour = 3_600_000
        val previous = (leapDay - 1) * DayMs + 17 * hour
        val now = leapDay * DayMs + 21 * hour
        val offset: (Long) -> Int = { if (it < leapDay * DayMs) hour else 2 * hour }
        assertEquals(leapDay * DayMs + 16 * hour, correctedWorkoutDate("2024-02-29", previous, now, offset))
        assertEquals(previous, correctedWorkoutDate("2024-02-28", previous, now, offset))
        assertNull(correctedWorkoutDate("2024-03-01", previous, now, offset))
    }

    private class Store(private val legacy: String? = null) {
        var snapshot: String? = null
        var failWrite = false

        fun open() = WorkoutLog(WorkoutSnapshotStorage({ snapshot }, { value ->
            check(!failWrite)
            snapshot = value
        }, { legacy }))
    }
}
