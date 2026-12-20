package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.ui.theme.LocalDark
import kotlin.math.abs
import kotlin.math.max

data class ChartPoint(val x: Long, val y: Double)

private const val DAY = 86_400_000L

/** Média móvel dos últimos [days] dias (por tempo, não por número de pontos). */
fun movingAverage(points: List<ChartPoint>, days: Int = 7): List<ChartPoint> {
    val s = points.sortedBy { it.x }
    var start = 0
    var sum = 0.0
    return s.mapIndexed { i, p ->
        sum += p.y
        while (s[start].x <= p.x - days * DAY) { sum -= s[start].y; start++ }
        ChartPoint(p.x, sum / (i - start + 1))
    }
}

/**
 * Gráfico de evolução: curva suave com área, grelha, várias datas no eixo, mínimo/máximo assinalados,
 * linha de tendência (média de 7 dias), meta opcional e toque/arrasto para ver o valor de cada dia.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    goal: Double? = null,
    unit: String = "",
    color: Color? = null,
    trend: Boolean = true,
    legend: Boolean = true,
    label: String = "valor",
) {
    if (points.size < 2) {
        Box(modifier.fillMaxWidth().height(height / 2), contentAlignment = Alignment.Center) {
            Text(
                if (points.isEmpty()) "Ainda sem registos" else "Regista pelo menos 2 valores para ver o gráfico",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val sorted = remember(points) { points.sortedBy { it.x } }
    val avg = remember(sorted) { movingAverage(sorted) }
    val showTrend = trend && sorted.size >= 5
    val line = color ?: MaterialTheme.colorScheme.primary
    val dark = LocalDark.current
    val trendColor = if (dark) Color(0xFFF5B83D) else Color(0xFFC98A12)
    val dotInner = MaterialTheme.colorScheme.surfaceContainer
    val grid = MaterialTheme.colorScheme.outlineVariant
    val goalColor = if (dark) Color(0xFF5FE0B4) else Color(0xFF1FA67A)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tipBg = MaterialTheme.colorScheme.inverseSurface
    val tipFg = MaterialTheme.colorScheme.inverseOnSurface
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 11.sp, color = labelColor)
    var selected by remember(points) { mutableStateOf<Int?>(null) }
    val span = sorted.last().x - sorted.first().x

    Column(modifier.fillMaxWidth()) {
        Canvas(
            Modifier.fillMaxWidth().height(height)
                .pointerInput(sorted) {
                    val left = 44.dp.toPx(); val right = size.width - 10.dp.toPx()
                    fun nearest(x: Float): Int {
                        val t = sorted.first().x + ((x - left) / (right - left)).coerceIn(0f, 1f) * max(1L, span)
                        return sorted.indices.minBy { abs(sorted[it].x - t.toLong()) }
                    }
                    detectTapGestures { o -> val n = nearest(o.x); selected = if (selected == n) null else n }
                }
                .pointerInput(sorted) {
                    val left = 44.dp.toPx(); val right = size.width - 10.dp.toPx()
                    fun nearest(x: Float): Int {
                        val t = sorted.first().x + ((x - left) / (right - left)).coerceIn(0f, 1f) * max(1L, span)
                        return sorted.indices.minBy { abs(sorted[it].x - t.toLong()) }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { selected = nearest(it.x) },
                    ) { change, _ -> selected = nearest(change.position.x) }
                },
        ) {
            val ys = sorted.map { it.y } + listOfNotNull(goal)
            var minY = ys.min()
            var maxY = ys.max()
            val pad = max((maxY - minY) * 0.12, 0.5)
            minY -= pad; maxY += pad
            val minX = sorted.first().x
            val maxX = sorted.last().x
            val left = 44.dp.toPx()
            val bottom = size.height - 22.dp.toPx()
            val top = 10.dp.toPx()
            val right = size.width - 10.dp.toPx()
            fun px(x: Long) = left + (right - left) * ((x - minX).toFloat() / max(1L, maxX - minX))
            fun py(y: Double) = (bottom - (bottom - top) * ((y - minY) / (maxY - minY))).toFloat()

            // grelha horizontal (5 linhas) + valores
            val steps = 4
            for (i in 0..steps) {
                val v = minY + (maxY - minY) * i / steps
                val y = py(v)
                drawLine(grid, Offset(left, y), Offset(right, y), strokeWidth = 1f,
                    pathEffect = if (i == 0) null else PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
                val t = measurer.measure(v.fmt(1), labelStyle)
                drawText(t, topLeft = Offset(left - t.size.width - 6.dp.toPx(), y - t.size.height / 2))
            }
            // datas: 4 marcas espaçadas com linha vertical fina
            val ticks = 3
            for (i in 0..ticks) {
                val x = minX + (maxX - minX) * i / ticks
                val xp = px(x)
                if (i in 1 until ticks) drawLine(grid.copy(alpha = 0.6f), Offset(xp, top), Offset(xp, bottom), strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f)))
                val txt = if (span > 300 * DAY) Dates.monthYear(x) else Dates.shortMonth(x)
                val t = measurer.measure(txt, labelStyle)
                val tx = when (i) { 0 -> xp; ticks -> xp - t.size.width; else -> xp - t.size.width / 2 }
                drawText(t, topLeft = Offset(tx, bottom + 5.dp.toPx()))
            }

            goal?.let { g ->
                val y = py(g)
                drawLine(goalColor, Offset(left, y), Offset(right, y), strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                val t = measurer.measure("meta ${g.fmtUpTo(2)}$unit", labelStyle.copy(color = goalColor, fontWeight = FontWeight.SemiBold))
                drawText(t, topLeft = Offset(right - t.size.width, y - t.size.height - 2.dp.toPx()))
            }

            fun smooth(list: List<Offset>) = Path().apply {
                moveTo(list[0].x, list[0].y)
                for (i in 1 until list.size) {
                    val a = list[i - 1]; val b = list[i]
                    val mx = (a.x + b.x) / 2
                    cubicTo(mx, a.y, mx, b.y, b.x, b.y)
                }
            }
            val pts = sorted.map { Offset(px(it.x), py(it.y)) }
            val path = smooth(pts)
            val area = Path().apply {
                addPath(path)
                lineTo(pts.last().x, bottom)
                lineTo(pts.first().x, bottom)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.30f), line.copy(alpha = 0f)), startY = top, endY = bottom))
            drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            if (showTrend) {
                drawPath(smooth(avg.map { Offset(px(it.x), py(it.y)) }), trendColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
            }
            // pontos pequenos quando há poucos registos
            if (pts.size <= 40) pts.forEach { drawCircle(line, 2.5.dp.toPx(), it) }

            // mínimo e máximo
            val iMin = sorted.indices.minBy { sorted[it].y }
            val iMax = sorted.indices.maxBy { sorted[it].y }
            listOf(iMax to true, iMin to false).forEach { (i, isMax) ->
                val p = pts[i]
                drawCircle(line, 4.dp.toPx(), p)
                drawCircle(dotInner, 2.dp.toPx(), p)
                val t = measurer.measure(sorted[i].y.fmtUpTo(2), labelStyle.copy(color = line, fontWeight = FontWeight.Bold))
                val tx = (p.x - t.size.width / 2).coerceIn(left, right - t.size.width)
                val ty = if (isMax) (p.y - t.size.height - 4.dp.toPx()).coerceAtLeast(0f) else (p.y + 4.dp.toPx()).coerceAtMost(bottom - t.size.height)
                if (i != selected && i != pts.lastIndex) drawText(t, topLeft = Offset(tx, ty))
            }

            val lastPt = pts.last()
            drawCircle(line.copy(alpha = 0.2f), 9.dp.toPx(), lastPt)
            drawCircle(line, 5.dp.toPx(), lastPt)
            drawCircle(dotInner, 2.dp.toPx(), lastPt)

            // valor selecionado
            selected?.let { i ->
                val p = pts[i]
                drawLine(labelColor, Offset(p.x, top), Offset(p.x, bottom), strokeWidth = 1.dp.toPx())
                drawCircle(line, 6.dp.toPx(), p)
                drawCircle(dotInner, 3.dp.toPx(), p)
                val l1 = measurer.measure("${sorted[i].y.fmtUpTo(2)}$unit", TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tipFg))
                val l2 = measurer.measure(
                    Dates.day(sorted[i].x) + if (showTrend) " · média ${avg[i].y.fmtUpTo(2)}" else "",
                    TextStyle(fontSize = 11.sp, color = tipFg.copy(alpha = 0.8f)),
                )
                val w = max(l1.size.width, l2.size.width) + 16.dp.toPx()
                val h = l1.size.height + l2.size.height + 10.dp.toPx()
                val bx = (p.x - w / 2).coerceIn(0f, size.width - w)
                val by = if (p.y - h - 10.dp.toPx() > 0) p.y - h - 10.dp.toPx() else p.y + 10.dp.toPx()
                drawRoundRect(tipBg, Offset(bx, by), Size(w, h), CornerRadius(8.dp.toPx()))
                drawText(l1, topLeft = Offset(bx + 8.dp.toPx(), by + 5.dp.toPx()))
                drawText(l2, topLeft = Offset(bx + 8.dp.toPx(), by + 5.dp.toPx() + l1.size.height))
            }
        }
        if (legend) Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendItem(line, label, dashed = false)
            if (showTrend) LegendItem(trendColor, "média 7 dias", dashed = true)
            if (goal != null) LegendItem(goalColor, "meta", dashed = true)
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String, dashed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(16.dp).height(8.dp)) {
            drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2.5.dp.toPx(),
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) else null, cap = StrokeCap.Round)
        }
        Text(" $text", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Ponto colorido pequeno (para legendas). */
@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Canvas(Modifier.size(size)) { drawCircle(color) }
