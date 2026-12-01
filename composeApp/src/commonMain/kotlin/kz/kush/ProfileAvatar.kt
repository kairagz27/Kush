package kz.kush

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kz.kush.resources.Res
import kz.kush.resources.kush_mark
import org.jetbrains.compose.resources.painterResource

internal const val MaxAvatarEncodedLength = 93_336

@Composable
internal expect fun rememberAvatarPhotoChooser(onPicked: (String) -> Unit): (() -> Unit)?

internal expect fun decodeProfileAvatar(encoded: String): ImageBitmap?

@Composable
internal fun ProfileAvatar(profile: LocalProfile?, modifier: Modifier = Modifier) {
    val encoded = profile?.avatar
    val photo = remember(encoded) {
        encoded?.takeIf { it.isNotEmpty() && it.length <= MaxAvatarEncodedLength }?.let(::decodeProfileAvatar)
    }
    val initials = remember(profile?.displayName) {
        profile?.displayName.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            .take(2).joinToString("") { it.take(1).uppercase() }
    }
    BoxWithConstraints(
        modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else if (initials.isNotEmpty()) {
            Text(initials, color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold, fontSize = (maxWidth.value * .38f).coerceIn(10f, 54f).sp)
        } else {
            Image(painterResource(Res.drawable.kush_mark), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
