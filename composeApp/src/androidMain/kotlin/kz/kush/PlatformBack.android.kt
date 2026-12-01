package kz.kush

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
internal actual fun DetailBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

internal actual fun formatWorkoutDate(epochMillis: Long, lang: Language): String =
    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT,
        java.util.Locale.forLanguageTag(lang.localeTag())).format(java.util.Date(epochMillis))
