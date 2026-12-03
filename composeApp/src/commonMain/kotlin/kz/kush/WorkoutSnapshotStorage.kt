package kz.kush

/** Publishes the workout history and active draft as a single replaceable file. */
internal class WorkoutSnapshotStorage(
    readFile: () -> String?,
    private val replaceFile: (String) -> Unit,
    readLegacyHistory: () -> String?,
) : ActiveWorkoutStorage {
    private data class Snapshot(val history: String?, val draft: String?)

    private var current = readFile()?.let(::decode) ?: Snapshot(readLegacyHistory(), null)

    override fun load(): String? = current.history
    override fun loadDraft(): String? = current.draft
    override fun save(value: String) = replace(current.copy(history = value))
    override fun saveDraft(value: String?) = replace(current.copy(draft = value))
    override fun saveCompletedDraft(history: String) = replace(Snapshot(history, null))

    private fun replace(next: Snapshot) {
        replaceFile("KUSH-S1|${next.history?.length ?: -1}|${next.draft?.length ?: -1}\n" +
            next.history.orEmpty() + next.draft.orEmpty())
        current = next
    }

    private fun decode(value: String): Snapshot {
        val separator = value.indexOf('\n')
        check(separator >= 0) { "Invalid workout snapshot" }
        val metadata = value.substring(0, separator).split('|')
        check(metadata.size == 3 && metadata[0] == "KUSH-S1") { "Unknown workout snapshot format" }
        val historyLength = metadata[1].toInt()
        val draftLength = metadata[2].toInt()
        val payload = value.substring(separator + 1)
        val draftOffset = historyLength.coerceAtLeast(0)
        check(historyLength >= -1 && draftLength >= -1 && draftOffset <= payload.length &&
            draftLength.coerceAtLeast(0) == payload.length - draftOffset) { "Incomplete workout snapshot" }
        return Snapshot(
            history = if (historyLength < 0) null else payload.substring(0, draftOffset),
            draft = if (draftLength < 0) null else payload.substring(draftOffset),
        )
    }
}
