package pl.ksiazkakucharska.domain.nutrition

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.*

class CalorieEstimatorTest {
    @Test
    fun estimatesWholeDishAndPerServingFromKnownIngredients() {
        val recipe = recipe(listOf(
            RecipeIngredient("Pomidory", BigDecimal("200"), IngredientUnit.GRAM),
            RecipeIngredient("Oliwa z oliwek", BigDecimal("10"), IngredientUnit.MILLILITER),
        ))

        val estimate = estimateCalories(recipe)

        assertEquals(117, estimate.totalKcal)
        assertEquals(58, estimate.kcalPerServing)
        assertEquals(true, estimate.isComplete)
    }

    @Test
    fun saltToTasteDoesNotHideTheCalorieLabel() {
        val estimate = estimateCalories(recipe(listOf(
            RecipeIngredient("Mąka pszenna", BigDecimal("100"), IngredientUnit.GRAM),
            RecipeIngredient("Sól", unit = IngredientUnit.TO_TASTE),
        )))

        assertEquals(364, estimate.totalKcal)
        assertEquals(182, estimate.kcalPerServing)
        assertEquals(true, estimate.isComplete)
        assertEquals(emptyList<String>(), estimate.omittedIngredients)
    }

    @Test
    fun reportsIngredientsThatCannotBeEstimated() {
        val estimate = estimateCalories(recipe(listOf(
            RecipeIngredient("Mąka pszenna", BigDecimal("100"), IngredientUnit.GRAM),
            RecipeIngredient("Cukier", unit = IngredientUnit.TO_TASTE),
        )))

        assertEquals(null, estimate.totalKcal)
        assertEquals(null, estimate.kcalPerServing)
        assertFalse(estimate.isComplete)
        assertEquals(listOf("Cukier"), estimate.omittedIngredients)
    }

    @Test
    fun estimatesPotatoesCoconutMilkAndSugarForTheExpandedCatalog() {
        val estimate = estimateCalories(recipe(listOf(
            RecipeIngredient("Ziemniaki", BigDecimal("100"), IngredientUnit.GRAM),
            RecipeIngredient("Mleko kokosowe", BigDecimal("100"), IngredientUnit.MILLILITER),
            RecipeIngredient("Cukier", BigDecimal("100"), IngredientUnit.GRAM),
        )))

        assertEquals(661, estimate.totalKcal)
        assertEquals(331, estimate.kcalPerServing)
        assertEquals(true, estimate.isComplete)
    }

    @Test
    fun estimatesCannedChickpeasSilkenTofuAndMisoPaste() {
        val estimate = estimateCalories(recipe(listOf(
            RecipeIngredient("Ciecierzyca z puszki", BigDecimal("100"), IngredientUnit.GRAM),
            RecipeIngredient("Tofu jedwabiste", BigDecimal("100"), IngredientUnit.GRAM),
            RecipeIngredient("Pasta miso", BigDecimal("100"), IngredientUnit.GRAM),
        )))

        assertEquals(392, estimate.totalKcal)
        assertEquals(196, estimate.kcalPerServing)
        assertEquals(true, estimate.isComplete)
    }

    private fun recipe(ingredients: List<RecipeIngredient>) = Recipe(
        id = "calories-test", title = "Test", description = "", category = RecipeCategory.MAIN,
        cuisines = setOf(Cuisine.POLISH), servings = 2, preparationMinutes = 0, cookingMinutes = 0,
        ingredients = ingredients,
        preparationVariants = listOf(PreparationVariant("pot", PreparationDevice.POT, "Garnek", 0, steps = listOf(RecipeStep(1, "Gotuj")))),
    )
}
