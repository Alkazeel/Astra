package pt.weightwatcher.app.shots

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTouchInput
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.weightwatcher.app.AstraApp
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.MeasurementEntry
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.data.WeightEntry
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.ui.AppRoot
import java.io.File

/** Percorre todos os ecrãs para revisão visual (só corre com -Pscreenshots). */
abstract class ReviewTour(private val prefix: String, private val mode: String, private val palette: String, private val fontScale: Float) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(800)
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
        val dir = File(System.getProperty("shots.dir")!!, "review").apply { mkdirs() }
        File(dir, "${prefix}_$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun click(t: String) = rule.onAllNodesWithText(t, useUnmergedTree = true).onFirst().performClick()
    private fun clickLast(t: String) = rule.onAllNodesWithText(t, useUnmergedTree = true).let { it[it.fetchSemanticsNodes().size - 1] }.performClick()
    private fun desc(d: String) = rule.onAllNodes(hasContentDescription(d)).onFirst().performClick()
    private fun back() { rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }; rule.mainClock.advanceTimeBy(800) }
    private fun scrollTo(t: String) = runCatching { rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(t, substring = true)) }
    private fun scrollEnd() = repeat(6) { runCatching { rule.onAllNodes(hasScrollToNodeAction()).onFirst().performTouchInput { swipeUp() } } }

    @Test fun tour() {
        assumeTrue(System.getProperty("shots.dir") != null)
        RuntimeEnvironment.setFontScale(fontScale)
        val app = rule.activity.application as AstraApp
        val r = app.repository
        val day = 86_400_000L
        val now = System.currentTimeMillis()
        runBlocking {
            r.settings.save(UserSettings(heightCm = 178.0, goalWeightKg = 82.0, dailyKcalGoal = 2100))
            listOf(96.0, 95.4, 95.1, 94.6, 94.8, 94.0, 93.5, 93.1, 92.9, 92.4).forEachIndexed { i, w ->
                r.weights.insert(WeightEntry(timestamp = now - (45 - i * 5) * day, weightKg = w, bodyFatPct = 27.0 - i * 0.3))
            }
            listOf(104.0, 102.5, 101.0, 99.5).forEachIndexed { i, v ->
                r.measurements.insertAll(listOf(
                    MeasurementEntry(timestamp = now - (30 - i * 10) * day, type = "CINTURA", valueCm = v),
                    MeasurementEntry(timestamp = now - (30 - i * 10) * day, type = "ANCA", valueCm = v + 4),
                    MeasurementEntry(timestamp = now - (30 - i * 10) * day, type = "BRACO", valueCm = 36.0 - i * 0.2),
                ))
            }
            r.foods.insert(FoodEntry(timestamp = now - 3_600_000, meal = "PEQUENO_ALMOCO", name = "Iogurte grego natural", calories = 120, proteinG = 11.0))
            r.foods.insert(FoodEntry(timestamp = now - 1_800_000, meal = "ALMOCO", name = "Frango grelhado com salada", calories = 400, proteinG = 45.0))
            r.foods.insert(FoodEntry(timestamp = now - 900_000, meal = "LANCHE", name = "Pastel de nata", calories = 250, proteinG = 4.0))
            r.foods.insert(FoodEntry(timestamp = now - 2 * day, meal = "JANTAR", name = "Francesinha", calories = 1200))
            r.foods.insert(FoodEntry(timestamp = now - 5 * day, meal = "JANTAR", name = "Francesinha", calories = 1150))
            for (k in 0..3) {
                val start = now - (12 - k * 3) * day
                val id = r.workouts.insertSession(WorkoutSession(startedAt = start, endedAt = start + 55 * 60_000, programId = "fullbody", dayName = if (k % 2 == 0) "Corpo inteiro A" else "Corpo inteiro B"))
                repeat(3) { j -> r.workouts.insertSet(WorkoutSet(sessionId = id, exercise = "Supino plano com barra", weightKg = 60.0 + k * 2.5, reps = 8 + (j % 2), timestamp = start + j * 60_000)) }
                repeat(3) { j -> r.workouts.insertSet(WorkoutSet(sessionId = id, exercise = "Agachamento com barra", weightKg = 80.0 + k * 5, reps = 8, timestamp = start + (5 + j) * 60_000)) }
            }
        }
        rule.runOnUiThread { r.settings.save(r.settings.state.value.copy(themeMode = mode, palette = palette)) }
        rule.setContent { AppRoot() }
        rule.waitUntil(5000) { rule.onAllNodesWithText("PESO ATUAL").fetchSemanticsNodes().isNotEmpty() }
        shot("01_inicio")
        scrollEnd(); shot("02_inicio_fim")
        clickLast("Peso"); shot("03_peso")
        scrollTo("Massa gorda"); shot("04_peso_gordura")
        scrollEnd(); shot("05_peso_registos")
        click("Medidas"); shot("06_medidas")
        scrollEnd(); shot("07_medidas_lista")
        scrollTo("Cintura"); click("Cintura"); shot("08_medida_detalhe")
        scrollEnd(); shot("09_medida_registos")
        back()
        rule.onAllNodesWithText("Registar medidas", useUnmergedTree = true).onFirst().performClick(); shot("10_registar_medidas")
        back()
        click("Comida"); shot("11_comida")
        scrollEnd(); shot("12_comida_fim")
        click("Adicionar"); shot("12a_adicionar")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("ovo"); shot("12b_pesquisa")
        rule.onAllNodesWithText("1 ovo (55 g)", substring = true, useUnmergedTree = true).onFirst().performClick(); shot("12c_escolhido")
        rule.onAllNodes(hasSetTextAction())[1].performTextClearance(); rule.onAllNodes(hasSetTextAction())[1].performTextInput("3"); shot("12d_quantidade")
        scrollEnd(); shot("12e_fim")
        back()
        rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes() // garante que voltou
        desc("Sugestões saudáveis"); shot("13_sugestoes")
        scrollEnd(); shot("14_sugestoes_fim")
        back()
        click("Treino"); shot("15_treino")
        scrollEnd(); shot("16_treino_fim")
        scrollTo("Programa"); click("Programa"); shot("17_programas")
        click("Máquinas para começar"); shot("18_programa_aberto")
        back()
        scrollTo("Recordes"); click("Recordes"); shot("19_recordes")
        click("Supino plano com barra"); shot("20_exercicio")
        back(); back()
        scrollTo("Começar"); rule.onAllNodesWithText("Começar", substring = true).onFirst().performScrollTo().performClick()
        rule.waitUntil(5000) { rule.onAllNodes(hasContentDescription("Registar série")).fetchSemanticsNodes().isNotEmpty() }
        shot("21_treino_em_curso")
        repeat(4) { i ->
            rule.onAllNodes(hasContentDescription("Registar série")).onFirst().performScrollTo().performClick()
            rule.waitUntil(5000) { rule.onAllNodesWithText("${i + 1}/15 séries", substring = true).fetchSemanticsNodes().isNotEmpty() }
            rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        }
        shot("21b_treino_com_series")
        rule.onAllNodes(hasContentDescription("Recorde") or hasContentDescription("Feita")).onFirst().performClick(); shot("21c_corrigir_serie")
        click("Cancelar")
        scrollTo("Elevação de pernas"); rule.onAllNodesWithText("Elevação de pernas").onFirst().performScrollTo().performClick(); shot("21d_peso_corporal")
        scrollEnd(); shot("22_treino_em_curso_fim")
        back()
        shot("22b_treino_a_decorrer")
        scrollTo("Histórico");
        clickLast("Corpo inteiro A"); shot("22c_treino_feito")
        back()
        clickLast("Semana"); shot("25_semana")
        scrollEnd(); shot("26_semana_fim")
        scrollTo("A tua semana"); desc("Editar plano"); shot("27_editar_plano")
        scrollEnd(); shot("28_editar_plano_fim")
        back()
        desc("Lembretes"); shot("29_lembretes")
        back()
        click("Início")
        scrollTo("Astra"); desc("Definições"); shot("23_definicoes")
        scrollEnd(); shot("24_definicoes_fim")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi", application = AstraApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReviewLight : ReviewTour("claro", "light", "astra", 1f)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xxhdpi", application = AstraApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReviewDarkSmallBigFont : ReviewTour("escuro", "dark", "sol", 1.3f)
