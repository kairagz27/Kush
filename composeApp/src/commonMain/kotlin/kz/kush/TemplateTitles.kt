package kz.kush

/** Stable source identity, not a translated string. */
internal data class PresetTitleRef(val familyId: String, val dayId: String) {
    fun token() = "$familyId/$dayId"
}

private data class TitleSource(val ref: PresetTitleRef, val title: ProgramLabel, val exerciseIds: List<String>)

private val titleSources by lazy {
    presetPrograms.flatMap { program ->
        templateDays(program).map { day ->
            TitleSource(PresetTitleRef(program.id, day.id), day.title, day.lifts.map { it.exerciseId })
        }
    }
}

private val titlesByRef by lazy { titleSources.associate { it.ref to it.title } }

internal fun readPresetTitleRef(token: String?): PresetTitleRef? {
    val parts = token?.split('/') ?: return null
    if (parts.size != 2) return null
    return PresetTitleRef(parts[0], parts[1]).takeIf(titlesByRef::containsKey)
}

internal fun LibraryEntry.effectiveTemplateTitleRef(): PresetTitleRef? {
    if (kind != LibraryKind.ROUTINE || personalTemplateTitle) return null
    if (templateTitleRef != null) return templateTitleRef.takeIf(titlesByRef::containsKey)
    // Old builds did not store a source. Only infer it if both an exact title
    // in a known locale and the full exercise-ID set identify a single day.
    // Reordering an unchanged preset was possible on older versions.
    val ids = routinePlan().map { it.exerciseId }
    return titleSources.singleOrNull { candidate ->
        candidate.exerciseIds.size == ids.size && candidate.exerciseIds.toSet() == ids.toSet() &&
            Language.entries.any { lang -> candidate.title.text(lang) == label }
    }?.ref
}

internal fun LibraryEntry.visibleLabel(lang: Language): String =
    effectiveTemplateTitleRef()?.let(titlesByRef::get)?.text(lang) ?: label
