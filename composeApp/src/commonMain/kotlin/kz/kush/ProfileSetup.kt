package kz.kush

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ProfileSetup(
    lang: Language,
    initial: LocalProfile?,
    onSave: (LocalProfile) -> Unit,
    onSkip: () -> Unit,
    standalone: Boolean,
) {
    var step by rememberSaveable { mutableStateOf(0) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable(initial?.name) { mutableStateOf(initial?.name.orEmpty()) }
    var ageText by rememberSaveable(initial?.age) { mutableStateOf(initial?.age?.toString().orEmpty()) }
    var goalName by rememberSaveable(initial?.goal?.name) { mutableStateOf(initial?.goal?.name) }
    var note by rememberSaveable(initial?.note) { mutableStateOf(initial?.note.orEmpty()) }
    var showNote by rememberSaveable(initial?.note) { mutableStateOf(!initial?.note.isNullOrEmpty()) }
    var sex by rememberSaveable(initial?.sex) { mutableStateOf(initial?.sex) }
    val goal = ProfileGoal.entries.firstOrNull { it.name == goalName }
    val age = ageText.toIntOrNull()
    val validAge = ageText.isEmpty() || age != null && age in 13..120
    val scheme = MaterialTheme.colorScheme
    val scroller = rememberScrollState()
    DetailBackHandler(step > 0) { step-- }
    LaunchedEffect(step) { attempted = false; scroller.scrollTo(0) }

    Column(
        Modifier.fillMaxSize().background(scheme.background).safeDrawingPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    IconButton(onClick = { step-- }, modifier = Modifier.semantics {
                        contentDescription = lang.words("Артқа", "Назад", "Back")
                    }) { Text("‹", fontSize = 28.sp) }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
                LinearProgressIndicator(
                    progress = { (step + 1) / 3f }, modifier = Modifier.weight(1f).height(3.dp),
                    color = scheme.onSurface, trackColor = lerp(scheme.surfaceVariant, scheme.onSurface, .16f),
                )
                TextButton(onClick = onSkip, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(if (standalone) lang.words("Өткізу", "Пропустить", "Skip") else lang.words("Бас тарту", "Отмена", "Cancel"),
                        color = scheme.onSurfaceVariant)
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(scroller),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Text("0${step + 1} / 03", Modifier.padding(top = 14.dp), color = scheme.onSurfaceVariant,
                    letterSpacing = 1.4.sp, style = MaterialTheme.typography.labelSmall)
                val title = when (step) {
                    0 -> lang.words("Атың кім?", "Как тебя зовут?", "What’s your name?")
                    1 -> lang.words("Жасың нешеде?", "Сколько тебе лет?", "How old are you?")
                    else -> lang.words("Мақсатың қандай?", "Какая у тебя цель?", "What’s your goal?")
                }
                val subtitle = when (step) {
                    0 -> lang.words(
                        "Профиль тек осы құрылғыда сақталады. Аккаунт қажет емес.",
                        "Профиль хранится только на этом устройстве. Аккаунт не нужен.",
                        "Your profile stays on this device. No account needed.")
                    1 -> lang.words("Бұл қадамды өткізуге болады.", "Этот шаг можно пропустить.", "You can leave this blank.")
                    else -> lang.words("Бір мақсат таңда. Оны кейін өзгертуге болады.",
                        "Выбери одну цель. Её можно изменить позже.", "Choose a goal. You can change it later.")
                }
                Text(title, fontFamily = KushHeadingFont, fontSize = 32.sp, lineHeight = 37.sp, textAlign = TextAlign.Center)
                Text(subtitle, textAlign = TextAlign.Center, color = scheme.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp))
                when (step) {
                    0 -> OutlinedTextField(
                        name, { if (it.length <= 48) name = it }, Modifier.fillMaxWidth(),
                        label = { Text(lang.words("Атың", "Имя", "Name")) }, singleLine = true,
                        shape = RoundedCornerShape(16.dp), isError = attempted && !profileNameValid(name),
                        supportingText = if (attempted && !profileNameValid(name)) ({
                            Text(lang.words("Атыңды әріптермен жаз.", "Укажи имя буквами.", "Enter a name with letters."))
                        }) else null,
                    )
                    1 -> {
                        OutlinedTextField(
                            ageText, { candidate -> if (candidate.length <= 3 && candidate.all { it in '0'..'9' }) ageText = candidate },
                            Modifier.fillMaxWidth(), label = { Text(lang.words("Жасың", "Возраст", "Age")) }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp),
                            isError = attempted && !validAge,
                            supportingText = if (attempted && !validAge) ({
                                Text(lang.words("13 пен 120 жас аралығын енгіз.", "Укажи возраст от 13 до 120 лет.", "Enter an age from 13 to 120."))
                            }) else null,
                        )
                        ProfileSexPicker(lang, sex) { sex = it }
                    }
                    else -> {
                        ProfileGoal.entries.chunked(2).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                row.forEach { option ->
                                    ProfileGoalCard(lang, option, option == goal, Modifier.weight(1f)) { goalName = option.name }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        if (showNote) OutlinedTextField(
                            note, { if (profileNoteValid(it)) note = it }, Modifier.fillMaxWidth(), minLines = 2, maxLines = 3,
                            label = { Text(lang.words("Ескертпе (міндетті емес)", "Заметка (необязательно)", "Note (optional)")) },
                            shape = RoundedCornerShape(16.dp),
                        ) else TextButton(onClick = { showNote = true }) {
                            Text(lang.words("+ Ескертпе қосу", "+ Добавить заметку", "+ Add a note"))
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            Button(
                onClick = {
                    attempted = true
                    when (step) {
                        0 -> if (profileNameValid(name)) step = 1
                        1 -> if (validAge) step = 2
                        2 -> if (profileNameValid(name) && validAge && goal != null && profileNoteValid(note)) {
                            onSave(LocalProfile(name.trim(), age, goal, note.trim(), sex = sex))
                        }
                    }
                },
                enabled = step < 2 || goal != null,
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp).heightIn(min = 52.dp),
                shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = scheme.onSurface, contentColor = scheme.surface),
            ) {
                Text(if (step < 2) lang.words("Жалғастыру", "Продолжить", "Continue")
                    else if (standalone) lang.words("Профиль жасау", "Создать профиль", "Create profile")
                    else lang.words("Өзгерістерді сақтау", "Сохранить изменения", "Save changes"), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ProfileGoalCard(lang: Language, option: ProfileGoal, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val symbol = when (option) {
        ProfileGoal.STRENGTH -> "↗︎"
        ProfileGoal.MUSCLE -> "▥"
        ProfileGoal.FITNESS -> "◇"
        ProfileGoal.CONSISTENCY -> "◎"
        ProfileGoal.OTHER -> "✦"
    }
    OutlinedCard(
        onClick = onClick, modifier = modifier.heightIn(min = 97.dp).semantics { role = Role.RadioButton; selected = active },
        shape = RoundedCornerShape(17.dp), colors = CardDefaults.outlinedCardColors(
            containerColor = if (active) lerp(scheme.surfaceVariant, scheme.onSurface, .18f) else scheme.surfaceVariant,
            contentColor = scheme.onSurface,
        ),
    ) {
        Box {
            Column(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(31.dp).background(scheme.onSurface, CircleShape), contentAlignment = Alignment.Center) {
                    Text(symbol, color = scheme.surface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(option.title(lang), textAlign = TextAlign.Center, fontSize = 13.sp, lineHeight = 15.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
            if (active) Text("✓", Modifier.align(Alignment.TopEnd).padding(horizontal = 9.dp, vertical = 6.dp), fontSize = 13.sp,
                color = scheme.onSurface)
        }
    }
}

@Composable
internal fun ProfileSexPicker(lang: Language, sex: ProfileSex?, onSelect: (ProfileSex?) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(lang.t("Жыныс (міндетті емес)", "Пол (необязательно)", "Sex (optional)"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(sex == ProfileSex.FEMALE, { onSelect(ProfileSex.FEMALE) },
                label = { Text(lang.t("Әйел", "Женский", "Female")) })
            FilterChip(sex == ProfileSex.MALE, { onSelect(ProfileSex.MALE) },
                label = { Text(lang.t("Ер", "Мужской", "Male")) })
            FilterChip(sex == null, { onSelect(null) },
                label = { Text(lang.t("Көрсетпеу", "Не указывать", "Prefer not to say")) })
        }
    }
}
