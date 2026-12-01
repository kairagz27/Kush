package kz.kush

fun main() {
    var blob: String? = null
    var failSave = false
    val storage = object : WorkoutStorage {
        override fun load() = blob
        override fun save(value: String) { check(!failSave); blob = value }
    }
    val bench = LiftSet("bench", 100.0, 5)
    val lighter = LiftSet("bench", 95.0, 6)
    val squat = LiftSet("squat", 110.0, 3)
    val log = WorkoutLog(storage)
    check(runCatching { log.finish(emptyList(), 0) }.isFailure)
    check(log.finish(listOf(bench, lighter), 100).id == 1L)
    check(log.finish(listOf(squat), 200).id == 2L)
    check(log.challengeProgress(100, 200, 3) == 1)
    check(log.challengeProgress(100, 201, 3) == 2)
    check(log.challengeProgress(100, 201, 1) == 1)
    failSave = true
    check(runCatching { log.finish(listOf(bench), 300) }.isFailure)
    check(log.history.size == 2)
    val loaded = WorkoutLog(storage)
    check(loaded.history.map { it.id } == listOf(2L, 1L))
    check(loaded.lastSets("bench") == listOf(bench, lighter))
    check(loaded.bestSet("bench") == bench)
    val exercise = exercises.first()
    check(exercise.matches("жим лежа"))
    check(exercise.matches("Жатып"))
    check(exercise.matches("bench press"))
    check(!exercise.matches("squat"))
    check(runCatching { LiftSet("bench", Double.NaN, 5) }.isFailure)
    check(runCatching { LiftSet("bench", 0.0, 0) }.isFailure)
    println("Kush domain smoke passed")
}
