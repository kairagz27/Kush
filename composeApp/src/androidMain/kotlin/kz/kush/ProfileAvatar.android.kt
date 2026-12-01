package kz.kush

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val AvatarPixels = 320
private const val MaxAvatarBytes = 70_000

@Composable
internal actual fun rememberAvatarPhotoChooser(onPicked: (String) -> Unit): (() -> Unit)? {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val callback by rememberUpdatedState(onPicked)
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            busy = false
        } else {
            busy = true
            scope.launch {
                try {
                    val encoded = withContext(Dispatchers.IO) { readAvatar(resolver, uri) }
                    if (encoded != null) callback(encoded)
                } finally { busy = false }
            }
        }
    }
    return {
        if (!busy) {
            busy = true
            runCatching { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                .onFailure { busy = false }
        }
    }
}

private fun readAvatar(resolver: ContentResolver, uri: Uri): String? = runCatching {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: Unit
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 960) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
    val orientation = runCatching {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    }.getOrNull()
    val source = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
    val output = Bitmap.createBitmap(AvatarPixels, AvatarPixels, Bitmap.Config.ARGB_8888)
    try {
        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(270f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
            }
        }
        val oriented = RectF(0f, 0f, source.width.toFloat(), source.height.toFloat())
        matrix.mapRect(oriented)
        val scale = AvatarPixels / minOf(oriented.width(), oriented.height())
        matrix.postScale(scale, scale)
        matrix.postTranslate(AvatarPixels * .5f - oriented.centerX() * scale,
            AvatarPixels * .5f - oriented.centerY() * scale)
        Canvas(output).apply {
            drawColor(Color.WHITE)
            drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val bytes = ByteArrayOutputStream()
        for (quality in listOf(85, 72, 58, 42, 28, 15)) {
            bytes.reset()
            if (output.compress(Bitmap.CompressFormat.JPEG, quality, bytes) && bytes.size() <= MaxAvatarBytes) {
                return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
            }
        }
        null
    } finally {
        output.recycle()
        source.recycle()
    }
}.getOrNull()

internal actual fun decodeProfileAvatar(encoded: String): ImageBitmap? = runCatching {
    if (encoded.isEmpty() || encoded.length > MaxAvatarEncodedLength) return null
    val bytes = Base64.decode(encoded, Base64.NO_WRAP)
    if (bytes.size !in 4..MaxAvatarBytes || bytes[0] != 0xff.toByte() || bytes[1] != 0xd8.toByte()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth != AvatarPixels || bounds.outHeight != AvatarPixels) return null
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()
