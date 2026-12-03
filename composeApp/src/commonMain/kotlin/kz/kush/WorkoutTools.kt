package kz.kush

import kotlin.math.abs
import kotlin.math.roundToInt

internal const val defaultSupersetRestSeconds = 60

internal fun nextSupersetGroup(groups: Collection<Int>): Int = (1..Int.MAX_VALUE).first { it !in groups }

internal fun DraftExercise.assignSuperset(group: Int?): DraftExercise = copy(
    supersetGroup = group,
    restSeconds = if (group != null && supersetGroup == null && restSeconds == 0) defaultSupersetRestSeconds else restSeconds,
)

internal fun WorkoutDraft.restAfterSet(exerciseId: String, rowKey: Int): Int {
    val movement = exercises.firstOrNull { it.exercise.id == exerciseId } ?: return 0
    val row = movement.rows.firstOrNull { it.key == rowKey } ?: return 0
    if (!row.checked || row.validLift(exerciseId) == null) return 0
    val group = movement.supersetGroup ?: return movement.restSeconds
    val members = exercises.filter { it.supersetGroup == group }
    if (members.size == 1) return movement.restSeconds
    val round = movement.roundIndex(rowKey) ?: return 0
    val participants = members.mapNotNull { member -> member.workingRows().getOrNull(round)?.let { member to it } }
    if (participants.any { (member, set) -> !set.checked || set.validLift(member.exercise.id) == null }) return 0
    return participants.last().first.restSeconds
}

internal fun WorkoutDraft.setSharesRestRound(exerciseId: String, rowKey: Int, active: ActiveRest): Boolean {
    if (exerciseId == active.exerciseId && rowKey == active.rowKey) return true
    val movement = exercises.firstOrNull { it.exercise.id == exerciseId } ?: return false
    val triggering = exercises.firstOrNull { it.exercise.id == active.exerciseId } ?: return false
    val round = movement.roundIndex(rowKey) ?: return false
    return movement.supersetGroup != null && movement.supersetGroup == triggering.supersetGroup &&
        round == triggering.roundIndex(active.rowKey)
}

private fun DraftExercise.workingRows() = rows.filter { it.type == SetType.WORKING }

private fun DraftExercise.roundIndex(rowKey: Int): Int? = workingRows().indexOfFirst { it.key == rowKey }.takeIf { it >= 0 }

internal fun SetType.title(lang: Language): String = when (this) {
    SetType.WORKING -> lang.words("Жұмыс тәсілі", "Рабочий", "Working")
    SetType.WARMUP -> lang.words("Қыздыру", "Разминочный", "Warm-up")
    SetType.DROP -> lang.words("Дроп-сет", "Дроп-сет", "Drop set")
}

internal fun LiftSet.historyLabel(lang: Language): String = buildString {
    append("${displayWeight(weightKg)} × $reps")
    if (type != SetType.WORKING) append(" · ${type.title(lang)}")
    if (rir != null) append(" · ${lang.words("Қор: $rir", "RIR: $rir", "RIR: $rir")}")
}

internal fun trainingVolumePolicy(lang: Language): String = lang.words(
    "Көлемге жұмыс тәсілдері мен дроп-сеттер кіреді (салмақ × қайталау). Қыздыру тарихта сақталады. Рекордтар мен ұсыныстар тек жұмыс тәсілдерін қолданады.",
    "В объём входят рабочие подходы и дроп-сеты (вес × повторы). Разминка сохраняется в истории. Рекорды и подсказки учитывают только рабочие подходы.",
    "Volume is weight × reps for working sets and drop sets. Warm-ups stay in history. Records and suggestions use working sets only.",
)

internal data class PlateStock(val weightKg: Double, val countPerSide: Int)

internal data class BarbellLoad(val totalKg: Double, val platesPerSide: List<PlateStock>)

internal data class PlateLoads(val exact: BarbellLoad?, val below: BarbellLoad?, val above: BarbellLoad?)

internal fun parsePlateWeight(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()
    ?.takeIf { plateWeightUnits(it) != null }

private const val unitsPerKg = 100
private const val maxLoadUnits = 2000 * unitsPerKg

private fun plateWeightUnits(value: Double): Int? {
    if (!value.isFinite() || value !in 0.0..2000.0) return null
    val scaled = value * unitsPerKg
    return scaled.roundToInt().takeIf { abs(scaled - it) < 0.000001 }
}

internal fun calculatePlateLoads(barKg: Double, targetKg: Double, available: List<PlateStock>): PlateLoads? {
    val bar = plateWeightUnits(barKg) ?: return null
    val target = plateWeightUnits(targetKg) ?: return null
    val stock = sortedPlateStock(available) ?: return null
    val largestPlate = stock.lastOrNull()?.first ?: 0
    // The nearest higher load cannot overshoot one largest plate: removing one of its plates would give a nearer load.
    val maxPerSide = minOf((maxLoadUnits - bar) / 2, (target - bar).coerceAtLeast(0) / 2 + largestPlate)
    val unavailable = Int.MAX_VALUE
    var minCounts = IntArray(maxPerSide + 1) { unavailable }.apply { this[0] = 0 }
    val usedByStage = ArrayList<IntArray>(stock.size)
    for ((weight, count) in stock) {
        val nextCounts = minCounts.copyOf()
        val used = IntArray(maxPerSide + 1)
        for (load in minCounts.indices) {
            if (minCounts[load] == unavailable) continue
            for (take in 1..minOf(count, (maxPerSide - load) / weight)) {
                val nextLoad = load + take * weight
                val cost = minCounts[load] + take
                if (cost <= nextCounts[nextLoad]) {
                    nextCounts[nextLoad] = cost
                    used[nextLoad] = take
                }
            }
        }
        minCounts = nextCounts
        usedByStage += used
    }
    fun loadAt(units: Int): BarbellLoad {
        var remaining = units
        val plates = buildList {
            for (stage in stock.indices.reversed()) {
                val count = usedByStage[stage][remaining]
                val weight = stock[stage].first
                if (count > 0) add(PlateStock(weight.toDouble() / unitsPerKg, count))
                remaining -= count * weight
            }
        }
        return BarbellLoad((bar + 2 * units).toDouble() / unitsPerKg, plates)
    }
    var below: Int? = null
    for (side in minCounts.indices) {
        if (minCounts[side] == unavailable) continue
        val total = bar + 2 * side
        if (total == target) return PlateLoads(loadAt(side), null, null)
        if (total > target) return PlateLoads(null, below?.let(::loadAt), loadAt(side))
        below = side
    }
    return PlateLoads(null, below?.let(::loadAt), null)
}

private fun sortedPlateStock(available: List<PlateStock>): List<Pair<Int, Int>>? {
    val counts = mutableMapOf<Int, Int>()
    for (plate in available) {
        val weight = plateWeightUnits(plate.weightKg)?.takeIf { it > 0 } ?: return null
        if (plate.countPerSide !in 0..20) return null
        if (plate.countPerSide > 0) counts[weight] = (counts[weight] ?: 0) + plate.countPerSide
    }
    return counts.toList().sortedBy { it.first }
}
