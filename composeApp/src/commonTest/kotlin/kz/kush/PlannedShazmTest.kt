package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PlannedShazmTest {
    // 1970-01-05 was Monday. This also keeps the tests independent of the host timezone.
    private val monday = 4L
    private val tuesday = monday + 1
    private val curlId = "preacher-curl"
    private val curl = exercises.first { it.id == curlId }
    private val routine = LibraryEntry("local-1", LibraryKind.ROUTINE, "Arm day",
        templateLifts = listOf(PresetLift(curlId, 2, 8, 12)))
    private val ref = PlanRoutineRef.Saved(routine.id)
    private val week = WeeklyPlan().assign(PlanWeekday.TUE, ref)
    private val programs = TrainingPrograms()
    private val ready = CheckInAnswers(8.0, CheckInLevel.HIGH, CheckInLevel.HIGH,
        CheckInLevel.LOW, CheckInLevel.HIGH, MealStatus.READY)
    private val previous = Workout(1, monday * DayMs, listOf(LiftSet(curlId, 24.0, 10), LiftSet(curlId, 24.0, 8)),
        null, emptyMap(), plannedWorkingSets = mapOf(curlId to 2))

    private fun next(day: Long = monday, schedule: TrainingPrograms = programs,
        completed: Set<String> = emptySet(), weekly: WeeklyPlan = week, records: List<LibraryEntry> = listOf(routine),
    ) = nextPlannedWorkout(day, weekly, schedule, records, Language.EN, completed)

    private fun draft(workout: PlannedWorkout, history: List<Workout> = listOf(previous)): WorkoutDraft =
        assertNotNull(workout.draft(listOf(curl)) { latestWorkingSets(it, history).sets })

    @Test fun restDayPreviewPersistsOneExactOccurrenceWithBothTargets() {
        val upcoming = assertNotNull(next())
        assertEquals(tuesday, upcoming.date)
        assertEquals(upcoming, next(tuesday))
        assertEquals(PlannedWorkoutSource.Weekly(PlanWeekday.TUE, ref), upcoming.source)
        val base = draft(upcoming)
        val preview = assertNotNull(plannedShazmPreview(upcoming, base, listOf(previous)).progression)
        assertEquals("Arm day", preview.title)
        assertEquals(listOf(
            PlannedShazmChange(curlId, 1, 1, SetTarget(24.0, 10), SetTarget(24.0, 11)),
            PlannedShazmChange(curlId, 2, 2, SetTarget(24.0, 8), SetTarget(24.0, 9)),
        ), preview.changes)

        val legacy = "KUSH-SHAZM1|true\n$monday|${monday * DayMs}|8.0|HIGH|HIGH|LOW|HIGH|READY|"
        val initial = readShazm(legacy)
        assertNull(initial.plannedProgression)
        val saved = initial.savePlanned(preview)
        assertSame(saved, saved.savePlanned(preview))
        val restarted = readShazm(serializeShazm(saved))
        assertEquals(saved, restarted)
        assertSame(restarted, restarted.removePlanned("unrelated"))
        assertEquals(initial, restarted.removePlanned(upcoming.occurrenceKey))
        assertEquals(initial, readShazm("$legacy\nprogression|invalid"))

        val following = assertNotNull(next(tuesday + 1))
        assertEquals(tuesday + 7, following.date)
        assertNotEquals(upcoming.occurrenceKey, following.occurrenceKey)
        assertEquals(upcoming.title, following.title)
        val followingDraft = draft(following)
        assertEquals(followingDraft, applyPlannedShazmProgression(restarted.plannedProgression, following,
            followingDraft, listOf(previous), Readiness.READY))
    }

    @Test fun freshReadinessIsRequiredAndCompletingTheOccurrenceOpensNextWeek() {
        val upcoming = assertNotNull(next())
        val base = draft(upcoming)
        val preview = assertNotNull(plannedShazmPreview(upcoming, base, listOf(previous)).progression)
        val saved = ShazmState(true).record(monday, CheckIn(monday * DayMs, ready)).savePlanned(preview)
        val deferred = readShazm(serializeShazm(saved))
        fun start(state: ShazmState) = applyPlannedShazmProgression(state.plannedProgression, upcoming, base,
            listOf(previous), state.days[tuesday]?.answers?.readiness)

        assertEquals(base, start(deferred))
        assertEquals(base, start(deferred.record(tuesday, CheckIn(tuesday * DayMs, ready.copy(sleepHours = 4.5)))))
        val started = start(deferred.record(tuesday, CheckIn(tuesday * DayMs, ready)))
        assertEquals(listOf("11", "9"), started.exercises.single().rows.map { it.reps })
        assertEquals(listOf(SetTarget(24.0, 11), SetTarget(24.0, 9)), started.exercises.single().rows.map { it.shazmTarget })

        var snapshot: String? = null
        fun log() = WorkoutLog(WorkoutSnapshotStorage({ snapshot }, { snapshot = it }, { null }))
        val checked = started.exercises.single().let { it.update(it.rows.first().copy(checked = true)) }
        log().saveDraft(started.update(checked))
        val restarted = log()
        assertEquals(started.update(checked), restarted.activeDraft)
        assertEquals(upcoming.occurrenceKey, assertNotNull(restarted.finishDraft(tuesday * DayMs)).programOccurrenceKey)
        assertNull(restarted.finishDraft(tuesday * DayMs))
        val completed = log().history.mapNotNull { it.programOccurrenceKey }.toSet()
        assertEquals(tuesday + 7, next(tuesday, completed = completed)?.date)
    }

    @Test fun activeProgramSupersedesWeeklyRestDaysAndItsMovedSlotKeepsIdentity() {
        val first = ProgramSlot(0, 2)
        val later = ProgramSlot(0, 4)
        val prescription = ProgramDay("Prescribed arms", listOf(ProgramLift(curlId, 2, 8, 12, ProgramLoad.Kilograms(24.0))))
        val program = TrainingProgram(4, "Strength", listOf(ProgramWeek(mapOf(2 to prescription, 4 to prescription))),
            startsOn = monday)
        val schedule = programs.save(program).copy(activeId = program.id)
        val upcoming = assertNotNull(next(schedule = schedule))
        assertEquals(monday + 2, upcoming.date)
        assertEquals(PlannedWorkoutSource.Program(program.id, first), upcoming.source)
        assertEquals(PlannedShazmReason.PROGRAM_PRESCRIPTION, plannedShazmPreview(upcoming, draft(upcoming), listOf(previous)).reason)

        val moved = schedule.save(program.move(first, monday + 3))
        val rescheduled = assertNotNull(next(schedule = moved))
        assertEquals(monday + 3, rescheduled.date)
        assertEquals(upcoming.occurrenceKey, rescheduled.occurrenceKey)
        assertEquals(rescheduled, findPlannedWorkout(upcoming.occurrenceKey, upcoming.date, monday, week, moved,
            listOf(routine), Language.EN, emptySet()))
        val skipped = moved.save(assertNotNull(moved.active).skip(first))
        assertNull(findPlannedWorkout(upcoming.occurrenceKey, upcoming.date, monday, week, skipped,
            listOf(routine), Language.EN, emptySet()))
        assertEquals(program.occurrenceKey(later), next(schedule = skipped)?.occurrenceKey)
        assertEquals(tuesday + 7, next(schedule = skipped, completed = setOf(assertNotNull(program.occurrenceKey(later))))?.date)
    }

    @Test fun changedPlanOrHistoryInvalidatesSavedTargetsAndReplacementDoesNotInheritThem() {
        val upcoming = assertNotNull(next())
        val base = draft(upcoming)
        val preview = assertNotNull(plannedShazmPreview(upcoming, base, listOf(previous)).progression)
        val edited = upcoming.copy(lifts = listOf(routine.templateLifts.single().copy(maxReps = 13)))
        val editedDraft = draft(edited)
        assertEquals(preview.changes, plannedShazmPreview(edited, editedDraft, listOf(previous)).progression?.changes)
        assertEquals(editedDraft, applyPlannedShazmProgression(preview, edited, editedDraft, listOf(previous), Readiness.READY))
        val newHistory = listOf(previous.copy(sets = previous.sets.map { it.copy(rir = 2) }))
        assertEquals(preview.changes, plannedShazmPreview(upcoming, base, newHistory).progression?.changes)
        assertEquals(base, applyPlannedShazmProgression(preview, upcoming, base, newHistory, Readiness.READY))

        val replacement = routine.copy(id = "local-2")
        val replacementPlan = week.assign(PlanWeekday.TUE, PlanRoutineRef.Saved(replacement.id))
        val replacementWorkout = assertNotNull(next(weekly = replacementPlan, records = listOf(replacement)))
        assertNotEquals(upcoming.occurrenceKey, replacementWorkout.occurrenceKey)
        assertNull(findPlannedWorkout(upcoming.occurrenceKey, upcoming.date, monday, replacementPlan, programs,
            listOf(replacement), Language.EN, emptySet()))
        assertNull(next(weekly = week.assign(PlanWeekday.TUE, null)))

        val harmlessChange = upcoming.copy(date = upcoming.date + 1, title = "Renamed")
        assertTrue(preview.matches(plannedShazmPreview(harmlessChange, base, listOf(previous)).progression))
    }

    @Test fun incompleteHistoryIsExplainedAndDifferentWorkingWeightsStaySeparate() {
        val upcoming = assertNotNull(next())
        val base = draft(upcoming)
        val partial = previous.copy(plannedWorkingSets = mapOf(curlId to 3))
        val reason = plannedShazmPreview(upcoming, base, listOf(partial))
        assertEquals(PlannedShazmReason.NO_HISTORY, reason.reason)
        assertNull(reason.progression)

        val history = listOf(previous.copy(sets = listOf(LiftSet(curlId, 10.0, 5, SetType.WARMUP),
            LiftSet(curlId, 24.0, 10), LiftSet(curlId, 20.0, 8), LiftSet(curlId, 15.0, 6, SetType.DROP))))
        val varied = draft(upcoming, history)
        val all = assertNotNull(plannedShazmPreview(upcoming, varied, history).progression)
        assertEquals(listOf(SetTarget(24.0, 11), SetTarget(20.0, 9)), all.changes.map { it.after })
        val mixed = varied.exercises.single().let { movement -> movement.copy(rows = listOf(
            DraftSet(3, "10", "5", type = SetType.WARMUP), movement.rows[0].copy(checked = true),
            movement.rows[1], DraftSet(4, "15", "6", type = SetType.DROP)), nextKey = 5) }
        val preview = assertNotNull(plannedShazmPreview(upcoming, varied.update(mixed), history).progression)
        assertEquals(listOf(all.changes[1]), preview.changes)
        assertFalse(all.matches(preview))
    }
}
