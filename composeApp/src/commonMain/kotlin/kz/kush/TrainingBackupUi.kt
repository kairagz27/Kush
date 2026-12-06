package kz.kush

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface BackupFileResult {
    data class Opened(val content: String) : BackupFileResult
    data object Saved : BackupFileResult
    data object Cancelled : BackupFileResult
    data object ReadFailed : BackupFileResult
    data object WriteFailed : BackupFileResult
}

internal class BackupFileActions(val open: () -> Unit, val save: (filename: String, content: String) -> Unit)

internal class BackupPlatform(
    val data: TrainingDataStorage,
    val picker: @Composable ((BackupFileResult) -> Unit) -> BackupFileActions,
)

internal val LocalBackupPlatform = staticCompositionLocalOf<BackupPlatform?> { null }

internal fun dataSettingsLabel(lang: Language) = lang.t("Деректер", "Данные", "Data")

private enum class BackupNotice { SAVED, RESTORED, INVALID, VERSION, READ_FAILED, WRITE_FAILED, RESTORE_FAILED }

@Composable
internal fun BackupDataSheet(
    lang: Language,
    now: () -> Long,
    platform: BackupPlatform,
    restore: (TrainingBackup) -> Boolean,
    close: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<TrainingBackup?>(null) }
    var notice by remember { mutableStateOf<BackupNotice?>(null) }
    val picker = platform.picker { result ->
        when (result) {
            is BackupFileResult.Opened -> scope.launch {
                val parsed = withContext(Dispatchers.Default) { runCatching { readTrainingBackup(result.content) } }
                preview = parsed.getOrNull()
                notice = when (parsed.exceptionOrNull()) {
                    null -> null
                    is UnsupportedTrainingBackup -> BackupNotice.VERSION
                    else -> BackupNotice.INVALID
                }
                busy = false
            }
            else -> {
                notice = when (result) {
                    BackupFileResult.Saved -> BackupNotice.SAVED
                    BackupFileResult.ReadFailed -> BackupNotice.READ_FAILED
                    BackupFileResult.WriteFailed -> BackupNotice.WRITE_FAILED
                    else -> null
                }
                busy = false
            }
        }
    }
    fun createBackup() {
        notice = null
        busy = true
        val stamp = now()
        val current = platform.data.current
        scope.launch {
            val backup = withContext(Dispatchers.Default) { runCatching { makeTrainingBackup(stamp, current) } }
            backup.onSuccess { picker.save("Kush-$stamp.kushbackup", it) }
            if (backup.isFailure) {
                notice = BackupNotice.WRITE_FAILED
                busy = false
            }
        }
    }

    KushSheet(dataSettingsLabel(lang), { if (!busy) close() }) {
        val candidate = preview
        if (candidate == null) {
            Text(lang.t("Журналды, жаттығу нобайын және жоспарларды файлға сақтаңыз немесе басқа телефоннан тасымалдаңыз.",
                "Сохраните журнал, черновик и планы в файл или перенесите их с другого телефона.",
                "Save your history, draft and plans to a file or bring them over from another phone."))
            Button(onClick = ::createBackup, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Көшірме жасау", "Создать копию", "Create backup"))
            }
            OutlinedButton(onClick = { busy = true; notice = null; picker.open() }, enabled = !busy,
                modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Файлдан қалпына келтіру", "Восстановить из файла", "Restore from file"))
            }
            TextButton(onClick = close, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Жабу", "Закрыть", "Close"))
            }
        } else {
            val replacesExisting = remember(candidate, platform) { platform.data.current.hasContent() }
            Text(formatWorkoutDate(candidate.createdAt, lang), style = MaterialTheme.typography.titleMedium)
            BackupCounts(candidate.counts, lang)
            if (replacesExisting) {
                Text(lang.t("Көшірме осы құрылғыдағы журналды, нобайды, кітапхананы, жоспарларды, мақсат пен челлендждерді ауыстырады.",
                    "Копия заменит журнал, черновик, библиотеку, планы, цель и челленджи на этом устройстве.",
                    "This backup will replace the history, draft, library, plans, goal and challenges on this device."))
                OutlinedButton(onClick = ::createBackup, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(lang.t("Қазіргі деректерді сақтау", "Сохранить текущую копию", "Back up current data"))
                }
            }
            Button(onClick = {
                if (restore(candidate)) {
                    preview = null
                    notice = BackupNotice.RESTORED
                } else notice = BackupNotice.RESTORE_FAILED
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (replacesExisting) lang.t("Деректерді ауыстыру", "Заменить данные", "Replace data")
                else lang.t("Қалпына келтіру", "Восстановить", "Restore"))
            }
            TextButton(onClick = { preview = null; notice = null }, enabled = !busy,
                modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Бас тарту", "Отмена", "Cancel"))
            }
        }
        notice?.let { current ->
            val success = current == BackupNotice.SAVED || current == BackupNotice.RESTORED
            Text(current.text(lang), color = if (success) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun BackupCounts(counts: TrainingBackupCounts, lang: Language) {
    if (counts.hasLiftGoal) Text(lang.t("Күш мақсаты · 1", "Силовая цель · 1", "Strength goal · 1"))
    Text(lang.t("Жаттығулар · ${counts.workouts}", "Тренировки · ${counts.workouts}", "Workouts · ${counts.workouts}"))
    counts.draftExercises?.let { count ->
        Text(lang.t("Нобайдағы жаттығулар · $count", "Упражнения в черновике · $count", "Exercises in draft · $count"))
    }
    Text(lang.t("Жеке жаттығулар · ${counts.exercises}", "Свои упражнения · ${counts.exercises}", "Custom exercises · ${counts.exercises}"))
    Text(lang.t("Үлгілер · ${counts.templates}", "Шаблоны · ${counts.templates}", "Templates · ${counts.templates}"))
    Text(lang.t("Апталық жоспар күндері · ${counts.weeklyDays}", "Дни недельного плана · ${counts.weeklyDays}", "Weekly plan days · ${counts.weeklyDays}"))
    Text(lang.t("Бағдарламалар · ${counts.programs}", "Программы · ${counts.programs}", "Programs · ${counts.programs}"))
    Text(lang.t("Челлендждер · ${counts.challenges}", "Челленджи · ${counts.challenges}", "Challenges · ${counts.challenges}"))
}

private fun BackupNotice.text(lang: Language) = when (this) {
    BackupNotice.SAVED -> lang.t("Көшірме сақталды.", "Копия сохранена.", "Backup saved.")
    BackupNotice.RESTORED -> lang.t("Деректер қалпына келтірілді.", "Данные восстановлены.", "Data restored.")
    BackupNotice.INVALID -> lang.t("Көшірме бүлінген немесе толық емес.", "Копия повреждена или неполная.", "This backup is damaged or incomplete.")
    BackupNotice.VERSION -> lang.t("Көшірме нұсқасы қолдау таппайды.", "Версия копии не поддерживается.", "This backup version is unsupported.")
    BackupNotice.READ_FAILED -> lang.t("Файлды оқу мүмкін болмады.", "Не удалось прочитать файл.", "Could not read the file.")
    BackupNotice.WRITE_FAILED -> lang.t("Көшірмені сақтау мүмкін болмады.", "Не удалось сохранить копию.", "Could not save the backup.")
    BackupNotice.RESTORE_FAILED -> lang.t("Қалпына келтіру сәтсіз болды. Бұрынғы деректер сақталды.",
        "Восстановление не удалось. Текущие данные сохранены.", "Restore failed. Your current data was kept.")
}
