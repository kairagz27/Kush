package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutToolsTest {
    private val bench = exercises.first { it.id == "bench" }
    private val squat = exercises.first { it.id == "squat" }

    @Test fun oldDraftAndHistoryOpenWithWorkingSetsAndEmptyMetadata() {
        val oldDraft = "KUSH-D1\n-\nbench|0042|0042|0042|CHEST|BARBELL|-||30|8,12|2|44.0,8|1,00350030,0038,true"
        val restored = assertNotNull(readWorkoutDraft(oldDraft))
        val movement = restored.exercises.single()
        assertEquals(DraftSet(1, "50", "8", checked = true), movement.rows.single())
        assertEquals(LiftSet("bench", 44.0, 8), movement.previous.single())
        assertNull(movement.supersetGroup)
        assertNull(restored.programOccurrenceKey)
        for (history in listOf("KUSH1\n1|10|bench,44.0,8", "KUSH2\n1|10|bench,44.0,8||")) {
            assertEquals(LiftSet("bench", 44.0, 8), WorkoutLog(Memory(history)).history.single().sets.single())
        }
    }

    @Test fun typedSetsAndOccurrenceSurviveRestartAndOnlyWorkingSetsSetRecords() {
        val store = Memory("KUSH2\n1|10|bench,52.5,8||")
        val log = WorkoutLog(store)
        val prior = LiftSet("bench", 52.5, 8, rir = 4)
        val sets = listOf(
            DraftSet(1, "110", "10", true, SetType.WARMUP, 4),
            DraftSet(2, "65", "8", true, SetType.WORKING, 0),
            DraftSet(3, "90", "3", true, SetType.DROP),
        )
        val movement = DraftExercise(bench, sets, listOf(prior), supersetGroup = 2, hasProgramPrescription = true)
        val expected = WorkoutDraft("Week 2", listOf(movement), programOccurrenceKey = "a:2/3|б")
        log.saveDraft(expected)
        assertTrue(store.draft.orEmpty().startsWith("KUSH-D2\n"))
        val restarted = WorkoutLog(store)
        assertEquals(expected, restarted.activeDraft)
        val finished = assertNotNull(restarted.finishDraft(20L))
        assertNull(restarted.finishDraft(21L))
        assertEquals(expected.programOccurrenceKey, finished.programOccurrenceKey)
        assertTrue(store.load().orEmpty().startsWith("KUSH4\n"))
        val reopened = WorkoutLog(store)
        assertNull(reopened.activeDraft)
        assertEquals(listOf(2L, 1L), reopened.history.map { it.id })
        assertEquals(finished, reopened.history.first())
        assertEquals(mapOf(bench.id to 1), finished.plannedWorkingSets)
        assertEquals(listOf(SetType.WARMUP, SetType.WORKING, SetType.DROP), finished.sets.map { it.type })
        assertEquals(listOf(4, 0, null), finished.sets.map { it.rir })
        assertEquals(listOf(0.0, 520.0, 270.0), finished.sets.map { it.trainingVolumeKg })
        assertEquals(listOf(1210.0), volumeSeries(reopened.history, 20, 1))
        assertEquals(65.0, reopened.bestSet("bench")?.weightKg)
        assertEquals(listOf(LiftSet("bench", 65.0, 8, rir = 0)), reopened.lastSets("bench"))
        assertEquals("110 × 10 · Warm-up · RIR: 4", finished.sets.first().historyLabel(Language.EN))
        reopened.finish(listOf(LiftSet("bench", 150.0, 5, SetType.WARMUP)), 30)
        assertEquals(listOf(LiftSet("bench", 65.0, 8, rir = 0)), reopened.lastSets("bench"))
    }

    @Test fun supersetRoundClosesOnLastCheckedWorkingRowAndCanUseDifferentCounts() {
        val first = DraftExercise(bench, listOf(
            DraftSet(1, "30", "8", true, SetType.WARMUP),
            DraftSet(2, "55", "8", true),
            DraftSet(3, "55", "8", true),
        )).assignSuperset(1)
        val second = DraftExercise(squat, listOf(DraftSet(1, "70", "8")), restSeconds = 90).assignSuperset(1)
        val running = WorkoutDraft(exercises = listOf(first, second))
        assertEquals(0, running.restAfterSet(bench.id, 1))
        assertEquals(0, running.restAfterSet(bench.id, 2))
        val completed = running.update(second.update(second.rows.single().copy(checked = true)))
        assertEquals(90, completed.restAfterSet(squat.id, 1))
        assertEquals(90, completed.restAfterSet(bench.id, 2))
        assertEquals(defaultSupersetRestSeconds, completed.restAfterSet(bench.id, 3))
        assertTrue(completed.setSharesRestRound(bench.id, 2, ActiveRest(squat.id, 1, 50)))
        assertEquals(0, completed.update(completed.exercises.last().copy(restSeconds = 0)).restAfterSet(bench.id, 2))
    }

    @Test fun supersetsRoundTripInTemplateAndAreReadyWhenStartedFromPlan() {
        val routine = LibraryEntry("local-1", LibraryKind.ROUTINE, "Supersets", templateLifts = listOf(
            PresetLift(bench.id, 2, 8, 10, 50.0, setReps = listOf(8), supersetGroup = 3),
            PresetLift(squat.id, 2, 8, 10, supersetGroup = 3),
        ))
        val reloaded = readLibrary(serializeLibrary(listOf(routine))).single()
        assertEquals(routine.templateLifts, reloaded.routinePlan())
        val plan = WeeklyPlan().assign(PlanWeekday.FRI, PlanRoutineRef.Saved(routine.id))
        val scheduled = assertNotNull(plan[PlanWeekday.FRI]?.resolve(listOf(reloaded), Language.EN))
        val draft = assertNotNull(scheduledWorkoutDraft(scheduled.lifts, scheduled.title, exercises) { emptyList() })
        assertEquals(listOf(3, 3), draft.exercises.map { it.supersetGroup })
        assertEquals(listOf(defaultSupersetRestSeconds, defaultSupersetRestSeconds), draft.exercises.map { it.restSeconds })
    }

    @Test fun platePlannerUsesAvailablePairsAndFindsExactNonGreedyAndNearbyWeights() {
        val stock = listOf(PlateStock(8.0, 1), PlateStock(6.0, 2), PlateStock(3.0, 1))
        val exact = assertNotNull(assertNotNull(calculatePlateLoads(20.0, 44.0, stock)).exact)
        assertEquals(BarbellLoad(44.0, listOf(PlateStock(6.0, 2))), exact)
        val approximate = assertNotNull(calculatePlateLoads(20.0, 45.0, stock))
        assertNull(approximate.exact)
        assertEquals(44.0, approximate.below?.totalKg)
        assertEquals(48.0, approximate.above?.totalKg)
        val fractional = assertNotNull(calculatePlateLoads(15.0, 17.5, listOf(PlateStock(1.25, 1))))
        assertEquals(BarbellLoad(17.5, listOf(PlateStock(1.25, 1))), fractional.exact)
        assertEquals(20.0, calculatePlateLoads(20.0, 100.0, emptyList())?.below?.totalKg)
        assertEquals(20.0, calculatePlateLoads(20.0, 10.0, stock)?.above?.totalKg)
        assertNull(calculatePlateLoads(-20.0, 10.0, stock))
    }

    private class Memory(private var history: String? = null) : ActiveWorkoutStorage {
        var draft: String? = null
            private set
        override fun load() = history
        override fun save(value: String) { history = value }
        override fun loadDraft() = draft
        override fun saveDraft(value: String?) { draft = value }
        override fun saveCompletedDraft(history: String) { this.history = history; draft = null }
    }
}
