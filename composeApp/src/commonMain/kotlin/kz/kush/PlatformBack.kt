package kz.kush

import androidx.compose.runtime.Composable

@Composable
internal expect fun DetailBackHandler(enabled: Boolean, onBack: () -> Unit)

internal expect fun formatWorkoutDate(epochMillis: Long, lang: Language): String

internal fun Language.localeTag() = when (this) {
    Language.KK -> "kk-KZ"
    Language.RU -> "ru-KZ"
    Language.EN -> "en-US"
}
