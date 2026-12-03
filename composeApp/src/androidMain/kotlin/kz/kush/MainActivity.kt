package kz.kush

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.graphics.Color

private const val activeWorkoutKey = "active_workout_v1"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("kush_workouts", Context.MODE_PRIVATE)
        val log = WorkoutLog(object : ActiveWorkoutStorage {
            override fun load(): String? = prefs.getString("state", null)
            override fun save(value: String) {
                check(prefs.edit().putString("state", value).commit()) { "Workout could not be saved" }
            }
            override fun loadDraft(): String? = prefs.getString(activeWorkoutKey, null)
            override fun saveDraft(value: String?) {
                check(prefs.edit().putString(activeWorkoutKey, value).commit()) { "Workout draft could not be saved" }
            }
            override fun saveCompletedDraft(history: String) {
                check(prefs.edit().putString("state", history).remove(activeWorkoutKey).commit()) {
                    "Workout could not be completed"
                }
            }
        })
        val initialDark = prefs.getBoolean("dark", true)
        val existingPreview = listOf("state", "library", "language", "dark", "favorites", activeWorkoutKey).any(prefs::contains)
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
            App(log, System::currentTimeMillis, initialDark,
                initialLibrary = prefs.getString("library", "").orEmpty(),
                onLibraryChanged = { prefs.edit().putString("library", it).apply() },
                initialLanguage = Language.entries.firstOrNull { it.name == prefs.getString("language", null) } ?: Language.RU,
                onLanguageChanged = { prefs.edit().putString("language", it.name).apply() },
                initialFavorites = prefs.getString("favorites", "").orEmpty().split(',').filter { it.isNotBlank() }.toSet(),
                onFavoritesChanged = { ids -> prefs.edit().putString("favorites", ids.sorted().joinToString(",")).apply() },
                onDarkChanged = { dark -> prefs.edit().putBoolean("dark", dark).apply(); bars(dark) },
                initialProfile = prefs.getString("local_profile", null).orEmpty(),
                showProfileOnFirstRun = showProfileSetup,
                onLocalProfileChanged = { prefs.edit().putString("local_profile", it).putBoolean("profile_seen", true).apply() },
                onProfileSetupDismissed = { prefs.edit().putBoolean("profile_seen", true).apply() },
                initialWeeklyPlan = prefs.getString("weekly_plan_v1", null).orEmpty(),
                onWeeklyPlanChanged = { check(prefs.edit().putString("weekly_plan_v1", it).commit()) },
                initialTrainingPrograms = prefs.getString("training_programs_v1", null).orEmpty(),
                onTrainingProgramsChanged = { check(prefs.edit().putString("training_programs_v1", it).commit()) },
                initialShazm = prefs.getString("shazm_v1", null).orEmpty(),
                onShazmChanged = { check(prefs.edit().putString("shazm_v1", it).commit()) },
                localUtcOffsetMillis = { java.util.TimeZone.getDefault().getOffset(it) },
                initialChallenges = prefs.getString("custom_challenges", null).orEmpty(),
                onChallengesChanged = { prefs.edit().putString("custom_challenges", it).apply() },
            )
        }
    }
}
