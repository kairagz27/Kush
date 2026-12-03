package kz.kush

import platform.Foundation.NSBundle

internal actual fun installedBuildVersion(): String {
    val bundle = NSBundle.mainBundle
    val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: kushPreviewVersion
    val build = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String
    return if (build == null) version else "$version ($build)"
}
