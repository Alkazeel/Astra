package pt.weightwatcher.app.workout

import pt.weightwatcher.app.suggestions.normalized

enum class Equipment(val label: String) { BARRA("Barra"), HALTERES("Halteres"), MAQUINA("Máquina"), CABO("Cabo"), CORPO("Peso corporal"), KETTLEBELL("Kettlebell") }

data class Exercise(
    val name: String,
    val muscle: String,
    val equipment: Equipment,
    /** Incremento sugerido quando se completa o intervalo de repetições. */
    val incrementKg: Double,
    val tip: String,
) {
    /** Grupo que o exercício treina diretamente e os que trabalham como ajuda (contam meia série). */
    val primary: Muscle? get() = groups[name]?.first()
    val secondary: List<Muscle> get() = groups[name].orEmpty().drop(1)
}

/** Grupos usados para contar as séries semanais de cada programa. */
enum class Muscle(val label: String) {
    PEITO("Peito"), COSTAS("Costas"), OMBROS("Ombros"), QUADRICEPS("Quadríceps"), POSTERIORES("Posteriores e glúteos"),
    BICEPS("Bíceps"), TRICEPS("Tríceps"), GEMEOS("Gémeos"), CORE("Core"),
}

private val groups: Map<String, List<Muscle>> = run {
    val (peito, costas, ombros, quad, post) = Muscle.entries
    val bi = Muscle.BICEPS; val tri = Muscle.TRICEPS; val gem = Muscle.GEMEOS; val core = Muscle.CORE
    mapOf(
        "Agachamento com barra" to listOf(quad, post), "Agachamento goblet" to listOf(quad, post), "Hack squat" to listOf(quad, post),
        "Agachamento búlgaro" to listOf(quad, post), "Leg press" to listOf(quad, post), "Afundos (lunges)" to listOf(quad, post),
        "Agachamento sem peso" to listOf(quad, post), "Extensão de pernas" to listOf(quad),
        "Peso morto romeno" to listOf(post), "Peso morto romeno a uma perna" to listOf(post), "Peso morto" to listOf(post, costas, quad),
        "Hip thrust" to listOf(post), "Ponte de glúteos" to listOf(post), "Curl femoral" to listOf(post), "Kettlebell swing" to listOf(post),
        "Gémeos em pé" to listOf(gem),
        "Supino plano com barra" to listOf(peito, tri, ombros), "Supino com halteres" to listOf(peito, tri, ombros),
        "Supino inclinado com halteres" to listOf(peito, tri, ombros), "Flexões" to listOf(peito, tri, ombros),
        "Chest press na máquina" to listOf(peito, tri, ombros), "Crucifixo na máquina" to listOf(peito), "Fundos (dips)" to listOf(peito, tri),
        "Puxada na polia" to listOf(costas, bi), "Elevações (pull-ups)" to listOf(costas, bi), "Remada com barra" to listOf(costas, bi),
        "Remada com haltere" to listOf(costas, bi), "Remada sentada na polia" to listOf(costas, bi), "Remada com mochila" to listOf(costas, bi),
        "Face pull" to listOf(ombros, costas),
        "Press militar com barra" to listOf(ombros, tri), "Press de ombros com halteres" to listOf(ombros, tri),
        "Press de ombros na máquina" to listOf(ombros, tri), "Flexões em V (pike)" to listOf(ombros, tri), "Elevações laterais" to listOf(ombros),
        "Curl de bíceps com halteres" to listOf(bi), "Curl com barra" to listOf(bi),
        "Extensão de tríceps na polia" to listOf(tri), "Extensão de tríceps por cima da cabeça" to listOf(tri),
        "Prancha (segundos)" to listOf(core), "Abdominal crunch" to listOf(core), "Elevação de pernas" to listOf(core),
    )
}

