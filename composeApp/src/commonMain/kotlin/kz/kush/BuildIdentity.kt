package kz.kush

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

internal expect fun installedBuildVersion(): String

@Composable
internal fun BuildIdentityBadge(lang: Language) {
    val label = lang.t("Нұсқа", "Версия", "Version")
    Text(
        "$label ${installedBuildVersion()} · $kushBuildCommit",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
