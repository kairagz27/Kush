package kz.kush

internal enum class Screen { TRAIN, EXPLORE, LIBRARY, HISTORY, CHALLENGE }

internal fun Screen.navLabel(lang: Language): String = when (this) {
    Screen.TRAIN -> lang.t("Жаттығу", "Тренировка", "Train")
    Screen.EXPLORE -> lang.t("Шолу", "Обзор", "Explore")
    Screen.LIBRARY -> lang.t("Кітапхана", "Библиотека", "Library")
    Screen.HISTORY -> lang.t("Тарих", "История", "History")
    Screen.CHALLENGE -> lang.t("Сынақ", "Челлендж", "Challenge")
}

internal enum class ScreenBack { DETAIL_TO_LIST, RESUME_WORKOUT, EXPLORE_ALL, SHOW_TRAIN, CONFIRM_DISCARD, PLATFORM }

internal fun backFrom(
    screen: Screen, hasDetail: Boolean, pickingForWorkout: Boolean,
    hasSession: Boolean, hasExploreRegion: Boolean,
): ScreenBack = when {
    hasDetail && (screen == Screen.EXPLORE || screen == Screen.LIBRARY) -> ScreenBack.DETAIL_TO_LIST
    screen == Screen.EXPLORE && pickingForWorkout && hasSession -> ScreenBack.RESUME_WORKOUT
    screen == Screen.EXPLORE && hasExploreRegion -> ScreenBack.EXPLORE_ALL
    screen != Screen.TRAIN -> ScreenBack.SHOW_TRAIN
    hasSession -> ScreenBack.CONFIRM_DISCARD
    else -> ScreenBack.PLATFORM
}
