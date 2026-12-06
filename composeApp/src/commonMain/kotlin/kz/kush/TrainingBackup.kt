package kz.kush

internal const val MaxBackupBytes = 16 * 1024 * 1024
private const val BackupMarker = "KUSH-BACKUP"
private const val BackupVersion = "2"
private const val LegacyStorageMarker = "KUSH-DATA1"
private const val StorageMarker = "KUSH-DATA2"
private const val LatestBackupDate = 253_402_300_799_999L

internal data class TrainingData(
    val history: String? = null,
    val draft: String? = null,
    val library: String = "",
    val weeklyPlan: String = "",
    val programs: String = "",
    val challenges: String = "",
    val liftGoal: String = "",
) {
    fun hasContent(): Boolean = asSections().any { !it.isNullOrEmpty() } &&
        (WorkoutLog(this.asWorkoutStorage()).history.isNotEmpty() || readWorkoutDraft(draft) != null ||
            readLibrary(library).isNotEmpty() || weeklyPlan.isNotEmpty() || readTrainingPrograms(programs).programs.isNotEmpty() ||
            readCustomChallenges(challenges).isNotEmpty() || readLiftGoal(liftGoal) != null)

    private fun asWorkoutStorage(): WorkoutStorage = object : WorkoutStorage {
        override fun load() = history
        override fun save(value: String) = error("Read-only backup data")
    }

    fun readHistory(): List<Workout> = WorkoutLog(asWorkoutStorage()).history

    fun asSections(): List<String?> = listOf(history, draft, library, weeklyPlan, programs, challenges, liftGoal)
}

internal data class TrainingBackupCounts(
    val workouts: Int,
    val draftExercises: Int?,
    val exercises: Int,
    val templates: Int,
    val weeklyDays: Int,
    val programs: Int,
    val challenges: Int,
    val hasLiftGoal: Boolean = false,
)

internal data class TrainingBackup(val createdAt: Long, val data: TrainingData, val counts: TrainingBackupCounts)

internal class UnsupportedTrainingBackup : IllegalArgumentException("Unknown Kush backup version")

internal fun makeTrainingBackup(createdAt: Long, source: TrainingData): String {
    require(createdAt in 0..LatestBackupDate)
    // Local stores from older builds can use older spellings of the same data. Export the current
    // canonical spelling for sections whose legacy readers deliberately skip malformed records.
    val library = readLibrary(source.library)
    val data = source.copy(
        library = serializeLibrary(library),
        weeklyPlan = serializeWeeklyPlan(readWeeklyPlan(source.weeklyPlan, library)),
        programs = serializeTrainingPrograms(readTrainingPrograms(source.programs)),
        challenges = serializeCustomChallenges(readCustomChallenges(source.challenges)),
        liftGoal = serializeLiftGoal(readLiftGoal(source.liftGoal)),
    )
    val raw = encodeSections("$BackupMarker|$BackupVersion|$createdAt", data)
    require(raw.encodeToByteArray().size <= MaxBackupBytes)
    return raw
}

internal fun readTrainingBackup(raw: String): TrainingBackup {
    require(raw.length <= MaxBackupBytes && raw.encodeToByteArray().size <= MaxBackupBytes)
    val end = raw.indexOf('\n')
    require(end in 1..160)
    val header = raw.substring(0, end).split('|')
    require(header.size >= 2 && header[0] == BackupMarker)
    val sectionCount = when (header[1]) {
        "1" -> 6
        BackupVersion -> 7
        else -> throw UnsupportedTrainingBackup()
    }
    require(header.size == sectionCount + 3)
    val timestamp = header[2].toLong().also { require(it in 0..LatestBackupDate) }
    val data = decodeSections(raw, end + 1, header.drop(3))
    val workouts = data.readHistory()
    val draft = data.draft?.let { requireNotNull(readWorkoutDraft(it)) }
    val library = readLibrary(data.library)
    val weekly = readWeeklyPlan(data.weeklyPlan, library)
    val programs = readTrainingPrograms(data.programs)
    val challenges = readCustomChallenges(data.challenges)
    // These legacy readers recover partial local stores. Imported data must round-trip completely.
    require(serializeLibrary(library) == data.library && serializeWeeklyPlan(weekly) == data.weeklyPlan)
    require(data.programs.isEmpty() || serializeTrainingPrograms(programs) == data.programs)
    require(data.challenges.isEmpty() || serializeCustomChallenges(challenges) == data.challenges)
    val goal = readLiftGoal(data.liftGoal)
    require(serializeLiftGoal(goal) == data.liftGoal)
    return TrainingBackup(timestamp, data, TrainingBackupCounts(workouts.size, draft?.exercises?.size,
        library.count { it.kind == LibraryKind.EXERCISE }, library.count { it.kind == LibraryKind.ROUTINE },
        weekly.assignments.size, programs.programs.size + library.count { it.kind == LibraryKind.PROGRAM },
        challenges.size, goal != null))
}

private fun encodeSections(header: String, data: TrainingData): String = buildString {
    val sections = data.asSections()
    append(header)
    sections.forEach { section -> append('|').append(section?.length ?: -1) }
    append('\n')
    sections.forEach { section -> if (section != null) append(section) }
}

private fun decodeSections(raw: String, start: Int, fields: List<String>): TrainingData {
    require(fields.size in 6..7)
    var offset = start
    fun read(index: Int): String? {
        val count = fields[index].toInt()
        if (count == -1 && index < 2) return null
        require(count in 0..(raw.length - offset))
        val value = raw.substring(offset, offset + count)
        offset += count
        return value
    }
    val data = TrainingData(read(0), read(1), requireNotNull(read(2)), requireNotNull(read(3)),
        requireNotNull(read(4)), requireNotNull(read(5)), if (fields.size == 7) requireNotNull(read(6)) else "")
    require(offset == raw.length)
    return data
}

/** All portable data is published in a single durable replacement, including when the draft finishes. */
internal class TrainingDataStorage(
    read: () -> String?,
    private val writeAtomically: (String) -> Unit,
    readOld: () -> TrainingData,
) : ActiveWorkoutStorage {
    var current: TrainingData = read()?.let { stored ->
        val end = stored.indexOf('\n')
        require(end in 1..160)
        val header = stored.substring(0, end).split('|')
        require(header.first() == StorageMarker && header.size == 8 ||
            header.first() == LegacyStorageMarker && header.size == 7)
        decodeSections(stored, end + 1, header.drop(1))
    } ?: readOld()
        private set

    override fun load(): String? = current.history
    override fun save(value: String) = publish(current.copy(history = value))
    override fun loadDraft(): String? = current.draft
    override fun saveDraft(value: String?) = publish(current.copy(draft = value))
    override fun saveCompletedDraft(history: String) = publish(current.copy(history = history, draft = null))

    fun saveLibrary(value: String) = publish(current.copy(library = value))
    fun saveWeeklyPlan(value: String) = publish(current.copy(weeklyPlan = value))
    fun savePrograms(value: String) = publish(current.copy(programs = value))
    fun saveChallenges(value: String) = publish(current.copy(challenges = value))
    fun saveLiftGoal(value: String) = publish(current.copy(liftGoal = value))
    fun restore(backup: TrainingBackup) = publish(backup.data)

    private fun publish(next: TrainingData) {
        if (next == current) return
        writeAtomically(encodeSections(StorageMarker, next))
        current = next
    }
}
