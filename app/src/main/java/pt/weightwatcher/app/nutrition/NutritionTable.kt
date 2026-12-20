package pt.weightwatcher.app.nutrition

import pt.weightwatcher.app.suggestions.normalized

/** Uma porção habitual ("1 ovo" = 55 g). */
data class Portion(val label: String, val grams: Double)

/**
 * Alimento com valores por 100 g (ou 100 ml nos líquidos).
 * As calorias e macros de um registo calculam-se a partir da quantidade.
 */
data class NutritionItem(
    val name: String,
    val kcal100: Double,
    val protein100: Double?,
    val carbs100: Double?,
    val fat100: Double?,
    val liquid: Boolean = false,
    val portions: List<Portion> = emptyList(),
    val source: String = "Tabela Astra",
    val brand: String? = null,
    val barcode: String? = null,
) {
    val unit get() = if (liquid) "ml" else "g"
    fun forGrams(g: Double) = Nutrients(
        kcal = (kcal100 * g / 100).let { Math.round(it).toInt() },
        protein = protein100?.times(g / 100),
        carbs = carbs100?.times(g / 100),
        fat = fat100?.times(g / 100),
    )
    val displayName get() = if (brand.isNullOrBlank()) name else "$name · $brand"
}

data class Nutrients(val kcal: Int, val protein: Double?, val carbs: Double?, val fat: Double?)

private fun f(name: String, kcal: Number, p: Number, c: Number, fat: Number, vararg portions: Pair<String, Int>, liquid: Boolean = false) =
    NutritionItem(name, kcal.toDouble(), p.toDouble(), c.toDouble(), fat.toDouble(), liquid, portions.map { Portion(it.first, it.second.toDouble()) })

/**
 * Tabela offline de alimentos comuns em Portugal, com valores médios por 100 g/ml.
 * Valores aproximados, do tipo dos das tabelas de composição de alimentos (ex.: INSA);
 * variam com a marca e a receita, mas chegam para acompanhar as calorias do dia a dia.
 */
