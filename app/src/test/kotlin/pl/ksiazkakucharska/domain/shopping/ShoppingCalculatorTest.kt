package pl.ksiazkakucharska.domain.shopping

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeCategory
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.RecipeStep
import pl.ksiazkakucharska.domain.matching.PantryStock

class ShoppingCalculatorTest {
    @Test
    fun omittedIngredientOnlyStaysOutOfRecipesThatContributedToIt() {
        val first = recipe("Zupa", 2, listOf(ingredient("Mleko", "1", IngredientUnit.LITER)))
        val second = recipe("Kasza", 2, listOf(ingredient("Mleko", "125", IngredientUnit.MILLILITER)))
        val need = calculateShoppingNeeds(listOf(RecipePortion(first)), emptyList()).single()
        val left = calculateShoppingNeeds(
            listOf(RecipePortion(first), RecipePortion(second)),
            listOf(PantryStock("Mleko", BigDecimal("25"), IngredientUnit.MILLILITER)),
            omitted = setOf(first.id to need.id)
        ).single()
        assertEquals(need.id, left.id)
        assertEquals(setOf(second.id), left.recipeIds)
        assertEquals(0, BigDecimal("100").compareTo(left.quantity))
    }

    @Test
    fun correctionIsAppliedBeforePantryAndSurvivesPortionChanges() {
        val first = recipe("Placki", 3, listOf(ingredient("Mąka", "300", IngredientUnit.GRAM)))
        val id = calculateShoppingNeeds(listOf(RecipePortion(first)), emptyList()).single().id
        val correction = mapOf(id to ShoppingAdjustment(first.id, BigDecimal("50"), IngredientUnit.KILOGRAM))
        fun plan(portions: Int, stock: String) = calculateShoppingNeeds(listOf(RecipePortion(first, portions)),
            listOf(PantryStock("Mąka", BigDecimal(stock), IngredientUnit.GRAM)), adjustments = correction)
        assertEquals(0, BigDecimal("0.15").compareTo(plan(1, "0").single().quantity))
        assertEquals(0, BigDecimal("0.2").compareTo(plan(3, "150").single().quantity))
        assertEquals(0, plan(3, "350").size)
        assertEquals(0, plan(1, "150").size)
    }

    @Test
    fun clovesCannotUseWholeHeadsOrGenericPiecesAndUnspecifiedUnitsStaySeparate() {
        val first = recipe("Zupa", 2, listOf(
            ingredient("Czosnek", "2", IngredientUnit.CLOVE), ingredient("Czosnek", "1", IngredientUnit.HEAD),
            ingredient("Bulion", "1", IngredientUnit.CUSTOM), ingredient("Bulion", "2", IngredientUnit.CUSTOM),
        ))
        val needs = calculateShoppingNeeds(listOf(RecipePortion(first)), listOf(
            PantryStock("Czosnek", BigDecimal.ONE, IngredientUnit.HEAD),
            PantryStock("Czosnek", BigDecimal.TEN, IngredientUnit.PIECE),
            PantryStock("Czosnek", BigDecimal.ONE, IngredientUnit.CLOVE),
        ))
        assertEquals(3, needs.map { it.id }.distinct().size)
        assertEquals(BigDecimal.ONE, needs.single { it.unit == IngredientUnit.CLOVE }.quantity)
    }

    @Test
    fun combinesRecipesScalesServingsAndSubtractsPantryInConvertibleMassUnits() {
        val first = recipe("Placki", 2, listOf(ingredient("Mąka pszenna", "250", IngredientUnit.GRAM)))
        val second = recipe("Naleśniki", 2, listOf(ingredient("mąka", "0.25", IngredientUnit.KILOGRAM)))

        val result = calculateShoppingNeeds(
            recipePortions = listOf(RecipePortion(first, servings = 4), RecipePortion(second)),
            pantry = listOf(PantryStock("mąki", BigDecimal("0.2"), IngredientUnit.KILOGRAM)),
        )

        assertEquals(1, result.size)
        assertEquals(0, BigDecimal("550").compareTo(result.single().quantity))
        assertEquals(IngredientUnit.GRAM, result.single().unit)
        assertEquals(setOf("Placki", "Naleśniki"), result.single().recipeTitles)
    }

    @Test
    fun leavesMassAndVolumeAsSeparateShoppingLines() {
        val recipe = recipe(
            "Danie",
            2,
            listOf(
                ingredient("Mleko", "100", IngredientUnit.MILLILITER),
                ingredient("mleko", "200", IngredientUnit.GRAM),
            ),
        )

        val result = calculateShoppingNeeds(listOf(RecipePortion(recipe)), emptyList())

        assertEquals(2, result.size)
        assertEquals(setOf(IngredientUnit.MILLILITER, IngredientUnit.GRAM), result.map { it.unit }.toSet())
    }

    @Test
    fun ignoresOptionalIngredientsInShoppingNeeds() {
        val recipe = recipe("Danie", 2, listOf(ingredient("Jajko", "1", IngredientUnit.PIECE, optional = true)))

        assertEquals(emptyList<ShoppingNeed>(), calculateShoppingNeeds(listOf(RecipePortion(recipe)), emptyList()))
    }

    private fun recipe(title: String, servings: Int, ingredients: List<RecipeIngredient>) = Recipe(
        id = title.lowercase(),
        title = title,
        description = "Test",
        category = RecipeCategory.MAIN,
        cuisines = setOf(Cuisine.POLISH),
        servings = servings,
        preparationMinutes = 5,
        cookingMinutes = 10,
        ingredients = ingredients,
        preparationVariants = listOf(
            PreparationVariant("$title-pot", PreparationDevice.POT, "Garnek", 10, steps = listOf(RecipeStep(1, "Ugotuj."))),
        ),
    )

    private fun ingredient(name: String, amount: String, unit: IngredientUnit, optional: Boolean = false) =
        RecipeIngredient(name, BigDecimal(amount), unit, optional = optional)
}
