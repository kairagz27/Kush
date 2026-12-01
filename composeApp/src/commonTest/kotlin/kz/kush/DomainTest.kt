package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DomainTest {
    private class Memory : WorkoutStorage {
        var store: String? = null
        var fail = false
        override fun load() = store
        override fun save(value: String) {
            check(!fail)
            store = value
        }
    }
    private val bench = LiftSet("bench", 100.0, 5)
    private val bench2 = LiftSet("bench", 95.0, 5)
    private val squat = LiftSet("squat", 105.0, 4)

    @Test fun historySurvivesAndSurfacesMostRecentMatchingSession() {
        val ms = Memory()
        WorkoutLog(ms).apply {
            finish(listOf(bench, bench2), 100L)
            finish(listOf(squat), 200L)
        }
        val log = WorkoutLog(ms)
        assertEquals(listOf(2L, 1L), log.history.map { it.id })
        assertEquals(listOf(bench, bench2), log.lastSets("bench"))
        assertEquals(bench, log.bestSet("bench"))
    }

    @Test fun challengeCountsSessionsNotSetsAndExcludesUpperBound() {
        val log = WorkoutLog(Memory())
        log.finish(listOf(bench, bench2), 10L)
        log.finish(listOf(squat), 20L)
        assertEquals(1, log.challengeProgress(10L, 20L, 3))
        assertEquals(2, log.challengeProgress(10L, 21L, 3))
        assertEquals(1, log.challengeProgress(10L, 21L, 1))
    }

    @Test fun nonEmptyAndDurableBeforeSuccess() {
        val ms = Memory()
        val log = WorkoutLog(ms)
        assertFailsWith<IllegalArgumentException> { log.finish(emptyList(), 0) }
        ms.fail = true
        assertFailsWith<IllegalStateException> { log.finish(listOf(bench), 0) }
        assertTrue(log.history.isEmpty())
    }

    @Test fun localizedSearchAndValidation() {
        val exercise = exercises.first()
        assertTrue(exercise.matches("ЖИМ"))
        assertTrue(exercise.matches("Жатып"))
        assertTrue(exercise.matches("bench"))
        assertTrue(exercise.matches("жим лежа"))
        assertTrue(exercise.matches("flat bench"))
        assertTrue(!exercises.first { it.id == "pushup" }.matches("жим"))
        assertTrue(exercises.first { it.id == "pushup" }.matches("отжим"))
        assertFailsWith<IllegalArgumentException> { LiftSet("bench", Double.NaN, 5) }
        assertFailsWith<IllegalArgumentException> { LiftSet("bench", 10.0, 0) }
    }
    @Test fun combinedFiltersUseMuscleEquipmentAndFavorites() {
        val f = setOf("bench", "pushup", "leg-press")
        assertEquals(listOf("bench"), filterExercises("жим", MuscleGroup.CHEST, Equipment.BARBELL, true, f).map { it.id })
        assertEquals(listOf("pushup"), filterExercises("", MuscleGroup.CHEST, Equipment.BODYWEIGHT, true, f).map { it.id })
        assertTrue(filterExercises("жим", MuscleGroup.BACK, Equipment.BARBELL, false, emptySet()).isEmpty())
        assertEquals(setOf("bench", "leg-press"), filterExercises("жим", null, null, true, f).map { it.id }.toSet())
    }

    @Test fun volumeGroupsSetsByDayAndIgnoresFutureAndOutOfRange() {
        val rows = listOf(
            Workout(1, DayMs, listOf(bench)),
            Workout(2, 2 * DayMs + 1, listOf(bench2, squat)),
            Workout(3, 2 * DayMs + 2, listOf(bench)),
            Workout(4, 3 * DayMs + 9, listOf(bench, squat)),
            Workout(5, 3 * DayMs + 10, listOf(LiftSet("pushup", 0.0, 15))),
        )
        assertEquals(listOf(1395.0, 0.0), volumeSeries(rows, 3 * DayMs + 5, 2))
        assertEquals(listOf(500.0, 1395.0, 0.0), volumeSeries(rows, 3 * DayMs + 5, 3))
    }

    @Test fun mediaOnlyBindsExactCatalogVariantsAndCreditsAreLinked() {
        val covered = exercises.filter { exerciseVideoFor(it.id) != null }
        assertEquals(13, covered.size)
        assertEquals(null, exerciseVideoFor("db-row"))
        assertEquals(null, exerciseVideoFor("pushup"))
        covered.forEach { exercise ->
            val media = checkNotNull(exerciseVideoFor(exercise.id))
            assertTrue(media.url.startsWith("https://"))
            assertTrue(media.url.endsWith(".mp4"))
            assertEquals("Exercise video by Your Move", media.attributionLabel)
            assertEquals("https://ymove.app/exercise-api", media.attributionUrl)
        }
        assertEquals(85, exercises.size)
        assertEquals(85, exercises.map { it.id }.toSet().size)
        assertEquals(listOf("bench"), filterExercises("flat bench", MuscleGroup.CHEST, Equipment.BARBELL, true, setOf("bench")).map { it.id })
        assertTrue(covered.all { e -> Language.entries.all { e.technique(it).size == 3 } })
    }
    @Test fun customLibraryRoundTripsAndEnablesMatching() {
        val exercise = LibraryEntry("local-1", LibraryKind.EXERCISE, cleanLibraryName("  Redwood Landmine | row\n "), group = MuscleGroup.BACK, equipment = Equipment.BARBELL)
        val routine = LibraryEntry("local-2", LibraryKind.ROUTINE, "Quick back", listOf(exercise.id, "lat-pulldown"))
        val program = LibraryEntry("local-3", LibraryKind.PROGRAM, "Starter", listOf(routine.id))
        val records = listOf(exercise, routine, program)
        assertEquals(records, readLibrary(serializeLibrary(records) + "\nbad record"))
        val all = exercises + listOfNotNull(exercise.exercise())
        assertEquals(listOf(exercise.id), filterExercises("redwood landmine", MuscleGroup.BACK, Equipment.BARBELL, false, emptySet(), all).map { it.id })
    }

    @Test fun presetsHaveKnownExerciseIdsAndValidRepTargets() {
        assertEquals(4, presetPrograms.size)
        val days = presetPrograms.flatMap { it.days }
        assertEquals(14, days.size)
        val ids = exercises.map { it.id }.toSet()
        assertEquals(71, days.sumOf { it.lifts.size })
        assertTrue(days.flatMap { it.lifts }.all { it.exerciseId in ids && it.sets > 0 && it.minReps in 1..it.maxReps })
    }
}
