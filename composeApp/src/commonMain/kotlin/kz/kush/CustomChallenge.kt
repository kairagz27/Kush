package kz.kush

internal data class CustomChallenge(val id: Long, val name: String, val target: Int, val days: Int, val createdAt: Long) {
    val deadline: Long get() = createdAt + days * DayMs

    fun progress(history: List<Workout>, now: Long): Int =
        history.asSequence()
            .filter { it.finishedAt >= createdAt && it.finishedAt < deadline && it.finishedAt <= now && it.sets.isNotEmpty() }
            .distinctBy { it.id }.take(target).count()
}

private fun cleanChallengeName(input: String): String =
    cleanLibraryName(input.map { if (it.isISOControl()) ' ' else it }.joinToString("")).trim()

private fun validChallenge(challenge: CustomChallenge): Boolean =
    challenge.id > 0 && challenge.name.isNotBlank() && challenge.name == cleanChallengeName(challenge.name) &&
        challenge.target in 1..99 && challenge.days in 1..365 &&
        challenge.createdAt in 0..(Long.MAX_VALUE - challenge.days * DayMs)

internal fun newCustomChallenge(
    entries: List<CustomChallenge>, name: String, target: Int, days: Int, now: Long,
): CustomChallenge? {
    val top = entries.maxOfOrNull { it.id }?.coerceAtLeast(0L) ?: 0L
    if (top == Long.MAX_VALUE) return null
    return CustomChallenge(top + 1, cleanChallengeName(name), target, days, now).takeIf(::validChallenge)
}

internal fun serializeCustomChallenges(entries: List<CustomChallenge>): String =
    entries.filter(::validChallenge).distinctBy { it.id }.joinToString("\n", prefix = "KUSH-C1\n") {
        "${it.id}|${it.createdAt}|${it.target}|${it.days}|${it.name}"
    }

internal fun readCustomChallenges(raw: String): List<CustomChallenge> {
    val lines = raw.lineSequence()
    if (lines.firstOrNull() != "KUSH-C1") return emptyList()
    return lines.drop(1).mapNotNull { line ->
        val p = line.split('|')
        if (p.size != 5) return@mapNotNull null
        val id = p[0].toLongOrNull() ?: return@mapNotNull null
        val stamp = p[1].toLongOrNull() ?: return@mapNotNull null
        val target = p[2].toIntOrNull() ?: return@mapNotNull null
        val days = p[3].toIntOrNull() ?: return@mapNotNull null
        CustomChallenge(id, p[4], target, days, stamp).takeIf(::validChallenge)
    }.distinctBy { it.id }.toList()
}
