package kz.kush

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.*

fun MainViewController() = ComposeUIViewController {
    val preferences = NSUserDefaults.standardUserDefaults
    val log = remember {
        val workouts = IosTextStore("workouts-v1.txt")
        WorkoutLog(WorkoutSnapshotStorage(workouts::load, workouts::save) {
            preferences.stringForKey("kush_workouts")
        })
    }
    val weeklyPlan = remember { IosTextStore("weekly-plan-v1.txt") }
    val initialWeek = remember { weeklyPlan.load() ?: preferences.stringForKey("kush_weekly_plan_v1") }
    val trainingPrograms = remember { IosTextStore("training-programs-v1.txt") }
    val initialPrograms = remember { trainingPrograms.load().orEmpty() }
    val shazm = remember { IosTextStore("shazm-v1.txt") }
    val initialShazm = remember { runCatching { shazm.load() }.getOrNull().orEmpty() }
    val existingPreview = log.activeDraft != null || log.history.isNotEmpty() ||
        listOf("kush_workouts", "kush_library", "kush_language", "kush_dark", "kush_favorites")
        .any { preferences.objectForKey(it) != null }
    App(
        log = log,
        now = { (NSDate().timeIntervalSince1970 * 1000).toLong() },
        initialDark = preferences.objectForKey("kush_dark")?.let { preferences.boolForKey("kush_dark") } ?: true,
        initialLibrary = preferences.stringForKey("kush_library").orEmpty(),
        onLibraryChanged = { preferences.setObject(it, forKey = "kush_library") },
        initialLanguage = Language.entries.firstOrNull { it.name == preferences.stringForKey("kush_language") } ?: Language.RU,
        onLanguageChanged = { preferences.setObject(it.name, forKey = "kush_language") },
        initialFavorites = preferences.stringForKey("kush_favorites").orEmpty().split(',').filter { it.isNotBlank() }.toSet(),
        onFavoritesChanged = { ids -> preferences.setObject(ids.sorted().joinToString(","), forKey = "kush_favorites") },
        onDarkChanged = { preferences.setBool(it, forKey = "kush_dark") },
        initialProfile = preferences.stringForKey("kush_local_profile").orEmpty(),
        showProfileOnFirstRun = !existingPreview && !preferences.boolForKey("kush_profile_seen"),
        onLocalProfileChanged = {
            preferences.setObject(it, forKey = "kush_local_profile")
            preferences.setBool(true, forKey = "kush_profile_seen")
        },
        onProfileSetupDismissed = { preferences.setBool(true, forKey = "kush_profile_seen") },
        initialWeeklyPlan = initialWeek.orEmpty(),
        onWeeklyPlanChanged = weeklyPlan::save,
        initialTrainingPrograms = initialPrograms,
        onTrainingProgramsChanged = trainingPrograms::save,
        initialShazm = initialShazm,
        onShazmChanged = shazm::save,
        localUtcOffsetMillis = { instant ->
            (NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(instant / 1000.0)) * 1000L).toInt()
        },
        initialChallenges = preferences.stringForKey("kush_custom_challenges").orEmpty(),
        onChallengesChanged = { preferences.setObject(it, forKey = "kush_custom_challenges") },
    )
}
