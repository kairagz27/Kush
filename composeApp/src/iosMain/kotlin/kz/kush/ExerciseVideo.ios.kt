package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVKit.AVPlayerViewController
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL

internal actual val canPlayExerciseVideoInApp: Boolean = true

@OptIn(ExperimentalForeignApi::class)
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
    val player = remember(url) { NSURL.URLWithString(url)?.let { AVPlayer.playerWithURL(it) } }
    if (player == null) {
        LaunchedEffect(url) { error.value() }
        return
    }
    val controller = remember(player) {
        AVPlayerViewController().apply {
            this.player = player
            showsPlaybackControls = false
        }
    }
    DisposableEffect(player) {
        val center = NSNotificationCenter.defaultCenter
        val completion = center.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = player.currentItem,
            queue = NSOperationQueue.mainQueue,
        ) { complete.value() }
        player.muted = true
        onDispose {
            player.pause()
            center.removeObserver(completion)
            controller.player = null
        }
    }
    LaunchedEffect(player, playing) { if (playing) player.play() else player.pause() }
    LaunchedEffect(player) {
        var reportedReady = false
        while (true) {
            when (player.currentItem?.status) {
                AVPlayerItemStatusFailed -> {
                    error.value()
                    break
                }
                AVPlayerItemStatusReadyToPlay -> if (!reportedReady) {
                    reportedReady = true
                    ready.value()
                }
            }
            delay(200)
        }
    }
    UIKitViewController(factory = { controller }, modifier = modifier)
}
