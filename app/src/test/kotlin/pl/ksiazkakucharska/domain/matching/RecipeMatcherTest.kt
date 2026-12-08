package pl.ksiazkakucharska.domain.matching

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeCategory
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.RecipeStep

class RecipeMatcherTest {
    @Test
    fun recognizesPolishSynonymsAndCombinesCompatibleMassUnits() {
        val recipe = recipe(listOf(ingredient("Mąka pszenna", "500", IngredientUnit.GRAM)))

        val result = matchRecipe(recipe, listOf(stock("mąki", "0.5", IngredientUnit.KILOGRAM)))

        assertEquals(MatchTier.HAS_EVERYTHING, result.tier)
        assertTrue(result.missing.isEmpty())
    }

    @Test
    fun reportsExactShortageAfterScalingServingsAndCombiningRepeatedItems() {
        val recipe = recipe(
            listOf(
                ingredient("Spaghetti", "150", IngredientUnit.GRAM),
                ingredient("makaron spaghetti", "50", IngredientUnit.GRAM),
            ),
            servings = 2,
        )

        val result = matchRecipe(recipe, listOf(stock("spaghetti", "350", IngredientUnit.GRAM)), targetServings = 4)

        assertEquals(MatchTier.MISSING_ONE_OR_TWO, result.tier)
        assertEquals(MissingReason.INSUFFICIENT_QUANTITY, result.missing.single().reason)
        assertEquals(BigDecimal("50"), result.missing.single().quantity)
    }

    @Test
    fun neverConvertsVolumeToMassAndDoesNotAssumeUnknownPantryQuantityIsEnough() {
        val recipe = recipe(listOf(ingredient("Mleko", "250", IngredientUnit.MILLILITER)))

        val incompatible = matchRecipe(recipe, listOf(stock("mleka", "250", IngredientUnit.GRAM)))
        val unknown = matchRecipe(recipe, listOf(PantryStock("mleko")))

        assertEquals(MissingReason.UNMATCHED_UNITS, incompatible.missing.single().reason)
        assertEquals(MissingReason.PANTRY_QUANTITY_UNKNOWN, unknown.missing.single().reason)
    }

    @Test
    fun optionalIngredientsDoNotCountAsMissing() {
        val recipe = recipe(
            listOf(
                ingredient("Jajka", "2", IngredientUnit.PIECE),
                ingredient("Cynamon", optional = true),
            ),
        )

        val result = matchRecipe(recipe, listOf(stock("jajko", "2", IngredientUnit.PIECE)))

        assertEquals(MatchTier.HAS_EVERYTHING, result.tier)
        assertEquals(listOf("Cynamon"), result.optionalIngredients)
    }

    @Test
    fun reportsMissingIngredientWithoutInventingAnAmount() {
        val recipe = recipe(listOf(ingredient("Sól", unit = IngredientUnit.TO_TASTE)))

        val result = matchRecipe(recipe, emptyList())

        assertEquals(MissingReason.NOT_IN_PANTRY, result.missing.single().reason)
        assertEquals(null, result.missing.single().quantity)
    }

    private fun recipe(ingredients: List<RecipeIngredient>, servings: Int = 2) = Recipe(
        id = "test-recipe",
        title = "Test",
        description = "Testowy przepis",
        category = RecipeCategory.MAIN,
        cuisines = setOf(Cuisine.POLISH),
        servings = servings,
        preparationMinutes = 5,
        cookingMinutes = 10,
        ingredients = ingredients,
        preparationVariants = listOf(
            PreparationVariant(
                id = "test-method",
                device = PreparationDevice.POT,
                title = "Garnek",
                totalMinutes = 10,
                steps = listOf(RecipeStep(1, "Ugotuj.")),
            ),
        ),
    )

    private fun ingredient(name: String, quantity: String? = null, unit: IngredientUnit = IngredientUnit.CUSTOM, optional: Boolean = false) =
        RecipeIngredient(name, quantity?.toBigDecimal(), unit, optional = optional)

    private fun stock(name: String, quantity: String, unit: IngredientUnit) =
        PantryStock(name, quantity.toBigDecimal(), unit)
}
