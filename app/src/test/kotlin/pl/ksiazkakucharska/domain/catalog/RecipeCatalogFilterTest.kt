package pl.ksiazkakucharska.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeCatalogFilterTest {
    private val recipes = listOf(
        RecipeSummary(
            id = "polish-soup",
            category = RecipeCategory.SOUP,
            cuisines = setOf(Cuisine.POLISH),
            totalMinutes = 35,
            devices = setOf(PreparationDevice.POT),
        ),
        RecipeSummary(
            id = "italian-chicken",
            category = RecipeCategory.MAIN,
            cuisines = setOf(Cuisine.ITALIAN),
            totalMinutes = 40,
            devices = setOf(PreparationDevice.AIR_FRYER, PreparationDevice.OVEN),
        ),
        RecipeSummary(
            id = "french-dessert",
            category = RecipeCategory.DESSERT,
            cuisines = setOf(Cuisine.FRENCH),
            totalMinutes = 25,
            devices = setOf(PreparationDevice.NO_COOKING),
        ),
    )

    @Test
    fun combinesCategoryCuisineDeviceAndTimeFilters() {
        val result = filterRecipes(
            recipes,
            RecipeCatalogFilters(
                category = RecipeCategory.MAIN,
                cuisines = setOf(Cuisine.ITALIAN),
                device = PreparationDevice.AIR_FRYER,
                maximumMinutes = 40,
            ),
        )

        assertEquals(listOf("italian-chicken"), result.map(RecipeSummary::id))
    }

    @Test
    fun emptyFiltersReturnAllRecipesInOriginalOrder() {
        assertEquals(recipes, filterRecipes(recipes, RecipeCatalogFilters()))
    }
}
