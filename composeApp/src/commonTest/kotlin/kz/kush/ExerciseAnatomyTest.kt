package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kz.kush.ExerciseRegion.*

class ExerciseAnatomyTest {
    private fun target(id: String) = checkNotNull(exerciseAnatomy(exercises.single { it.id == id }))

    @Test fun benchShowsChestWithShoulderAndTricepsSupport() {
        assertEquals(setOf(CHEST), target("bench").primary)
        assertEquals(setOf(SHOULDERS, TRICEPS), target("bench").supporting)
        assertEquals(false, target("bench").shoulderSide)
    }

    @Test fun strengthAndIsolationAreNotTreatedAsTheSameMuscles() {
        assertEquals(setOf(GLUTES, HAMSTRINGS), target("deadlift").primary)
        assertEquals(setOf(QUADS, BACK), target("deadlift").supporting)
        assertEquals(setOf(CALVES), target("standing-calf-raise").primary)
        assertEquals(emptySet(), target("standing-calf-raise").supporting)
    }

    @Test fun ambiguousCustomMovementDoesNotInventTargets() {
        val custom = Exercise("local-5", "Custom", "Custom", "Custom", MuscleGroup.ARMS)
        assertNull(exerciseAnatomy(custom))
    }
}
