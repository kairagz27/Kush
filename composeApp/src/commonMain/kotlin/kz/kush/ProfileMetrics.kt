package kz.kush

internal enum class ProfileMetric {
    VOLUME, WORKOUTS, SETS;

    fun title(lang: Language): String = when (this) {
        VOLUME -> lang.words("Көлем", "Объём", "Volume")
        WORKOUTS -> lang.words("Жаттығулар", "Тренировки", "Workouts")
        SETS -> lang.words("Тәсілдер", "Подходы", "Sets")
    }
}

internal data class ProfileTotals(val volume: Double = 0.0, val workouts: Int = 0, val sets: Int = 0) {
    fun value(metric: ProfileMetric): Double = when (metric) {
        ProfileMetric.VOLUME -> volume
        ProfileMetric.WORKOUTS -> workouts.toDouble()
        ProfileMetric.SETS -> sets.toDouble()
    }
}

internal data class ProfileMetrics(val total: ProfileTotals, val days: List<ProfileTotals>)

internal fun computeProfileMetrics(history: List<Workout>, now: Long): ProfileMetrics {
    val days = MutableList(7) { ProfileTotals() }
    var total = ProfileTotals()
    val first = now / DayMs - 6
    for (workout in history.filter { it.finishedAt in 0..now && it.sets.isNotEmpty() }.distinctBy { it.id }) {
        val volume = workout.sets.sumOf { it.weightKg * it.reps }
        fun ProfileTotals.add() = ProfileTotals(volume = this.volume + volume, workouts = workouts + 1, sets = sets + workout.sets.size)
        total = total.add()
        val index = workout.finishedAt / DayMs - first
        if (index in 0L..6L) days[index.toInt()] = days[index.toInt()].add()
    }
    return ProfileMetrics(total, days)
}
