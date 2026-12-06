package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TrainingBackupTest {
    private val customExercise = LibraryEntry("local-1", LibraryKind.EXERCISE, "Тяга 🏋")
    private val customTemplate = LibraryEntry("local-2", LibraryKind.ROUTINE, "Жаттығу", listOf(customExercise.id),
        templateLifts = listOf(PresetLift(customExercise.id, 3, 6, 10, 60.5)))
    private val draft = WorkoutDraft("Черновик", listOf(DraftExercise(assertNotNull(customExercise.exercise()),
        listOf(DraftSet(1, "60,5", "8", true)), note = "Ескерту\nNote")))
    private val plannedLift = ProgramLift(customExercise.id, 3, 6, 10, ProgramLoad.Kilograms(60.5))
    private val week = ProgramWeek(mapOf(0 to ProgramDay("Зал", listOf(plannedLift))))
    private val program = TrainingProgram(1, "Пилот", listOf(week), startsOn = 0)
    private val source = TrainingData(
        history = "KUSH1\n1|100|local-1,60.5,6",
        draft = serializeWorkoutDraft(draft),
        library = serializeLibrary(listOf(customExercise, customTemplate)),
        weeklyPlan = serializeWeeklyPlan(WeeklyPlan(mapOf(PlanWeekday.MON to PlanRoutineRef.Saved(customTemplate.id)))),
        programs = serializeTrainingPrograms(TrainingPrograms(listOf(program), 1)),
        challenges = serializeCustomChallenges(listOf(CustomChallenge(1, "Челлендж", 2, 7, 0))),
    )

    @Test fun copiesKeepLegacyHistoryAndEveryPortableSectionWithStableIdentifiers() {
        val encoded = makeTrainingBackup(1000, source)
        val imported = readTrainingBackup(encoded.encodeToByteArray().decodeToString(throwOnInvalidSequence = true))
        assertEquals(1000L, imported.createdAt)
        assertEquals(TrainingBackupCounts(1, 1, 1, 1, 1, 1, 1), imported.counts)
        assertEquals(source, imported.data)
        assertEquals(customExercise.id, imported.data.readHistory().single().sets.single().exerciseId)
        val active = assertNotNull(readWorkoutDraft(imported.data.draft))
        assertEquals("60,5", active.exercises.single().rows.single().weight)
        assertEquals(60.5, active.completedSets.single().weightKg)
        assertEquals(draft, active)
        assertEquals(encoded, makeTrainingBackup(1000, imported.data))
    }

    @Test fun anInterruptedRestoreLeavesOldHistoryPlanAndDraftAndRetryIsIdempotent() {
        val initial = source.copy(history = "KUSH1\n9|100|squat,45.0,8", weeklyPlan = "MON|preset:full-body/a")
        var disk: String? = null
        var failing = false
        var writes = 0
        fun storage() = TrainingDataStorage({ disk }, { next -> check(!failing); disk = next; writes++ }, { initial })
        val current = storage()
        val log = WorkoutLog(current)
        current.saveChallenges("")
        val exported = readTrainingBackup(makeTrainingBackup(1000, source))
        failing = true
        assertFailsWith<IllegalStateException> { current.restore(exported) }
        assertEquals("MON|preset:full-body/a", storage().current.weeklyPlan)
        assertEquals(listOf(9L), WorkoutLog(storage()).history.map { it.id })
        assertEquals(draft, WorkoutLog(storage()).activeDraft)

        failing = false
        current.restore(exported)
        log.reloadFromStorage()
        current.restore(exported)
        assertEquals(2, writes)
        assertEquals(source, storage().current)
        assertEquals(listOf(1L), log.history.map { it.id })
        assertEquals(draft, log.activeDraft)
    }

    @Test fun corruptUnknownAndPartialFilesAreRejectedInFull() {
        val file = makeTrainingBackup(1000, source)
        assertFailsWith<UnsupportedTrainingBackup> { readTrainingBackup(file.replaceFirst("KUSH-BACKUP|2|", "KUSH-BACKUP|9|")) }
        assertFailsWith<IllegalArgumentException> { readTrainingBackup(file.dropLast(1)) }
        assertFailsWith<IllegalArgumentException> { readTrainingBackup(file.replaceFirst("MON|saved:local-2", "MON|saved:local-9")) }
        assertFailsWith<IllegalArgumentException> { readTrainingBackup(file.replaceFirst("KUSH-TP1", "KUSH-TP2")) }
        assertFailsWith<IllegalArgumentException> { readTrainingBackup(file.replaceFirst("KUSH-D1", "KUSH-D9")) }
        assertTrue(readTrainingBackup(file).data.readHistory().isNotEmpty())
    }
}
