package pl.ksiazkakucharska.domain.catalog

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes
import pl.ksiazkakucharska.data.demo.parseStagedRecipes
import pl.ksiazkakucharska.ui.halfwayAction
import pl.ksiazkakucharska.ui.timerOptions

class AirfryerRecipesTest {
    private val recipes by lazy {
        val catalog = File("src/main/assets/staged-recipes.json").readText()
        (demoRecipes + parseStagedRecipes(catalog)).map { it.forCatalog() }
    }

    @Test
    fun newRecipesAreSearchableByApplianceAndIngredient() {
        val index = CatalogIndex(recipes)
        val filter = RecipeCatalogFilters(device = PreparationDevice.AIR_FRYER)
        val all = index.find(filter, "")
        val added = all.filter { it.id.startsWith("air20-") }
        assertEquals(20, added.size)
        assertTrue(added.all { it.preparationVariants.single().title == "Airfryer" })
        assertTrue(added.all { it.mediaSources.any { source -> source.localPath != null } })
        assertTrue(index.find(filter, "losos miod AIR FRYER").any { it.id == "air20-04" })
        assertTrue(index.find(filter, "gruszki orzechy").any { it.id == "air20-20" })
        assertTrue(index.find(filter.copy(maximumMinutes = 15), "banany").any { it.id == "air20-19" })
    }

    @Test
    fun timersMatchTheStepsIncludingOptionalFinishingAndResting() {
        val added = recipes.filter { it.id.startsWith("air20-") }
        assertEquals(20, added.size)
        added.forEach { recipe ->
            val variant = recipe.preparationVariants.single()
            assertEquals(3, variant.steps.size)
            val bake = variant.steps[1]
            assertEquals(recipe.cookingMinutes, bake.durationMinutes)
            assertTrue(bake.instruction.contains("${variant.temperatureCelsius}°C"))
            for (step in variant.steps.filter { it.durationMinutes != null }) {
                val option = timerOptions(step.instruction).single()
                assertEquals(recipe.id, step.durationMinutes, option.range.first)
                assertEquals(recipe.id, step.durationMinutes, option.range.last)
                val action = when {
                    step.order == 2 -> "Piecz"
                    recipe.id in setOf("air20-07", "air20-17") -> "Odstaw"
                    else -> "Dopiecz"
                }
                assertEquals(recipe.id, action, option.action)
            }
            val reminder = when {
                recipe.id in setOf("air20-17", "air20-18", "air20-19", "air20-20") -> "Sprawdź potrawę"
                bake.instruction.contains("potrząśnij", ignoreCase = true) -> "Potrząśnij koszem"
                bake.instruction.contains("obróć", ignoreCase = true) -> "Obróć"
                else -> null
            }
            assertEquals(recipe.id, reminder, halfwayAction(bake.instruction, variant.steps.last().instruction))
        }
    }
}
