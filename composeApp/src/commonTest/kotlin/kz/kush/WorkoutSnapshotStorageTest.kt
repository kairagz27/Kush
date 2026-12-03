package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WorkoutSnapshotStorageTest {
    @Test fun legacyHistoryAndNewDraftArePublishedTogetherAndRetryIsSafe() {
        val oldRecord = "KUSH1\n1|100|squat,50.0,8"
        var snapshot: String? = null
        var failWrite = false
        var writes = 0
        fun app() = WorkoutLog(WorkoutSnapshotStorage({ snapshot }, {
            check(!failWrite)
            snapshot = it
            writes++
        }, { oldRecord }))

        val exercise = exercises.first { it.id == "squat" }
        val movement = DraftExercise(exercise, listOf(DraftSet(1, "60", "8", true)), note = "Өте жақсы\n🏋")
        val draft = WorkoutDraft("Всё тело A 🏋", listOf(movement))
        app().saveDraft(draft)

        val restarted = app()
        assertEquals(draft, restarted.activeDraft)
        assertEquals(listOf(1L), restarted.history.map { it.id })
        failWrite = true
        assertFailsWith<IllegalStateException> { restarted.finishDraft(200) }
        assertEquals(draft, app().activeDraft)
        assertEquals(listOf(1L), app().history.map { it.id })

        failWrite = false
        val completed = assertNotNull(restarted.finishDraft(200))
        assertNull(restarted.finishDraft(200))
        assertNull(app().activeDraft)
        assertEquals(listOf(2L, 1L), app().history.map { it.id })
        assertEquals(draft.title, completed.title)
        assertEquals(2, writes)
    }

    @Test fun restClockUsesElapsedWallTimeAcrossBackgrounding() {
        val deadline = 90_000L
        assertEquals(60L, remainingRestSeconds(deadline, 30_000L))
        assertEquals(1L, remainingRestSeconds(deadline, 89_900L))
        assertEquals(0L, remainingRestSeconds(deadline, 120_000L))
    }
}
