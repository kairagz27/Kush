package kz.kush

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.*

fun MainViewController(documents: IosBackupDocuments) = ComposeUIViewController {
    val preferences = NSUserDefaults.standardUserDefaults
    val training = remember {
        val file = IosTextStore("training-data-v1.txt")
        TrainingDataStorage(file::load, file::save) {
            val oldFile = IosTextStore("workouts-v1.txt")
            val workouts = WorkoutSnapshotStorage(oldFile::load, oldFile::save) { preferences.stringForKey("kush_workouts") }
            TrainingData(
                history = workouts.load(),
                draft = workouts.loadDraft(),
                library = preferences.stringForKey("kush_library").orEmpty(),
                weeklyPlan = IosTextStore("weekly-plan-v1.txt").load() ?: preferences.stringForKey("kush_weekly_plan_v1").orEmpty(),
                programs = IosTextStore("training-programs-v1.txt").load().orEmpty(),
                challenges = preferences.stringForKey("kush_custom_challenges").orEmpty(),
            )
        }
    }
    val log = remember(training) { WorkoutLog(training) }
    val backup = remember(training, documents) { BackupPlatform(training) { rememberIosBackupPicker(documents, it) } }
    val shazm = remember { IosTextStore("shazm-v1.txt") }
    val initialShazm = remember { runCatching { shazm.load() }.getOrNull().orEmpty() }
    val existingPreview = training.current.hasContent() ||
        listOf("kush_workouts", "kush_library", "kush_language", "kush_dark", "kush_favorites")
        .any { preferences.objectForKey(it) != null }
    CompositionLocalProvider(LocalBackupPlatform provides backup) { App(
        log = log,
        now = { (NSDate().timeIntervalSince1970 * 1000).toLong() },
        initialDark = preferences.objectForKey("kush_dark")?.let { preferences.boolForKey("kush_dark") } ?: true,
        initialLibrary = training.current.library,
        onLibraryChanged = training::saveLibrary,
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
        initialWeeklyPlan = training.current.weeklyPlan,
        onWeeklyPlanChanged = training::saveWeeklyPlan,
        initialTrainingPrograms = training.current.programs,
        onTrainingProgramsChanged = training::savePrograms,
        initialShazm = initialShazm,
        onShazmChanged = shazm::save,
        localUtcOffsetMillis = { instant ->
            (NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(instant / 1000.0)) * 1000L).toInt()
        },
        initialChallenges = training.current.challenges,
        onChallengesChanged = training::saveChallenges,
        initialLiftGoal = training.current.liftGoal,
        onLiftGoalChanged = training::saveLiftGoal,
    ) }
}
