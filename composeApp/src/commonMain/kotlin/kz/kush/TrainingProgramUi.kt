package kz.kush

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private fun programTitle(lang: Language) = lang.words("Көп апталық бағдарламалар", "Многонедельные программы", "Multi-week programs")

private fun weekLabel(lang: Language, index: Int, total: Int) =
    lang.words("${index + 1}/$total апта", "Неделя ${index + 1} из $total", "Week ${index + 1} of $total")

internal fun programDayLabel(lang: Language, day: Int) = lang.words("${day + 1}-күн", "День ${day + 1}", "Day ${day + 1}")

private fun deloadLabel(lang: Language) = lang.words("Жеңілдетілген апта", "Разгрузочная неделя", "Deload week")

private fun restLabel(lang: Language) = lang.words("Демалыс күні", "День отдыха", "Rest day")

private fun doneLabel(lang: Language) = lang.words("Аяқталды", "Завершено", "Completed")

private fun skippedLabel(lang: Language) = lang.words("Өткізілді", "Пропущено", "Skipped")

private fun startWorkoutLabel(lang: Language) = lang.words("Бүгінгі жаттығуды бастау", "Начать сегодняшнюю тренировку", "Start today's workout")

private fun trainingDate(date: Long, lang: Language): String {
    val weekday = PlanWeekday.entries[(date + 3).mod(7L).toInt()].short.text(lang)
    return "$weekday · ${trainingDateIso(date)}"
}

