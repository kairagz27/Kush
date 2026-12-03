package kz.kush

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Edits stay in a draft until Save, including replacing or removing the local avatar. */
@Composable
internal fun ProfileEditPage(
    lang: Language, profile: LocalProfile?, onSave: (LocalProfile) -> Unit, onBack: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(profile?.name.orEmpty()) }
    var surname by rememberSaveable { mutableStateOf(profile?.lastName.orEmpty()) }
    var age by rememberSaveable { mutableStateOf(profile?.age?.toString().orEmpty()) }
    var weight by rememberSaveable {
        mutableStateOf(profile?.weightKg?.toString()?.removeSuffix(".0").orEmpty())
    }
    var bio by rememberSaveable { mutableStateOf(profile?.note.orEmpty()) }
    var goalKey by rememberSaveable { mutableStateOf((profile?.goal ?: ProfileGoal.STRENGTH).name) }
    var photo by rememberSaveable { mutableStateOf(profile?.avatar) }
    var selectGoal by rememberSaveable { mutableStateOf(false) }
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    var sex by rememberSaveable { mutableStateOf(profile?.sex) }
    val goal = ProfileGoal.entries.firstOrNull { it.name == goalKey } ?: ProfileGoal.STRENGTH
    val choosePhoto = rememberAvatarPhotoChooser { photo = it }
    val scheme = MaterialTheme.colorScheme
    val validName = profileNameValid(name)
    val validSurname = profileLastNameValid(surname)
    val parsedAge = age.toIntOrNull()
    val validAge = age.isBlank() || parsedAge != null && parsedAge in 13..120
    val parsedWeight = parseProfileWeight(weight)
    val validWeight = weight.isBlank() || parsedWeight != null

    fun save() {
        attemptedSave = true
        if (validName && validSurname && validAge && validWeight && profileNoteValid(bio)) {
            onSave(LocalProfile(name.trim(), parsedAge, goal, bio.trim(), surname.trim(), parsedWeight, photo, sex))
        }
    }

    Surface(Modifier.fillMaxSize(), color = scheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.widthIn(max = 530.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                val backLabel = lang.t("Артқа", "Назад", "Back")
                IconButton(onBack, Modifier.semantics { contentDescription = backLabel }) { Text("‹", fontSize = 31.sp) }
                Text(
                    if (profile != null) lang.t("Профильді өңдеу", "Изменить профиль", "Edit profile")
                    else lang.t("Профиль жасау", "Создать профиль", "Create profile"),
                    modifier = Modifier.weight(1f).semantics { heading() }, fontFamily = KushHeadingFont,
                    fontSize = 19.sp, lineHeight = 23.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Button(
                    onClick = ::save, modifier = Modifier.heightIn(min = 48.dp), shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) { Text(lang.t("Сақтау", "Сохранить", "Save"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
            Column(
                Modifier.widthIn(max = 530.dp).fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .padding(start = 17.dp, end = 17.dp, top = 12.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ProfileAvatar(LocalProfile(name, null, goal, lastName = surname, avatar = photo),
                        Modifier.size(92.dp))
                    if (choosePhoto != null || photo != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (choosePhoto != null) TextButton(onClick = choosePhoto) {
                                Text(if (photo == null) lang.t("Фото қосу", "Добавить фото", "Add photo")
                                     else lang.t("Фотоны өзгерту", "Изменить фото", "Change photo"))
                            }
                            if (photo != null) TextButton(onClick = { photo = null }) {
                                Text(lang.t("Фотоны жою", "Убрать фото", "Remove photo"), color = scheme.onSurfaceVariant)
                            }
                        }
                    } else Spacer(Modifier.height(9.dp))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    EditProfileText(lang.t("Аты", "Имя", "First name"), name, { if (it.length <= 48) name = it },
                        Modifier.weight(1f), error = attemptedSave && !validName)
                    EditProfileText(lang.t("Тегі", "Фамилия", "Last name"), surname, { if (it.length <= 48) surname = it },
                        Modifier.weight(1f), error = attemptedSave && !validSurname)
                }
                if (attemptedSave && (!validName || !validSurname)) ProfileFieldError(
                    lang.t("Атыңды (міндетті) және тегіңді әріппен жаз.", "Укажи имя и, если хочешь, фамилию: нужны буквы.",
                        "Enter a first name and, optionally, a last name using letters."))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    EditProfileText(lang.t("Жасы", "Возраст", "Age"), age,
                        { value -> if (value.length <= 3 && value.all { it in '0'..'9' }) age = value },
                        Modifier.weight(1f), KeyboardType.Number, attemptedSave && !validAge)
                    EditProfileText(lang.t("Салмақ (кг)", "Вес (кг)", "Weight (kg)"), weight,
                        { value -> if (value.length <= 6 && value.all { it in '0'..'9' || it == ',' || it == '.' }) weight = value },
                        Modifier.weight(1f), KeyboardType.Decimal, attemptedSave && !validWeight)
                }
                if (attemptedSave && !validAge) ProfileFieldError(
                    lang.t("Жасыңды 13 пен 120 арасында көрсет немесе бос қалдыр.",
                        "Укажи возраст от 13 до 120 или оставь поле пустым.", "Enter an age from 13 to 120 or leave it blank."))
                if (attemptedSave && !validWeight) ProfileFieldError(
                    lang.t("20–500 кг аралығындағы салмақты енгіз немесе бос қалдыр.",
                        "Укажи вес от 20 до 500 кг, до двух знаков после запятой, или оставь поле пустым.",
                        "Enter a weight from 20 to 500 kg, up to two decimals, or leave it blank."))

                ProfileSexPicker(lang, sex) { sex = it }
                HorizontalDivider(Modifier.padding(top = 2.dp), color = scheme.outline)
                Text(lang.t("Өзім туралы", "О себе", "About me"), Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge, fontSize = 22.sp)
                OutlinedTextField(
                    bio, { if (profileNoteValid(it)) bio = it }, Modifier.fillMaxWidth(),
                    label = { Text(lang.t("Өмірбаян", "Биография", "Bio")) },
                    minLines = 2, maxLines = 4, shape = RoundedCornerShape(15.dp),
                )
                Surface(
                    onClick = { selectGoal = true }, color = scheme.surfaceVariant,
                    shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(lang.t("Мақсат", "Цель", "Goal"), style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant)
                            Text(goal.title(lang), style = MaterialTheme.typography.bodyLarge)
                        }
                        Text("›", color = scheme.onSurfaceVariant, fontSize = 23.sp)
                    }
                }
                Text(lang.t("Деректер тек осы құрылғыда сақталады.", "Данные остаются на этом устройстве.",
                    "Your details stay on this device."), color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 2.dp))
            }
        }
    }

    if (selectGoal) KushSheet(lang.t("Мақсат", "Цель", "Goal"), { selectGoal = false }) {
        ProfileGoal.entries.forEach { option ->
            Surface(
                onClick = { goalKey = option.name; selectGoal = false }, shape = RoundedCornerShape(13.dp),
                color = if (goal == option) scheme.primaryContainer else scheme.surface,
                contentColor = if (goal == option) scheme.onPrimaryContainer else scheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.heightIn(min = 49.dp).padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(option.title(lang), Modifier.weight(1f))
                    if (goal == option) Text("✓")
                }
            }
        }
    }
}

@Composable
private fun ProfileFieldError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun EditProfileText(
    title: String, text: String, onChange: (String) -> Unit, modifier: Modifier,
    keyboard: KeyboardType = KeyboardType.Text, error: Boolean = false,
) {
    OutlinedTextField(
        text, onChange, modifier, label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = keyboard), shape = RoundedCornerShape(15.dp),
        isError = error,
    )
}
