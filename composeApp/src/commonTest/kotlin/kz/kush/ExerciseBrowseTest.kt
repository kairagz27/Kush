package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExerciseBrowseTest {
    @Test fun oldMuscleSubdivisionsRetainLegacyMembershipWithoutChangingBroadTypes() {
        assertEquals(85, exercises.size)
        assertEquals(ExerciseRegion.entries.toSet(), exercises.mapNotNull(ExerciseRegion::of).toSet())
        fun ids(region: ExerciseRegion) = exercises.filter { ExerciseRegion.of(it) == region }.map { it.id }.toSet()
        assertEquals(setOf("db-curl", "barbell-curl", "ez-curl", "hammer-curl", "incline-db-curl", "preacher-curl", "cable-curl"), ids(ExerciseRegion.BICEPS))
        assertEquals(setOf("lying-leg-curl", "seated-leg-curl", "rdl", "db-rdl", "single-leg-rdl"), ids(ExerciseRegion.HAMSTRINGS))
        assertEquals(setOf("standing-calf-raise", "seated-calf-raise"), ids(ExerciseRegion.CALVES))
        assertEquals(MuscleGroup.ARMS, exercises.first { it.id == "hammer-curl" }.group)
        assertEquals(MuscleGroup.LEGS, exercises.first { it.id == "rdl" }.group)
        assertNull(ExerciseRegion.of(Exercise("local-1", "", "", "", MuscleGroup.LEGS)))
    }

    @Test fun matchingRegionEquipmentAliasFavoritesAndRecentOrderCompose() {
        fun browse(q: String = "", region: ExerciseRegion? = null, gear: Equipment? = null, favorites: Set<String> = emptySet(),
                   order: ExerciseOrder = ExerciseOrder.NAME, history: List<Workout> = emptyList()) =
            browseExercises(exercises, q, region, gear, favorites.isNotEmpty(), favorites, order, Language.RU, history)
        assertEquals(listOf("preacher-curl"), browse("scott curl", ExerciseRegion.BICEPS, Equipment.BARBELL, setOf("preacher-curl")).map { it.id })
        assertTrue(browse("scott curl", ExerciseRegion.TRICEPS, Equipment.BARBELL, setOf("preacher-curl")).isEmpty())
        val history = listOf(Workout(2, 150L, listOf(LiftSet("leg-press", 100.0, 10), LiftSet("bench", 80.0, 6))),
            Workout(1, 100L, listOf(LiftSet("squat", 70.0, 5))))
        assertEquals(listOf("bench", "leg-press", "squat"), browse(order = ExerciseOrder.RECENT, history = history).take(3).map { it.id })
        val sorted = browse().map { exerciseOrderKey(it.ru, Language.RU) }
        assertEquals(sorted.sorted(), sorted)
    }
}
