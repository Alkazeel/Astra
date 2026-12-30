package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline

import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.data.signed
import pt.weightwatcher.app.ui.theme.LocalDark

/** Ícone dentro de um círculo com a cor da área, em tom suave. */
@Composable
fun IconBubble(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Box(
        modifier.size(size).clip(CircleShape).background(color.copy(alpha = if (LocalDark.current) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(size * 0.55f), tint = color) }
}

/** Etiqueta pequena arredondada. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, strong: Boolean = false) {
    Text(
        text,
        modifier.clip(RoundedCornerShape(50)).background(if (strong) color else color.copy(alpha = if (LocalDark.current) 0.22f else 0.13f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        color = if (strong) Color.White else color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

/** Cor da variação: descer é bom (verde), subir é mau (vermelho), salvo indicação contrária. */
@Composable
fun deltaColor(d: Double, lowerIsBetter: Boolean = true): Color {
    val dark = LocalDark.current
    val good = if (dark) Color(0xFF5FE0B4) else Color(0xFF138A62)
    val bad = if (dark) Color(0xFFFF8FA0) else Color(0xFFD23A50)
    val flat = MaterialTheme.colorScheme.onSurfaceVariant
    return when {
        kotlin.math.abs(d) < 0.005 -> flat
        (d < 0) == lowerIsBetter -> good
        else -> bad
    }
}

@Composable
fun DeltaPill(d: Double, unit: String, lowerIsBetter: Boolean = true) {
    val arrow = when { kotlin.math.abs(d) < 0.005 -> "＝"; d < 0 -> "▼"; else -> "▲" }
    Pill("$arrow ${kotlin.math.abs(d).fmtUpTo(2)} $unit", deltaColor(d, lowerIsBetter))
}

/** Título de secção com contador, para separar as listas dos gráficos. */
@Composable
fun ListHeader(title: String, count: Int? = null, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 20.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 10.dp).weight(1f))
        if (count != null) Pill("$count", color)
    }
}

/** Quadrado com o dia e o dia da semana. */
@Composable
fun DateBadge(ms: Long, color: Color) {
    Column(
        Modifier.width(46.dp).heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = if (LocalDark.current) 0.22f else 0.12f)).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(Dates.toDate(ms).dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        AutoSizeText(Dates.weekday(ms), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

/** Grupo de registos de um mês, num único cartão com divisórias. */
@Composable
fun MonthGroup(title: String, summary: (@Composable () -> Unit)? = null, rows: List<@Composable () -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), style = pt.weightwatcher.app.ui.theme.OverlineStyle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f))
            summary?.invoke()
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            rows.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
                r()
            }
        }
    }
}

/** Linha de registo: data, valor principal, detalhe, etiquetas e variação. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryRow(
    ms: Long,
    color: Color,
    value: String,
    detail: String,
    delta: (@Composable () -> Unit)?,
    chips: List<String> = emptyList(),
    leading: (@Composable () -> Unit)? = null,
    onDelete: (() -> Unit)?,
) {
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        DateBadge(ms, color)
        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                delta?.invoke()
                leading?.invoke()
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (chips.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                chips.forEach { Pill(it, MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        if (onDelete != null) IconButton(onClick = onDelete) {
            Icon(Icons.Default.DeleteOutline, "Apagar", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Cor do texto por cima de uma cor de área (branco no modo claro, escuro no modo escuro). */
@Composable
fun onAccent(): Color = if (LocalDark.current) Color(0xFF14121F) else Color.White

/**
 * Seletor segmentado compacto: cada opção ocupa o mesmo espaço e o texto não quebra
 * (sem o ícone de visto do Material, que roubava espaço e cortava "Tudo").
 */
@Composable
fun Segmented(options: List<String>, selected: Int, color: Color, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val outline = pt.weightwatcher.app.ui.theme.AstraColors.border
    Row(
        modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(50))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
    ) {
        options.forEachIndexed { i, label ->
            if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
            val sel = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (sel) color else Color.Transparent)
                    .selectable(selected = sel, role = Role.Tab, onClick = { onSelect(i) }),
                contentAlignment = Alignment.Center,
            ) {
                AutoSizeText(
                    label, style = MaterialTheme.typography.labelLarge,
                    color = if (sel) onAccent() else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Texto numa só linha que encolhe a letra até caber (números grandes, letra do sistema aumentada, ecrãs estreitos). */
@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    minScale: Float = 0.6f,
) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    var ready by remember(text, style) { mutableStateOf(false) }
    Text(
        text,
        modifier.drawWithContent { if (ready) drawContent() },
        color = color,
        fontWeight = fontWeight,
        style = style.copy(fontSize = style.fontSize * scale, letterSpacing = if (style.letterSpacing.isSp) style.letterSpacing * scale else style.letterSpacing),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { r ->
            if (r.hasVisualOverflow && scale > minScale) scale = (scale - 0.08f).coerceAtLeast(minScale) else ready = true
        },
    )
}
