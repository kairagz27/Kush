package kz.kush

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun HomeChallenges(
    lang: Language, challenges: List<CustomChallenge>, history: List<Workout>, now: Long, onOpen: () -> Unit,
) {
    val highlighted = relevantHomeChallenges(challenges, history, now)
    if (highlighted.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        highlighted.forEach { challenge -> HomeChallengeCard(lang, challenge, history, now, onOpen) }
    }
}

internal fun relevantHomeChallenges(
    challenges: List<CustomChallenge>, history: List<Workout>, now: Long,
): List<CustomChallenge> {
    val ordered = challenges.sortedWith(compareByDescending<CustomChallenge> { it.createdAt }.thenByDescending { it.id })
    val latest = ordered.firstOrNull() ?: return emptyList()
    fun active(item: CustomChallenge) = now in item.createdAt until item.deadline && item.progress(history, now) < item.target
    val otherActive = if (active(latest)) null else ordered.drop(1).firstOrNull(::active)
    return listOfNotNull(latest, otherActive)
}

@Composable
private fun HomeChallengeCard(
    lang: Language, challenge: CustomChallenge, history: List<Workout>, now: Long, onOpen: () -> Unit,
) {
    val progress = challenge.progress(history, now)
    val status = when {
        progress >= challenge.target -> lang.words("Орындалды", "Выполнен", "Completed")
        now >= challenge.deadline -> lang.words("Мерзімі аяқталды", "Срок истёк", "Ended")
        else -> lang.words("Белсенді", "Активен", "In progress")
    }
    val scheme = MaterialTheme.colorScheme
    val action = lang.words("Барлық сынақтарды ашу", "Открыть все челленджи", "Open all challenges")
    OutlinedCard(
        onClick = onOpen, shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = action },
        colors = CardDefaults.outlinedCardColors(containerColor = scheme.surface),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(lang.words("Өз сынағым", "Свой челлендж", "Personal challenge"), Modifier.weight(1f),
                    color = scheme.onSurfaceVariant, fontSize = 12.sp)
                Text(status, color = scheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
                Text("›", fontSize = 19.sp)
            }
            Text(challenge.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 21.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LinearProgressIndicator(progress = { progress.toFloat() / challenge.target },
                    modifier = Modifier.weight(1f).height(4.dp), color = scheme.onSurface, trackColor = scheme.outline)
                Text("$progress / ${challenge.target}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
