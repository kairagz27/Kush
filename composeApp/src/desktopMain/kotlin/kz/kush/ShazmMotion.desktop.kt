package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo

@Composable
internal actual fun rememberShazmMotion(): ShazmMotion =
    ShazmMotion(foreground = LocalWindowInfo.current.isWindowFocused, reduced = false)
