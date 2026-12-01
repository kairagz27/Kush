package kz.kush

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ExerciseBrowse(
    lang: Language,
    query: String, onQuery: (String) -> Unit,
    region: ExerciseRegion?, onRegion: (ExerciseRegion?) -> Unit,
    equipment: Equipment?, onEquipment: (Equipment?) -> Unit,
    favoriteOnly: Boolean, onFavoriteFilter: () -> Unit,
    favorites: Set<String>, toggle: (String) -> Unit,
    inspect: (Exercise) -> Unit,
    inventory: List<Exercise>, history: List<Workout>,
    order: ExerciseOrder, onOrder: (ExerciseOrder) -> Unit,
) {
    var showGear by remember { mutableStateOf(false) }
    val grid = rememberLazyGridState()
    LaunchedEffect(region, query, equipment, favoriteOnly, order) { grid.scrollToItem(0) }
    val results = remember(inventory, query, region, equipment, favoriteOnly, favorites, order, lang, history) {
        browseExercises(inventory, query, region, equipment, favoriteOnly, favorites, order, lang, history)
    }
    val regions = query.isBlank() && region == null && equipment == null && !favoriteOnly && order == ExerciseOrder.NAME
    val scheme = MaterialTheme.colorScheme
    LazyVerticalGrid(
        columns = GridCells.Fixed(6), state = grid, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (region != null) TextButton(onClick = { onRegion(null) }) {
                    Text(lang.words("‹ Бұлшықет топтары", "‹ Группы мышц", "‹ Muscle groups"))
                }
                KushSearchField(
                    query, { onQuery(it.take(100)) },
                    lang.words("Жаттығуды іздеу", "Поиск упражнений", "Search exercises"),
                    lang.words("Іздеуді тазалау", "Очистить поиск", "Clear search"),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(favoriteOnly, onFavoriteFilter, label = { Text("★", fontSize = 18.sp) }, modifier = Modifier.semantics {
                        contentDescription = lang.words("Таңдаулы", "Избранное", "Favorites")
                    })
                    FilterChip(equipment != null, { showGear = true },
                        label = {
                            Text(equipment?.title(lang) ?: lang.words("Жабдық", "Оборудование", "Equipment"),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        leadingIcon = { EquipmentSymbol(equipment, Modifier.size(16.dp)) },
                    )
                    ExerciseOrderMenu(lang, order, onOrder)
                }
            }
        }
        if (regions) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseHeading(lang.words("Бұлшықет топтары", "Группы мышц", "Muscle groups"),
                    lang.words("Жаттығуларды ашу үшін топты таңда", "Выбери группу, чтобы открыть упражнения",
                        "Choose a group to browse exercises"))
            }
            items(ExerciseRegion.entries, key = { "region-${it.name}" }, span = { GridItemSpan(2) }) { target ->
                MuscleTile(lang, target, onClick = { onRegion(target) })
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                BrowseHeading(region?.label(lang) ?: lang.words("Жаттығулар", "Упражнения", "Exercises"),
                    lang.words("Табылды: ${results.size}", "Найдено: ${results.size}", "Results: ${results.size}"))
                if (results.isEmpty()) {
                    Text(lang.words("Ештеңе табылмады", "Ничего не найдено", "No matches"), color = scheme.onSurfaceVariant)
                    TextButton(onClick = {
                        onQuery(""); onRegion(null); onEquipment(null); if (favoriteOnly) onFavoriteFilter()
                    }) { Text(lang.words("Сүзгілерді қалпына келтіру", "Сбросить фильтры", "Clear filters")) }
                }
            }
        }
        items(results, key = { it.id }, span = { GridItemSpan(3) }) { exercise ->
            ExerciseTile(lang, exercise, exercise.id in favorites, { toggle(exercise.id) }) { inspect(exercise) }
        }
    }
    if (showGear) EquipmentPicker(lang, equipment, onDismiss = { showGear = false }) { selection ->
        onEquipment(selection)
        showGear = false
    }
}

@Composable
internal fun ExerciseOrderMenu(
    lang: Language, order: ExerciseOrder, onOrder: (ExerciseOrder) -> Unit, recentAdded: Boolean = false,
) {
    fun title(option: ExerciseOrder): String =
        if (recentAdded && option == ExerciseOrder.RECENT) lang.words("Жақында қосылған", "Недавние", "Recent")
        else option.label(lang)
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(order != ExerciseOrder.NAME, { expanded = true }, label = {
            Text(title(order), maxLines = 1, overflow = TextOverflow.Ellipsis)
        })
        DropdownMenu(expanded, { expanded = false }) {
            ExerciseOrder.entries.forEach { item ->
                DropdownMenuItem({ Text(title(item)) }, { onOrder(item); expanded = false },
                    trailingIcon = if (item == order) ({ Text("✓") }) else null)
            }
        }
    }
}

@Composable
private fun BrowseHeading(title: String, detail: String) {
    Column(Modifier.padding(top = 5.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, fontSize = 25.sp, lineHeight = 29.sp)
        Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun MuscleTile(lang: Language, region: ExerciseRegion, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    OutlinedCard(onClick = onClick, shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = scheme.surface)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MuscleRegionArt(region, Modifier.fillMaxWidth().height(77.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                Text(region.label(lang), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp, lineHeight = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ExerciseTile(lang: Language, e: Exercise, saved: Boolean, toggle: () -> Unit, open: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val region = ExerciseRegion.of(e)
    OutlinedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.outlinedCardColors(containerColor = scheme.surface)) {
        Box {
            Column(Modifier.fillMaxWidth().clickable(onClick = open).padding(bottom = 10.dp)) {
                Box(Modifier.fillMaxWidth().height(104.dp).background(Brush.verticalGradient(listOf(
                    lerp(scheme.surfaceVariant, scheme.onSurface, .09f), scheme.surfaceVariant
                ))), contentAlignment = Alignment.Center) {
                    MuscleRegionArt(region, Modifier.size(90.dp))
                }
                Column(Modifier.fillMaxWidth().padding(top = 9.dp, start = 9.dp, end = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(e.name(lang), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp,
                        modifier = Modifier.heightIn(min = 32.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(region?.label(lang) ?: e.group.title(lang), fontSize = 11.sp, lineHeight = 13.sp,
                        color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            val action = if (saved) lang.words("Таңдаулыдан алып тастау", "Убрать из избранного", "Remove from favorites")
                else lang.words("Таңдаулыға қосу", "В избранное", "Add to favorites")
            IconButton(onClick = toggle, modifier = Modifier.align(Alignment.TopEnd)
                .size(48.dp).semantics { contentDescription = "$action: ${e.name(lang)}" }) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(50)).background(scheme.surface.copy(alpha = .93f)),
                    contentAlignment = Alignment.Center) {
                    Text(if (saved) "★" else "☆", color = scheme.onSurface, fontSize = 21.sp)
                }
            }
        }
    }
}
