package pt.weightwatcher.app.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import pt.weightwatcher.app.data.MeasurementEntry
import pt.weightwatcher.app.data.MeasurementType
import pt.weightwatcher.app.ui.components.ChartPoint
import java.time.LocalDate

val ScreenPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)

fun bmi(weightKg: Double, heightCm: Double?): Double? =
    heightCm?.takeIf { it > 50 }?.let { weightKg / ((it / 100) * (it / 100)) }

fun bmiLabel(b: Double) = when {
    b < 18.5 -> "Abaixo do peso"
    b < 25 -> "Peso normal"
    b < 30 -> "Excesso de peso"
    b < 35 -> "Obesidade grau I"
    b < 40 -> "Obesidade grau II"
    else -> "Obesidade grau III"
}

/**
 * "Volume" corporal: soma de todas as medidas, usando para cada tipo o último valor conhecido
 * até cada dia em que houve registo. Assim o gráfico não salta quando só medes algumas zonas.
 */
fun volumeSeries(entries: List<MeasurementEntry>): List<ChartPoint> {
    val byDay = entries.sortedBy { it.timestamp }.groupBy { pt.weightwatcher.app.data.Dates.toDate(it.timestamp) }
    val last = mutableMapOf<String, Double>()
    val out = mutableListOf<ChartPoint>()
    for ((_, list) in byDay.toSortedMap(compareBy<LocalDate> { it })) {
        list.forEach { last[it.type] = it.valueCm }
        out += ChartPoint(list.last().timestamp, last.values.sum())
    }
    return out
}

fun latestByType(entries: List<MeasurementEntry>): Map<MeasurementType, MeasurementEntry> =
    entries.groupBy { it.type }.mapNotNull { (t, l) -> MeasurementType.of(t)?.let { it to l.maxBy { e -> e.timestamp } } }.toMap()
