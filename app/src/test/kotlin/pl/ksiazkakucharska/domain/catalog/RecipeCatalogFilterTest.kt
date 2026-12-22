package pl.ksiazkakucharska.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes

class RecipeCatalogFilterTest {
    @Test
    fun homeSearchHandlesUnaccentedWordsAndDeviceFiltersTogether() {
        val index = CatalogIndex(demoRecipes)
        val air = RecipeCatalogFilters(device = PreparationDevice.AIR_FRYER)
        assertEquals(listOf("ey8328-salmon"), index.find(air, " LOSOS  air fryer ").map { it.id })
        assertEquals(listOf("ey8328-chicken"), index.find(air, "kurczaka filety").map { it.id })
        assertEquals(emptyList<Recipe>(), index.find(air.copy(maximumMinutes = 1), "losos"))
        assertEquals(demoRecipes, index.find(RecipeCatalogFilters(), ""))
    }

    @Test
    fun airfryerUsesOneDeviceLabelAndKeepsTheOriginalGalleryAndSettings() {
        val recipe = demoRecipes.single { it.id == "ey8328-chicken" }
        val original = recipe.variantFor(PreparationDevice.AIR_FRYER)
        val display = recipe.forCatalog()
        val air = display.variantFor(PreparationDevice.AIR_FRYER)
        assertEquals("Airfryer", air.title)
        assertEquals(null, air.deviceModel)
        assertEquals(original.id, air.id)
        assertEquals(original.settings, air.settings)
        assertEquals(PreparationDevice.PAN, display.variantFor(PreparationDevice.PAN).device)
        assertEquals(PreparationDevice.OVEN, display.variantFor(PreparationDevice.OVEN).device)
        val custom = recipe.copy(isUserCreated = true)
        assertEquals(custom, custom.forCatalog())
    }

    @Test
    fun sharedDishCanBeFoundUnderBothCuisines() {
        val shared = demoRecipes.first().copy(id = "polish-pierogi-ruskie-01", cuisines = setOf(Cuisine.POLISH)).forCatalog()
        assertEquals(setOf(Cuisine.POLISH, Cuisine.UKRAINIAN), shared.cuisines)
        val summary = recipes.first().copy(cuisines = shared.cuisines)
        val filter = RecipeCatalogFilters(cuisines = setOf(Cuisine.UKRAINIAN))
        assertEquals(listOf(summary), filterRecipes(listOf(summary) + recipes, filter))
    }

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
