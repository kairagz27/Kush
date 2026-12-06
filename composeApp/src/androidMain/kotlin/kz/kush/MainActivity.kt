package kz.kush

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import java.io.File

private const val activeWorkoutKey = "active_workout_v1"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("kush_workouts", Context.MODE_PRIVATE)
        val trainingFile = AndroidTrainingDataFile(File(filesDir, "training-data-v1.txt"))
        val training = TrainingDataStorage(trainingFile::read, trainingFile::replace) {
            TrainingData(
                history = prefs.getString("state", null),
                draft = prefs.getString(activeWorkoutKey, null),
                library = prefs.getString("library", "").orEmpty(),
                weeklyPlan = prefs.getString("weekly_plan_v1", null).orEmpty(),
                programs = prefs.getString("training_programs_v1", null).orEmpty(),
                challenges = prefs.getString("custom_challenges", null).orEmpty(),
            )
        }
        val log = WorkoutLog(training)
        val initialDark = prefs.getBoolean("dark", true)
        val existingPreview = training.current.hasContent() || listOf("state", "library", "language", "dark", "favorites", activeWorkoutKey).any(prefs::contains)
        val showProfileSetup = !existingPreview && !prefs.getBoolean("profile_seen", false)
        fun bars(dark: Boolean) {
            val insets = WindowInsetsControllerCompat(window, window.decorView)
            insets.isAppearanceLightStatusBars = !dark
            insets.isAppearanceLightNavigationBars = !dark
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.setBackgroundColor(Color.BLACK)
        bars(initialDark)
        setContent {
            val backup = remember { BackupPlatform(training) { rememberAndroidBackupPicker(it) } }
            CompositionLocalProvider(LocalBackupPlatform provides backup) { App(log, System::currentTimeMillis, initialDark,
                initialLibrary = training.current.library,
                onLibraryChanged = training::saveLibrary,
                initialLanguage = Language.entries.firstOrNull { it.name == prefs.getString("language", null) } ?: Language.RU,
                onLanguageChanged = { prefs.edit().putString("language", it.name).apply() },
                initialFavorites = prefs.getString("favorites", "").orEmpty().split(',').filter { it.isNotBlank() }.toSet(),
                onFavoritesChanged = { ids -> prefs.edit().putString("favorites", ids.sorted().joinToString(",")).apply() },
                onDarkChanged = { dark -> prefs.edit().putBoolean("dark", dark).apply(); bars(dark) },
                initialProfile = prefs.getString("local_profile", null).orEmpty(),
                showProfileOnFirstRun = showProfileSetup,
                onLocalProfileChanged = { prefs.edit().putString("local_profile", it).putBoolean("profile_seen", true).apply() },
                onProfileSetupDismissed = { prefs.edit().putBoolean("profile_seen", true).apply() },
                initialWeeklyPlan = training.current.weeklyPlan,
                onWeeklyPlanChanged = training::saveWeeklyPlan,
                initialTrainingPrograms = training.current.programs,
                onTrainingProgramsChanged = training::savePrograms,
                initialShazm = prefs.getString("shazm_v1", null).orEmpty(),
                onShazmChanged = { check(prefs.edit().putString("shazm_v1", it).commit()) },
                localUtcOffsetMillis = { java.util.TimeZone.getDefault().getOffset(it) },
                initialChallenges = training.current.challenges,
                onChallengesChanged = training::saveChallenges,
                initialLiftGoal = training.current.liftGoal,
                onLiftGoalChanged = training::saveLiftGoal,
            ) }
        }
    }
}
