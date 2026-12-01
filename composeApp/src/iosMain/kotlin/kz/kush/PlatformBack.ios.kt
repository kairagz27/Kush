package kz.kush
import androidx.compose.runtime.Composable

@Composable
internal actual fun DetailBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

internal actual fun formatWorkoutDate(epochMillis: Long, lang: Language): String =
    platform.Foundation.NSDateFormatter().apply {
        dateStyle = platform.Foundation.NSDateFormatterMediumStyle
        timeStyle = platform.Foundation.NSDateFormatterShortStyle
        locale = platform.Foundation.NSLocale(localeIdentifier = lang.localeTag())
    }.stringFromDate(platform.Foundation.NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0))
