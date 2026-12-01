package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Desktop exists here for shared UI checks, not as a shipped mobile platform.
internal actual val canPlayExerciseVideoInApp: Boolean = false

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
) = Unit