object NutritionTable {
    val items: List<NutritionItem> = listOf(
        // Pão, cereais e acompanhamentos
        f("Pão (carcaça)", 270, 9, 55, 1.5, "1 carcaça" to 50),
        f("Pão de forma", 265, 8, 49, 3.5, "1 fatia" to 25),
        f("Pão integral", 245, 10, 41, 3.5, "1 fatia" to 40),
        f("Pão de mistura", 250, 8, 50, 1.5, "1 fatia" to 40),
        f("Broa de milho", 230, 5, 47, 2, "1 fatia" to 60),
        f("Tostas integrais", 400, 12, 70, 6, "1 tosta" to 8),
        f("Croissant", 406, 8, 46, 21, "1 unid." to 60),
        f("Flocos de aveia", 375, 13, 60, 7, "1 colher de sopa" to 10, "1 chávena" to 80),
        f("Papas de aveia com leite", 90, 4, 13, 2.5, "1 taça" to 250),
        f("Corn flakes", 378, 7, 84, 0.9, "1 taça" to 30),
        f("Cereais de chocolate", 390, 8, 78, 4.5, "1 taça" to 30),
        f("Granola", 450, 10, 64, 17, "1 taça" to 50),
        f("Arroz cozido", 130, 2.7, 28, 0.3, "1 prato" to 200, "1 chávena" to 160),
        f("Arroz integral cozido", 112, 2.6, 23, 0.9, "1 prato" to 200),
        f("Massa cozida", 158, 5.8, 31, 0.9, "1 prato" to 200),
        f("Massa integral cozida", 149, 6, 30, 1.5, "1 prato" to 200),
        f("Batata cozida", 77, 2, 17, 0.1, "1 média" to 150),
        f("Batata frita (palitos)", 312, 3.4, 41, 15, "1 dose" to 150),
        f("Batata assada", 95, 2.5, 21, 0.1, "1 média" to 150),
        f("Batata-doce assada", 90, 2, 21, 0.2, "1 média" to 150),
        f("Puré de batata", 100, 2, 15, 3.5, "1 dose" to 200),
        f("Cuscuz cozido", 112, 3.8, 23, 0.2, "1 prato" to 200),
        f("Quinoa cozida", 120, 4.4, 21, 1.9, "1 prato" to 185),
        f("Tortilha de trigo (wrap)", 310, 8, 52, 7.5, "1 unid." to 60),
        f("Bolachas Maria", 435, 7, 74, 12, "1 bolacha" to 6),
        f("Bolachas de água e sal", 430, 9, 70, 13, "1 bolacha" to 7),
        f("Panquecas", 230, 6, 30, 9, "1 panqueca" to 60),

        // Laticínios e ovos
        f("Leite meio-gordo", 47, 3.3, 4.8, 1.6, "1 copo" to 250, "1 chávena" to 200, liquid = true),
        f("Leite magro", 35, 3.4, 4.9, 0.1, "1 copo" to 250, liquid = true),
        f("Leite gordo", 64, 3.2, 4.7, 3.6, "1 copo" to 250, liquid = true),
        f("Bebida de aveia", 45, 0.5, 7, 1.5, "1 copo" to 250, liquid = true),
        f("Bebida de soja", 40, 3.3, 2.5, 1.8, "1 copo" to 250, liquid = true),
        f("Iogurte natural", 60, 4, 6, 2, "1 iogurte" to 125),
        f("Iogurte natural magro", 42, 4.5, 5.5, 0.2, "1 iogurte" to 125),
        f("Iogurte grego natural", 115, 4.5, 4.5, 9, "1 iogurte" to 125),
        f("Iogurte grego magro (0%)", 57, 10, 4, 0.2, "1 iogurte" to 150),
        f("Skyr natural", 63, 11, 4, 0.2, "1 iogurte" to 150),
        f("Iogurte líquido açucarado", 75, 3, 12, 1.5, "1 garrafa" to 170, liquid = true),
        f("Iogurte de aromas", 95, 3.5, 15, 2.5, "1 iogurte" to 125),
        f("Queijo flamengo", 350, 25, 0, 27, "1 fatia" to 20),
        f("Queijo flamengo light", 260, 30, 0, 16, "1 fatia" to 20),
        f("Queijo fresco", 170, 11, 3, 13, "1 queijo pequeno" to 90),
        f("Queijo fresco magro", 90, 12, 3.5, 3, "1 queijo pequeno" to 90),
        f("Requeijão", 150, 9, 4, 11, "1 colher de sopa" to 30),
        f("Queijo mozzarella", 280, 22, 2, 21, "1 bola" to 125),
        f("Queijo parmesão", 400, 36, 0, 28, "1 colher de sopa" to 10),
        f("Queijo creme", 340, 6, 4, 33, "1 colher de sopa" to 15),
        f("Manteiga", 740, 0.6, 0.6, 82, "1 colher de chá" to 5, "1 porção" to 10),
        f("Margarina", 540, 0, 0.5, 60, "1 colher de chá" to 5),
        f("Natas", 300, 2.5, 3, 31, "1 colher de sopa" to 15),
        f("Ovo", 145, 12.5, 0.7, 10, "1 ovo" to 55),
        f("Ovo cozido", 145, 12.5, 0.7, 10, "1 ovo" to 55),
        f("Ovos mexidos", 170, 11, 1.5, 13, "2 ovos" to 120),
        f("Omelete", 155, 11, 1, 12, "1 omelete (2 ovos)" to 120),
        f("Clara de ovo", 48, 11, 0.7, 0, "1 clara" to 33),
        f("Gelado", 210, 3.5, 25, 11, "1 bola" to 60),

        // Carne
        f("Peito de frango grelhado", 165, 31, 0, 3.6, "1 bife" to 150),
        f("Frango assado (com pele)", 220, 26, 0, 13, "1 dose" to 200, "1 coxa" to 120),
        f("Frango piri-piri", 210, 25, 1, 12, "1/2 frango" to 250),
        f("Bife de peru grelhado", 150, 30, 0, 2.5, "1 bife" to 150),
        f("Bife de vaca grelhado", 200, 29, 0, 9, "1 bife" to 150),
        f("Carne picada de vaca (cozinhada)", 250, 26, 0, 16, "1 dose" to 150),
        f("Lombo de porco grelhado", 200, 29, 0, 9, "1 bife" to 150),
        f("Febras de porco", 240, 27, 0, 14, "1 febra" to 120),
        f("Entrecosto grelhado", 290, 25, 0, 21, "1 dose" to 200),
        f("Bacon", 450, 25, 1, 39, "1 fatia" to 15),
        f("Fiambre de peru", 105, 17, 2, 3, "1 fatia" to 20),
        f("Fiambre", 120, 18, 1.5, 4.5, "1 fatia" to 20),
        f("Presunto", 260, 30, 0, 15, "1 fatia" to 15),
        f("Chouriço", 450, 22, 2, 39, "1 rodela" to 10),
        f("Salsicha", 270, 12, 2, 24, "1 salsicha" to 45),
        f("Alheira", 230, 13, 15, 13, "1 alheira" to 120),

        // Peixe e marisco
        f("Salmão grelhado", 206, 22, 0, 13, "1 posta" to 150),
        f("Bacalhau cozido", 105, 23, 0, 1, "1 posta" to 200),
        f("Pescada cozida", 90, 19, 0, 1.3, "1 posta" to 150),
        f("Atum em lata ao natural", 110, 25, 0, 1, "1 lata (escorrida)" to 60),
        f("Atum em lata em óleo", 190, 26, 0, 9, "1 lata (escorrida)" to 60),
        f("Sardinha assada", 210, 25, 0, 12, "1 sardinha" to 50),
        f("Dourada grelhada", 135, 22, 0, 5, "1 peixe" to 150),
        f("Robalo grelhado", 125, 23, 0, 3.5, "1 peixe" to 150),
        f("Camarão cozido", 100, 22, 0, 1, "1 dose" to 100),
        f("Polvo cozido", 80, 15, 2, 1, "1 dose" to 200),
        f("Douradinhos de peixe", 220, 12, 20, 10, "1 douradinho" to 28),

        // Leguminosas
        f("Feijão cozido", 115, 7.5, 16, 0.5, "1 concha" to 150),
        f("Grão-de-bico cozido", 140, 8, 18, 2.5, "1 concha" to 150),
        f("Lentilhas cozidas", 115, 9, 17, 0.4, "1 concha" to 150),
        f("Ervilhas cozidas", 80, 5.5, 11, 0.4, "1 dose" to 100),
        f("Tofu", 120, 13, 1.5, 7, "1 dose" to 100),
        f("Húmus", 250, 7.5, 14, 18, "1 colher de sopa" to 30),

        // Legumes e sopa
        f("Sopa de legumes", 40, 1.5, 6, 1.2, "1 prato" to 300, "1 tigela" to 250),
        f("Caldo verde", 50, 1.5, 5, 2.5, "1 prato" to 300),
        f("Canja", 45, 3, 5, 1.2, "1 prato" to 300),
        f("Alface", 15, 1.3, 2, 0.2, "1 prato" to 50),
        f("Salada mista", 20, 1, 3.5, 0.2, "1 prato" to 150),
        f("Tomate", 18, 0.9, 3.5, 0.2, "1 tomate" to 120),
        f("Pepino", 12, 0.6, 2, 0.1, "1 pepino" to 200),
        f("Cenoura", 38, 0.8, 8, 0.2, "1 cenoura" to 80),
        f("Brócolos cozidos", 35, 2.4, 5, 0.4, "1 dose" to 150),
        f("Couve cozida", 25, 2, 3.5, 0.3, "1 dose" to 150),
        f("Espinafres cozidos", 23, 3, 2.5, 0.3, "1 dose" to 150),
        f("Feijão-verde cozido", 30, 1.8, 5, 0.2, "1 dose" to 150),
        f("Courgette", 17, 1.2, 3, 0.3, "1 dose" to 150),
        f("Cogumelos", 22, 3, 3, 0.3, "1 dose" to 100),
        f("Cebola", 40, 1.1, 9, 0.1, "1 cebola" to 110),
        f("Pimento", 28, 1, 5, 0.3, "1 pimento" to 150),
        f("Abacate", 160, 2, 9, 15, "1/2 abacate" to 75),
        f("Milho doce", 85, 3, 16, 1.2, "1 colher de sopa" to 20),

        // Fruta
        f("Maçã", 52, 0.3, 14, 0.2, "1 maçã" to 150),
        f("Banana", 89, 1.1, 23, 0.3, "1 banana" to 120),
        f("Laranja", 47, 0.9, 12, 0.1, "1 laranja" to 150),
        f("Pera", 57, 0.4, 15, 0.1, "1 pera" to 170),
        f("Kiwi", 61, 1.1, 15, 0.5, "1 kiwi" to 75),
        f("Morangos", 32, 0.7, 7.7, 0.3, "1 taça" to 150),
        f("Uvas", 69, 0.7, 18, 0.2, "1 cacho" to 150),
        f("Melancia", 30, 0.6, 7.6, 0.2, "1 fatia" to 300),
        f("Melão", 34, 0.8, 8, 0.2, "1 fatia" to 200),
        f("Ananás", 50, 0.5, 13, 0.1, "1 rodela" to 80),
        f("Pêssego", 39, 0.9, 10, 0.3, "1 pêssego" to 150),
        f("Tangerina", 53, 0.8, 13, 0.3, "1 tangerina" to 80),
        f("Mirtilos", 57, 0.7, 14, 0.3, "1 taça" to 100),
        f("Manga", 60, 0.8, 15, 0.4, "1 manga" to 200),
        f("Ameixa", 46, 0.7, 11, 0.3, "1 ameixa" to 60),
        f("Figo", 74, 0.8, 19, 0.3, "1 figo" to 50),
        f("Cerejas", 63, 1, 16, 0.2, "1 taça" to 150),
        f("Fruta em calda", 75, 0.4, 19, 0.1, "1 taça" to 150),
        f("Passas", 300, 3, 79, 0.5, "1 colher de sopa" to 15),
        f("Tâmaras", 280, 2.5, 75, 0.4, "1 tâmara" to 8),

        // Frutos secos, gorduras e molhos
        f("Amêndoas", 580, 21, 22, 50, "1 mão cheia" to 30),
        f("Nozes", 654, 15, 14, 65, "1 mão cheia" to 30),
        f("Amendoins", 570, 26, 16, 49, "1 mão cheia" to 30),
        f("Cajus", 553, 18, 30, 44, "1 mão cheia" to 30),
        f("Manteiga de amendoim", 590, 25, 20, 50, "1 colher de sopa" to 16),
        f("Azeite", 884, 0, 0, 100, "1 colher de sopa" to 13, "1 colher de chá" to 5),
        f("Óleo vegetal", 884, 0, 0, 100, "1 colher de sopa" to 13),
        f("Maionese", 680, 1, 1, 75, "1 colher de sopa" to 15),
        f("Ketchup", 110, 1.2, 26, 0.1, "1 colher de sopa" to 15),
        f("Azeitonas", 145, 1, 4, 15, "5 azeitonas" to 20),

        // Doces e snacks
        f("Açúcar", 400, 0, 100, 0, "1 pacote" to 6, "1 colher de chá" to 5),
        f("Mel", 304, 0.3, 82, 0, "1 colher de sopa" to 20),
        f("Compota", 250, 0.4, 60, 0.1, "1 colher de sopa" to 20),
        f("Chocolate de leite", 535, 7.5, 59, 30, "1 quadrado" to 6, "1 tablete" to 100),
        f("Chocolate negro 70%", 600, 8, 46, 43, "1 quadrado" to 10),
        f("Creme de avelã com cacau", 540, 6, 57, 31, "1 colher de sopa" to 20),
        f("Pastel de nata", 330, 5, 38, 17, "1 pastel" to 75),
        f("Bola de Berlim", 380, 6, 45, 19, "1 bola" to 110),
        f("Croissant recheado", 420, 7, 45, 23, "1 unid." to 80),
        f("Donut", 420, 5, 49, 23, "1 donut" to 60),
        f("Bolo de chocolate", 400, 5, 50, 20, "1 fatia" to 80),
        f("Pão-de-ló", 300, 7, 55, 6, "1 fatia" to 60),
        f("Arroz doce", 150, 3.5, 26, 3.5, "1 taça" to 150),
        f("Mousse de chocolate", 270, 5, 25, 17, "1 taça" to 100),
        f("Bolachas de chocolate", 500, 6, 64, 24, "1 bolacha" to 12),
        f("Batatas fritas de pacote", 535, 6, 53, 33, "1 pacote pequeno" to 45),
        f("Pipocas", 470, 9, 60, 22, "1 taça" to 30),
        f("Gomas", 340, 6, 77, 0, "1 mão cheia" to 30),
        f("Barra de cereais", 400, 6, 68, 12, "1 barra" to 25),
        f("Barra proteica", 360, 30, 35, 11, "1 barra" to 50),
        f("Proteína whey (pó)", 380, 75, 8, 6, "1 dose" to 30),

        // Bebidas
        f("Café expresso", 2, 0.1, 0, 0, "1 bica" to 30, liquid = true),
        f("Galão", 40, 2.6, 3.7, 1.4, "1 copo" to 250, liquid = true),
        f("Meia de leite", 45, 3, 4, 1.6, "1 chávena" to 200, liquid = true),
        f("Chá sem açúcar", 1, 0, 0.2, 0, "1 chávena" to 250, liquid = true),
        f("Sumo de laranja natural", 45, 0.7, 10, 0.2, "1 copo" to 250, liquid = true),
        f("Sumo de pacote", 45, 0.2, 11, 0, "1 copo" to 200, liquid = true),
        f("Refrigerante (cola)", 42, 0, 10.6, 0, "1 lata" to 330, "1 copo" to 250, liquid = true),
        f("Refrigerante zero", 0.5, 0, 0, 0, "1 lata" to 330, liquid = true),
        f("Ice tea", 30, 0, 7.5, 0, "1 lata" to 330, liquid = true),
        f("Bebida energética", 45, 0, 11, 0, "1 lata" to 250, liquid = true),
        f("Batido de fruta", 60, 1.5, 12, 0.8, "1 copo" to 300, liquid = true),
        f("Cerveja", 43, 0.5, 3.6, 0, "1 imperial" to 200, "1 garrafa" to 330, "1 caneca" to 500, liquid = true),
        f("Cerveja sem álcool", 22, 0.3, 5, 0, "1 garrafa" to 330, liquid = true),
        f("Vinho tinto", 85, 0, 2.6, 0, "1 copo" to 150, liquid = true),
        f("Vinho branco", 82, 0, 2.6, 0, "1 copo" to 150, liquid = true),
        f("Vinho do Porto", 160, 0, 14, 0, "1 cálice" to 60, liquid = true),

        // Pratos e refeições
        f("Francesinha", 220, 12, 14, 13, "1 prato" to 550),
        f("Bacalhau à Brás", 180, 10, 10, 11, "1 prato" to 350),
        f("Bacalhau com natas", 170, 9, 9, 11, "1 prato" to 350),
        f("Cozido à portuguesa", 200, 14, 9, 12, "1 prato" to 450),
        f("Feijoada", 150, 9, 11, 8, "1 prato" to 350),
        f("Arroz de pato", 190, 11, 20, 7, "1 prato" to 350),
        f("Arroz de marisco", 115, 8, 13, 3.5, "1 prato" to 400),
        f("Bitoque", 190, 13, 12, 10, "1 prato" to 450),
        f("Prego no pão", 240, 15, 25, 9, "1 prego" to 200),
        f("Bifana", 230, 14, 25, 8, "1 bifana" to 180),
        f("Cachorro-quente", 260, 10, 24, 14, "1 cachorro" to 150),
        f("Hambúrguer no pão", 250, 13, 23, 12, "1 hambúrguer" to 220),
        f("Pizza", 266, 11, 33, 10, "1 fatia" to 110, "1 pizza média" to 600),
        f("Lasanha", 135, 8, 12, 6, "1 dose" to 300),
        f("Esparguete à bolonhesa", 150, 7.5, 18, 5, "1 prato" to 350),
        f("Salada de atum", 110, 10, 6, 5, "1 prato" to 300),
        f("Tosta mista", 270, 13, 25, 13, "1 tosta" to 150),
        f("Sandes de fiambre", 230, 10, 30, 7, "1 sandes" to 110),
        f("Sushi", 150, 6, 28, 2, "1 peça" to 30),
        f("Rissol de camarão", 290, 8, 28, 16, "1 rissol" to 50),
        f("Pastel de bacalhau", 250, 12, 18, 15, "1 pastel" to 40),
        f("Croquete", 270, 11, 20, 16, "1 croquete" to 40),
        f("Kebab", 215, 13, 20, 9, "1 kebab" to 350),
        f("Wrap de frango", 210, 12, 22, 8, "1 wrap" to 250),
    )

    private val index by lazy { items.map { it.name.normalized() to it } }

    /** Procura por palavras (sem acentos), com os que começam pelo texto primeiro. */
    fun search(query: String, limit: Int = 8): List<NutritionItem> {
        val q = query.normalized()
        if (q.length < 2) return emptyList()
        val words = q.split(" ").filter { it.isNotBlank() }
        // nomes normalizados calculados uma só vez (a pesquisa corre a cada letra escrita)
        return index
            .filter { (n, _) -> words.all { w -> n.contains(w) } }
            .sortedWith(compareBy({ !it.first.startsWith(q) }, { it.second.name.length }))
            .take(limit)
            .map { it.second }
    }

    fun find(name: String) = items.firstOrNull { it.name.equals(name, ignoreCase = true) }
}
