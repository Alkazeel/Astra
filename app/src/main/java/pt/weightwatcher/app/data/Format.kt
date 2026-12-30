package pt.weightwatcher.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

val PT: Locale = Locale.forLanguageTag("pt-PT")

object Dates {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val dayFmt = DateTimeFormatter.ofPattern("d MMM yyyy", PT)
    private val dayNameFmt = DateTimeFormatter.ofPattern("EEEE, d MMM", PT)
    private val shortFmt = DateTimeFormatter.ofPattern("d/M", PT)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", PT)
    private val shortMonthFmt = DateTimeFormatter.ofPattern("d MMM", PT)
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM yy", PT)
    private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", PT)
    private val weekdayFmt = DateTimeFormatter.ofPattern("EEE", PT)
    private val isoFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", PT)

    fun startOfDay(d: LocalDate): Long = d.atStartOfDay(zone).toInstant().toEpochMilli()
    fun toDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun toDateTime(ms: Long): LocalDateTime = Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime()
    fun atNowTime(d: LocalDate): Long = LocalDateTime.of(d, LocalTime.now()).atZone(zone).toInstant().toEpochMilli()

    fun at(d: LocalDate, hour: Int): Long = d.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    fun day(ms: Long): String = dayFmt.format(toDate(ms))
    fun day(d: LocalDate): String = dayFmt.format(d)
    fun dayName(d: LocalDate): String = dayNameFmt.format(d).replaceFirstChar { it.uppercase(PT) }
    fun short(ms: Long): String = shortFmt.format(toDate(ms))
    fun shortMonth(ms: Long): String = shortMonthFmt.format(toDate(ms)).replace(".", "")
    fun monthYear(ms: Long): String = monthYearFmt.format(toDate(ms)).replace(".", "")
    fun month(ms: Long): String = monthFmt.format(toDate(ms)).replaceFirstChar { it.uppercase(PT) }
    fun weekday(ms: Long): String = weekdayFmt.format(toDate(ms)).replace(".", "").take(3).uppercase(PT)
    fun time(ms: Long): String = timeFmt.format(toDateTime(ms))
    fun isoDateTime(ms: Long): String = isoFmt.format(toDateTime(ms))

    /** O DatePicker do Material3 trabalha em UTC. */
    fun toPickerMillis(d: LocalDate): Long = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    fun fromPickerMillis(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
}

fun Double.fmt(decimals: Int = 1): String = String.format(PT, "%.${decimals}f", this)
fun Float.fmt(decimals: Int = 1): String = toDouble().fmt(decimals)
fun String.toDecimal(): Double? = trim().replace(',', '.').toDoubleOrNull()
fun Double.signed(decimals: Int = 1): String = (if (this > 0) "+" else "") + fmt(decimals)

/**
 * Peso e outras leituras de balança: até [max] casas decimais, sem zeros a mais
 * (82,4 · 82,35), com pelo menos [min]. O valor guardado nunca é arredondado.
 */
fun Double.fmtUpTo(max: Int = 2, min: Int = 1): String {
    val f = java.text.DecimalFormat.getInstance(PT) as java.text.DecimalFormat
    f.isGroupingUsed = false
    f.minimumFractionDigits = min
    f.maximumFractionDigits = max
    f.roundingMode = java.math.RoundingMode.HALF_UP
    return f.format(this + 0.0)
}
/** Macros e cargas: sem zeros a mais (12 · 12,5 · 21,25). */
fun Double.clean(max: Int = 1): String = fmtUpTo(max, 0)
fun Double.kg(): String = fmtUpTo(2)
fun Double.signedKg(): String = if (kotlin.math.abs(this) < 0.005) 0.0.kg() else (if (this > 0) "+" else "") + kg()
