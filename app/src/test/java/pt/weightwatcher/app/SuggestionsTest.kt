package pt.weightwatcher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.suggestions.HealthySuggestions

class SuggestionsTest {
    private fun id(name: String) = HealthySuggestions.ruleFor(name)?.id

    @Test fun matchesRules() {
        assertEquals("francesinha", id("Francesinha especial"))
        assertEquals("batatafrita", id("Batatas fritas"))
        assertEquals("doces", id("Chocolate de leite"))
        assertEquals("doces", id("Arroz doce"))
        assertEquals("refrigerantes", id("Coca-Cola"))
        assertEquals("bifana", id("Bifana em pão"))
        assertEquals("pastelaria", id("Pastel de nata"))
        assertEquals("pastelaria", id("Bolachas Maria"))
        assertEquals("bacalhaunatas", id("Bacalhau com natas"))
        assertNull(id("Batata-doce assada"))
        assertNull(id("Salada mista"))
    }

    @Test fun analysesLog() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val foods = listOf(
            FoodEntry(timestamp = now, meal = "JANTAR", name = "Francesinha", calories = 1200),
            FoodEntry(timestamp = now - day, meal = "JANTAR", name = "francesinha", calories = 1100),
            FoodEntry(timestamp = now - day, meal = "ALMOCO", name = "Coca-cola", calories = 140),
        )
        val r = HealthySuggestions.analyse(foods, UserSettings(dailyKcalGoal = 1800))
        assertEquals("francesinha", r.foods.first().rule.id)
        assertEquals(2, r.foods.first().timesEaten)
        assertEquals(2, r.daysLogged)
        assertTrue(r.tips.isNotEmpty())
    }
}
