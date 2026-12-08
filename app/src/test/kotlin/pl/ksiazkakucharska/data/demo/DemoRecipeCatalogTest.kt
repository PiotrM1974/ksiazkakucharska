package pl.ksiazkakucharska.data.demo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.PreparationVerification

class DemoRecipeCatalogTest {
    @Test
    fun starterCatalogContainsTwentyDistinctRecipesWithDetailedVariants() {
        assertEquals(33, demoRecipes.size)
        assertEquals(demoRecipes.size, demoRecipes.map { it.id }.distinct().size)
        assertTrue(demoRecipes.all { it.ingredients.isNotEmpty() && it.preparationVariants.isNotEmpty() })
        assertTrue(demoRecipes.all { recipe -> recipe.preparationVariants.all { it.steps.isNotEmpty() } })
        assertEquals(19, demoRecipes.count { recipe -> recipe.preparationVariants.all { it.verification == PreparationVerification.NEEDS_HOME_TRIAL } })
    }
}
