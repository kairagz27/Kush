package kz.kush

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal class FileWorkoutStorage(private val location: Path) : WorkoutStorage {
    override fun load(): String? =
        if (Files.exists(location)) Files.readString(location) else null

    override fun save(value: String) {
        val directory = location.toAbsolutePath().parent
        Files.createDirectories(directory)
        val temp = Files.createTempFile(directory, "kush-", ".tmp")
        try {
            Files.writeString(temp, value)
            try {
                Files.move(temp, location, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, location, REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}

fun main() {
    val file = Path.of(System.getProperty("user.home"), ".kush", "workouts.txt")
    val log = WorkoutLog(FileWorkoutStorage(file))
    val theme = FileWorkoutStorage(file.resolveSibling("theme.txt"))
    val savedLibrary = FileWorkoutStorage(file.resolveSibling("library.txt"))
    val savedLanguage = FileWorkoutStorage(file.resolveSibling("language.txt"))
    val savedFavorites = FileWorkoutStorage(file.resolveSibling("favorites.txt"))
    val savedProfile = FileWorkoutStorage(file.resolveSibling("profile.txt"))
    val seenProfile = FileWorkoutStorage(file.resolveSibling("profile-seen.txt"))
    val savedWeek = FileWorkoutStorage(file.resolveSibling("weekly-plan-v1.txt"))
    val savedPrograms = FileWorkoutStorage(file.resolveSibling("training-programs-v1.txt"))
    val savedShazm = FileWorkoutStorage(file.resolveSibling("shazm-v1.txt"))
    val savedLiftGoal = FileWorkoutStorage(file.resolveSibling("lift-goal.txt"))
    val savedChallenges = FileWorkoutStorage(file.resolveSibling("challenges.txt"))
    val existingPreview = listOf(file, file.resolveSibling("library.txt"), file.resolveSibling("theme.txt"),
        file.resolveSibling("language.txt"), file.resolveSibling("favorites.txt")).any { Files.exists(it) }
    val initialFavorites = runCatching { savedFavorites.load().orEmpty().split(',').filter { it.isNotBlank() }.toSet() }.getOrDefault(emptySet())
    val initialDark = runCatching { theme.load() != "light" }.getOrDefault(true)
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Kush",
            state = rememberWindowState(width = 440.dp, height = 820.dp),
        ) {
            App(
                log, System::currentTimeMillis, initialDark, initialFavorites,
                initialLibrary = runCatching { savedLibrary.load() }.getOrNull().orEmpty(),
                onLibraryChanged = { runCatching { savedLibrary.save(it) } },
                initialLanguage = Language.entries.firstOrNull { it.name == runCatching { savedLanguage.load() }.getOrNull() } ?: Language.RU,
                onLanguageChanged = { runCatching { savedLanguage.save(it.name) } },
                onFavoritesChanged = { ids -> runCatching { savedFavorites.save(ids.sorted().joinToString(",")) } },
                onDarkChanged = { dark -> runCatching { theme.save(if (dark) "dark" else "light") } },
                initialProfile = runCatching { savedProfile.load() }.getOrNull().orEmpty(),
                showProfileOnFirstRun = !existingPreview && runCatching { seenProfile.load() != "yes" }.getOrDefault(false),
                onLocalProfileChanged = { runCatching { savedProfile.save(it); seenProfile.save("yes") } },
                onProfileSetupDismissed = { runCatching { seenProfile.save("yes") } },
                initialWeeklyPlan = runCatching { savedWeek.load() }.getOrNull().orEmpty(),
                onWeeklyPlanChanged = savedWeek::save,
                initialTrainingPrograms = runCatching { savedPrograms.load() }.getOrNull().orEmpty(),
                onTrainingProgramsChanged = savedPrograms::save,
                initialShazm = runCatching { savedShazm.load() }.getOrNull().orEmpty(),
                onShazmChanged = savedShazm::save,
                localUtcOffsetMillis = { java.util.TimeZone.getDefault().getOffset(it) },
                initialLiftGoal = runCatching { savedLiftGoal.load() }.getOrNull().orEmpty(),
                onLiftGoalChanged = savedLiftGoal::save,
                initialChallenges = runCatching { savedChallenges.load() }.getOrNull().orEmpty(),
                onChallengesChanged = { runCatching { savedChallenges.save(it) } },
            )
        }
    }
}
