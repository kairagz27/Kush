package kz.kush

/** Null means no valid saved template matched; no persistence should occur. */
internal fun removeSavedTemplate(entries: List<LibraryEntry>, routineId: String): List<LibraryEntry>? {
    if (entries.none { it.kind == LibraryKind.ROUTINE && it.id == routineId }) return null
    return entries.mapNotNull { entry ->
        when {
            entry.kind == LibraryKind.ROUTINE && entry.id == routineId -> null
            entry.kind == LibraryKind.PROGRAM && routineId in entry.items ->
                entry.copy(items = entry.items.filterNot { it == routineId })
            else -> entry
        }
    }
}
