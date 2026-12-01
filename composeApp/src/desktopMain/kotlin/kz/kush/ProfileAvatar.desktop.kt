package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

@Composable
internal actual fun rememberAvatarPhotoChooser(onPicked: (String) -> Unit): (() -> Unit)? = null

internal actual fun decodeProfileAvatar(encoded: String): ImageBitmap? = null
