package pl.ksiazkakucharska.ui

import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.parseStagedRecipes
import java.io.File

class AuditRegressionTest {
    private val catalog by lazy { parseStagedRecipes(File("src/main/assets/staged-recipes.json").readText()).associateBy { it.id } }
    private fun step(id: String, number: Int, servings: Int? = null): String {
        val recipe = catalog.getValue(id)
        val text = recipe.preparationVariants.first().steps[number - 1].instruction
        return portionText(id, text, servings ?: recipe.servings, recipe.servings)
    }

    @Test fun halfPortions() {
        assertTrue(step("pl50-18", 1, 2).let { "20 g" in it && "62,5 ml" in it && "20 minut" in it })
        assertTrue(step("pl50-18", 2, 2).let { "62,5 ml" in it && "230 g" in it })
        assertTrue(step("pl50-18", 3, 2).contains("6 bułeczek"))
        assertTrue(step("pl50-18", 3, 1).contains("3 bułeczki"))
        assertTrue(step("pl50-08", 1, 1).let { "200 ml" in it && "50 ml" in it })
        assertTrue(yolkHint("Jajka", "2.5".toBigDecimal()).contains("połowę"))
    }

    @Test fun butterAndClock() {
        for (n in listOf(6,12,24)) {
            assertTrue(step("pl50-42", 1, n).contains("${150*n/12} g"))
            assertTrue(step("pl50-42", 3, n).contains("${200*n/12} g"))
            assertTrue(step("pl50-42", 2, n).contains("200°C"))
            assertEquals(listOf("Studź budyń", "Schłódź ciasto"), timerOptions(step("pl50-42",3,n)).map { it.action })
        }
    }

    @Test fun fractionalMinutes() {
        val pierogi = timerOptions(step("polish-pierogi-ruskie-01",5)).single()
        assertEquals("90 s", pierogi.label)
        val racuchy = timerOptions(step("polish-racuchy-apple-01",5)).single()
        assertEquals("90–120 s", racuchy.label)
        assertEquals(listOf(90,105,120), racuchy.shortcuts)
        val timer = KitchenTimer.startSeconds(5, pierogi.firstSeconds, 0, null)
        assertEquals(90L, timer.seconds(0))
        assertEquals(0L, timer.seconds(90000))
        assertEquals(90, timer.initialSeconds)
    }

    @Test fun preserveFixedQuantitiesAndEnergyBasis() {
        val text = "Pojemność 3 l. Piecz w 170°C przez 15 minut."
        assertEquals(text, portionText("pl50-18", text, 2, 4))
        assertEquals("188 kcal / 100 g", energyPer100g(catalog.getValue("polish-krokiety-miesne-01").calorieBasis))
        assertEquals("348 kcal / 100 g", energyPer100g(catalog.getValue("polish-makowiec-zawijany-01").calorieBasis))
    }
}
