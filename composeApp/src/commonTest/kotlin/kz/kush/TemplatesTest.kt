package kz.kush

import kotlin.test.*

class TemplatesTest {
    @Test fun oldEntriesAndProgramMembershipLoadUnchanged() {
        val blob = "local-1|ROUTINE|Old routine|bench,squat|FULL_BODY|BODYWEIGHT\nlocal-2|PROGRAM|Old program|local-1|FULL_BODY|BODYWEIGHT"
        val records = readLibrary(blob)
        assertEquals(listOf("local-1", "local-2"), records.map { it.id })
        assertEquals(listOf(PresetLift("bench", 0, 0, 0), PresetLift("squat", 0, 0, 0)), records[0].routinePlan())
        assertEquals(listOf("local-1"), records[1].items)
        assertEquals(blob, serializeLibrary(records))
    }

    @Test fun configuredTemplateKeepsOrderAndTargetsThroughSaveAndLaunch() {
        val lifts = listOf(PresetLift("squat", 2, 5, 7), PresetLift("bench", 4, 8, 12))
        val template = LibraryEntry("local-3", LibraryKind.ROUTINE, "My template",
            lifts.map { it.exerciseId }, templateLifts = lifts)
        val ready = readLibrary(serializeLibrary(listOf(template))).single()
        assertEquals(template, ready)
        val rows = ready.routinePlan().map { load ->
            draftExercise(exercises.first { it.id == load.exerciseId }, emptyList(), load)
        }
        assertEquals(listOf("squat", "bench"), rows.map { it.exercise.id })
        assertEquals(listOf(2, 4), rows.map { it.rows.size })
        assertEquals(listOf(5..7, 8..12), rows.map { it.targetReps })
        assertEquals(listOf("5", "8"), rows.map { it.rows.first().reps })
    }

    @Test fun classicChestAlternativesHaveDifferentArmMovementsAndFourFamiliesRemain() {
        assertEquals(4, presetPrograms.size)
        assertEquals(16, presetPrograms.sumOf { templateDays(it).size })
        val ids = exercises.map { it.id }.toSet()
        val classic = presetPrograms.first { it.id == "classic-split" }
        val chestTri = templateDays(classic).first { it.id == "chest-triceps" }
        val chestBi = templateDays(classic).first { it.id == "chest-biceps" }
        assertEquals(chestBi.lifts.take(3), chestTri.lifts.take(3))
        assertEquals(setOf("db-curl", "hammer-curl"), chestBi.lifts.drop(3).map { it.exerciseId }.toSet())
        assertEquals(setOf("rope-pushdown", "db-overhead-extension"), chestTri.lifts.drop(3).map { it.exerciseId }.toSet())
        assertTrue(presetPrograms.flatMap(::templateDays).flatMap { it.lifts }.all { validTemplateLift(it) && it.exerciseId in ids })
        assertFalse(validTemplateLift(PresetLift("bench", 0, 8, 12)))
        assertFalse(validTemplateLift(PresetLift("bench", 3, 12, 8)))
    }
    @Test fun optionalPlannedWeightsPersistAndOverrideExactPriorWorkWithoutReplacingPreviousColumn() {
        val legacy = "local-8|ROUTINE|Legacy|bench|FULL_BODY|BODYWEIGHT|bench,3,6,10"
        val unchanged = readLibrary(legacy).single()
        assertNull(unchanged.routinePlan().single().startingWeightKg)
        assertEquals(legacy, serializeLibrary(listOf(unchanged)))
        val lifts = listOf(
            PresetLift("bench", 2, 6, 10, parseTemplateWeight("82,5")),
            PresetLift("squat", 3, 5, 8, startingWeightKg = 0.0),
        )
        val edited = unchanged.copy(items = lifts.map { it.exerciseId }, templateLifts = lifts)
        val saved = readLibrary(serializeLibrary(listOf(edited))).single()
        assertEquals(edited, saved)

        val previous = listOf(LiftSet("bench", 50.0, 6), LiftSet("bench", 70.0, 3))
        val e = exercises.first { it.id == "bench" }
        val fromPlan = draftExercise(e, previous, saved.routinePlan().first())
        assertEquals(listOf("82.5", "82.5"), fromPlan.rows.map { it.weight })
        assertEquals(previous, fromPlan.previous)
        assertEquals(6..10, fromPlan.targetReps)
        val inherited = draftExercise(e, previous, unchanged.routinePlan().single())
        assertEquals(listOf("50", "70", ""), inherited.rows.map { it.weight })
        val bodyPlan = draftExercise(exercises.first { it.id == "squat" },
            listOf(LiftSet("squat", 35.0, 5)), saved.routinePlan()[1])
        assertEquals(List(3) { "0" }, bodyPlan.rows.map { it.weight })
        assertNull(parseTemplateWeight(""))
        assertNull(parseTemplateWeight("-1"))
        assertNull(parseTemplateWeight("2001"))
        assertNull(parseTemplateWeight("NaN"))
        assertEquals(0.0, parseTemplateWeight("0"))
    }
}
