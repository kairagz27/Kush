package kz.kush

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal fun parseHistoryDate(value: String): Long? {
    val date = value.trim()
    if (!date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) return null
    val year = date.substring(0, 4).toInt()
    val month = date.substring(5, 7).toInt()
    val day = date.substring(8, 10).toInt()
    if (year !in 1969..9999 || month !in 1..12 || day !in 1..31) return null

    fun leapYearsThrough(year: Int) = year / 4 - year / 100 + year / 400
    val monthOffsets = listOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val leapDay = if (month > 2 && leapYearsThrough(year) > leapYearsThrough(year - 1)) 1 else 0
    val epochDay = (year - 1970) * 365L + leapYearsThrough(year - 1) - leapYearsThrough(1969) +
        monthOffsets[month - 1] + leapDay + day - 1
    return epochDay.takeIf { trainingDateIso(it) == date }
}

internal fun correctedWorkoutDate(
    value: String,
    previous: Long,
    now: Long,
    utcOffsetMillis: (Long) -> Int,
): Long? {
    val requestedDay = parseHistoryDate(value) ?: return null
    val previousOffset = utcOffsetMillis(previous)
    if (localTrainingDay(previous, previousOffset) == requestedDay) return previous

    // Keep the local time of day when the date changes, using the offset on the new date.
    val localTimeOfDay = (previous.mod(DayMs) + previousOffset).mod(DayMs)
    val localTime = requestedDay * DayMs + localTimeOfDay
    val firstEstimate = localTime - utcOffsetMillis(localTime)
    val adjusted = localTime - utcOffsetMillis(firstEstimate)
    return adjusted.takeIf {
        it in 0L..now && localTrainingDay(it, utcOffsetMillis(it)) == requestedDay
    }
}

private data class HistorySetInput(
    val index: Int,
    val original: LiftSet,
    val exerciseId: String = original.exerciseId,
    val weight: String = original.editableWeight,
    val reps: String = original.reps.toString(),
    val type: SetType = original.type,
    val rir: String = original.rir?.toString().orEmpty(),
) {
    val weightKg get() = if (weight == original.editableWeight) original.weightKg else readWorkoutWeight(weight)
    val repCount get() = if (reps == original.reps.toString()) original.reps else readWorkoutReps(reps)
    val repetitionsInReserve get() = rir.trim().toIntOrNull()?.takeIf { it in 0..99 }
    val validRir get() = rir.isBlank() || repetitionsInReserve != null

    fun toSet(): LiftSet? {
        val kg = weightKg ?: return null
        val count = repCount ?: return null
        if (!validRir) return null
        return LiftSet(exerciseId, kg, count, type, repetitionsInReserve,
            original.shazmTarget.takeIf { exerciseId == original.exerciseId && type == SetType.WORKING })
    }
}

private val LiftSet.editableWeight: String
    get() = if (weightKg <= 2000) displayWeight(weightKg) else weightKg.toString()

private sealed interface HistoryDeletion {
    data object Workout : HistoryDeletion
    data class Set(val index: Int) : HistoryDeletion
}

