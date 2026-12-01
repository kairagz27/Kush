package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TemplateRemovalTest {
    @Test fun removesOneTemplateByIdAndUnlinksFromEveryProgram() {
        val removed = LibraryEntry("local-1", LibraryKind.ROUTINE, "Same name", listOf("bench"))
        val retained = LibraryEntry("local-2", LibraryKind.ROUTINE, "Same name", listOf("squat"))
        val p1 = LibraryEntry("local-3", LibraryKind.PROGRAM, "P1", listOf(removed.id, retained.id, removed.id))
        val p2 = LibraryEntry("local-4", LibraryKind.PROGRAM, "P2", listOf(removed.id))
        val custom = LibraryEntry("local-5", LibraryKind.EXERCISE, "Custom")
        val result = removeSavedTemplate(listOf(removed, p1, retained, p2, custom), removed.id)
        assertEquals(listOf(p1.copy(items = listOf(retained.id)), retained, p2.copy(items = emptyList()), custom), result)
    }

    @Test fun missingOrNonTemplateIdHasNoChangesToSave() {
        val program = LibraryEntry("local-1", LibraryKind.PROGRAM, "P", listOf("local-404"))
        val records = listOf(program)
        assertNull(removeSavedTemplate(records, program.id))
        assertNull(removeSavedTemplate(records, "local-404"))
    }
}
