package pt.weightwatcher.app.plan

import pt.weightwatcher.app.ui.components.Mood
import java.time.LocalDate
import java.time.LocalTime

/**
 * A "voz" da Estrela: frases curtas, em tom de amiga, escolhidas pelo contexto.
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
        if (day == null) return Line("Olá! Sou a Estrela. Regista o teu peso e eu trato das contas.", Mood.WINK)
        if (now.hour >= 23 || now.hour < 5) return Line("Já é tarde. Dormir bem também emagrece, sabias?", Mood.SLEEPY)
        val doneAll = day.targets.isNotEmpty() && day.targets.all { it }
        return when {
            doneAll -> listOf(
                Line("Dia fechado com tudo verde. Estou orgulhosa!", Mood.PROUD),
                Line("Alvos de hoje: todos. Podes pôr os pés para cima.", Mood.PROUD),
            ).pick(seed)
            day.kcalOver -> Line("Passámos um bocadinho das calorias hoje. Amanhã equilibra-se, sem dramas.", Mood.WINK)
            day.plan.kind == DayKind.TREINO && !day.workoutDone -> listOf(
                Line("Hoje é dia de treino" + (programDay?.let { ": $it" } ?: "") + ". Bora lá?", Mood.FIRED),
                Line("O ginásio está a chamar por ti" + (programDay?.let { " ($it)" } ?: "") + ".", Mood.FIRED),
                Line("Treino marcado para hoje. Só tens de aparecer, o resto vem.", Mood.FIRED),
            ).pick(seed)
            day.plan.weighIn && !day.weighed && now.hour < 12 -> Line("Dia de pesagem! De manhã, em jejum, antes do café.", Mood.WOW)
            day.plan.kind == DayKind.CARDIO && !day.moveOk -> Line("Hoje é cardio leve: ${week?.plan?.cardioMinutes ?: 30} minutos a andar já contam.", Mood.HAPPY)
            day.meals == 0 && now.hour >= 10 -> Line("Ainda não registaste nada hoje. Conta-me o que comeste!", Mood.WOW)
            !day.proteinOk && now.hour >= 17 -> Line("Faltam ${(day.proteinTarget - day.proteinG).toInt().coerceAtLeast(0)} g de proteína. Um iogurte grego resolve.", Mood.HAPPY)
            day.plan.kind == DayKind.DESCANSO -> listOf(
                Line("Dia de folga. Os músculos crescem é a descansar.", Mood.HAPPY),
                Line("Folga merecida. Aproveita para caminhar um bocadinho.", Mood.WINK),
            ).pick(seed)
            else -> listOf(
                Line("Estás a ir bem. Um passo de cada vez.", Mood.HAPPY),
                Line("Consistência ganha à perfeição. Continua!", Mood.HAPPY),
            ).pick(seed)
        }
    }

    /** Comentário da semana, para o ecrã Semana. */
    fun week(w: WeekStatus): Line {
        val s = w.score
        return when {
            s >= 0.95f -> Line("Semana de campeã. Não há mais nada a pedir.", Mood.PROUD)
            s >= 0.7f -> Line("Vais muito bem esta semana. Mantém o ritmo!", Mood.PROUD)
            s >= 0.4f -> Line("Meio caminho feito. Ainda dá para fechar a semana em grande.", Mood.FIRED)
            w.days.none { !it.isFuture && !it.isToday } -> Line("Semana nova, folha em branco. Vamos a isto?", Mood.WINK)
            else -> Line("Semana mais lenta? Acontece. Escolhe um alvo para hoje e começa por aí.", Mood.HAPPY)
        }
    }
}
