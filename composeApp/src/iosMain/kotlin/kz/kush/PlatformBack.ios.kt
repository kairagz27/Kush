package kz.kush

import androidx.compose.runtime.Composable
import platform.Foundation.*

@Composable
internal actual fun DetailBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

internal actual fun formatWorkoutDate(epochMillis: Long, lang: Language): String =
    NSDateFormatter().apply {
        dateStyle = NSDateFormatterMediumStyle
        timeStyle = NSDateFormatterShortStyle
        locale = NSLocale(localeIdentifier = lang.localeTag())
    }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0))
