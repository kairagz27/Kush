package kz.kush

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal data class ExerciseVideo(
    val url: String,
    val attributionLabel: String,
    val attributionUrl: String,
)

internal expect val canPlayExerciseVideoInApp: Boolean

@Composable
internal expect fun ExerciseVideoPlayback(
    exerciseId: String,
    url: String,
    playing: Boolean,
    onProgress: (Int, Int) -> Unit,
    onReady: () -> Unit,
    onComplete: () -> Unit,
    onError: () -> Unit,
    modifier: Modifier,
)

private enum class Playback { Idle, Loading, Playing, Paused, Complete, Error }

@Composable
internal fun ExerciseTechniqueVideo(lang: Language, exerciseId: String) {
    val media = exerciseVideoFor(exerciseId) ?: return
    val uri = LocalUriHandler.current
    var status by remember(exerciseId) { mutableStateOf(Playback.Idle) }
    var time by remember(exerciseId) { mutableStateOf(0) }
    var duration by remember(exerciseId) { mutableStateOf(0) }
    val open = status in listOf(Playback.Loading, Playback.Playing, Playback.Paused)
    val label = when (status) {
        Playback.Playing -> lang.t("Кідірту", "Пауза", "Pause")
        Playback.Paused -> lang.t("Жалғастыру", "Продолжить", "Resume")
        Playback.Complete -> lang.t("Қайта көру", "Смотреть снова", "Replay")
        Playback.Error -> lang.t("Қайталау", "Повторить", "Retry")
        else -> lang.t("Видеоны көру", "Смотреть видео", "Play video")
    }
    val shape = RoundedCornerShape(20.dp)
    LaunchedEffect(status) {
        if (status == Playback.Loading) {
            delay(15_000)
            status = Playback.Error
        }
    }
    Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(lang.t("Техника видеосы", "Видео техники", "Technique video"),
            modifier = Modifier.padding(start = 14.dp, top = 12.dp), style = MaterialTheme.typography.titleLarge)
        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(272.dp)
            .clip(RoundedCornerShape(14.dp)).background(Color(0xFF0D0D0D)), contentAlignment = Alignment.Center) {
            if (open) {
                ExerciseVideoPlayback(exerciseId, media.url, status != Playback.Paused,
                    onProgress = { position, total -> time = position; duration = total },
                    onReady = { if (status == Playback.Loading) status = Playback.Playing },
                    onComplete = { status = Playback.Complete },
                    onError = { status = Playback.Error }, modifier = Modifier.matchParentSize())
                if (status == Playback.Loading) CircularProgressIndicator()
            } else {
                exerciseThumbnail(exerciseId)?.let { cover ->
                    Image(painterResource(cover), null, Modifier.matchParentSize(), contentScale = ContentScale.Fit)
                }
                Button(onClick = {
                    if (canPlayExerciseVideoInApp) {
                        time = 0; duration = 0; status = Playback.Loading
                    } else runCatching { uri.openUri(media.url) }.onFailure { status = Playback.Error }
                }) { Text("▷  $label") }
            }
        }
        if (open) {
            if (duration > 0) {
                LinearProgressIndicator(progress = { (time.toFloat() / duration).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = status != Playback.Loading, onClick = {
                    status = if (status == Playback.Paused) Playback.Playing else Playback.Paused
                }) { Text(label) }
                if (duration > 0) Text("${videoClock(time)} / ${videoClock(duration)}", style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = { status = Playback.Idle }) { Text(lang.t("Жабу", "Закрыть", "Close")) }
            }
        }
        if (status == Playback.Error) {
            Text(lang.t("Видео ашылмады. Байланысты тексеріңіз немесе төмендегі нұсқаулықты оқыңыз.",
                "Видео недоступно. Проверьте подключение или прочитайте технику ниже.",
                "Video unavailable. Check your connection or read the instructions below."),
                modifier = Modifier.padding(horizontal = 14.dp), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { runCatching { uri.openUri(media.attributionUrl) } }, modifier = Modifier.padding(start = 6.dp)) {
            Text(media.attributionLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun videoClock(milliseconds: Int): String {
    val seconds = milliseconds.coerceAtLeast(0) / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
