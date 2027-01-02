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

    /** Séries por semana de cada grupo muscular: diretas contam 1, como ajuda contam meia. */
    val weeklyVolume: Map<Muscle, Double> get() {
        val out = LinkedHashMap<Muscle, Double>()
        Muscle.entries.forEach { out[it] = 0.0 }
        days.flatMap { it.items }.forEach { item ->
            val e = ExerciseLibrary.find(item.exercise) ?: return@forEach
            e.primary?.let { out[it] = out.getValue(it) + item.sets }
            e.secondary.forEach { out[it] = out.getValue(it) + item.sets * 0.5 }
        }
        return out.mapValues { it.value * daysPerWeek / days.size.coerceAtLeast(1) }
    }
}

const val DOUBLE_PROGRESSION = "Progressão dupla: quando fazes o topo do intervalo de repetições em todas as séries, sobe o peso no treino seguinte (a app sugere quanto)."

private fun p(e: String, sets: Int, min: Int, max: Int) = PlanItem(e, sets, min, max)

/**
 * Critérios dos programas (ACSM 2026 e meta-análises de volume): todos os grupos grandes pelo menos 2× por semana,
 * cerca de 10 séries semanais por grupo a partir do nível intermédio e menos do que isso para quem começa;
 * básicos primeiro, acessórios depois, e volume que se recupera em défice calórico. O WorkoutLogicTest verifica-os.
 */
