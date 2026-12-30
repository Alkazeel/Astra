package pt.weightwatcher.app.plan

import pt.weightwatcher.app.ui.components.Mood
import java.time.LocalDate
import java.time.LocalTime

/**
 * Notas do dia e da semana: frases curtas e diretas, escolhidas pelo contexto.
 * A escolha depende do dia (não muda a cada ecrã), para não parecer aleatória.
 */
object Voice {
    data class Line(val text: String, val mood: Mood)

    private fun <T> List<T>.pick(seed: Long): T = this[((seed % size + size) % size).toInt()]

    fun greeting(now: LocalTime = LocalTime.now()): String = when (now.hour) {
        in 5..11 -> "Bom dia"
        in 12..19 -> "Boa tarde"
        else -> "Boa noite"
    }

    /** Frase do Início, a partir do dia de hoje no plano. */
    fun today(day: DayStatus?, week: WeekStatus?, programDay: String?, now: LocalTime = LocalTime.now()): Line {
        val seed = LocalDate.now().toEpochDay()
        if (day == null) return Line("Regista o primeiro peso para começar a acompanhar a evolução, a meta e o IMC.", Mood.HAPPY)
        if (now.hour >= 23 || now.hour < 5) return Line("Já é tarde. Dormir 7 a 8 horas ajuda a controlar o apetite amanhã.", Mood.SLEEPY)
        val doneAll = day.targets.isNotEmpty() && day.targets.all { it }
        return when {
            doneAll -> listOf(
                Line("Todos os alvos de hoje cumpridos.", Mood.PROUD),
                Line(if (day.plan.kind == DayKind.DESCANSO) "Dia fechado: calorias e proteína no sítio." else "Dia fechado: treino, calorias e proteína no sítio.", Mood.PROUD),
            ).pick(seed)
            day.kcalOver -> Line("Hoje passaste o alvo de calorias. Compensa ao longo da semana, sem cortes bruscos.", Mood.WOW)
            day.plan.kind == DayKind.TREINO && !day.workoutDone -> listOf(
                Line("Treino marcado para hoje" + (programDay?.let { ": $it" } ?: "") + ".", Mood.FIRED),
                Line("Hoje é dia de treino" + (programDay?.let { " ($it)" } ?: "") + ". Começa pelo aquecimento.", Mood.FIRED),
            ).pick(seed)
            day.plan.weighIn && !day.weighed && now.hour < 12 -> Line("Dia de pesagem: de manhã, em jejum, depois da casa de banho.", Mood.WOW)
            day.plan.kind == DayKind.CARDIO && !day.moveOk -> Line("Cardio leve hoje: ${week?.plan?.cardioMinutes ?: 30} minutos de caminhada, bicicleta ou natação.", Mood.HAPPY)
            day.meals == 0 && now.hour >= 10 -> Line("Ainda não há refeições registadas hoje.", Mood.WOW)
            !day.proteinOk && now.hour >= 17 -> Line("Faltam ${(day.proteinTarget - day.proteinG).toInt().coerceAtLeast(0)} g de proteína para o alvo de hoje.", Mood.HAPPY)
            day.plan.kind == DayKind.DESCANSO -> listOf(
                Line("Dia de descanso. A recuperação também faz parte do plano.", Mood.SLEEPY),
                Line("Folga hoje. Uma caminhada leve ajuda na recuperação.", Mood.SLEEPY),
            ).pick(seed)
            else -> listOf(
                Line("No bom caminho. A consistência conta mais do que um dia perfeito.", Mood.HAPPY),
                Line("Dentro do plano. Mantém o ritmo.", Mood.HAPPY),
            ).pick(seed)
        }
    }

    /** Comentário da semana, para o ecrã Semana. */
    fun week(w: WeekStatus): Line {
        val s = w.score
        if (w.days.none { it.isFuture || it.isToday }) return when {
            s >= 0.95f -> Line("Semana completa: todos os alvos cumpridos.", Mood.PROUD)
            s >= 0.7f -> Line("Boa semana: a maior parte dos alvos ficou cumprida.", Mood.PROUD)
            s >= 0.4f -> Line("Esta semana ficou a meio dos alvos.", Mood.HAPPY)
            else -> Line("Esta semana ficou abaixo do plano.", Mood.HAPPY)
        }
        // compara com os dias que já passaram: a meio da semana é normal ter só metade dos alvos
        val elapsed = w.days.count { !it.isFuture && !it.isToday }
        val pace = if (elapsed == 0) 1f else s / (elapsed / 7f)
        return when {
            s >= 0.95f -> Line("Semana completa: todos os alvos cumpridos.", Mood.PROUD)
            elapsed == 0 -> Line("Semana nova. Os alvos estão abaixo.", Mood.HAPPY)
            pace >= 0.9f -> Line("Boa semana até agora. Mantém o ritmo até domingo.", Mood.PROUD)
            pace >= 0.5f -> Line("Um pouco atrás do plano. Ainda há margem para fechar bem a semana.", Mood.FIRED)
            else -> Line("Semana abaixo do plano. Escolhe um alvo para hoje e começa por aí.", Mood.WOW)
        }
    }
}