@Composable
internal fun TrainingProgramHome(
    lang: Language, state: TrainingPrograms, today: Long, openPrograms: () -> Unit,
    startWorkout: (ProgramWorkout) -> Unit, completedOccurrences: Set<String> = emptySet(),
    availableExerciseIds: Set<String>? = null, featuredOccurrenceKey: String? = null,
) {
    val program = state.active
    val week = program?.currentWeek(today)
    val scheme = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = .55f))) {
        Column(Modifier.padding(horizontal = 17.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            LibrarySheetRow(program?.name ?: programTitle(lang), when {
                program == null -> lang.words("Жеке апталары мен жүктемелері бар жоспар", "План с отдельными неделями и нагрузками", "Plan separate weeks and loads")
                week == null -> {
                    val first = program.startsOn
                    if (first != null && today < first) trainingDate(first, lang)
                    else lang.words("Бағдарлама мерзімі аяқталды", "Срок программы истёк", "Program schedule ended")
                }
                program.weeks[week].deload -> weekLabel(lang, week, program.weeks.size) + " · " + deloadLabel(lang)
                else -> weekLabel(lang, week, program.weeks.size)
            }, onClick = openPrograms)
            if (program != null && week != null) {
                val planned = program.workoutsOn(today)
                val available = planned.filterNot { it.occurrenceKey in completedOccurrences }
                if (available.isEmpty()) {
                    val original = program.slots.firstOrNull { program.originalDate(it) == today }
                    val originalStatus = original?.let { slotStatus(lang, program, it, completedOccurrences) }.orEmpty()
                    val status = when {
                        planned.isNotEmpty() -> doneLabel(lang)
                        originalStatus.isNotEmpty() -> originalStatus
                        else -> restLabel(lang)
                    }
                    Text(status, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                for (workout in available) {
                    if (workout.occurrenceKey == featuredOccurrenceKey) continue
                    Text(workout.title, style = MaterialTheme.typography.titleMedium)
                    val canStart = availableExerciseIds?.containsAll(workout.prescribedExerciseIds) != false
                    if (!canStart) Text(lang.words("Бағдарламадағы жаттығу каталогта жоқ.", "Упражнение из программы недоступно в каталоге.",
                        "A programmed exercise is missing from the catalog."), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { startWorkout(workout) }, enabled = canStart, modifier = Modifier.fillMaxWidth()) {
                        Text(startWorkoutLabel(lang))
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrainingProgramsSheet(
    lang: Language, state: TrainingPrograms, today: Long, inventory: List<Exercise>,
    onSave: (TrainingPrograms) -> Boolean, startWorkout: (ProgramWorkout) -> Unit, onDismiss: () -> Unit,
    completedOccurrences: Set<String> = emptySet(), planTarget: ProgramSlot? = null,
    savedProgression: PlannedShazmProgression? = null,
) {
    var selectedId by remember(planTarget) { mutableStateOf(state.activeId) }
    val program = state.programs.firstOrNull { it.id == selectedId }
    var week by remember(selectedId, planTarget) {
        val initialDate = planTarget?.let { program?.scheduledDate(it) } ?: today
        mutableStateOf(program?.currentWeek(initialDate) ?: planTarget?.week ?: 0)
    }
    var slot by remember(selectedId, planTarget) {
        mutableStateOf(planTarget.takeIf { selectedId == state.activeId })
    }
    var editing by remember(selectedId) { mutableStateOf(false) }
    var moving by remember(selectedId) { mutableStateOf(false) }
    var naming by remember(selectedId) { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    fun persist(next: TrainingPrograms): Boolean {
        failed = !onSave(next)
        return !failed
    }
    fun back() {
        failed = false
        when {
            editing -> editing = false
            moving -> moving = false
            naming -> naming = false
            slot != null -> slot = null
            selectedId != null -> selectedId = null
            else -> onDismiss()
        }
    }
    val selectedSlot = slot
    val scroll = key(program?.id, selectedSlot, editing, moving, naming, week) { rememberScrollState() }
    KushSheet(program?.name ?: programTitle(lang), onDismiss = onDismiss, scrollState = scroll) {
        if (program != null || naming) {
            TextButton(onClick = ::back) { Text(lang.words("‹ Артқа", "‹ Назад", "‹ Back")) }
        }
        if (failed) WorkoutSaveError(lang)
        when {
            naming -> ProgramNameField(lang, initial = program?.name.orEmpty()) { name ->
                val next = program?.copy(name = name) ?: TrainingProgram(state.nextId, name)
                if (persist(state.save(next))) {
                    naming = false
                    selectedId = next.id
                }
            }
            program == null -> {
                for (item in state.programs) {
                    LibrarySheetRow(item.name, if (item.id == state.activeId) {
                        lang.words("Белсенді", "Активная", "Active")
                    } else lang.words("Апта саны: ${item.weeks.size}", "Недель: ${item.weeks.size}", "Weeks: ${item.weeks.size}"),
                        onClick = { selectedId = item.id })
                }
                Button(onClick = { naming = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(lang.words("Бағдарлама жасау", "Создать программу", "Create program"))
                }
                LibrarySheetRow(lang.words("Алты апталық үлгіні қосу", "Добавить шестинедельный пример", "Add six-week example"),
                    lang.words("Соңғы апта жеңіл. Салмақты өзіңе бейімде.", "Последняя неделя облегчённая. Настрой вес под себя.",
                        "The final week is lighter. Adjust the example weights for yourself.")) {
                    val example = exampleTrainingProgram(state.nextId, lang)
                    if (persist(state.save(example))) selectedId = example.id
                }
            }
            selectedSlot != null && editing -> ProgramDayEditor(lang, program, selectedSlot, inventory,
                save = { day, maxima ->
                    if (persist(state.save(program.editDay(selectedSlot, day, maxima)))) editing = false
                },
                remove = {
                    if (persist(state.save(program.editDay(selectedSlot, null)))) {
                        editing = false
                        slot = null
                    }
                },
            )
            selectedSlot != null && moving -> ProgramMovePicker(lang, program, selectedSlot, today, completedOccurrences) { date ->
                if (persist(state.save(program.move(selectedSlot, date, completedOccurrences)))) moving = false
            }
            selectedSlot != null -> ProgramDayDetails(lang, program, selectedSlot, today, state.activeId == program.id,
                inventory, completedOccurrences, startWorkout, savedProgression,
                onEdit = { editing = true }, onMove = { moving = true },
                onSkip = { persist(state.save(program.skip(selectedSlot, completedOccurrences))) })
            else -> ProgramWeeks(lang, program, week, today, state.activeId == program.id, completedOccurrences,
                onWeek = { week = it }, onSlot = { slot = it }, onRename = { naming = true },
                onAppend = { from ->
                    if (persist(state.save(program.appendWeek(from)))) week = program.weeks.size
                }, onActivation = {
                    persist(if (program.id == state.activeId) state.stop() else state.start(program, today))
                })
        }
    }
}

@Composable
private fun ProgramNameField(lang: Language, initial: String, save: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    OutlinedTextField(name, { name = it.take(64) }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(lang.words("Бағдарлама атауы", "Название программы", "Program name")) })
    Button(onClick = { save(name.trim()) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
        Text(lang.words("Сақтау", "Сохранить", "Save"))
    }
}

@Composable
private fun ProgramWeeks(
    lang: Language, program: TrainingProgram, week: Int, today: Long, active: Boolean, completed: Set<String>,
    onWeek: (Int) -> Unit, onSlot: (ProgramSlot) -> Unit, onRename: () -> Unit, onAppend: (Int?) -> Unit,
    onActivation: () -> Unit,
) {
    val schedule = program.weeks.getOrNull(week) ?: return
    val current = program.currentWeek(today)
    WeekStepper(lang, week, program.weeks.size, onWeek)
    if (week == current || schedule.deload) {
        val text = listOfNotNull(if (week == current) lang.words("Ағымдағы апта", "Текущая неделя", "Current week") else null,
            deloadLabel(lang).takeIf { schedule.deload }).joinToString(" · ")
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    for (day in 0..6) {
        val entry = ProgramSlot(week, day)
        val date = program.originalDate(entry)
        val workout = program[entry]
        val movedHere = date?.let { target -> program.slots.firstOrNull { it != entry && program.scheduledDate(it) == target } }
        val dayLabel = programDayLabel(lang, day) + date?.let { " · ${trainingDate(it, lang)}" }.orEmpty()
        if (workout != null || movedHere == null) {
            val detail = if (workout == null) restLabel(lang) else listOf(workout.title, slotStatus(lang, program, entry, completed))
                .filter(String::isNotEmpty).joinToString(" · ")
            LibrarySheetRow(dayLabel, detail, onClick = { onSlot(entry) })
        }
        if (movedHere != null) {
            val title = program[movedHere]?.title.orEmpty()
            LibrarySheetRow(dayLabel, "$title · ${slotStatus(lang, program, movedHere, completed)}", onClick = { onSlot(movedHere) })
        }
    }
    if (program.weeks.size < maxProgramWeeks) {
        OutlinedButton(onClick = { onAppend(week) }, modifier = Modifier.fillMaxWidth()) {
            Text(lang.words("Осы аптаны соңына көшіру", "Скопировать эту неделю в конец", "Copy this week to the end"))
        }
        TextButton(onClick = { onAppend(null) }, modifier = Modifier.fillMaxWidth()) {
            Text(lang.words("Бос апта қосу", "Добавить пустую неделю", "Add an empty week"))
        }
    }
    TextButton(onClick = onRename, modifier = Modifier.fillMaxWidth()) {
        Text(lang.words("Атауын өзгерту", "Переименовать", "Rename"))
    }
    if (!active && program.startsOn == null) {
        Text(lang.words("1-күн бағдарлама басталған күнге сәйкес келеді.", "День 1 совпадает с датой старта программы.",
            "Day 1 falls on the date you start the program."), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Button(onClick = onActivation, enabled = active || program.canStart(), modifier = Modifier.fillMaxWidth()) {
        Text(when {
            active -> lang.words("Бағдарламаны өшіру", "Деактивировать программу", "Deactivate program")
            program.startsOn != null -> lang.words("Бұрынғы күндермен іске қосу", "Активировать с прежними датами", "Activate on the original dates")
            else -> lang.words("Бүгін бастау", "Запустить сегодня", "Start program today")
        })
    }
}

private fun slotStatus(lang: Language, program: TrainingProgram, slot: ProgramSlot, completed: Set<String>): String {
    if (program.occurrenceKey(slot)?.let { it in completed } == true) return doneLabel(lang)
    return when (val change = program.changes[slot]) {
        ProgramChange.Skip -> skippedLabel(lang)
        is ProgramChange.Move -> {
            val date = trainingDate(change.date, lang)
            lang.words("$date күніне ауыстырылды", "Перенесено на $date", "Moved to $date")
        }
        null -> ""
    }
}

@Composable
private fun ProgramDayDetails(
    lang: Language, program: TrainingProgram, slot: ProgramSlot, today: Long, active: Boolean, inventory: List<Exercise>,
    completed: Set<String>, start: (ProgramWorkout) -> Unit, savedProgression: PlannedShazmProgression?,
    onEdit: () -> Unit, onMove: () -> Unit, onSkip: () -> Unit,
) {
    val workout = program[slot]
    val date = program.scheduledDate(slot)
    val done = program.occurrenceKey(slot)?.let { it in completed } == true
    Text(workout?.title ?: programDayLabel(lang, slot.day), style = MaterialTheme.typography.titleLarge)
    if (workout == null && !program.canAddDay(slot)) {
        Text(lang.words("Бұл күнге басқа жаттығу ауыстырылды.", "На этот день перенесена другая тренировка.",
            "Another workout was moved to this day."))
    }
    val status = slotStatus(lang, program, slot, completed)
    if (status.isNotEmpty()) Text(status) else if (date != null) Text(trainingDate(date, lang))
    if (workout != null) {
        for (lift in workout.lifts) {
            val name = inventory.firstOrNull { it.id == lift.exerciseId }?.name(lang) ?: lift.exerciseId
            val reps = if (lift.minReps == lift.maxReps) "${lift.minReps}" else "${lift.minReps}–${lift.maxReps}"
            val weight = lift.prescribe(program.maxima)?.startingWeightKg?.let(::displayWeight).orEmpty()
            Text("$name · ${lift.sets} × $reps · $weight ${lang.words("кг", "кг", "kg")}")
        }
        if (active && !done && savedProgression != null && savedProgression.date == date &&
            savedProgression.occurrenceKey == program.occurrenceKey(slot)
        ) {
            ShazmSavedPlanTargets(lang, savedProgression, inventory)
        }
        val ready = program.workout(slot)
        if (active && !done && date == today && ready != null) {
            val available = ready.lifts.all { lift -> inventory.any { it.id == lift.exerciseId } }
            Button(onClick = { start(ready) }, enabled = available, modifier = Modifier.fillMaxWidth()) {
                Text(startWorkoutLabel(lang))
            }
        }
    }
    OutlinedButton(onClick = onEdit, enabled = program.canAddDay(slot), modifier = Modifier.fillMaxWidth()) {
        Text(if (workout == null) lang.words("Жаттығу қосу", "Добавить тренировку", "Add workout")
            else lang.words("Жаттығуды өзгерту", "Изменить тренировку", "Edit workout"))
    }
    if (workout != null && program.startsOn != null && !done) {
        OutlinedButton(onClick = onMove, modifier = Modifier.fillMaxWidth()) {
            Text(if (program.changes[slot] == ProgramChange.Skip) lang.words("Қалпына келтіру немесе жылжыту", "Восстановить или перенести", "Restore or move")
                else lang.words("Күнін ауыстыру", "Перенести тренировку", "Move workout"))
        }
        if (program.changes[slot] != ProgramChange.Skip) {
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text(lang.words("Жаттығуды өткізіп жіберу", "Пропустить тренировку", "Skip workout"))
            }
        }
    }
}

@Composable
private fun ProgramMovePicker(
    lang: Language, program: TrainingProgram, slot: ProgramSlot, today: Long, completed: Set<String>, move: (Long) -> Unit,
) {
    var week by remember { mutableStateOf(program.currentWeek(today) ?: slot.week) }
    WeekStepper(lang, week, program.weeks.size, { week = it })
    Text(lang.words("Бағдарламадағы бүгінгі немесе алдағы бос күнді таңда.", "Выбери сегодняшний или будущий свободный день программы.",
        "Choose a free date today or later within the program."))
    for (day in 0..6) {
        val date = program.originalDate(ProgramSlot(week, day)) ?: continue
        val enabled = date >= today && date != program.scheduledDate(slot) && program.canMove(slot, date, completed)
        OutlinedButton(onClick = { move(date) }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(trainingDate(date, lang))
        }
    }
}

@Composable
private fun WeekStepper(lang: Language, week: Int, total: Int, pick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { pick(week - 1) }, enabled = week > 0) { Text(lang.words("‹ Алдыңғы", "‹ Пред.", "‹ Prev")) }
        Text(weekLabel(lang, week, total), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { pick(week + 1) }, enabled = week + 1 < total) { Text(lang.words("Келесі ›", "След. ›", "Next ›")) }
    }
}
