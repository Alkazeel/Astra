package pt.weightwatcher.app.plan

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.data.WeightEntry
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.workout.Program
import pt.weightwatcher.app.workout.Programs
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** O que cada dia da semana tem no plano. */
enum class DayKind(val label: String, val short: String) {
    TREINO("Treino", "Treino"),
    CARDIO("Cardio leve", "Cardio"),
    DESCANSO("Descanso", "Folga");

    companion object { fun of(s: String?) = entries.firstOrNull { it.name == s } ?: DESCANSO }
}

/** Plano de um dia: tipo de dia, alvo de calorias e se é dia de pesagem. */
data class DayPlan(val kind: DayKind, val kcal: Int, val weighIn: Boolean)

/**
 * Plano semanal que junta treino e alimentação. Índice 0 = segunda-feira.
 * Os alvos semanais derivam dos diários (treinos, pesagens, orçamento de calorias),
 * mais a proteína diária, os dias de proteína e o ritmo de perda.
 */
data class WeekPlan(
    val days: List<DayPlan>,
    val proteinG: Int,
    val proteinDaysTarget: Int = 5,
    val weeklyLossKg: Double = 0.5,
    val cardioMinutes: Int = 30,
    val logDaysTarget: Int = 6,
) {
    fun day(d: LocalDate): DayPlan = days[d.dayOfWeek.value - 1]
    val workoutsTarget get() = days.count { it.kind == DayKind.TREINO }
    val cardioTarget get() = days.count { it.kind == DayKind.CARDIO }
    val weighInsTarget get() = days.count { it.weighIn }
    val kcalBudget get() = days.sumOf { it.kcal }

    fun encode(): String = buildString {
        append(days.joinToString(";") { "${it.kind.name},${it.kcal},${if (it.weighIn) 1 else 0}" })
        append("|$proteinG|$proteinDaysTarget|$weeklyLossKg|$cardioMinutes|$logDaysTarget")
    }

    companion object {
        fun decode(s: String?): WeekPlan? = runCatching {
            val parts = s!!.split("|")
            val days = parts[0].split(";").map { d ->
                val f = d.split(",")
                DayPlan(DayKind.of(f[0]), f[1].toInt(), f[2] == "1")
            }
            require(days.size == 7)
            WeekPlan(days, parts[1].toInt(), parts[2].toInt(), parts[3].toDouble(), parts[4].toInt(), parts[5].toInt())
        }.getOrNull()

        /** Dias de treino (0 = segunda) por número de treinos por semana: espalhados, com folga entre eles. */
        fun trainingDays(n: Int): Set<Int> = when (n.coerceIn(0, 7)) {
            0 -> emptySet()
            1 -> setOf(2)
            2 -> setOf(0, 3)
            3 -> setOf(0, 2, 4)
            4 -> setOf(0, 1, 3, 4)
            5 -> setOf(0, 1, 2, 4, 5)
            6 -> setOf(0, 1, 2, 3, 4, 5)
            else -> (0..6).toSet()
        }

        /**
         * Plano sugerido a partir do programa ativo e da meta de calorias: dias de treino com um pouco mais
         * de comida, folgas com um pouco menos, e a média da semana igual à meta diária.
         */
        fun suggested(settings: UserSettings, latestWeightKg: Double?, program: Program = Programs.byId(settings.activeProgramId)): WeekPlan {
            val train = trainingDays(program.daysPerWeek)
            val free = (0..6).filter { it !in train }
            // um ou dois dias de cardio leve nas folgas (sábado/quarta primeiro), o resto descanso
            val cardio = free.sortedBy { listOf(5, 2, 6, 3, 1, 4, 0).indexOf(it) }.take(if (free.size >= 3) 2 else if (free.size == 2) 1 else 0).toSet()
            val goal = settings.dailyKcalGoal
            val bonus = 150
            val rest = (0..6).filter { it !in train && it !in cardio }
            val minus = if (rest.isEmpty()) 0 else (bonus * train.size / rest.size.toDouble() / 10).roundToInt() * 10
            val days = (0..6).map { i ->
                when (i) {
                    in train -> DayPlan(DayKind.TREINO, goal + if (rest.isEmpty()) 0 else bonus, false)
                    in cardio -> DayPlan(DayKind.CARDIO, goal, false)
                    else -> DayPlan(DayKind.DESCANSO, goal - minus, false)
                }
            }.mapIndexed { i, d -> d.copy(weighIn = i in setOf(0, 2, 4)) }
            val protein = settings.proteinGoalG ?: latestWeightKg?.let { ((it * 1.6) / 5).roundToInt() * 5 }?.coerceIn(80, 220) ?: 120
            return WeekPlan(days, protein)
        }

        fun weekStart(d: LocalDate = LocalDate.now()): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}

/** Guarda o plano e as marcações manuais de cardio (por dia) nas preferências. */
class PlanStore(context: Context) {
    private val prefs = context.getSharedPreferences("plan", Context.MODE_PRIVATE)
    private val _plan = MutableStateFlow(WeekPlan.decode(prefs.getString("plan", null)))
    /** null = ainda não foi guardado: a app usa o plano sugerido. */
    val plan: StateFlow<WeekPlan?> = _plan
    private val _cardio = MutableStateFlow(prefs.getStringSet("cardioDone", emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet())
    /** Dias (epochDay) em que marcaste o cardio como feito. */
    val cardioDone: StateFlow<Set<Long>> = _cardio

    fun save(p: WeekPlan) { prefs.edit().putString("plan", p.encode()).apply(); _plan.value = p }
    fun reset() { prefs.edit().remove("plan").apply(); _plan.value = null }
    fun setCardio(day: LocalDate, done: Boolean) {
        val keep = LocalDate.now().minusDays(60).toEpochDay()
        val s = (_cardio.value.filter { it >= keep }.toSet()).let { if (done) it + day.toEpochDay() else it - day.toEpochDay() }
        prefs.edit().putStringSet("cardioDone", s.map { it.toString() }.toSet()).apply()
        _cardio.value = s
    }
}

/** Estado de um dia da semana face ao plano. */
data class DayStatus(
    val date: LocalDate,
    val plan: DayPlan,
    val kcal: Int,
    val proteinG: Double,
    val meals: Int,
    val workoutDone: Boolean,
    val cardioDone: Boolean,
    val weighed: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val proteinTarget: Int,
) {
    val logged get() = meals > 0
    /** Calorias dentro do alvo: registou e ficou entre 70% e 105% do alvo. */
    val kcalOk get() = logged && kcal <= plan.kcal * 1.05 && kcal >= plan.kcal * 0.7
    val kcalOver get() = logged && kcal > plan.kcal * 1.05
    val proteinOk get() = proteinG >= proteinTarget * 0.9
    val moveOk get() = when (plan.kind) {
        DayKind.TREINO -> workoutDone
        DayKind.CARDIO -> cardioDone || workoutDone
        DayKind.DESCANSO -> true
    }
    val weighOk get() = !plan.weighIn || weighed

    /** Alvos do dia e quantos estão cumpridos (para a bolinha de cada dia). */
    val targets get() = listOfNotNull(
        plan.kind.takeIf { it != DayKind.DESCANSO }?.let { moveOk },
        kcalOk, proteinOk, if (plan.weighIn) weighed else null,
    )
    val score get() = targets.count { it }.toFloat() / targets.size.coerceAtLeast(1)
}

/** Progresso da semana face aos alvos semanais. */
data class WeekStatus(
    val start: LocalDate,
    val days: List<DayStatus>,
    val plan: WeekPlan,
    val weightChangeKg: Double?,
) {
    val workouts get() = days.count { it.workoutDone }
    val cardio get() = days.count { it.plan.kind == DayKind.CARDIO && it.cardioDone }
    val weighIns get() = days.count { it.weighed }
    val proteinDays get() = days.count { it.proteinOk }
    val logDays get() = days.count { it.logged }
    val kcalEaten get() = days.sumOf { it.kcal }
    /** Orçamento até hoje (dias passados + hoje) para comparar com o que já comeste. */
    val kcalBudgetSoFar get() = days.filter { !it.isFuture }.sumOf { it.plan.kcal }
    val kcalDaysOk get() = days.count { it.kcalOk }

    /** Fração dos alvos semanais cumpridos (0..1), para o humor da mascote. */
    val score: Float get() {
        val parts = listOf(
            ratio(workouts, plan.workoutsTarget),
            ratio(proteinDays, plan.proteinDaysTarget),
            ratio(weighIns, plan.weighInsTarget),
            ratio(logDays, plan.logDaysTarget),
        )
        return parts.average().toFloat()
    }

    companion object {
        private fun ratio(a: Int, b: Int) = if (b <= 0) 1.0 else (a.toDouble() / b).coerceAtMost(1.0)

        fun compute(
            plan: WeekPlan,
            start: LocalDate,
            today: LocalDate,
            foods: List<FoodEntry>,
            weights: List<WeightEntry>,
            sessions: List<WorkoutSession>,
            cardioDone: Set<Long>,
        ): WeekStatus {
            val foodByDay = foods.groupBy { Dates.toDate(it.timestamp) }
            val weighDays = weights.map { Dates.toDate(it.timestamp) }.toSet()
            val trainDays = sessions.filter { it.endedAt != null }.map { Dates.toDate(it.startedAt) }.toSet()
            val days = (0..6).map { i ->
                val d = start.plusDays(i.toLong())
                val f = foodByDay[d].orEmpty()
                DayStatus(
                    date = d, plan = plan.days[i],
                    kcal = f.sumOf { it.calories }, proteinG = f.sumOf { it.proteinG ?: 0.0 }, meals = f.size,
                    workoutDone = d in trainDays, cardioDone = d.toEpochDay() in cardioDone, weighed = d in weighDays,
                    isToday = d == today, isFuture = d.isAfter(today), proteinTarget = plan.proteinG,
                )
            }
            val end = start.plusDays(7)
            val sorted = weights.sortedBy { it.timestamp }
            val before = sorted.lastOrNull { Dates.toDate(it.timestamp).isBefore(start) }
            val lastIn = sorted.lastOrNull { val d = Dates.toDate(it.timestamp); !d.isBefore(start) && d.isBefore(end) }
            val change = if (before != null && lastIn != null) lastIn.weightKg - before.weightKg else null
            return WeekStatus(start, days, plan, change)
        }
    }
}
