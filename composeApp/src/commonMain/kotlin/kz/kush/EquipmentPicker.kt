package kz.kush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EquipmentPicker(
    lang: Language, initial: Equipment?,
    onDismiss: () -> Unit, onApply: (Equipment?) -> Unit,
) {
    var selectedOption by remember(initial) { mutableStateOf(initial) }
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = scheme.surface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = .64f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.outline, width = 36.dp, height = 4.dp) },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(lang.words("Жабдық", "Оборудование", "Equipment"),
                    fontFamily = KushHeadingFont, fontSize = 29.sp, lineHeight = 34.sp)
                Text(lang.words("Жаттығуларды жабдық бойынша сүз", "Выбери, с чем хочешь тренироваться", "Choose what you want to train with"),
                    color = scheme.onSurfaceVariant, fontSize = 13.sp)
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (listOf<Equipment?>(null) + Equipment.entries).chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { option ->
                            EquipmentChoice(lang, option, option == selectedOption, Modifier.weight(1f).fillMaxHeight()) {
                                selectedOption = option
                            }
                        }
                    }
                }
            }
            Button(
                onClick = { onApply(selectedOption) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = scheme.onSurface, contentColor = scheme.surface),
            ) { Text(lang.words("Қолдану", "Применить", "Apply"), fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun EquipmentChoice(lang: Language, option: Equipment?, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val text = option?.title(lang) ?: lang.words("Барлық жабдық", "Всё оборудование", "All equipment")
    OutlinedCard(
        onClick = onClick, modifier = modifier.semantics { role = Role.RadioButton; selected = active },
        shape = RoundedCornerShape(16.dp), colors = CardDefaults.outlinedCardColors(
            containerColor = if (active) lerp(scheme.surfaceVariant, scheme.onSurface, .17f) else scheme.surfaceVariant,
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(26.dp).background(scheme.surface, CircleShape), contentAlignment = Alignment.Center) {
                    EquipmentSymbol(option, Modifier.size(19.dp))
                }
                Text(text, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
            }
            if (active) Text("✓", Modifier.align(Alignment.TopEnd).padding(horizontal = 7.dp, vertical = 4.dp),
                color = scheme.onSurface, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun EquipmentSymbol(equipment: Equipment?, modifier: Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier) {
        val width = size.minDimension * .08f
        fun point(x: Float, y: Float) = Offset(size.width * x, size.height * y)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, point(x1, y1), point(x2, y2), width, StrokeCap.Round)
        fun circle(x: Float, y: Float, radius: Float) =
            drawCircle(color, size.minDimension * radius, point(x,y), style = Stroke(width))
        when (equipment) {
            null -> {
                circle(.28f,.28f,.12f); circle(.72f,.28f,.12f)
                circle(.28f,.72f,.12f); circle(.72f,.72f,.12f)
            }
            Equipment.BARBELL, Equipment.DUMBBELL -> {
                line(.10f,.50f,.90f,.50f)
                val h = if (equipment == Equipment.BARBELL) .25f else .31f
                line(.25f,h,.25f,1f-h); line(.75f,h,.75f,1f-h)
                line(.14f,.37f,.14f,.63f); line(.86f,.37f,.86f,.63f)
            }
            Equipment.MACHINE -> {
                line(.23f,.12f,.23f,.86f); line(.23f,.12f,.70f,.12f); line(.70f,.12f,.70f,.56f)
                line(.10f,.87f,.87f,.87f); line(.56f,.57f,.83f,.57f); line(.69f,.57f,.69f,.87f)
            }
            Equipment.BODYWEIGHT -> {
                circle(.50f,.20f,.10f); line(.50f,.34f,.50f,.62f)
                line(.24f,.42f,.76f,.42f); line(.50f,.62f,.30f,.88f); line(.50f,.62f,.70f,.88f)
            }
            Equipment.CABLE -> {
                line(.25f,.12f,.25f,.88f); line(.13f,.88f,.43f,.88f)
                circle(.36f,.24f,.12f); line(.45f,.26f,.72f,.63f); line(.62f,.70f,.81f,.59f)
            }
            Equipment.KETTLEBELL -> {
                circle(.50f,.61f,.26f); line(.30f,.43f,.31f,.20f); line(.69f,.43f,.69f,.20f); line(.31f,.20f,.69f,.20f)
            }
            Equipment.BAND -> {
                val r = Stroke(width)
                drawOval(color, topLeft = point(.12f,.29f), size = androidx.compose.ui.geometry.Size(size.width*.76f,size.height*.42f), style = r)
                line(.34f,.33f,.67f,.65f)
            }
        }
    }
}
