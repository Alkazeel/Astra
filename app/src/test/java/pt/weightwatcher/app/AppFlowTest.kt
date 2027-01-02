package pt.weightwatcher.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.printToString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import pt.weightwatcher.app.ui.AppRoot
import pt.weightwatcher.app.ui.theme.AstraTheme

/** Percorre a app como um utilizador: regista peso, medidas e uma refeição e vê as sugestões. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class AppFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun waitText(t: String) = try { rule.waitUntil(10_000) { has(t) } } catch (e: Throwable) {
        println(rule.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().joinToString("\n") { it.config.toString() })
        println(rule.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true)[0].printToString(maxDepth = 30))
        throw e
    }
    /** O ecrã do Robolectric é pequeno: as listas só compõem o que está visível, por isso faz scroll até ao texto. */
    private fun scrollTo(t: String) = rule.waitUntil(10_000) {
        has(t) || runCatching {
            rule.onAllNodes(androidx.compose.ui.test.hasScrollToNodeAction()).onFirst()
                .performScrollToNode(androidx.compose.ui.test.hasText(t, substring = true))
        }.isSuccess
    }
    private fun click(t: String) = rule.onAllNodesWithText(t, useUnmergedTree = true).onFirst().performClick()
    private fun type(index: Int, text: String) = rule.onAllNodes(hasSetTextAction())[index].performTextInput(text)

    @Test fun fullFlow() {
        rule.setContent { AstraTheme { AppRoot() } }
        waitText("Astra")
        scrollTo("Calorias de hoje")

        rule.onAllNodes(androidx.compose.ui.test.hasScrollToNodeAction()).onFirst().performScrollToNode(androidx.compose.ui.test.hasText("Peso"))
        // Peso (pelo atalho do início, que abre logo o diálogo)
        click("Peso")
        waitText("Registar peso")
        type(0, "92,4")
        click("Guardar")
        scrollTo("92,4 kg")

        // Medidas
        click("Medidas")
        waitText("Registar medidas")
        click("Registar medidas")
        waitText("Preenche só as medidas")
        type(0, "40")
        click("Guardar")
        scrollTo("40,0 cm")
        scrollTo("Pescoço")
        click("Pescoço")
        waitText("Onde medir")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Comida
        click("Comida")
        waitText("Nada registado")
        click("Adicionar")
        waitText("O que comeste?")
        type(0, "Francesinha")
        // a tabela offline sugere a francesinha com as calorias da porção
        waitText("1 prato (550 g) ≈ 1210 kcal")
        rule.onNodeWithText("1 prato (550 g) ≈ 1210 kcal", substring = true, useUnmergedTree = true).performClick()
        waitText("100 g: 220 kcal")
        // 2 pratos → o dobro das calorias, calculado automaticamente
        rule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("2")
        waitText("2420 kcal")
        waitText("Mais leve")
        click("Guardar")
        scrollTo("Alternativa:")

        // Editar o registo: muda as calorias e guarda por cima (não cria outro)
        rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Editar")).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitText("Editar registo")
        rule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("1500")
        click("Guardar")
        scrollTo("1500")
        check(rule.onAllNodesWithText("Francesinha", useUnmergedTree = true).fetchSemanticsNodes().size == 1)

        // Sugestões (botão da lâmpada no ecrã Comida)
        rule.onNodeWithContentDescriptionSafe("Sugestões saudáveis")
        waitText("Trocas para o que costumas comer")

        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Treino: começar o programa recomendado, registar séries e ver recordes
        click("Treino")
        waitText("PRÓXIMO TREINO")
        rule.onAllNodes(androidx.compose.ui.test.hasText("Começar", substring = true) and androidx.compose.ui.test.hasClickAction()).onFirst().performScrollTo().performClick()
        waitText("A decorrer")
        waitText("Agachamento com barra")
        // 1.º exercício: peso e reps (campos 0 e 1)
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("60")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("8")
        rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Registar série")).onFirst().performClick()
        waitText("Descanso")
        waitText("1/3")
        // só um exercício aberto de cada vez; ao completar as séries previstas passa ao seguinte
        check(rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 2)
        repeat(2) { n ->
            rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Registar série")).onFirst().performScrollTo().performClick()
            rule.waitUntil(5_000) { if (n == 0) has("2/3") else rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Concluído")).fetchSemanticsNodes().isNotEmpty() }
        }
        waitText("60 kg × 8, 8, 8") // o "8" substituiu as repetições sugeridas, não se juntou a elas
        // corrigir uma série já feita
        rule.onAllNodesWithText("Agachamento com barra").onFirst().performScrollTo().performClick()
        waitText("Toca numa série")
        rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Recorde") or androidx.compose.ui.test.hasContentDescription("Feita")).onFirst().performScrollTo().performClick()
        waitText("Apagar série")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("10")
        rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Guardar série")).onFirst().performScrollTo().performClick()
        rule.onAllNodesWithText("Agachamento com barra").onFirst().performScrollTo().performClick()
        waitText("60 kg × 10, 8, 8")
        click("Terminar")
        scrollTo("Corpo inteiro B") // o programa avançou para o dia seguinte
        scrollTo("Recordes")
        rule.onAllNodesWithText("Recordes").onFirst().performScrollTo().performClick()
        waitText("Recordes pessoais")
        waitText("1RM est.")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Início e definições
        click("Início")
        scrollTo("Astra")
        rule.onNodeWithContentDescriptionSafe("Definições")
        waitText("Perfil e metas")
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onNodeWithContentDescriptionSafe(d: String) {
        onAllNodes(androidx.compose.ui.test.hasContentDescription(d)).onFirst().performClick()
    }
}
