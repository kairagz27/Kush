package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationState.UIApplicationStateActive
import platform.UIKit.UIApplicationWillResignActiveNotification

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberShazmMotion(): ShazmMotion {
    val application = UIApplication.sharedApplication
    var foreground by remember { mutableStateOf(application.applicationState == UIApplicationStateActive) }
    var reduced by remember { mutableStateOf(UIAccessibilityIsReduceMotionEnabled()) }
    DisposableEffect(application) {
        val center = NSNotificationCenter.defaultCenter
        val queue = NSOperationQueue.mainQueue
        val activeObserver = center.addObserverForName(
            UIApplicationDidBecomeActiveNotification, application, queue,
        ) { foreground = true }
        val inactiveObserver = center.addObserverForName(
            UIApplicationWillResignActiveNotification, application, queue,
        ) { foreground = false }
        val motionObserver = center.addObserverForName(
            UIAccessibilityReduceMotionStatusDidChangeNotification, null, queue,
        ) { reduced = UIAccessibilityIsReduceMotionEnabled() }
        foreground = application.applicationState == UIApplicationStateActive
        reduced = UIAccessibilityIsReduceMotionEnabled()
        onDispose {
            center.removeObserver(activeObserver)
            center.removeObserver(inactiveObserver)
            center.removeObserver(motionObserver)
        }
    }
    return ShazmMotion(foreground, reduced)
}
