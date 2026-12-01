package kz.kush

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun LibraryOwnExercises(
    lang: Language,
    inventory: List<Exercise>,
    favorites: Set<String>,
    onCreate: () -> Unit,
    onInspect: (Exercise) -> Unit,
    onFavorite: (String) -> Unit,
) {
    val local = remember(inventory, lang) {
        inventory.filter { it.id.startsWith("local-") }.sortedBy { exerciseOrderKey(it.name(lang), lang) }
    }
    val scheme = MaterialTheme.colorScheme
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item("own-heading") {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(lang.words("Менің жаттығуларым", "Мои упражнения", "My exercises"),
                    fontFamily = KushHeadingFont, fontSize = 27.sp, lineHeight = 32.sp)
                OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = CircleShape) {
                    Text(lang.words("+ Өз жаттығуым", "+ Своё упражнение", "+ Custom exercise"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (local.isEmpty()) item("own-empty") {
            Surface(shape = RoundedCornerShape(19.dp), color = scheme.surface) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(lang.words("Жеке жаттығулар әлі жоқ", "Здесь пока нет своих упражнений", "No custom exercises yet"),
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(lang.words("Өз жаттығуыңды қосып, кейін жаттығуда немесе үлгіде қолдан.",
                        "Добавь своё упражнение, чтобы использовать его в тренировке или шаблоне.",
                        "Add a custom exercise to use it in your workouts or templates."),
                        color = scheme.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        }
        items(local, key = { it.id }) { exercise ->
            val name = exercise.name(lang)
            val saved = exercise.id in favorites
            Surface(shape = RoundedCornerShape(17.dp), color = scheme.surface) {
                Row(Modifier.fillMaxWidth().padding(end = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).heightIn(min = 64.dp).clickable(role = Role.Button, onClick = { onInspect(exercise) })
                        .padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(scheme.surfaceVariant),
                            contentAlignment = Alignment.Center) {
                            EquipmentSymbol(exercise.equipment, Modifier.size(21.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("${exercise.group.title(lang)} · ${exercise.equipment.title(lang)}",
                                color = scheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                    val action = if (saved) lang.words("Таңдаулыдан алып тастау", "Убрать из избранного", "Remove from favorites")
                        else lang.words("Таңдаулыға қосу", "В избранное", "Add to favorites")
                    IconButton(onClick = { onFavorite(exercise.id) }, modifier = Modifier.semantics {
                        contentDescription = "$action: $name"
                    }) { Text(if (saved) "★" else "☆", fontSize = 22.sp) }
                }
            }
        }
    }
}
