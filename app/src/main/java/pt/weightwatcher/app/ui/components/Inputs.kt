package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import pt.weightwatcher.app.ui.theme.AstraColors
import pt.weightwatcher.app.ui.theme.OverlineStyle
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pt.weightwatcher.app.data.Dates
import java.time.LocalDate

@Composable
fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    placeholder: String? = null,
    integer: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.all { it.isDigit() || (!integer && (it == ',' || it == '.')) }) onValueChange(v) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateButton(date: LocalDate, onDate: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = modifier) {
        Icon(Icons.Default.CalendarMonth, null)
        Text("  " + Dates.day(date))
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = Dates.toPickerMillis(date),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Dates.fromPickerMillis(utcTimeMillis).isAfter(LocalDate.now())
            },
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDate(Dates.fromPickerMillis(it)) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar") } },
        ) { DatePicker(state) }
    }
}

@Composable
fun ConfirmDelete(what: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apagar registo?") },
        text = { Text(what) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text("Apagar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun SectionCard(
    title: String?,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null || action != null) Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    IconBubble(icon, accent ?: MaterialTheme.colorScheme.primary, Modifier.padding(end = 10.dp), size = 30.dp)
                }
                Text(title.orEmpty(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                action?.invoke()
            }
            content()
        }
    }
}

@Composable
fun StatRow(vararg stats: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        stats.forEach { (label, value) ->
            Column(Modifier.weight(1f)) {
                AutoSizeText(value, style = MaterialTheme.typography.titleLarge)
                AutoSizeText(label.uppercase(), style = OverlineStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Anel de progresso com o conteúdo ao centro. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    stroke: Dp = 10.dp,
    content: @Composable () -> Unit = {},
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = stroke.toPx()
            val inset = w / 2
            val sz = Size(size.width - w, size.height - w)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), sz, style = Stroke(w, cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

/**
 * Cartão de destaque (cabeçalho do Início, treino em curso, etc.): bloco de cor lisa com contorno,
 * sombra dura e uns rabiscos (estrelas, onda e bola) nas cores "pop" da paleta.
 */
@Composable
fun HeroCard(modifier: Modifier = Modifier, brush: Brush = AstraColors.heroGradient, content: @Composable ColumnScope.() -> Unit) {
    val pal = pt.weightwatcher.app.ui.theme.LocalPalette.current
    val color = (brush as? androidx.compose.ui.graphics.SolidColor)?.value ?: pal.hero
    Box(modifier.fillMaxWidth().sticker(MaterialTheme.shapes.large, color, shadow = 5.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            // bola grande a sair pelo canto
            drawCircle(pal.pop2.copy(alpha = 0.9f), h * 0.42f, Offset(w * 1.02f, h * 1.05f))
            drawCircle(Color.White.copy(alpha = 0.14f), h * 0.7f, Offset(w * 0.98f, h * 0.05f))
            // onda
            val wave = androidx.compose.ui.graphics.Path().apply {
                val y = h * 0.11f; val x0 = w * 0.4f; val step = w * 0.05f
                moveTo(x0, y)
                for (i in 0 until 5) relativeQuadraticTo(step / 2, if (i % 2 == 0) -step * 0.6f else step * 0.6f, step, 0f)
            }
            drawPath(wave, pal.pop, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            // estrelas de 4 pontas
            fun spark(cx: Float, cy: Float, s: Float, c: Color) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy - s); quadraticTo(cx, cy, cx + s, cy); quadraticTo(cx, cy, cx, cy + s)
                    quadraticTo(cx, cy, cx - s, cy); quadraticTo(cx, cy, cx, cy - s); close()
                }
                drawPath(p, c)
            }
            spark(w * 0.93f, h * 0.36f, 9.dp.toPx(), pal.pop)
            spark(w * 0.56f, h * 0.88f, 6.dp.toPx(), Color.White.copy(alpha = 0.8f))
        }
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}
