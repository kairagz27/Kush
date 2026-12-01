package kz.kush

/** Move the existing object, including its entire set table, to the hovered exercise's position. */
internal fun <T> List<T>.moveExercise(from: String, to: String, id: (T) -> String): List<T> {
    val source = indexOfFirst { id(it) == from }
    val target = indexOfFirst { id(it) == to }
    if (source < 0 || target < 0 || source == target) return this
    return toMutableList().apply { add(target, removeAt(source)) }
}

internal data class ExerciseSlot(val id: String, val top: Float, val bottom: Float) {
    fun contains(y: Float) = y in top..bottom
    fun distance(y: Float) = maxOf(0f, top - y, y - bottom)
}

/** The gap between two cards belongs to the nearer one, regardless of either card's height. */
internal fun nearestExercise(slots: List<ExerciseSlot>, y: Float) = slots.minByOrNull { it.distance(y) }?.id

/** Signed speed in pixels/second. Bound acceleration outside the visible viewport as well. */
internal fun dragScrollVelocity(y: Float, top: Float, bottom: Float, threshold: Float, maxSpeed: Float): Float {
    val band = minOf(threshold, (bottom - top) / 2)
    if (band <= 0) return 0f
    val lower = ((y - bottom + band) / band).coerceIn(0f, 1f)
    val upper = ((top + band - y) / band).coerceIn(0f, 1f)
    return (lower * lower - upper * upper) * maxSpeed
}
