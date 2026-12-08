package pl.ksiazkakucharska.data.demo

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.nutrition.estimateCalories

class SourcedRecipeEnrichmentTest {
    @Test
    fun fourExpandedRecipesHaveSourceBackedIngredientsStepsAndCalorieEstimates() {
        val recipes = demoRecipes.associateBy { it.id }
        val ids = listOf("polish-potato-pancakes", "spanish-potato-tortilla", "american-pancakes", "thai-coconut-chicken-curry")
        assertTrue(ids.all(recipes::containsKey))

        ids.forEach { id ->
            val recipe = recipes.getValue(id)
            assertTrue(recipe.sources.any { !it.url.isNullOrBlank() })
            assertTrue(recipe.preparationVariants.any { it.verification == PreparationVerification.SOURCE_SUPPORTED })
            assertTrue(recipe.preparationVariants.all { it.steps.size >= 4 })
            assertNotNull(estimateCalories(recipe).kcalPerServing)
        }

        assertEquals(2, recipes.getValue("polish-potato-pancakes").servings)
        assertEquals(BigDecimal("900"), recipes.getValue("polish-potato-pancakes").ingredients.first { it.name == "Ziemniaki" }.quantity)
        assertEquals(BigDecimal("500"), recipes.getValue("spanish-potato-tortilla").ingredients.first { it.name == "Ziemniaki" }.quantity)
        assertEquals(3, recipes.getValue("american-pancakes").ingredients.first { it.name == "Jajka" }.quantity?.toInt())
        assertEquals(BigDecimal("500"), recipes.getValue("thai-coconut-chicken-curry").ingredients.first { it.name.contains("kurczaka", true) }.quantity)
    }
}
