package kz.kush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun KushSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    clearLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = hint },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        shape = RoundedCornerShape(30.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
            focusedBorderColor = colors.onSurface.copy(alpha = .48f),
            unfocusedBorderColor = colors.outline.copy(alpha = .42f),
            focusedPlaceholderColor = colors.onSurfaceVariant,
            unfocusedPlaceholderColor = colors.onSurfaceVariant,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        leadingIcon = {
            Canvas(Modifier.size(19.dp)) {
                val lens = Offset(size.width * .42f, size.height * .42f)
                drawCircle(colors.onSurfaceVariant, size.minDimension * .31f, lens, style = Stroke(1.65.dp.toPx()))
                drawLine(colors.onSurfaceVariant, Offset(size.width * .65f, size.height * .65f),
                    Offset(size.width * .89f, size.height * .89f), 1.65.dp.toPx(), StrokeCap.Round)
            }
        },
        trailingIcon = if (query.isBlank()) null else ({
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.semantics { contentDescription = clearLabel }) {
                Canvas(Modifier.size(16.dp)) {
                    val start = size.width * .23f
                    val end = size.width * .77f
                    val stroke = 1.7.dp.toPx()
                    drawLine(colors.onSurfaceVariant, Offset(start, start), Offset(end, end), stroke, StrokeCap.Round)
                    drawLine(colors.onSurfaceVariant, Offset(end, start), Offset(start, end), stroke, StrokeCap.Round)
                }
            }
        }),
    )
}
