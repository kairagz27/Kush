package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import platform.Foundation.*

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun DetailBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

internal actual fun formatWorkoutDate(epochMillis: Long, lang: Language): String =
    NSDateFormatter().apply {
        dateStyle = NSDateFormatterMediumStyle
        timeStyle = NSDateFormatterShortStyle
        locale = NSLocale(localeIdentifier = lang.localeTag())
    }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0))
