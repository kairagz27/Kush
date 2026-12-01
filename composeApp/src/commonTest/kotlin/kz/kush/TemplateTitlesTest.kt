package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TemplateTitlesTest {
    private val reference = PresetTitleRef("classic-split", "chest-triceps")
    private val classic = presetPrograms.first { it.id == reference.familyId }
    private val day = templateDays(classic).first { it.id == reference.dayId }
    private fun record(
        label: String = day.title.text(Language.RU),
        lifts: List<PresetLift> = day.lifts,
        titleRef: PresetTitleRef? = null,
        personal: Boolean = false,
    ) = LibraryEntry("local-1", LibraryKind.ROUTINE, label, lifts.map { it.exerciseId },
        templateLifts = lifts, templateTitleRef = titleRef, personalTemplateTitle = personal)

    @Test fun olderIdentifiablePresetFollowsAllLanguagesAfterLoading() {
        val old = record()
        val reloaded = readLibrary(serializeLibrary(listOf(old))).single()
        assertEquals(reference, reloaded.effectiveTemplateTitleRef())
        Language.entries.forEach { lang -> assertEquals(day.title.text(lang), reloaded.visibleLabel(lang)) }
        assertEquals(old, reloaded)
    }

    @Test fun keptGeneratedSourceSurvivesExerciseEditsRestartAndPerSetValues() {
        val customPlan = listOf(day.lifts.first().copy(startingWeightKg = 15.0,
            setWeightsKg = listOf(0.0, 42.5, null), setReps = listOf(12, null, 8)))
        val source = record(lifts = customPlan, titleRef = reference)
        val reloaded = readLibrary(serializeLibrary(listOf(source))).single()
        assertEquals(source, reloaded)
        assertEquals(day.title.text(Language.EN), reloaded.visibleLabel(Language.EN))
        assertEquals(customPlan, reloaded.routinePlan())
    }

    @Test fun personalRenameAndAmbiguousOldMatchesAreNotTranslated() {
        val personal = record(personal = true)
        val reloaded = readLibrary(serializeLibrary(listOf(personal))).single()
        assertTrue(reloaded.personalTemplateTitle)
        assertNull(reloaded.effectiveTemplateTitleRef())
        assertEquals(day.title.text(Language.RU), reloaded.visibleLabel(Language.EN))
        assertEquals("Heavy Chest", record(label = "Heavy Chest").visibleLabel(Language.RU))
        assertEquals(day.title.text(Language.RU), record(lifts = day.lifts.take(2)).visibleLabel(Language.EN))
        assertEquals(day.title.text(Language.EN), record(lifts = day.lifts.reversed()).visibleLabel(Language.EN))
        val namedProgram = LibraryEntry("local-2", LibraryKind.PROGRAM, "Мой сплит", listOf(reloaded.id))
        assertEquals("Мой сплит", namedProgram.visibleLabel(Language.EN))
    }

    @Test fun unknownOptionalProvenanceDoesNotEraseTheTemplateOrGuess() {
        val base = record()
        val restored = readLibrary(serializeLibrary(listOf(base)) + "|old-family/missing-day").single()
        assertNull(restored.effectiveTemplateTitleRef())
        assertEquals(base.label, restored.visibleLabel(Language.EN))
        assertEquals(base.templateLifts, restored.templateLifts)
    }
}
