package pt.weightwatcher.app.workout

import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.data.clean
import pt.weightwatcher.app.suggestions.normalized
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** 1RM estimado (fórmula de Epley). */
fun e1rm(weight: Double, reps: Int): Double = if (reps <= 1) weight else weight * (1 + reps / 30.0)

fun WorkoutSet.e1rm() = e1rm(weightKg, reps)
/** Exercícios em que se registam segundos em vez de repetições. */
fun isTimed(exercise: String) = exercise.contains("segundos")
fun WorkoutSet.label() = if (weightKg > 0) "${weightKg.clean(2)} kg × $reps" else if (isTimed(exercise)) "$reps s" else "$reps reps"

/** Séries seguidas com o mesmo peso juntas: "60 kg × 8, 8, 7 · 65 kg × 5". */
fun List<WorkoutSet>.summary(): String {
    val groups = mutableListOf<MutableList<WorkoutSet>>()
    forEach { s -> if (groups.lastOrNull()?.last()?.weightKg == s.weightKg) groups.last() += s else groups += mutableListOf(s) }
    return groups.joinToString(" · ") { g ->
        val reps = g.joinToString(", ") { it.reps.toString() }
        val w = g.first().weightKg
        if (w > 0) "${w.clean(2)} kg × $reps" else "$reps ${if (isTimed(g.first().exercise)) "s" else "reps"}"
    }
}
fun Double.kg() = clean(2) + " kg"

data class ExerciseStats(
    val exercise: String,
    val heaviest: WorkoutSet?,
    val bestE1rm: WorkoutSet?,
    val mostReps: WorkoutSet?,
    val bestSessionVolume: Double,
    val lastSets: List<WorkoutSet>,
    val lastDate: Long?,
    val sessions: Int,
)

object Progress {
    fun same(a: String, b: String) = a.normalized() == b.normalized()

    fun statsFor(exercise: String, all: List<WorkoutSet>, excludeSession: Long? = null): ExerciseStats {
        val sets = all.filter { same(it.exercise, exercise) && it.sessionId != excludeSession }
        val bySession = sets.groupBy { it.sessionId }
        val lastSession = sets.maxByOrNull { it.timestamp }?.sessionId
        return ExerciseStats(
            exercise = exercise,
            heaviest = sets.filter { it.weightKg > 0 }.maxWithOrNull(compareBy<WorkoutSet> { it.weightKg }.thenBy { it.reps }),
            bestE1rm = sets.filter { it.weightKg > 0 }.maxByOrNull { it.e1rm() },
            mostReps = sets.maxWithOrNull(compareBy<WorkoutSet> { it.reps }.thenBy { it.weightKg }),
            bestSessionVolume = bySession.values.maxOfOrNull { l -> l.sumOf { it.weightKg * it.reps } } ?: 0.0,
            lastSets = lastSession?.let { bySession[it] }.orEmpty().sortedBy { it.timestamp },
            lastDate = sets.maxOfOrNull { it.timestamp },
            sessions = bySession.size,
        )
    }

    /** Uma série é recorde se bate o peso máximo, o 1RM estimado ou (sem peso) as repetições de todas as séries anteriores. */
    fun isRecord(set: WorkoutSet, all: List<WorkoutSet>): Boolean {
        val before = all.filter { same(it.exercise, set.exercise) && it.timestamp < set.timestamp }
        if (before.isEmpty()) return false
        return if (set.weightKg > 0) set.weightKg > before.maxOf { it.weightKg } || set.e1rm() > before.maxOf { it.e1rm() } + 0.01
        else set.reps > before.maxOf { it.reps }
    }

