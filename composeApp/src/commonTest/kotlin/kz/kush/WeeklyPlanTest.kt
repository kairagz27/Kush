package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeeklyPlanTest {
    private fun preset(family: String, day: String) = PlanRoutineRef.Preset(PresetTitleRef(family, day))

    @Test fun weekStartsEmptyAndEveryDayCanHoldAnyRoutine() {
        val chest = preset("classic-split", "chest-triceps")
        val back = preset("classic-split", "back-biceps")
        val legs = preset("ppl", "legs")
        val empty = readWeeklyPlan("", emptyList())
        assertEquals(7, PlanWeekday.entries.size)
        assertTrue(PlanWeekday.entries.all { empty[it] == null })
        val plan = empty.assign(PlanWeekday.MON, chest).assign(PlanWeekday.WED, back).assign(PlanWeekday.FRI, legs)
        assertEquals(4, PlanWeekday.entries.count { plan[it] == null })
        val changed = plan.assign(PlanWeekday.MON, legs).assign(PlanWeekday.FRI, null)
        assertEquals(back, changed[PlanWeekday.WED])
        assertEquals(legs, changed[PlanWeekday.MON])
        assertNull(changed[PlanWeekday.FRI])
        val sameEveryDay = PlanWeekday.entries.fold(WeeklyPlan()) { week, day -> week.assign(day, chest) }
        assertEquals(sameEveryDay, readWeeklyPlan(serializeWeeklyPlan(sameEveryDay), emptyList()))
    }

    @Test fun anyPresetIncludingAlternativesResolvesInEachLanguageAndRoundTrips() {
        for (group in presetPrograms) for (workout in templateDays(group)) {
            val ref = preset(group.id, workout.id)
            val plan = WeeklyPlan().assign(PlanWeekday.TUE, ref)
            assertEquals(plan, readWeeklyPlan(serializeWeeklyPlan(plan), emptyList()))
            for (lang in Language.entries) {
                assertEquals(ScheduledRoutine(workout.title.text(lang), workout.lifts), ref.resolve(emptyList(), lang))
            }
        }
        assertNotEquals(preset("classic-split", "legs").resolve(emptyList(), Language.RU)?.lifts,
            preset("ppl", "legs").resolve(emptyList(), Language.RU)?.lifts)
    }

    @Test fun reloadReadsLatestLibraryRowsAndPersonalLabelsWithoutChangingLegacyData() {
        val oldFormat = "local-1|ROUTINE|Свой сплит|bench,squat|FULL_BODY|BODYWEIGHT"
        val old = readLibrary(oldFormat).single()
        val ref = PlanRoutineRef.Saved(old.id)
        val week = WeeklyPlan().assign(PlanWeekday.SAT, ref).assign(PlanWeekday.SUN, ref)
        val persisted = serializeWeeklyPlan(week)
        assertEquals(oldFormat, serializeLibrary(listOf(old)))
        assertEquals(listOf("bench", "squat"), ref.resolve(listOf(old), Language.EN)?.lifts?.map { it.exerciseId })
        val lift = PresetLift("squat", 2, 8, 12, setWeightsKg = listOf(0.0, 60.0), setReps = listOf(12, 8))
        val updated = old.copy(label = "Спина, бицепс и ноги", items = listOf("squat", "bench"),
            templateLifts = listOf(lift, templateDefaults("bench")), personalTemplateTitle = true)
        val savedLibrary = serializeLibrary(listOf(updated))
        val records = readLibrary(savedLibrary)
        val loaded = readWeeklyPlan(persisted, records)
        assertEquals(week, loaded)
        assertEquals(savedLibrary, serializeLibrary(records))
        for (lang in Language.entries) {
            assertEquals(ScheduledRoutine(updated.label, updated.templateLifts), loaded[PlanWeekday.SAT]?.resolve(records, lang))
        }
    }

    @Test fun deletingARoutineClearsAllItsSlotsButNotPresetsOrSameNamedRoutines() {
        val a = PlanRoutineRef.Saved("local-1")
        val b = PlanRoutineRef.Saved("local-2")
        val entries = listOf(a.id, b.id).map { LibraryEntry(it, LibraryKind.ROUTINE, "Legs", listOf("squat")) }
        val ready = preset("ppl", "legs")
        val week = WeeklyPlan().assign(PlanWeekday.MON, a).assign(PlanWeekday.TUE, ready)
            .assign(PlanWeekday.WED, b).assign(PlanWeekday.FRI, a)
        val clean = week.withoutTemplate(a.id)
        assertEquals(mapOf(PlanWeekday.TUE to ready, PlanWeekday.WED to b), clean.assignments)
        // Dry recovery if the library saved but the planner key was stale.
        assertEquals(clean, readWeeklyPlan(serializeWeeklyPlan(week), entries.filterNot { it.id == a.id }))
        // Cleared IDs cannot reattach if a later routine reuses a deleted ID.
        assertEquals(clean, readWeeklyPlan(serializeWeeklyPlan(clean), entries))
    }

    @Test fun invalidReferencesDoNotEraseOtherWeekdaysOrBecomeAnUnrelatedRoutine() {
        val nonRoutine = LibraryEntry("local-1", LibraryKind.PROGRAM, "Not a routine")
        val raw = """
            SUN|preset:ppl/legs
            WED|saved:local-1
            MON|preset:unknown/legs
            FRI|saved:local-999
            SAT|saved:local-1|extra
            MONDAY|preset:ppl/legs
            SUN|unrecognized:what
        """.trimIndent()
        assertEquals(mapOf(PlanWeekday.SUN to preset("ppl", "legs")), readWeeklyPlan(raw, listOf(nonRoutine)).assignments)
    }

    @Test fun todayUsesTheDeviceTimeZoneAndRepeatsAtLocalMidnight() {
        val hour = 3_600_000L
        val sundayUtc = 3L * DayMs // 1970-01-04
        assertEquals(PlanWeekday.SUN, localPlanDay(sundayUtc + 19L * hour - 1L, (5L * hour).toInt()))
        assertEquals(PlanWeekday.MON, localPlanDay(sundayUtc + 19L * hour, (5L * hour).toInt()))
        assertEquals(PlanWeekday.SUN, localPlanDay(4L * DayMs, (-7L * hour).toInt()))
        assertEquals(PlanWeekday.MON, localPlanDay(sundayUtc + 7L * DayMs + 19L * hour, (5L * hour).toInt()))
        assertEquals(PlanWeekday.THU, localPlanDay(0L, 0))
        assertEquals(PlanWeekday.WED, localPlanDay(0L, -1))
    }
}