@Composable
internal fun WorkoutHistoryEditor(
    lang: Language,
    workout: Workout,
    inventory: List<Exercise>,
    now: Long,
    utcOffsetMillis: (Long) -> Int,
    close: () -> Unit,
    save: (String, Long, List<LiftSet>) -> Boolean,
    delete: () -> Boolean,
) {
    var title by remember { mutableStateOf(workout.title.orEmpty()) }
    val originalDate = remember(workout.finishedAt) {
        trainingDateIso(localTrainingDay(workout.finishedAt, utcOffsetMillis(workout.finishedAt)))
    }
    var date by remember { mutableStateOf(originalDate) }
    var rows by remember { mutableStateOf(workout.sets.mapIndexed { index, lift -> HistorySetInput(index, lift) }) }
    var pickingExercise by remember { mutableStateOf<Int?>(null) }
    var deletion by remember { mutableStateOf<HistoryDeletion?>(null) }
    var saveAttempted by remember { mutableStateOf(false) }
    var storageError by remember { mutableStateOf(false) }
    val editScroll = rememberScrollState()
    val pickScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val finishedAt = if (date.trim() == originalDate) workout.finishedAt
        else correctedWorkoutDate(date, workout.finishedAt, now, utcOffsetMillis)
    val titleError = if (title.length > 100) lang.words("100 таңбаға дейін.", "До 100 символов.", "Use up to 100 characters.") else null
    val dateError = if (finishedAt == null && (saveAttempted || date.length == 10)) lang.words(
        "Өткен немесе бүгінгі күнді ЖЖЖЖ-АА-КК түрінде енгізіңіз.",
        "Укажите сегодняшнюю или прошедшую дату в формате ГГГГ-ММ-ДД.",
        "Enter today or an earlier date in YYYY-MM-DD format.",
    ) else null

    fun updateRow(next: HistorySetInput) {
        rows = rows.map { if (it.index == next.index) next else it }
    }

    if (pickingExercise != null) {
        val selectedRow = rows.first { it.index == pickingExercise }
        var query by remember(selectedRow.index) { mutableStateOf("") }
        LaunchedEffect(selectedRow.index) { pickScroll.scrollTo(0) }
        KushSheet(lang.words("Жаттығуды таңдау", "Выбрать упражнение", "Choose exercise"), { pickingExercise = null }, pickScroll) {
            HistoryEditorField(
                query,
                { query = it },
                lang.words("Іздеу", "Поиск", "Search"),
                Modifier.fillMaxWidth(),
            )
            val results = inventory.filter {
                it.name(lang).contains(query.trim(), ignoreCase = true) ||
                    it.id.contains(query.trim(), ignoreCase = true)
            }
            if (results.isEmpty()) Text(lang.words("Жаттығу табылмады.", "Упражнение не найдено.", "No exercise found."))
            results.forEach { exercise ->
                TextButton(onClick = {
                    updateRow(selectedRow.copy(exerciseId = exercise.id))
                    pickingExercise = null
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(exercise.name(lang)) }
            }
        }
    } else {
        val editorTitle = lang.words("Жаттығуды өңдеу", "Редактировать тренировку", "Edit workout")
        KushSheet(editorTitle, close, editScroll) {
            Column(Modifier.fillMaxWidth().imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                HistoryEditorField(title, { title = it.take(101) }, lang.words("Атауы", "Название", "Title"),
                    Modifier.fillMaxWidth(), error = titleError)
                HistoryEditorField(date, { date = it.take(10) },
                    lang.words("Күні · ЖЖЖЖ-АА-КК", "Дата · ГГГГ-ММ-ДД", "Date · YYYY-MM-DD"),
                    Modifier.fillMaxWidth(), error = dateError)
                rows.forEachIndexed { position, row ->
                    key(row.index) {
                        HorizontalDivider()
                        HistorySetEditor(lang, position + 1, row, inventory, saveAttempted,
                            update = ::updateRow, chooseExercise = { pickingExercise = row.index },
                            remove = {
                                deletion = if (rows.size == 1) HistoryDeletion.Workout else HistoryDeletion.Set(row.index)
                            })
                    }
                }
                if (storageError) WorkoutSaveError(lang)
                if (saveAttempted && rows.any { it.toSet() == null }) {
                    Text(lang.words("Жоғарыдағы тәсіл деректерін түзетіңіз.", "Исправьте данные подходов выше.",
                        "Correct the set details above."), color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        saveAttempted = true
                        storageError = false
                        val sets = rows.mapNotNull(HistorySetInput::toSet)
                        if (titleError != null || finishedAt == null) {
                            scope.launch { editScroll.animateScrollTo(0) }
                        } else if (sets.size == rows.size) {
                            if (save(title, finishedAt, sets)) close() else storageError = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save-history-workout"),
                ) { Text(lang.words("Өзгерістерді сақтау", "Сохранить изменения", "Save changes")) }
                TextButton(onClick = { deletion = HistoryDeletion.Workout }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text(lang.words("Жаттығуды жою", "Удалить тренировку", "Delete workout"))
                }
                TextButton(onClick = close, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(lang.words("Бас тарту", "Отмена", "Cancel"))
                }
            }
        }
    }

    deletion?.let { target ->
        val wholeWorkout = target == HistoryDeletion.Workout
        AlertDialog(
            onDismissRequest = { deletion = null },
            title = { Text(if (wholeWorkout) lang.words("Жаттығуды жою керек пе?", "Удалить тренировку?", "Delete workout?")
                else lang.words("Тәсілді жою керек пе?", "Удалить подход?", "Delete set?")) },
            text = {
                Text(when {
                    !wholeWorkout -> lang.words(
                        "Өзгерістерді сақтағаннан кейін тәсіл тарихтан жойылады.",
                        "Подход исчезнет из истории после сохранения изменений.",
                        "The set will be removed from history when you save the changes.",
                    )
                    workout.programOccurrenceKey != null -> lang.words(
                        "Жаттығу тарихтан жойылып, жоспарланған күн қайта қолжетімді болады.",
                        "Тренировка исчезнет из истории, и запланированный день снова станет доступен.",
                        "The workout will be removed from history and its scheduled day will open again.",
                    )
                    else -> lang.words("Жаттығу тарихтан жойылады.", "Тренировка исчезнет из истории.",
                        "The workout will be removed from history.")
                })
            },
            confirmButton = {
                TextButton(onClick = {
                    deletion = null
                    when (target) {
                        HistoryDeletion.Workout -> if (delete()) close() else storageError = true
                        is HistoryDeletion.Set -> rows = rows.filterNot { it.index == target.index }
                    }
                }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text(lang.words("Жою", "Удалить", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletion = null }) { Text(lang.words("Бас тарту", "Отмена", "Cancel")) }
            },
        )
    }
}

@Composable
private fun HistorySetEditor(
    lang: Language,
    number: Int,
    row: HistorySetInput,
    inventory: List<Exercise>,
    saveAttempted: Boolean,
    update: (HistorySetInput) -> Unit,
    chooseExercise: () -> Unit,
    remove: () -> Unit,
) {
    var typesOpen by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(lang.words("Тәсіл $number", "Подход $number", "Set $number"), style = MaterialTheme.typography.titleMedium)
        val exerciseName = inventory.firstOrNull { it.id == row.exerciseId }?.name(lang) ?: row.exerciseId
        OutlinedButton(onClick = chooseExercise, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(exerciseName)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val weightError = row.weightKg == null && (saveAttempted || row.weight.isNotBlank())
            val repsError = row.repCount == null && (saveAttempted || row.reps.isNotBlank())
            HistoryEditorField(row.weight, { update(row.copy(weight = it)) }, lang.words("Салмақ", "Вес, кг", "Weight"),
                Modifier.weight(1f), KeyboardType.Decimal,
                error = if (weightError) lang.words("0–2000 кг", "0–2000 кг", "0–2000 kg") else null)
            HistoryEditorField(row.reps, { update(row.copy(reps = it)) }, lang.words("Қайталау", "Повторения", "Reps"),
                Modifier.weight(1f).testTag("history-set-$number-reps"), KeyboardType.Number,
                error = if (repsError) "1–1000" else null)
            HistoryEditorField(row.rir, { update(row.copy(rir = it)) }, "RIR", Modifier.weight(1f),
                KeyboardType.Number, error = if (row.validRir) null else "0–99")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box {
                TextButton(onClick = { typesOpen = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text(row.type.title(lang)) }
                DropdownMenu(expanded = typesOpen, onDismissRequest = { typesOpen = false }) {
                    SetType.entries.forEach { type ->
                        DropdownMenuItem(text = { Text(type.title(lang)) }, onClick = {
                            update(row.copy(type = type))
                            typesOpen = false
                        })
                    }
                }
            }
            TextButton(onClick = remove, modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text(lang.words("Тәсілді жою", "Удалить подход", "Delete set"))
            }
        }
    }
}

@Composable
private fun HistoryEditorField(
    value: String,
    change: (String) -> Unit,
    label: String,
    modifier: Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    error: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = change,
        modifier = modifier,
        label = { Text(label, maxLines = 1) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = true,
        isError = error != null,
        supportingText = if (error == null) null else ({ Text(error) }),
    )
}
