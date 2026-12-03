package kz.kush

internal fun remainingRestSeconds(deadline: Long, now: Long): Long {
    val remainingMillis = (deadline - now).coerceAtLeast(0L)
    return remainingMillis / 1000L + if (remainingMillis % 1000L == 0L) 0L else 1L
}
