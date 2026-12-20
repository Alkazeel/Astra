package pt.weightwatcher.app.suggestions

import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.UserSettings

data class Alternative(val name: String, val kcal: Int, val how: String)

data class Rule(
    val id: String,
    val label: String,
    val keywords: List<String>,
    val alternatives: List<Alternative>,
)

data class FoodSuggestion(
    val rule: Rule,
    val timesEaten: Int,
    val avgKcal: Int,
    val examples: List<String>,
) {
    /** Poupança estimada por vez, face à melhor alternativa. */
    val savingPerTime: Int get() = (avgKcal - (rule.alternatives.minOfOrNull { it.kcal } ?: avgKcal)).coerceAtLeast(0)
}

data class Tip(val title: String, val text: String)

data class SuggestionsResult(
    val foods: List<FoodSuggestion>,
    val tips: List<Tip>,
    val daysLogged: Int,
    val avgDailyKcal: Int?,
)

/**
 * Motor de sugestões local (funciona sem internet): reconhece pratos/alimentos frequentes no registo
 * e propõe alternativas mais saudáveis com menos calorias e mais proteína/legumes.
 */
object HealthySuggestions {

    val rules: List<Rule> = listOf(
        Rule("francesinha", "Francesinha", listOf("francesinha"), listOf(
            Alternative("Tosta de pão integral com fiambre de peru, queijo magro e ovo", 420, "Tosta no forno com molho de tomate caseiro picante em vez do molho de cerveja e natas."),
            Alternative("Francesinha \"fit\"", 600, "Pão integral, bife de peru grelhado, 1 fatia de queijo, molho de tomate e cerveja sem álcool, sem batatas fritas e com salada."),
        )),
        Rule("fastfood", "Hambúrguer / fast-food", listOf("hamburguer", "burger", "mcdonald", "mc donald", "burger king", "big mac", "menu"), listOf(
            Alternative("Hambúrguer caseiro de frango ou peru em pão integral", 450, "Carne picada magra grelhada, alface, tomate, cebola e iogurte com mostarda como molho."),
            Alternative("Hambúrguer no prato com salada e batata-doce assada", 500, "Sem pão, com metade do prato em salada."),
        )),
        Rule("batatafrita", "Batatas fritas", listOf("batata frita", "batatas fritas", "fritas", "chips"), listOf(
            Alternative("Batata assada no forno ou air fryer", 180, "Às rodelas, com 1 colher de chá de azeite, alho e orégãos."),
            Alternative("Batata-doce assada", 170, "Em palitos no forno com pimentão-doce."),
            Alternative("Legumes salteados", 90, "Curgete, cenoura e feijão-verde salteados em pouco azeite."),
        )),
        Rule("pizza", "Pizza", listOf("pizza"), listOf(
            Alternative("Pizza em base de tortilha integral", 380, "Molho de tomate, mozzarella light, cogumelos, pimento e peito de frango, 10 min no forno."),
            Alternative("Metade da pizza + salada grande", 450, "Partilha a pizza e completa com uma salada com vinagrete leve."),
        )),
        Rule("bacalhaunatas", "Bacalhau com natas / à Brás", listOf("bacalhau com natas", "bacalhau a bras", "bacalhau bras", "bacalhau espiritual"), listOf(
            Alternative("Bacalhau cozido com grão, ovo e legumes", 520, "Regado com um fio de azeite e alho em vez de natas."),
            Alternative("Bacalhau com natas leve", 480, "Natas de soja light ou bechamel com leite magro, metade da batata e couve-flor."),
            Alternative("Bacalhau à Brás de forno com batata palha no forno e mais cebola", 500, "Batata palha feita no forno e ovo mexido sem óleo."),
        )),
        Rule("fritos", "Fritos, panados e salgados", listOf("panado", "frito", "frita", "rissol", "croquete", "chamuça", "samosa", "pastel de bacalhau", "nuggets", "douradinhos"), listOf(
            Alternative("A mesma receita na air fryer ou no forno", 0, "Panados no forno com pão ralado integral; poupa normalmente 30 a 40% das calorias."),
            Alternative("Peixe ou frango grelhado com salada", 350, "Mantém a proteína e retira o óleo."),
        )),
        Rule("enchidos", "Enchidos e carnes processadas", listOf("alheira", "chourico", "salsicha", "farinheira", "bacon", "salame", "cachorro"), listOf(
            Alternative("Alheira de aves no forno com grelos e batata cozida", 550, "Escolhe alheira de aves e asse no forno sem ovo estrelado."),
            Alternative("Salsichas de peru ou frango grelhadas com legumes", 350, "Menos gordura e sal que as tradicionais."),
        )),
        Rule("pratosgordos", "Pratos tradicionais pesados", listOf("feijoada", "cozido", "arroz de pato", "rojoes", "tripas", "leitao", "cabidela", "carne de porco a alentejana"), listOf(
            Alternative("Feijoada de legumes ou de frango", 480, "Feijão, cenoura, couve, frango sem pele e só um pouco de chouriço para sabor."),
            Alternative("Arroz de pato no forno com peito de pato sem pele e mais legumes", 550, "Metade do arroz e a outra metade do prato em brócolos."),
            Alternative("Meia dose + sopa de legumes antes", 450, "A sopa sacia e ajuda a comer menos do prato principal."),
        )),
        Rule("massa", "Massa / lasanha", listOf("massa", "esparguete", "lasanha", "carbonara", "bolonhesa", "macarrao", "noodles"), listOf(
            Alternative("Esparguete de curgete com bolonhesa de peru", 350, "Ou metade massa integral, metade curgete em fitas."),
            Alternative("Massa integral com atum, tomate e espinafres", 450, "Mais fibra e proteína, menos molho cremoso."),
            Alternative("Lasanha de beringela", 400, "Fatias de beringela grelhada em vez das placas de massa e bechamel com leite magro."),
        )),
        Rule("doces", "Chocolate, gelado e doces", listOf("chocolate", "gelado", "nutella", "gomas", "doces", "sobremesa", "mousse", "pudim", "arroz doce", "leite creme"), listOf(
            Alternative("Gelado caseiro de banana congelada", 120, "Banana congelada triturada com cacau ou frutos vermelhos."),
            Alternative("Mousse de iogurte grego e cacau", 150, "Iogurte grego natural, cacau magro e um pouco de mel."),
            Alternative("Chocolate negro 85%", 110, "2 quadrados, devagar."),
        )),
        Rule("arrozbranco", "Arroz branco em grande quantidade", listOf("arroz"), listOf(
            Alternative("Arroz integral (meia chávena) + legumes", 180, "Mais fibra e saciedade."),
            Alternative("Arroz de couve-flor", 60, "Couve-flor ralada salteada; pode misturar-se a meias com arroz."),
        )),
        Rule("kebab", "Kebab / shawarma / wraps de take-away", listOf("kebab", "shawarma", "durum", "doner", "wrap"), listOf(
            Alternative("Wrap integral de frango grelhado", 420, "Frango, alface, tomate, pepino e molho de iogurte."),
            Alternative("Kebab em prato com salada (sem pão nem batatas)", 450, "Pede o molho à parte."),
        )),
        Rule("bifana", "Bifana / prego / sandes quentes", listOf("bifana", "prego", "sandes", "sanduiche", "tosta mista", "cachorro"), listOf(
            Alternative("Prego de peru em pão integral com salada", 380, "Bife de peru grelhado, mostarda e alface."),
            Alternative("Sandes de atum com ovo e tomate em pão integral", 350, "Atum ao natural misturado com iogurte em vez de maionese."),
        )),
        Rule("pao", "Pão branco / tostas", listOf("pao", "carcaca", "torrada", "tosta", "baguete", "papo seco"), listOf(
            Alternative("Pão integral ou de centeio", 95, "Uma fatia em vez de uma carcaça, com queijo fresco ou fiambre de peru."),
            Alternative("Panquecas de aveia, banana e ovo", 250, "40 g de aveia, 1 ovo, meia banana."),
        )),
        Rule("pastelaria", "Bolos e pastelaria", listOf("bolo", "pastel", "croissant", "bola de berlim", "donut", "queque", "palmier", "bolacha", "biscoito", "waffle", "crepe"), listOf(
            Alternative("Iogurte grego natural com fruta e canela", 180, "Doce, cremoso e com proteína."),
            Alternative("Bolo de caneca de aveia e banana", 220, "Aveia, banana, ovo e cacau magro, 2 min no micro-ondas."),
            Alternative("Fruta + 2 quadrados de chocolate negro 70%", 150, "Mata a vontade de doce com menos açúcar."),
        )),
        Rule("snacks", "Batatas de pacote e snacks salgados", listOf("pringles", "doritos", "ruffles", "snack", "aperitivo", "pipocas doces", "batatas de pacote"), listOf(
            Alternative("Pipocas caseiras sem manteiga", 110, "30 g de milho no micro-ondas num saco de papel, com sal e pimentão."),
            Alternative("Grão-de-bico tostado com especiarias", 150, "Grão cozido seco e assado no forno."),
            Alternative("Palitos de cenoura e pepino com húmus", 130, "Crocante e com fibra."),
        )),
        Rule("refrigerantes", "Refrigerantes e sumos", listOf("refrigerante", "coca", "cola", "fanta", "sprite", "ice tea", "iced tea", "7up", "sumo", "nectar", "energetica", "red bull", "monster"), listOf(
            Alternative("Água com gás, limão e hortelã", 0, "Mantém a sensação de bebida fresca."),
            Alternative("Versão zero", 2, "Se não conseguires largar, pelo menos sem açúcar."),
            Alternative("Chá frio caseiro sem açúcar", 5, "Chá verde ou de frutos com gelo."),
        )),
        Rule("alcool", "Álcool", listOf("cerveja", "imperial", "fino", "vinho", "gin", "whisky", "vodka", "sangria", "cocktail", "shot", "caipirinha", "mojito"), listOf(
            Alternative("Cerveja sem álcool", 60, "Menos de metade das calorias."),
            Alternative("Spritz de vinho com água com gás", 70, "Meio copo de vinho com água com gás e gelo."),
            Alternative("Água com gás entre bebidas", 0, "Uma por cada bebida alcoólica."),
        )),
        Rule("cereais", "Cereais açucarados", listOf("cereais", "chocapic", "estrelitas", "nesquik", "kelloggs", "corn flakes", "granola"), listOf(
            Alternative("Papas de aveia com fruta", 250, "Aveia em flocos com leite magro, canela e frutos vermelhos."),
            Alternative("Iogurte grego com aveia e fruta", 230, "Mais proteína, sacia até ao almoço."),
        )),
        Rule("maionese", "Molhos e maionese", listOf("maionese", "ketchup", "molho", "natas", "manteiga"), listOf(
            Alternative("Molho de iogurte, limão e ervas", 30, "Iogurte natural, limão, alho e salsa ou coentros."),
            Alternative("Mostarda ou molho de tomate caseiro", 20, "Muito menos gordura."),
        )),
    )