object ExerciseLibrary {
    val all = listOf(
        // Pernas
        Exercise("Agachamento com barra", "Pernas", Equipment.BARRA, 5.0, "Pés à largura dos ombros, desce até a coxa ficar pelo menos paralela, costas neutras."),
        Exercise("Agachamento goblet", "Pernas", Equipment.HALTERES, 2.0, "Haltere junto ao peito, cotovelos por dentro dos joelhos, tronco direito."),
        Exercise("Hack squat", "Pernas", Equipment.MAQUINA, 5.0, "Costas coladas ao encosto, desce fundo e devagar, sem levantar os calcanhares."),
        Exercise("Agachamento búlgaro", "Pernas", Equipment.HALTERES, 2.0, "Pé de trás em cima do banco, desce na vertical. Conta as repetições de cada perna."),
        Exercise("Peso morto romeno a uma perna", "Posteriores", Equipment.CORPO, 0.0, "Dobra pela anca com as costas direitas; apoia uma mão na parede se precisares. Conta por perna."),
        Exercise("Leg press", "Pernas", Equipment.MAQUINA, 10.0, "Não tranques os joelhos em cima e não deixes a lombar sair do banco."),
        Exercise("Peso morto romeno", "Posteriores", Equipment.BARRA, 5.0, "Joelhos ligeiramente fletidos, empurra a anca para trás com a barra junto às pernas."),
        Exercise("Peso morto", "Costas / pernas", Equipment.BARRA, 5.0, "Barra sobre o meio do pé, peito alto, empurra o chão com as pernas."),
        Exercise("Hip thrust", "Glúteos", Equipment.BARRA, 5.0, "Queixo ao peito, sobe até a anca ficar alinhada e aperta os glúteos 1 s."),
        Exercise("Afundos (lunges)", "Pernas", Equipment.HALTERES, 2.0, "Passo largo, joelho de trás quase a tocar no chão, tronco direito."),
        Exercise("Extensão de pernas", "Quadríceps", Equipment.MAQUINA, 5.0, "Controla a descida, 1 s de pausa em cima."),
        Exercise("Curl femoral", "Posteriores", Equipment.MAQUINA, 5.0, "Se houver, usa a máquina sentada. Anca colada ao banco, sem balanço, descida lenta."),
        Exercise("Gémeos em pé", "Gémeos", Equipment.MAQUINA, 5.0, "Amplitude completa, pausa em baixo."),
        // Peito
        Exercise("Supino plano com barra", "Peito", Equipment.BARRA, 2.5, "Omoplatas juntas, barra desce até ao meio do peito, pés firmes no chão."),
        Exercise("Supino com halteres", "Peito", Equipment.HALTERES, 2.0, "Desce os halteres até ao nível do peito com os cotovelos a ~45°."),
        Exercise("Supino inclinado com halteres", "Peito superior", Equipment.HALTERES, 2.0, "Banco a 30°, mesma técnica do supino plano."),
        Exercise("Flexões", "Peito", Equipment.CORPO, 0.0, "Corpo em prancha, peito quase a tocar no chão. Se for difícil, apoia os joelhos."),
        Exercise("Chest press na máquina", "Peito", Equipment.MAQUINA, 5.0, "Pegas à altura do meio do peito, empurra sem trancar os cotovelos."),
        Exercise("Crucifixo na máquina", "Peito", Equipment.MAQUINA, 5.0, "Cotovelos ligeiramente fletidos, aperta o peito ao juntar."),
        Exercise("Fundos (dips)", "Peito / tríceps", Equipment.CORPO, 0.0, "Inclina ligeiramente o tronco à frente, desce até 90° no cotovelo."),
        // Costas
        Exercise("Puxada na polia", "Costas", Equipment.CABO, 5.0, "Puxa a barra até ao peito levando os cotovelos para baixo e para trás."),
        Exercise("Elevações (pull-ups)", "Costas", Equipment.CORPO, 0.0, "Queixo acima da barra, desce até braços esticados. Usa elástico se precisares."),
        Exercise("Remada com barra", "Costas", Equipment.BARRA, 2.5, "Tronco inclinado a ~45°, puxa a barra para o umbigo."),
        Exercise("Remada com haltere", "Costas", Equipment.HALTERES, 2.0, "Apoia um joelho e uma mão no banco, puxa o haltere para a anca."),
        Exercise("Remada sentada na polia", "Costas", Equipment.CABO, 5.0, "Peito alto, puxa até ao abdómen e junta as omoplatas."),
        Exercise("Remada com mochila", "Costas", Equipment.CORPO, 0.0, "Enche uma mochila com livros ou garrafas. Tronco inclinado, puxa-a para o umbigo e junta as omoplatas."),
        Exercise("Face pull", "Ombros posteriores", Equipment.CABO, 2.5, "Corda à altura da cara, puxa abrindo as mãos para os lados da cabeça."),
        // Ombros e braços
        Exercise("Press militar com barra", "Ombros", Equipment.BARRA, 2.5, "Em pé, glúteos contraídos, empurra a barra por cima da cabeça."),
        Exercise("Press de ombros com halteres", "Ombros", Equipment.HALTERES, 2.0, "Sentado com encosto, sobe sem bater os halteres."),
        Exercise("Press de ombros na máquina", "Ombros", Equipment.MAQUINA, 5.0, "Costas bem apoiadas, empurra até quase esticar os braços."),
        Exercise("Flexões em V (pike)", "Ombros", Equipment.CORPO, 0.0, "Anca bem alta, em V invertido; desce a cabeça em direção ao chão entre as mãos."),
        Exercise("Elevações laterais", "Ombros", Equipment.HALTERES, 1.0, "Sobe até à altura dos ombros com cotovelos ligeiramente fletidos."),
        Exercise("Curl de bíceps com halteres", "Bíceps", Equipment.HALTERES, 1.0, "Cotovelos colados ao corpo, sem balançar."),
        Exercise("Curl com barra", "Bíceps", Equipment.BARRA, 2.5, "Cotovelos fixos, controla a descida."),
        Exercise("Extensão de tríceps na polia", "Tríceps", Equipment.CABO, 2.5, "Cotovelos colados ao corpo, estica completamente."),
        Exercise("Extensão de tríceps por cima da cabeça", "Tríceps", Equipment.HALTERES, 1.0, "Cotovelos a apontar para cima, desce o haltere atrás da cabeça."),
        // Core e condicionamento
        Exercise("Prancha (segundos)", "Core", Equipment.CORPO, 0.0, "Regista os segundos nas repetições. Corpo alinhado, abdómen contraído."),
        Exercise("Abdominal crunch", "Core", Equipment.CORPO, 0.0, "Sobe só os ombros, sem puxar o pescoço."),
        Exercise("Elevação de pernas", "Core", Equipment.CORPO, 0.0, "Lombar colada ao chão, desce as pernas devagar."),
        Exercise("Kettlebell swing", "Corpo inteiro", Equipment.KETTLEBELL, 4.0, "O movimento vem da anca, não dos braços."),
        Exercise("Agachamento sem peso", "Pernas", Equipment.CORPO, 0.0, "Desce como se te fosses sentar numa cadeira baixa."),
        Exercise("Ponte de glúteos", "Glúteos", Equipment.CORPO, 0.0, "Deitado, sobe a anca e aperta os glúteos 2 s."),
        Exercise("Burpees", "Corpo inteiro", Equipment.CORPO, 0.0, "Ritmo constante; podes tirar o salto para facilitar."),
    )

    private val byName = all.associateBy { it.name.normalized() }
    fun find(name: String): Exercise? = byName[name.normalized()]

    fun search(q: String): List<Exercise> {
        val n = q.normalized()
        if (n.isBlank()) return all
        return all.filter { it.name.normalized().contains(n) || it.muscle.normalized().contains(n) }
    }
}
