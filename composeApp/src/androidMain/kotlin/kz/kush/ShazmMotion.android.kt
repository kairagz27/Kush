package kz.kush

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

@Composable
internal actual fun rememberShazmMotion(): ShazmMotion {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resolver = LocalContext.current.contentResolver
    val durationScale = Settings.Global.ANIMATOR_DURATION_SCALE
    fun reduceMotion() = Settings.Global.getFloat(resolver, durationScale, 1f) <= 0f
    var reduced by remember(resolver) { mutableStateOf(reduceMotion()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = reduceMotion()
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(durationScale), false, observer)
        reduced = reduceMotion()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return ShazmMotion(lifecycleState.isAtLeast(Lifecycle.State.RESUMED), reduced)
}
