package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TemplateRowsTest {
    private val bench = exercises.first { it.id == "bench" }
    private val past = listOf(LiftSet("bench", 72.5, 8), LiftSet("bench", 80.0, 5), LiftSet("bench", 90.0, 3))

    @Test fun oldWeightedAndUnplannedTemplatesKeepTheirDefaults() {
        val old = "local-1|ROUTINE|Chest|bench|FULL_BODY|BODYWEIGHT|bench,3,6,10,20"
        val entry = readLibrary(old).single()
        val plan = entry.routinePlan().single()
        assertEquals(20.0, plan.startingWeightKg)
        assertTrue(plan.setWeightsKg.isEmpty())
        assertTrue(plan.setReps.isEmpty())
        val draft = draftExercise(bench, past, plan)
        assertEquals(listOf("20", "20", "20"), draft.rows.map { it.weight })
        assertEquals(listOf("6", "6", "6"), draft.rows.map { it.reps })
        assertEquals(past, draft.previous)
        val noPlan = readLibrary("local-2|ROUTINE|Legacy|bench|FULL_BODY|BODYWEIGHT").single()
        val legacy = draftExercise(bench, past, noPlan.routinePlan().single())
        assertEquals(listOf("72.5", "80", "90"), legacy.rows.map { it.weight })
        assertEquals(listOf("8", "5", "3"), legacy.rows.map { it.reps })
    }

    @Test fun exactRowValuesAndExplicitZeroPersistWithIndependentFallbacks() {
        val planned = PresetLift("bench", 3, 6, 10, 20.0, listOf(25.5, null, 0.0), listOf(12, null, null))
        val entry = LibraryEntry("local-1", LibraryKind.ROUTINE, "Mixed", listOf("bench"), templateLifts = listOf(planned))
        val reloaded = readLibrary(serializeLibrary(listOf(entry))).single()
        assertEquals(entry, reloaded)
        val draft = draftExercise(bench, past, reloaded.routinePlan().single())
        assertEquals(listOf("25.5" to "12", "20" to "6", "0" to "6"), draft.rows.map { it.weight to it.reps })
        assertEquals(past, draft.previous)
        val noDefault = draftExercise(bench, past, planned.copy(startingWeightKg = null, setReps = listOf(null, 11)))
        assertEquals(listOf("25.5" to "6", "80" to "11", "0" to "6"), noDefault.rows.map { it.weight to it.reps })
    }

    @Test fun deletingAndReorderingRowsKeepsWeightAndRepsPairedByVisibleOrder() {
        val original = listOf(20.0 to 12, 40.0 to 8, 55.0 to 5)
        val edited = listOf(original[2], original[0])
        val lift = PresetLift("bench", edited.size, 6, 10, setWeightsKg = edited.map { it.first }, setReps = edited.map { it.second })
        val entry = LibraryEntry("local-1", LibraryKind.ROUTINE, "Updated", listOf("bench"), templateLifts = listOf(lift))
        val program = LibraryEntry("local-2", LibraryKind.PROGRAM, "Week", listOf("local-1"))
        val loaded = readLibrary(serializeLibrary(listOf(entry, program)))
        val draft = draftExercise(bench, past, loaded.first().routinePlan().single())
        assertEquals(2, draft.rows.size)
        assertEquals(listOf("55" to "5", "20" to "12"), draft.rows.map { it.weight to it.reps })
        assertEquals(program, loaded[1])
    }

    @Test fun invalidOptionalRowsAreNotAppliedAndNeverEraseValidBaseTemplate() {
        assertFalse(validTemplateLift(PresetLift("bench", 1, 6, 10, setWeightsKg = listOf(0.0, 20.0))))
        assertFalse(validTemplateLift(PresetLift("bench", 1, 6, 10, setReps = listOf(0))))
        assertFalse(validTemplateLift(PresetLift("bench", 1, 6, 10, setWeightsKg = listOf(Double.NaN))))
        val loaded = readLibrary("local-1|ROUTINE|Chest|bench|FULL_BODY|BODYWEIGHT|bench,3,6,10,20,1:bad,12:-")
            .single().routinePlan().single()
        assertEquals(20.0, loaded.startingWeightKg)
        assertTrue(loaded.setWeightsKg.isEmpty())
        assertEquals(listOf(12, null), loaded.setReps)
    }
}
