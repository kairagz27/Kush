package kz.kush

internal enum class ProfileGoal {
    STRENGTH, MUSCLE, FITNESS, CONSISTENCY, OTHER;

    fun title(lang: Language) = when (this) {
        STRENGTH -> lang.words("Күшті арттыру", "Стать сильнее", "Get stronger")
        MUSCLE -> lang.words("Бұлшықет өсіру", "Набрать мышцы", "Build muscle")
        FITNESS -> lang.words("Формамды сақтау", "Поддерживать форму", "Stay fit")
        CONSISTENCY -> lang.words("Тұрақты жаттығу", "Тренироваться регулярно", "Train consistently")
        OTHER -> lang.words("Өз мақсатым", "Своя цель", "My own goal")
    }
}

internal enum class ProfileSex { FEMALE, MALE }

internal data class LocalProfile(
    val name: String, val age: Int?, val goal: ProfileGoal, val note: String = "",
    val lastName: String = "", val weightKg: Double? = null, val avatar: String? = null, val sex: ProfileSex? = null,
) {
    val displayName: String get() = listOf(name, lastName).filter(String::isNotBlank).joinToString(" ")
}

internal fun profileNameValid(value: String) =
    value.trim().let { it.length in 1..48 && it.any(Char::isLetter) && it.none(Char::isISOControl) }
internal fun profileLastNameValid(value: String) = value.isBlank() || profileNameValid(value)
internal fun profileNoteValid(value: String) = value.length <= 140 &&
    value.none { it.isISOControl() && it != '\n' }
internal fun parseProfileWeight(value: String): Double? =
    value.trim().replace(',', '.').takeIf { it.matches(Regex("[0-9]{1,3}(\\.[0-9]{1,2})?")) }
        ?.toDoubleOrNull()?.takeIf { it in 20.0..500.0 }

private fun profileEscape(s: String) = s.replace("%", "%25").replace("|", "%7C").replace("\n", "%0A")
private fun profileUnescape(s: String) = s.replace("%0A", "\n").replace("%7C", "|").replace("%25", "%")

internal fun serializeLocalProfile(profile: LocalProfile): String =
    listOf(if (profile.sex == null) "KUSH-P2" else "KUSH-P3", profileEscape(profile.name.trim()), profile.age?.toString().orEmpty(), profile.goal.name,
        profileEscape(profile.note.trim()), profileEscape(profile.lastName.trim()), profile.weightKg?.toString().orEmpty(),
        profile.avatar.orEmpty()).let { fields ->
        (if (profile.sex == null) fields else fields + profile.sex.name).joinToString("|")
    }

internal fun readLocalProfile(blob: String): LocalProfile? {
    val p = blob.split('|', limit = 10)
    val old = p.size == 5 && p[0] == "KUSH-P1"
    val second = p.size == 8 && p[0] == "KUSH-P2"
    val third = p.size == 9 && p[0] == "KUSH-P3"
    if (!old && !second && !third) return null
    val age = if (p[2].isEmpty()) null else p[2].toIntOrNull()?.takeIf { it in 13..120 } ?: return null
    val goal = ProfileGoal.entries.firstOrNull { it.name == p[3] } ?: return null
    val name = profileUnescape(p[1]).trim().takeIf(::profileNameValid) ?: return null
    val note = profileUnescape(p[4]).takeIf(::profileNoteValid) ?: return null
    if (old) return LocalProfile(name, age, goal, note)
    val lastName = profileUnescape(p[5]).trim().takeIf(::profileLastNameValid).orEmpty()
    val weight = parseProfileWeight(p[6])
    // Corrupt optional avatar data shouldn't hide the existing name, age or goal.
    val avatar = p[7].takeIf { it.length in 4..MaxAvatarEncodedLength && it.length % 4 == 0 &&
        it.all { c -> c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '+' || c == '/' || c == '=' } }
    val sex = if (third) ProfileSex.entries.firstOrNull { it.name == p[8] } else null
    return LocalProfile(name, age, goal, note, lastName, weight, avatar, sex)
}
