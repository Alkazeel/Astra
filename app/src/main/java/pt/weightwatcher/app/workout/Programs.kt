package pt.weightwatcher.app.workout

data class PlanItem(val exercise: String, val sets: Int, val repsMin: Int, val repsMax: Int) {
    val target get() = if (repsMin == repsMax) "$sets × $repsMin" else "$sets × $repsMin–$repsMax"

    companion object {
        fun encode(items: List<PlanItem>) = items.joinToString("\n") { "${it.exercise}~${it.sets}~${it.repsMin}~${it.repsMax}" }
        fun decode(s: String?): List<PlanItem> = s.orEmpty().lines().mapNotNull { l ->
            val p = l.split("~")
            if (p.size == 4) PlanItem(p[0], p[1].toIntOrNull() ?: 3, p[2].toIntOrNull() ?: 8, p[3].toIntOrNull() ?: 12) else null
        }
    }
}

data class ProgramDay(val name: String, val items: List<PlanItem>)

enum class Level(val label: String, val blurb: String) {
    INICIANTE("Iniciante", "Menos de 6 meses de treino. Aprender a técnica e criar o hábito."),
    INTERMEDIO("Intermédio", "6 meses a 2 anos. Mais volume e divisão por grupos musculares."),
    AVANCADO("Avançado", "Mais de 2 anos, técnica sólida. Mais dias, força e periodização."),
}

data class Program(
    val id: String,
    val name: String,
    val level: Level,
    val daysPerWeek: Int,
    val description: String,
    val days: List<ProgramDay>,
    val goal: String = "",
    val minutes: Int = 60,
    val equipment: String = "Ginásio",
    val schedule: String = "",
    val progression: String = DOUBLE_PROGRESSION,
) {
    val exerciseCount get() = days.flatMap { it.items }.map { it.exercise }.distinct().size
    val weeklySets get() = days.sumOf { d -> d.items.sumOf { it.sets } } * daysPerWeek / days.size.coerceAtLeast(1)
}

const val DOUBLE_PROGRESSION = "Progressão dupla: quando fazes o topo do intervalo de repetições em todas as séries, sobe o peso no treino seguinte (a app sugere quanto)."

private fun p(e: String, sets: Int, min: Int, max: Int) = PlanItem(e, sets, min, max)

