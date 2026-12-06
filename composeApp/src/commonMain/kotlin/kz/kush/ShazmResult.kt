package kz.kush

internal enum class ShazmEffort { EASY, RIGHT, HARD }

internal fun readStoredSetTarget(kg: String, reps: String): SetTarget? =
    if (kg.isEmpty() && reps.isEmpty()) null else requireNotNull(SetTarget.read(kg, reps))
