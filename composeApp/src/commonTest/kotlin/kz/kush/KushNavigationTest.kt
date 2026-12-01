package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals

class KushNavigationTest {
    @Test fun fiveDistinctLocalizedTabs() {
        assertEquals(listOf("Тренировка", "Обзор", "Библиотека", "История", "Челлендж"),
            Screen.entries.map { it.navLabel(Language.RU) })
        Language.entries.forEach { lang ->
            assertEquals(5, Screen.entries.map { it.navLabel(lang) }.toSet().size)
        }
    }

    @Test fun detailsGoBackToTheirOwnTabBeforeAnythingElse() {
        for (page in listOf(Screen.EXPLORE, Screen.LIBRARY)) {
            assertEquals(ScreenBack.DETAIL_TO_LIST, backFrom(page, true, true, true, true))
            assertEquals(ScreenBack.DETAIL_TO_LIST, backFrom(page, true, false, false, false))
        }
    }

    @Test fun workoutExercisePickerResumesTheLiveSessionWithoutDiscardOrReset() {
        assertEquals(ScreenBack.RESUME_WORKOUT, backFrom(Screen.EXPLORE, false, true, true, false))
        assertEquals(ScreenBack.RESUME_WORKOUT, backFrom(Screen.EXPLORE, false, true, true, true))
        assertEquals(ScreenBack.EXPLORE_ALL, backFrom(Screen.EXPLORE, false, false, false, true))
        assertEquals(ScreenBack.CONFIRM_DISCARD, backFrom(Screen.TRAIN, false, false, true, false))
        assertEquals(ScreenBack.SHOW_TRAIN, backFrom(Screen.LIBRARY, false, false, true, true))
        assertEquals(ScreenBack.PLATFORM, backFrom(Screen.TRAIN, false, false, false, false))
    }

    @Test fun latestChallengeStaysVisibleWhenAnOlderOneIsStillActive() {
        val earlier = CustomChallenge(1, "Weekly strength", 3, 7, 100L)
        val newest = CustomChallenge(2, "First workout", 1, 2, 200L)
        val done = Workout(1, 200L, listOf(LiftSet("bench", 20.0, 6)))
        assertEquals(emptyList(), relevantHomeChallenges(emptyList(), emptyList(), 300L))
        assertEquals(listOf(newest), relevantHomeChallenges(listOf(earlier, newest), emptyList(), 300L))
        assertEquals(listOf(newest, earlier), relevantHomeChallenges(listOf(earlier, newest), listOf(done), 300L))
    }
}