    private fun String.words() = " " + normalized().replace(Regex("[^a-z0-9]+"), " ").trim() + " "

    /** Primeira regra cujo nome coincide (mais específicas primeiro na lista acima). */
    fun ruleFor(foodName: String): Rule? {
        val n = foodName.words()
        return rules.firstOrNull { r -> r.keywords.any { k -> n.contains(k.words().trimEnd()) } }
    }

    fun analyse(entries: List<FoodEntry>, settings: UserSettings): SuggestionsResult {
        val byRule = entries.mapNotNull { e -> ruleFor(e.name)?.let { it to e } }.groupBy({ it.first }, { it.second })
        val foods = byRule.map { (rule, list) ->
            FoodSuggestion(
                rule = rule,
                timesEaten = list.size,
                avgKcal = list.map { it.calories }.average().toInt(),
                examples = list.map { it.name }.distinctBy { it.normalized() }.take(3),
            )
        }.sortedByDescending { it.timesEaten * it.avgKcal.coerceAtLeast(100) }

        val byDay = entries.groupBy { Dates.toDate(it.timestamp) }
        val daysLogged = byDay.size
        val avgKcal = if (daysLogged > 0) byDay.values.map { d -> d.sumOf { it.calories } }.average().toInt() else null

        val tips = buildList {
            if (avgKcal != null && daysLogged >= 2) {
                val diff = avgKcal - settings.dailyKcalGoal
                if (diff > 150) add(Tip("Acima da meta diária", "Nos dias registados comeste em média $avgKcal kcal, cerca de $diff acima da tua meta de ${settings.dailyKcalGoal}. Trocar 1 ou 2 dos pratos abaixo resolve a maior parte."))
                else if (diff < -700) add(Tip("Muito abaixo da meta", "Média de $avgKcal kcal por dia. Comer demasiado pouco costuma levar a fome e a excessos; confirma se registaste tudo."))
                else add(Tip("Dentro da meta", "Média de $avgKcal kcal por dia face à meta de ${settings.dailyKcalGoal}. Bom trabalho, continua!"))
            }
            val withProtein = byDay.values.filter { d -> d.any { it.proteinG != null } }
            if (withProtein.size >= 2) {
                val avgP = withProtein.map { d -> d.sumOf { it.proteinG ?: 0.0 } }.average()
                val goal = settings.proteinGoalG ?: 100
                if (avgP < goal * 0.8) add(Tip("Pouca proteína", "Média de ${avgP.toInt()} g de proteína por dia. Ovos, iogurte grego, frango, peixe, atum e leguminosas ajudam a manter a massa muscular e a saciedade."))
            }
            val late = entries.count { Dates.toDateTime(it.timestamp).hour >= 22 || Dates.toDateTime(it.timestamp).hour < 4 }
            if (late >= 3) add(Tip("Petiscos à noite", "Registaste $late alimentos depois das 22h. Um chá ou um iogurte natural costumam chegar."))
            val drinks = entries.count { ruleFor(it.name)?.id in setOf("refrigerantes", "alcool") }
            if (drinks >= 3) {
                val kcal = entries.filter { ruleFor(it.name)?.id in setOf("refrigerantes", "alcool") }.sumOf { it.calories }
                add(Tip("Calorias líquidas", "$drinks bebidas com $kcal kcal no período. São calorias que não saciam: é das trocas mais fáceis."))
            }
            val veg = listOf("sopa", "salada", "legume", "brocolo", "espinafre", "couve", "cenoura", "curgete", "alface", "tomate", "feijao verde", "grelos")
            val daysWithVeg = byDay.values.count { d -> d.any { e -> veg.any { e.name.normalized().contains(it) } } }
            if (daysLogged >= 3 && daysWithVeg < daysLogged / 2.0) add(Tip("Mais legumes", "Só em $daysWithVeg de $daysLogged dias aparecem sopa ou legumes. Uma sopa de legumes antes do almoço e do jantar reduz as calorias da refeição."))
            val big = entries.filter { it.calories >= 900 && ruleFor(it.name) == null }.distinctBy { it.name.normalized() }.take(3)
            big.forEach { add(Tip("Refeição muito calórica: ${it.name}", "${it.calories} kcal. Experimenta meia dose acompanhada de salada, ou a versão grelhada/no forno.")) }
        }
        return SuggestionsResult(foods, tips, daysLogged, avgKcal)
    }

    /** Ideias gerais quando ainda não há registos suficientes. */
    val generalIdeas = listOf(
        Alternative("Pequeno-almoço: iogurte grego com aveia e frutos vermelhos", 300, "Proteína e fibra para chegar ao almoço sem fome."),
        Alternative("Almoço: frango grelhado, arroz integral e salada", 500, "Metade do prato em legumes, um quarto proteína, um quarto hidratos."),
        Alternative("Lanche: maçã com 1 colher de manteiga de amendoim", 180, "Doce e saciante."),
        Alternative("Jantar: sopa de legumes + peixe no forno com legumes", 450, "Leve e com muita proteína."),
        Alternative("Omelete de claras com espinafres e cogumelos", 200, "Rápido e com muita proteína."),
        Alternative("Salada de grão, atum, ovo, tomate e cebola roxa", 450, "Prato frio completo para levar para o trabalho."),
    )
}
