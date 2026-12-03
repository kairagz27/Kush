package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingProgramTest {
    private val first = ProgramSlot(0, 0)
    private val second = ProgramSlot(1, 0)
    private val workout = ProgramDay("Strength", listOf(ProgramLift("bench", 3, 8, 12, ProgramLoad.Kilograms(62.5))))

    @Test fun startUsesLocalCalendarDayAndWeekChangesAfterSevenDates() {
        val hour = 3_600_000L
        val start = localTrainingDay(2 * DayMs - hour, (5 * hour).toInt())
        val state = TrainingPrograms().start(twoWeeks(), start)
        val program = assertNotNull(state.active)
        assertEquals(2L, start)
        assertEquals(start, program.originalDate(first))
        assertNull(program.currentWeek(start - 1))
        assertEquals(0, program.currentWeek(start + 6))
        assertEquals(1, program.currentWeek(start + 7))
        assertEquals(1, program.currentWeek(start + 13))
        assertNull(program.currentWeek(start + 14))

        val boundary = (start + 7) * DayMs - hour
        assertEquals(1, program.currentWeek(localTrainingDay(boundary, (5 * hour).toInt())))
        assertEquals(0, program.currentWeek(localTrainingDay(boundary, (-5 * hour).toInt())))
        assertEquals(start, state.stop().start(program, start + 10).active?.startsOn)
        assertEquals("1969-12-31", trainingDateIso(-1))
        assertEquals("1970-01-01", trainingDateIso(0))
        assertEquals("2024-02-29", trainingDateIso(19_782))
    }

    @Test fun movingAndSkippingChangeOnlyTheSelectedOccurrence() {
        val program = twoWeeks().copy(startsOn = 100)
        val firstKey = assertNotNull(program.occurrenceKey(first))
        assertFalse(program.canMove(first, 107))
        assertFalse(program.canMove(first, 99))
        assertFalse(program.canMove(first, 114))
        val moved = program.move(first, 108)
        assertTrue(moved.workoutsOn(100).isEmpty())
        assertEquals(firstKey, moved.workoutsOn(108).single().occurrenceKey)
        assertEquals(second, moved.workoutsOn(107).single().slot)
        assertFalse(moved.canAddDay(ProgramSlot(1, 1)))
        assertEquals(moved, moved.editDay(ProgramSlot(1, 1), workout))

        val skipped = moved.skip(first)
        assertNull(skipped.scheduledDate(first))
        assertTrue(skipped.workoutsOn(108).isEmpty())
        assertEquals(firstKey, skipped.move(first, 100).workoutsOn(100).single().occurrenceKey)
        assertEquals(moved[first], skipped[first])
    }

    @Test fun completedOccurrenceCannotLaunchOrMoveAgainAfterEditingThePlan() {
        val program = twoWeeks().copy(startsOn = 100)
        val finishedPrescription = program.workoutsOn(100).single()
        val storage = object : WorkoutStorage {
            private var persisted: String? = null
            override fun load() = persisted
            override fun save(value: String) { persisted = value }
        }
        val log = WorkoutLog(storage)
        val seeded = assertNotNull(scheduledWorkoutDraft(finishedPrescription.lifts, finishedPrescription.title, exercises, log::lastSets))
        val movement = seeded.exercises.single()
        log.saveDraft(seeded.update(movement.update(movement.rows.first().copy(checked = true)))
            .copy(programOccurrenceKey = finishedPrescription.occurrenceKey))
        val finished = assertNotNull(log.finishDraft(200L))
        val completed = WorkoutLog(storage).history.mapNotNull { it.programOccurrenceKey }.toSet()
        assertEquals(setOf(finishedPrescription.occurrenceKey), completed)
        assertTrue(program.workoutsOn(100, completed).isEmpty())
        assertEquals(program, program.move(first, 102, completed))
        assertEquals(program, program.skip(first, completed))
        val updated = program.editDay(first, workout.copy(title = "Renamed", lifts = listOf(
            ProgramLift("bench", 2, 10, 10, ProgramLoad.Kilograms(20.0)))))
        assertTrue(updated.workoutsOn(100, completed).isEmpty())
        assertEquals("Strength", finished.title)
        assertEquals(62.5, finished.sets.single().weightKg)
        assertEquals(finished, WorkoutLog(storage).history.single())
        assertEquals(20.0, updated.workout(first)?.lifts?.single()?.startingWeightKg)
    }

    @Test fun percentageUsesExplicitMaximumAndRetainsProgramRepTarget() {
        val lift = ProgramLift("bench", 3, 8, 12, ProgramLoad.Percent(67.5))
        assertNull(lift.prescribe(emptyMap()))
        assertNull(lift.prescribe(mapOf("bench" to 0.0)))
        val resolved = assertNotNull(lift.prescribe(mapOf("bench" to 117.5)))
        assertEquals(79.31, resolved.startingWeightKg)
        assertEquals(3, resolved.sets)
        assertEquals(8, resolved.minReps)
        assertEquals(12, resolved.maxReps)
        assertNull(lift.copy(load = ProgramLoad.Percent(120.0)).prescribe(mapOf("bench" to 100.0)))
        assertEquals(PresetLift("bench", 3, 8, 12, startingWeightKg = 0.0), lift.copy(load = ProgramLoad.Kilograms(0.0)).prescribe(emptyMap()))
    }

    @Test fun copiedWeekIsIndependentAndExampleEndsWithADeload() {
        val start = exampleTrainingProgram(7, Language.EN)
        assertEquals(6, start.weeks.size)
        val task = ProgramSlot(5, 0)
        assertTrue(start.weeks[5].deload)
        val usual = assertNotNull(start[ProgramSlot(4, 0)]?.prescribe(emptyMap())).first()
        val deload = assertNotNull(start[task]?.prescribe(emptyMap())).first()
        assertTrue(deload.sets < usual.sets)
        assertTrue(assertNotNull(deload.startingWeightKg) < assertNotNull(usual.startingWeightKg))
        val copied = start.appendWeek(5)
        assertEquals(start.weeks[5], copied.weeks[6])
        val edited = copied.editDay(ProgramSlot(6, 0), workout)
        assertEquals(copied[task], edited[task])
        assertEquals(workout, edited[ProgramSlot(6, 0)])
    }

    @Test fun programCodecRetainsBothLoadModesSeparateFromTheWeeklyPlan() {
        val plan = WeeklyPlan().assign(PlanWeekday.WED, PlanRoutineRef.Preset(PresetTitleRef("ppl", "legs")))
        val repeatWeek = serializeWeeklyPlan(plan)
        val percent = ProgramDay("Тренировка · | %\nҚазақша 🏋", listOf(ProgramLift("bench", 4, 5, 6, ProgramLoad.Percent(70.0))))
        val program = twoWeeks().editDay(second, percent, mapOf("bench" to 108.5)).copy(name = "Program | % 🏋", startsOn = 100)
            .skip(first).move(second, 109)
        val other = TrainingProgram(2, "Blank program")
        val state = TrainingPrograms(listOf(program, other), program.id)
        val encoded = serializeTrainingPrograms(state)
        assertEquals(state, readTrainingPrograms(encoded))
        assertEquals(state, readTrainingPrograms("$encoded\nP|corrupt"))
        assertEquals(plan, readWeeklyPlan(repeatWeek, emptyList()))
        assertEquals(TrainingPrograms(), readTrainingPrograms(repeatWeek))
        assertEquals(75.95, readTrainingPrograms(encoded).active?.workoutsOn(109)?.single()?.lifts?.single()?.startingWeightKg)
    }

    private fun twoWeeks() = TrainingProgram(1, "Two weeks", listOf(ProgramWeek(mapOf(0 to workout)), ProgramWeek(mapOf(0 to workout))))
}
