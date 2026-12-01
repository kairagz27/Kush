package kz.kush

import android.net.Uri
import android.view.View
import android.widget.VideoView
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

internal actual val canPlayExerciseVideoInApp: Boolean = true

@Composable
internal actual fun ExerciseVideoPlayback(
    exerciseId: String,
    url: String,
    playing: Boolean,
    onProgress: (Int, Int) -> Unit,
    onReady: () -> Unit,
    onComplete: () -> Unit,
    onError: () -> Unit,
    modifier: Modifier,
) {
    val ready = rememberUpdatedState(onReady)
    val complete = rememberUpdatedState(onComplete)
    val error = rememberUpdatedState(onError)
    val wantPlaying = rememberUpdatedState(playing)
    val progress = rememberUpdatedState(onProgress)
    var native by remember { mutableStateOf<VideoView?>(null) }
    LaunchedEffect(native) {
        while (true) {
            val v = native
            if (v != null && v.duration > 0) progress.value(v.currentPosition, v.duration)
            delay(200)
        }
    }
    AndroidView(
        factory = { context ->
            val video = object : VideoView(context) {
                override fun onWindowVisibilityChanged(visibility: Int) {
                    super.onWindowVisibilityChanged(visibility)
                    if (visibility != View.VISIBLE && isPlaying) pause()
                }
            }
            native = video
            video.apply {
                setOnPreparedListener { player ->
                    player.setVolume(0f, 0f)
                    ready.value()
                    if (wantPlaying.value && windowVisibility == View.VISIBLE) start()
                }
                setOnCompletionListener { complete.value() }
                setOnErrorListener { _, _, _ ->
                    error.value()
                    true
                }
                val resourceName = "technique_" + exerciseId.replace('-', '_')
                val bundledFile = resources.getIdentifier(resourceName, "raw", context.packageName)
                val source = if (bundledFile != 0) Uri.parse("android.resource://${context.packageName}/$bundledFile") else Uri.parse(url)
                runCatching { setVideoURI(source) }.onFailure { error.value() }
            }
        },
        modifier = modifier,
        update = { view ->
            if (view.duration > 0 && view.windowVisibility == View.VISIBLE) {
                if (playing && !view.isPlaying) view.start()
                else if (!playing && view.isPlaying) view.pause()
            }
        },
        onRelease = { view ->
            native = null
            view.setOnPreparedListener(null)
            view.setOnCompletionListener(null)
            view.setOnErrorListener(null)
            view.stopPlayback()
        },
    )
}