    /** Ids das séries que foram recorde quando foram feitas (uma só passagem, em vez de [isRecord] para cada série). */
    fun recordIds(all: List<WorkoutSet>): Set<Long> {
        val out = HashSet<Long>()
        all.groupBy { it.exercise.normalized() }.values.forEach { list ->
            var maxW = Double.NEGATIVE_INFINITY; var maxE = Double.NEGATIVE_INFINITY; var maxR = Int.MIN_VALUE
            list.sortedBy { it.timestamp }.groupBy { it.timestamp }.values.forEach { same ->
                if (maxR != Int.MIN_VALUE) same.forEach { set ->
                    val rec = if (set.weightKg > 0) set.weightKg > maxW || set.e1rm() > maxE + 0.01 else set.reps > maxR
                    if (rec) out += set.id
                }
                same.forEach { maxW = maxOf(maxW, it.weightKg); maxE = maxOf(maxE, it.e1rm()); maxR = maxOf(maxR, it.reps) }
            }
        }
        return out
    }

    data class Suggestion(val weightKg: Double?, val reps: Int?, val text: String)

    /** Progressão dupla: completa o topo do intervalo em todas as séries → sobe o peso. */
    fun suggest(exercise: String, plan: PlanItem?, last: List<WorkoutSet>): Suggestion {
        val ex = ExerciseLibrary.find(exercise)
        val min = plan?.repsMin ?: 8
        val max = plan?.repsMax ?: 12
        if (last.isEmpty()) return Suggestion(null, min,
            if (ex?.equipment == Equipment.CORPO) "Primeira vez: faz o máximo de repetições com boa técnica, deixando 1–2 de reserva."
            else "Primeira vez: escolhe um peso com que faças $min–$max repetições deixando 2–3 de reserva.")
        val top = last.maxWithOrNull(compareBy<WorkoutSet> { it.weightKg }.thenBy { it.reps })!!
        val working = last.filter { it.weightKg >= top.weightKg - 0.01 }
        val inc = ex?.incrementKg ?: 2.5
        return when {
            top.weightKg <= 0 || inc == 0.0 -> {
                val best = last.maxOf { it.reps }
                if (best >= max) Suggestion(top.weightKg, best + 1, "Chegaste a $best reps. Tenta ${best + 1} ou uma variante mais difícil.")
                else Suggestion(top.weightKg, best + 1, "Tenta fazer ${best + 1} repetições.")
            }
            working.size >= (plan?.sets ?: 1) && working.all { it.reps >= max } ->
                Suggestion(top.weightKg + inc, min, "Completaste $max reps em todas as séries: sobe para ${(top.weightKg + inc).kg()}.")
            working.any { it.reps < min } && working.size > 1 ->
                Suggestion(top.weightKg, min, "Mantém ${top.weightKg.kg()} até fazeres pelo menos $min reps em todas as séries.")
            else -> Suggestion(top.weightKg, (working.minOf { it.reps } + 1).coerceAtMost(max), "Mantém ${top.weightKg.kg()} e tenta mais 1 repetição por série.")
        }
    }

    /** Próximo dia do programa, a seguir ao último treino feito com esse programa. */
    fun nextDay(program: Program, sessions: List<WorkoutSession>): ProgramDay {
        val last = sessions.filter { it.programId == program.id && it.endedAt != null }.maxByOrNull { it.startedAt }
        val i = program.days.indexOfFirst { it.name == last?.dayName }
        return program.days[(i + 1) % program.days.size]
    }

    /** Fim do treino: se te esqueceste de o terminar, conta até pouco depois da última série e não até agora. */
    fun endTime(startedAt: Long, lastSet: Long?, now: Long): Long {
        val last = lastSet ?: startedAt
        return if (now - last > 60 * 60_000L) last + 5 * 60_000L else now
    }

    /** Hora de uma série nova: agora, ou logo a seguir à última série se o treino já tinha acabado. */
    fun setTime(session: WorkoutSession, lastSet: Long?, now: Long): Long =
        if (session.endedAt == null) now else (lastSet ?: session.startedAt) + 1000

    fun weekStart(): Long = Dates.startOfDay(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))

    /** Estimativa de calorias de treino de força (~5 MET). */
    fun kcal(minutes: Long, bodyKg: Double?): Int = (5.0 * (bodyKg ?: 75.0) * minutes / 60.0).roundToInt()
}