/** Programas clássicos com progressão dupla (sobe o peso quando chegas ao topo do intervalo de repetições em todas as séries). */
object Programs {
    val all = listOf(
        Program(
            "fullbody", "Corpo inteiro A/B", Level.INICIANTE, 3,
            "3 treinos por semana, alternando A e B (ex.: seg/qua/sex). Ideal para começar e para perder gordura mantendo o músculo.",
            listOf(
                ProgramDay("Corpo inteiro A", listOf(
                    p("Agachamento com barra", 3, 6, 10), p("Supino plano com barra", 3, 6, 10), p("Remada com haltere", 3, 8, 12),
                    p("Elevações laterais", 2, 12, 15), p("Prancha (segundos)", 3, 30, 60),
                )),
                ProgramDay("Corpo inteiro B", listOf(
                    p("Peso morto romeno", 3, 8, 10), p("Press de ombros com halteres", 3, 8, 12), p("Puxada na polia", 3, 8, 12),
                    p("Afundos (lunges)", 2, 10, 12), p("Curl de bíceps com halteres", 2, 10, 15), p("Extensão de tríceps na polia", 2, 10, 15),
                )),
            ),
            goal = "Força base e perda de gordura", minutes = 50, equipment = "Ginásio (barra e halteres)", schedule = "Seg · Qua · Sex",
        ),
        Program(
            "upperlower", "Superior / Inferior", Level.INTERMEDIO, 4,
            "4 treinos por semana: superior, inferior, descanso, superior, inferior. Mais volume por grupo muscular.",
            listOf(
                ProgramDay("Superior 1", listOf(
                    p("Supino plano com barra", 4, 5, 8), p("Remada com barra", 4, 6, 10), p("Press de ombros com halteres", 3, 8, 12),
                    p("Puxada na polia", 3, 8, 12), p("Curl com barra", 2, 10, 12), p("Extensão de tríceps na polia", 2, 10, 12),
                )),
                ProgramDay("Inferior 1", listOf(
                    p("Agachamento com barra", 4, 5, 8), p("Peso morto romeno", 3, 8, 10), p("Leg press", 3, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 3, 12, 15), p("Elevação de pernas", 3, 10, 15),
                )),
                ProgramDay("Superior 2", listOf(
                    p("Supino inclinado com halteres", 3, 8, 12), p("Elevações (pull-ups)", 3, 5, 10), p("Remada sentada na polia", 3, 10, 12),
                    p("Elevações laterais", 3, 12, 15), p("Face pull", 3, 12, 15), p("Curl de bíceps com halteres", 2, 10, 15),
                )),
                ProgramDay("Inferior 2", listOf(
                    p("Peso morto", 3, 3, 6), p("Agachamento goblet", 3, 10, 12), p("Hip thrust", 3, 8, 12),
                    p("Extensão de pernas", 3, 12, 15), p("Gémeos em pé", 3, 12, 15), p("Prancha (segundos)", 3, 30, 60),
                )),
            ),
            goal = "Hipertrofia e força", minutes = 65, equipment = "Ginásio completo", schedule = "Seg · Ter · Qui · Sex",
        ),
        Program(
            "ppl", "Push / Pull / Legs", Level.INTERMEDIO, 3,
            "Empurrar, puxar e pernas. Faz 3 dias por semana, ou 6 se recuperares bem (repete o ciclo).",
            listOf(
                ProgramDay("Push (peito, ombros, tríceps)", listOf(
                    p("Supino plano com barra", 4, 6, 10), p("Press militar com barra", 3, 6, 10), p("Supino inclinado com halteres", 3, 8, 12),
                    p("Elevações laterais", 3, 12, 15), p("Extensão de tríceps na polia", 3, 10, 15),
                )),
                ProgramDay("Pull (costas, bíceps)", listOf(
                    p("Peso morto", 3, 3, 6), p("Puxada na polia", 3, 8, 12), p("Remada com haltere", 3, 8, 12),
                    p("Face pull", 3, 12, 15), p("Curl com barra", 3, 8, 12),
                )),
                ProgramDay("Legs (pernas)", listOf(
                    p("Agachamento com barra", 4, 6, 10), p("Peso morto romeno", 3, 8, 10), p("Leg press", 3, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 4, 10, 15),
                )),
            ),
            goal = "Hipertrofia", minutes = 60, equipment = "Ginásio completo", schedule = "Seg · Qua · Sex (ou 6 dias)",
        ),
        Program(
            "casa", "Em casa, sem material", Level.INICIANTE, 3,
            "Circuito com o peso do corpo, 3 vezes por semana. Quando ficar fácil, aumenta as repetições ou faz mais uma volta.",
            listOf(
                ProgramDay("Circuito em casa", listOf(
                    p("Agachamento sem peso", 3, 15, 25), p("Flexões", 3, 6, 15), p("Ponte de glúteos", 3, 15, 20),
                    p("Afundos (lunges)", 3, 10, 15), p("Prancha (segundos)", 3, 30, 60), p("Burpees", 3, 8, 12),
                )),
            ),
            goal = "Condição física e hábito", minutes = 30, equipment = "Nenhum", schedule = "Seg · Qua · Sex", progression = "Quando fizeres o topo das repetições em todas as séries, faz mais uma volta ou passa a versão mais difícil (ex.: flexões com pés elevados).",
        ),
        Program(
            "maquinas", "Máquinas para começar", Level.INICIANTE, 2,
            "Só máquinas e polias, que guiam o movimento: a forma mais segura de começar no ginásio. 2 treinos por semana chegam para ver resultados nas primeiras semanas.",
            listOf(
                ProgramDay("Máquinas A", listOf(
                    p("Leg press", 3, 10, 15), p("Chest press na máquina", 3, 10, 12), p("Puxada na polia", 3, 10, 12),
                    p("Curl femoral", 2, 12, 15), p("Elevação de pernas", 2, 10, 15),
                )),
                ProgramDay("Máquinas B", listOf(
                    p("Extensão de pernas", 3, 12, 15), p("Press de ombros na máquina", 3, 10, 12), p("Remada sentada na polia", 3, 10, 12),
                    p("Crucifixo na máquina", 2, 12, 15), p("Prancha (segundos)", 2, 20, 45),
                )),
            ),
            goal = "Aprender o básico com segurança", minutes = 40, equipment = "Máquinas e polias", schedule = "Ter · Sex",
        ),
        Program(
            "forca5x5", "Força 5×5", Level.INTERMEDIO, 3,
            "Poucos exercícios, muito pesados: 5 séries de 5 nos básicos com barra. Alterna A e B. Ótimo para ganhar força rapidamente enquanto perdes peso.",
            listOf(
                ProgramDay("5×5 A", listOf(
                    p("Agachamento com barra", 5, 5, 5), p("Supino plano com barra", 5, 5, 5), p("Remada com barra", 5, 5, 5),
                    p("Prancha (segundos)", 2, 30, 60),
                )),
                ProgramDay("5×5 B", listOf(
                    p("Agachamento com barra", 5, 5, 5), p("Press militar com barra", 5, 5, 5), p("Peso morto", 1, 5, 5),
                    p("Elevações (pull-ups)", 3, 5, 8),
                )),
            ),
            goal = "Força máxima", minutes = 60, equipment = "Barra e suporte de agachamento", schedule = "Seg · Qua · Sex",
            progression = "Progressão linear: se fizeres 5×5 com boa técnica, sobe 2,5 kg (5 kg no agachamento e peso morto) no treino seguinte. Se falhares 3 vezes seguidas, baixa 10% e volta a subir.",
        ),
        Program(
            "ppl6", "Push / Pull / Legs · 6 dias", Level.AVANCADO, 6,
            "Cada grupo muscular 2 vezes por semana com variações A e B. Muito volume: exige boa recuperação, sono e proteína suficiente.",
            listOf(
                ProgramDay("Push A", listOf(
                    p("Supino plano com barra", 4, 5, 8), p("Press de ombros com halteres", 3, 8, 12), p("Supino inclinado com halteres", 3, 8, 12),
                    p("Elevações laterais", 4, 12, 20), p("Extensão de tríceps na polia", 3, 10, 15),
                )),
                ProgramDay("Pull A", listOf(
                    p("Peso morto", 3, 3, 5), p("Elevações (pull-ups)", 4, 6, 10), p("Remada com haltere", 3, 8, 12),
                    p("Face pull", 3, 15, 20), p("Curl com barra", 3, 8, 12),
                )),
                ProgramDay("Legs A", listOf(
                    p("Agachamento com barra", 4, 5, 8), p("Peso morto romeno", 3, 8, 10), p("Leg press", 3, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 4, 10, 15),
                )),
                ProgramDay("Push B", listOf(
                    p("Press militar com barra", 4, 5, 8), p("Supino com halteres", 3, 8, 12), p("Fundos (dips)", 3, 8, 12),
                    p("Crucifixo na máquina", 3, 12, 15), p("Extensão de tríceps por cima da cabeça", 3, 10, 15),
                )),
                ProgramDay("Pull B", listOf(
                    p("Remada com barra", 4, 6, 10), p("Puxada na polia", 3, 8, 12), p("Remada sentada na polia", 3, 10, 12),
                    p("Face pull", 3, 15, 20), p("Curl de bíceps com halteres", 3, 10, 15),
                )),
                ProgramDay("Legs B", listOf(
                    p("Peso morto romeno", 4, 6, 10), p("Agachamento goblet", 3, 10, 12), p("Hip thrust", 3, 8, 12),
                    p("Extensão de pernas", 3, 12, 15), p("Gémeos em pé", 4, 10, 15), p("Elevação de pernas", 3, 10, 15),
                )),
            ),
            goal = "Hipertrofia máxima", minutes = 70, equipment = "Ginásio completo", schedule = "Seg a Sáb",
        ),
        Program(
            "phul", "PHUL · força + hipertrofia", Level.AVANCADO, 4,
            "Power Hypertrophy Upper Lower: 2 dias pesados (3–5 reps) e 2 dias de volume (8–15 reps). Junta o melhor da força e da hipertrofia.",
            listOf(
                ProgramDay("Superior · força", listOf(
                    p("Supino plano com barra", 4, 3, 5), p("Remada com barra", 4, 3, 5), p("Press militar com barra", 3, 5, 8),
                    p("Elevações (pull-ups)", 3, 5, 8), p("Curl com barra", 2, 6, 10),
                )),
                ProgramDay("Inferior · força", listOf(
                    p("Agachamento com barra", 4, 3, 5), p("Peso morto", 3, 3, 5), p("Leg press", 3, 8, 12),
                    p("Curl femoral", 3, 6, 10), p("Gémeos em pé", 4, 6, 10),
                )),
                ProgramDay("Superior · volume", listOf(
                    p("Supino inclinado com halteres", 4, 8, 12), p("Remada sentada na polia", 4, 8, 12), p("Elevações laterais", 4, 12, 15),
                    p("Crucifixo na máquina", 3, 12, 15), p("Curl de bíceps com halteres", 3, 10, 15), p("Extensão de tríceps na polia", 3, 10, 15),
                )),
                ProgramDay("Inferior · volume", listOf(
                    p("Agachamento goblet", 4, 8, 12), p("Hip thrust", 3, 8, 12), p("Afundos (lunges)", 3, 10, 12),
                    p("Extensão de pernas", 3, 12, 15), p("Curl femoral", 3, 12, 15), p("Gémeos em pé", 4, 12, 15),
                )),
            ),
            goal = "Força e hipertrofia", minutes = 75, equipment = "Ginásio completo", schedule = "Seg · Ter · Qui · Sex",
            progression = "Dias de força: sobe 2,5 kg quando fizeres o topo das repetições. Dias de volume: progressão dupla. A cada 6–8 semanas faz uma semana mais leve.",
        ),
    )

    fun byId(id: String?) = all.firstOrNull { it.id == id } ?: all.first()
    fun byLevel(level: Level) = all.filter { it.level == level }
}