object Programs {
    val all = listOf(
        Program(
            "fullbody", "Corpo inteiro A/B", Level.INICIANTE, 3,
            "Dois treinos que alternam (A, B, A; depois B, A, B). Cada um trabalha pernas, peito ou ombros, e costas, por isso cada músculo é treinado várias vezes por semana. O melhor ponto de partida para perder gordura sem perder músculo.",
            listOf(
                ProgramDay("Corpo inteiro A", listOf(
                    p("Agachamento com barra", 3, 6, 10), p("Supino plano com barra", 3, 6, 10), p("Remada sentada na polia", 3, 8, 12),
                    p("Curl femoral", 2, 10, 15), p("Elevações laterais", 2, 12, 20), p("Elevação de pernas", 2, 8, 15),
                )),
                ProgramDay("Corpo inteiro B", listOf(
                    p("Peso morto romeno", 3, 6, 10), p("Press de ombros com halteres", 3, 8, 12), p("Puxada na polia", 3, 8, 12),
                    p("Leg press", 2, 10, 15), p("Supino inclinado com halteres", 2, 8, 12), p("Prancha (segundos)", 2, 30, 60),
                )),
            ),
            goal = "Força base e perda de gordura", minutes = 50, equipment = "Ginásio (barra, halteres e polia)", schedule = "Seg · Qua · Sex",
        ),
        Program(
            "maquinas", "Máquinas para começar", Level.INICIANTE, 2,
            "Só máquinas e polias, que guiam o movimento, mais elevações laterais com halteres leves. Os dois treinos são de corpo inteiro, para cada músculo ser treinado duas vezes por semana.",
            listOf(
                ProgramDay("Máquinas A", listOf(
                    p("Leg press", 3, 10, 15), p("Chest press na máquina", 3, 8, 12), p("Puxada na polia", 3, 8, 12),
                    p("Curl femoral", 2, 10, 15), p("Elevações laterais", 2, 12, 20),
                )),
                ProgramDay("Máquinas B", listOf(
                    p("Curl femoral", 3, 10, 15), p("Remada sentada na polia", 3, 8, 12), p("Press de ombros na máquina", 3, 8, 12),
                    p("Extensão de pernas", 3, 10, 15), p("Crucifixo na máquina", 3, 10, 15), p("Prancha (segundos)", 2, 20, 45),
                )),
            ),
            goal = "Aprender o básico com segurança", minutes = 40, equipment = "Máquinas e polias", schedule = "Ter · Sex",
        ),
        Program(
            "casa", "Em casa", Level.INICIANTE, 3,
            "Dois treinos de corpo inteiro que alternam. A mochila carregada serve para treinar as costas, que sem material ficam sempre esquecidas.",
            listOf(
                ProgramDay("Casa A", listOf(
                    p("Agachamento búlgaro", 3, 8, 15), p("Flexões", 3, 6, 15), p("Remada com mochila", 3, 10, 20),
                    p("Ponte de glúteos", 3, 12, 20), p("Prancha (segundos)", 2, 30, 60),
                )),
                ProgramDay("Casa B", listOf(
                    p("Afundos (lunges)", 3, 10, 15), p("Flexões em V (pike)", 3, 6, 12), p("Remada com mochila", 3, 10, 20),
                    p("Peso morto romeno a uma perna", 3, 8, 15), p("Flexões", 2, 6, 15), p("Elevação de pernas", 2, 8, 15),
                )),
            ),
            goal = "Condição física e manter o músculo", minutes = 35, equipment = "Uma mochila com peso", schedule = "Seg · Qua · Sex",
            progression = "Quando fizeres o topo das repetições em todas as séries, põe mais peso na mochila, desce mais devagar ou passa a uma versão mais difícil (ex.: flexões com os pés elevados).",
        ),
        Program(
            "fullbody3", "Corpo inteiro · 3 dias", Level.INTERMEDIO, 3,
            "Três treinos diferentes de corpo inteiro. Com 3 dias por semana rende mais do que dividir em empurrar, puxar e pernas, que só treinaria cada músculo uma vez.",
            listOf(
                ProgramDay("Corpo inteiro 1", listOf(
                    p("Agachamento com barra", 3, 5, 8), p("Supino plano com barra", 3, 5, 8), p("Remada sentada na polia", 3, 8, 12),
                    p("Curl femoral", 3, 10, 15), p("Elevações laterais", 3, 12, 20), p("Extensão de tríceps por cima da cabeça", 2, 10, 15),
                )),
                ProgramDay("Corpo inteiro 2", listOf(
                    p("Peso morto romeno", 3, 6, 10), p("Press de ombros com halteres", 3, 8, 12), p("Puxada na polia", 3, 8, 12),
                    p("Leg press", 3, 10, 15), p("Crucifixo na máquina", 3, 10, 15), p("Curl de bíceps com halteres", 2, 8, 12),
                )),
                ProgramDay("Corpo inteiro 3", listOf(
                    p("Agachamento búlgaro", 3, 8, 12), p("Supino inclinado com halteres", 3, 8, 12), p("Remada com haltere", 3, 8, 12),
                    p("Hip thrust", 3, 8, 12), p("Extensão de pernas", 2, 10, 15), p("Elevações laterais", 2, 12, 20),
                    p("Gémeos em pé", 3, 10, 15),
                )),
            ),
            goal = "Hipertrofia e força", minutes = 60, equipment = "Ginásio completo", schedule = "Seg · Qua · Sex",
        ),
        Program(
            "upperlower", "Superior / Inferior", Level.INTERMEDIO, 4,
            "Dois treinos de cima e dois de pernas, com exercícios diferentes em cada um. Cada músculo é treinado duas vezes por semana, com cerca de 10 séries ou mais nos grupos grandes.",
            listOf(
                ProgramDay("Superior 1", listOf(
                    p("Supino plano com barra", 3, 6, 10), p("Remada sentada na polia", 3, 8, 12), p("Press de ombros com halteres", 2, 8, 12),
                    p("Puxada na polia", 3, 8, 12), p("Elevações laterais", 2, 12, 20), p("Curl de bíceps com halteres", 2, 8, 12),
                    p("Extensão de tríceps por cima da cabeça", 2, 10, 15),
                )),
                ProgramDay("Inferior 1", listOf(
                    p("Agachamento com barra", 3, 6, 10), p("Peso morto romeno", 3, 8, 12), p("Leg press", 2, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 3, 10, 15), p("Elevação de pernas", 2, 8, 15),
                )),
                ProgramDay("Superior 2", listOf(
                    p("Supino inclinado com halteres", 3, 8, 12), p("Elevações (pull-ups)", 3, 5, 10), p("Crucifixo na máquina", 3, 10, 15),
                    p("Remada com haltere", 3, 8, 12), p("Elevações laterais", 3, 12, 20), p("Curl com barra", 2, 8, 12),
                    p("Extensão de tríceps na polia", 2, 10, 15),
                )),
                ProgramDay("Inferior 2", listOf(
                    p("Hip thrust", 3, 8, 12), p("Agachamento búlgaro", 3, 8, 12), p("Extensão de pernas", 3, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 3, 10, 15), p("Prancha (segundos)", 2, 30, 60),
                )),
            ),
            goal = "Hipertrofia e força", minutes = 65, equipment = "Ginásio completo", schedule = "Seg · Ter · Qui · Sex",
        ),
        Program(
            "forca5x5", "Força · básicos com barra", Level.INTERMEDIO, 3,
            "Poucas séries, mas pesadas, nos básicos com barra, com o mínimo de acessórios para nenhum músculo ficar para trás. Alterna A e B. Substitui o antigo 5×5, que tinha 15 séries pesadas de agachamento por semana: demasiado para recuperar em défice calórico.",
            listOf(
                ProgramDay("Força A", listOf(
                    p("Agachamento com barra", 3, 4, 6), p("Supino plano com barra", 3, 4, 6), p("Remada com barra", 3, 6, 8),
                    p("Curl femoral", 3, 8, 12), p("Prancha (segundos)", 2, 30, 60),
                )),
                ProgramDay("Força B", listOf(
                    p("Peso morto", 2, 3, 5), p("Press militar com barra", 3, 4, 6), p("Elevações (pull-ups)", 3, 5, 8),
                    p("Leg press", 3, 6, 10), p("Supino com halteres", 3, 8, 12),
                )),
            ),
            goal = "Força máxima", minutes = 55, equipment = "Barra, suporte e polia ou máquina de curl femoral", schedule = "Seg · Qua · Sex",
            progression = "Quando fizeres o topo das repetições em todas as séries, sobe 2,5 kg (5 kg no agachamento e no peso morto). Descansa 2 a 3 minutos entre séries pesadas. Se falhares 3 treinos seguidos, baixa 10% e volta a subir.",
        ),
        Program(
            "phul", "PHUL · força + volume", Level.AVANCADO, 4,
            "Dois dias pesados (3 a 8 repetições nos básicos) e dois dias de volume (8 a 15). Cada músculo é treinado duas vezes por semana, uma de cada forma.",
            listOf(
                ProgramDay("Superior · força", listOf(
                    p("Supino plano com barra", 3, 3, 6), p("Remada com barra", 3, 4, 6), p("Press militar com barra", 2, 5, 8),
                    p("Elevações (pull-ups)", 3, 5, 8), p("Elevações laterais", 2, 12, 20), p("Curl com barra", 2, 6, 10),
                )),
                ProgramDay("Inferior · força", listOf(
                    p("Agachamento com barra", 3, 3, 6), p("Peso morto romeno", 3, 5, 8), p("Leg press", 3, 8, 12),
                    p("Curl femoral", 2, 8, 12), p("Gémeos em pé", 3, 8, 12),
                )),
                ProgramDay("Superior · volume", listOf(
                    p("Supino inclinado com halteres", 3, 8, 12), p("Remada sentada na polia", 3, 8, 12), p("Crucifixo na máquina", 3, 10, 15),
                    p("Puxada na polia", 3, 8, 12), p("Elevações laterais", 3, 12, 20), p("Curl de bíceps com halteres", 2, 10, 15),
                    p("Extensão de tríceps por cima da cabeça", 3, 10, 15),
                )),
                ProgramDay("Inferior · volume", listOf(
                    p("Agachamento búlgaro", 3, 8, 12), p("Hip thrust", 3, 8, 12), p("Extensão de pernas", 3, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 3, 10, 15), p("Elevação de pernas", 2, 8, 15),
                )),
            ),
            goal = "Força e hipertrofia", minutes = 65, equipment = "Ginásio completo", schedule = "Seg · Ter · Qui · Sex",
            progression = "Dias de força: sobe 2,5 kg quando fizeres o topo das repetições. Dias de volume: progressão dupla. A cada 6–8 semanas faz uma semana mais leve.",
        ),
        Program(
            "ppl6", "Push / Pull / Legs · 6 dias", Level.AVANCADO, 6,
            "Empurrar, puxar e pernas, duas voltas por semana com exercícios diferentes. Exige bom sono e proteína; se estiveres em défice grande, o Superior / Inferior recupera-se melhor.",
            listOf(
                ProgramDay("Push A", listOf(
                    p("Supino plano com barra", 3, 5, 8), p("Press de ombros com halteres", 3, 8, 12), p("Crucifixo na máquina", 3, 10, 15),
                    p("Elevações laterais", 3, 12, 20), p("Extensão de tríceps por cima da cabeça", 3, 10, 15),
                )),
                ProgramDay("Pull A", listOf(
                    p("Elevações (pull-ups)", 3, 6, 10), p("Remada sentada na polia", 3, 8, 12), p("Remada com haltere", 2, 8, 12),
                    p("Face pull", 2, 15, 20), p("Curl com barra", 3, 8, 12),
                )),
                ProgramDay("Legs A", listOf(
                    p("Agachamento com barra", 3, 5, 8), p("Peso morto romeno", 3, 8, 10), p("Leg press", 2, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 3, 10, 15),
                )),
                ProgramDay("Push B", listOf(
                    p("Supino inclinado com halteres", 3, 8, 12), p("Press de ombros na máquina", 2, 8, 12), p("Fundos (dips)", 3, 8, 12),
                    p("Elevações laterais", 3, 12, 20), p("Extensão de tríceps na polia", 2, 10, 15),
                )),
                ProgramDay("Pull B", listOf(
                    p("Puxada na polia", 3, 8, 12), p("Remada com barra", 3, 6, 10), p("Remada sentada na polia", 2, 8, 12), p("Face pull", 2, 15, 20),
                    p("Curl de bíceps com halteres", 3, 10, 15),
                )),
                ProgramDay("Legs B", listOf(
                    p("Hip thrust", 3, 8, 12), p("Agachamento búlgaro", 3, 8, 12), p("Extensão de pernas", 3, 10, 15),
                    p("Curl femoral", 3, 10, 15), p("Gémeos em pé", 3, 10, 15), p("Elevação de pernas", 2, 8, 15),
                )),
            ),
            goal = "Hipertrofia máxima", minutes = 60, equipment = "Ginásio completo", schedule = "Seg a Sáb",
        ),
    )

    /** Programas que mudaram de nome: quem os tinha ativos passa para o substituto, com os mesmos dias por semana. */
    private val replaced = mapOf("ppl" to "fullbody3")

    fun byId(id: String?) = all.firstOrNull { it.id == (replaced[id] ?: id) } ?: all.first()
    fun byLevel(level: Level) = all.filter { it.level == level }
}
