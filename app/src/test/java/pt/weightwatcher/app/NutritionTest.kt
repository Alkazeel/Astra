package pt.weightwatcher.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pt.weightwatcher.app.nutrition.NutritionTable
import pt.weightwatcher.app.nutrition.OpenFoodFacts

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NutritionTest {
    @Test fun searchFindsWithoutAccents() {
        assertEquals("Pão (carcaça)", NutritionTable.search("pao carc").first().name)
        assertEquals("Maçã", NutritionTable.search("maca").first().name)
        assertTrue(NutritionTable.search("frango").size >= 3)
    }

    @Test fun scalesByQuantity() {
        val ovo = NutritionTable.find("Ovo")!!
        val dois = ovo.forGrams(2 * ovo.portions.first().grams)
        assertEquals(160, dois.kcal)
        assertEquals(13.75, dois.protein!!, 0.01)
    }

    @Test fun tableIsSane() {
        NutritionTable.items.forEach {
            val macroKcal = 4 * (it.protein100 ?: 0.0) + 4 * (it.carbs100 ?: 0.0) + 9 * (it.fat100 ?: 0.0)
            // calorias declaradas coerentes com os macros (±35%, há álcool e fibra), salvo quase zero
            if (it.kcal100 > 20 && !it.name.startsWith("Vinho") && !it.name.startsWith("Cerveja"))
                assertTrue("${it.name}: ${it.kcal100} vs $macroKcal", macroKcal in it.kcal100 * 0.65..it.kcal100 * 1.35)
        }
        assertEquals(NutritionTable.items.size, NutritionTable.items.map { it.name }.distinct().size)
    }

    @Test fun parsesOpenFoodFactsProduct() {
        val json = """{"code":"5601234567890","product_name":"Iogurte grego","product_name_pt":"Iogurte grego natural","brands":"Marca X, Outra",
            "serving_quantity":"125","product_quantity":"500","quantity":"4 x 125 g",
            "nutriments":{"energy-kcal_100g":118,"proteins_100g":4.6,"carbohydrates_100g":4.1,"fat_100g":9.2}}"""
        val p = OpenFoodFacts.parseProduct(JSONObject(json))!!
        assertEquals("Iogurte grego natural", p.name)
        assertEquals("Marca X", p.brand)
        assertEquals(118.0, p.kcal100, 0.01)
        assertEquals(125.0, p.portions.first().grams, 0.01)
        assertEquals(148, p.forGrams(125.0).kcal)
    }

    @Test fun parsesKilojoulesAndSkipsWithoutEnergy() {
        val kj = OpenFoodFacts.parseProduct(JSONObject("""{"product_name":"Sumo","quantity":"1 l","nutriments":{"energy_100g":184}}"""))
        assertNotNull(kj); assertEquals(44.0, kj!!.kcal100, 0.1); assertTrue(kj.liquid)
        assertNull(OpenFoodFacts.parseProduct(JSONObject("""{"product_name":"Sem dados","nutriments":{}}""")))
        val list = OpenFoodFacts.parseSearch("""{"products":[{"product_name":"A","nutriments":{"energy-kcal_100g":100}},{"product_name":"","nutriments":{}}]}""")
        assertEquals(1, list.size)
    }
}
