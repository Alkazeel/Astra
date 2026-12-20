package pt.weightwatcher.app.shots

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
import pt.weightwatcher.app.ui.theme.AstraTheme
import java.io.File

/** Gera capturas de ecrã com dados de exemplo (só corre com -Pscreenshots). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi", application = AstraApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Screenshots {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
        val dir = File(System.getProperty("shots.dir") ?: "build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun click(t: String) = rule.onAllNodesWithText(t, useUnmergedTree = true).onFirst().performClick()

    private fun back() { rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }; rule.mainClock.advanceTimeBy(800) }
    private fun scrollTo(t: String) {
        rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(t))
        rule.mainClock.advanceTimeBy(800)
    }
    private fun theme(mode: String, palette: String) {
        val r = (rule.activity.application as AstraApp).repository
        rule.runOnUiThread { r.settings.save(r.settings.state.value.copy(themeMode = mode, palette = palette)) }
        rule.mainClock.advanceTimeBy(1500)
    }

    @Test fun capture() {
        assumeTrue(System.getProperty("shots.dir") != null)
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
        rule.setContent { AstraTheme { AppRoot() } }
        rule.waitUntil(5000) { rule.onAllNodesWithText("PESO ATUAL").fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(2000)
        shot("1_inicio")
        rule.onAllNodesWithText("Peso", useUnmergedTree = true).let { it[it.fetchSemanticsNodes().size - 1] }.performClick()
        rule.mainClock.advanceTimeBy(1000); shot("3_peso")
        scrollTo("Registos"); shot("3b_peso_registos")
        click("Medidas"); rule.mainClock.advanceTimeBy(1000); shot("4_medidas")
        scrollTo("As tuas medidas"); shot("4b_medidas_lista")
        click("Comida"); rule.mainClock.advanceTimeBy(1000); shot("5_comida")
        rule.onAllNodes(hasContentDescription("Sugestões saudáveis")).onFirst().performClick(); rule.mainClock.advanceTimeBy(1000); shot("6_sugestoes")
        back()
        click("Treino"); rule.mainClock.advanceTimeBy(1000); shot("7_treino")
        scrollTo("Programas por nível"); shot("7b_treino_niveis")
        click("Intermédio"); rule.mainClock.advanceTimeBy(1000); shot("9_programas")
        back()
        rule.onAllNodesWithText("Começar", substring = true).onFirst().performScrollTo().performClick(); rule.mainClock.advanceTimeBy(1500); shot("8_treino_em_curso")
        back()
        click("Início"); rule.mainClock.advanceTimeBy(1000)
        theme("dark", "astra"); shot("10_inicio_escuro")
        click("Comida"); rule.mainClock.advanceTimeBy(1000); shot("11_comida_escuro")
        rule.onAllNodesWithText("Peso", useUnmergedTree = true).let { it[it.fetchSemanticsNodes().size - 1] }.performClick()
        rule.mainClock.advanceTimeBy(1000); shot("12_peso_escuro")
        click("Treino"); rule.mainClock.advanceTimeBy(1000); shot("13_treino_escuro")
        click("Início"); rule.mainClock.advanceTimeBy(1000)
        theme("light", "oceano"); shot("14_inicio_oceano")
        theme("dark", "sol"); shot("15_inicio_sol_escuro")
        theme("light", "framboesa")
        rule.onAllNodes(hasContentDescription("Definições")).onFirst().performClick(); rule.mainClock.advanceTimeBy(1000); shot("16_definicoes")
    }
}
