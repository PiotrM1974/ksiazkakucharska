package pl.ksiazkakucharska.domain.catalog

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes
import pl.ksiazkakucharska.data.demo.parseStagedRecipes
import pl.ksiazkakucharska.domain.nutrition.proteinPerServing
import pl.ksiazkakucharska.domain.nutrition.macrosPerServing

class NutritionFiltersTest {
    @Test fun thresholdsUseUnroundedProteinAndSeparateGramsFromEnergyShare() {
        assertTrue(ProteinFilter.HIGH.matches(20.0, 400))
        assertFalse(ProteinFilter.HIGH.matches(19.99, 400))
        assertTrue(ProteinFilter.SOURCE.matches(12.0, 400))
        assertFalse(ProteinFilter.SOURCE.matches(11.99, 400))
        assertTrue(ProteinFilter.GRAMS_25.matches(25.0, 650))
        assertFalse(ProteinFilter.HIGH.matches(25.0, 650))
        assertFalse(ProteinFilter.HIGH.matches(25.0, null))
        assertFalse(ProteinFilter.HIGH.matches(25.0, 70))
        assertFalse(ProteinFilter.GRAMS_25.matches(null, 300))
        assertTrue(ProteinFilter.GRAMS_25.matches(25.0, null))
        listOf(400, 401, 600, 601).zip(listOf(EnergyFilter.LIGHT, EnergyFilter.MEDIUM, EnergyFilter.MEDIUM, EnergyFilter.LARGE)).forEach { (kcal, expected) ->
            assertEquals(expected, EnergyFilter.entries.single { it.matches(kcal) })
        }
        assertFalse(EnergyFilter.entries.any { it.matches(null) || it.matches(0) })
    }

    @Test fun personalRecipeCountsOnlyMeasuredSourcesAndScalesByYield() {
        val recipe = demoRecipes.first().copy(isUserCreated = true, servings = 2, calorieBasis = null,
            ingredients = listOf(
                RecipeIngredient("PIERS Z KURCZAKA", "0.2".toBigDecimal(), IngredientUnit.KILOGRAM),
                RecipeIngredient("Jajka", 2.toBigDecimal(), IngredientUnit.PIECE),
                RecipeIngredient("Bulion wołowy", 500.toBigDecimal(), IngredientUnit.GRAM),
                RecipeIngredient("Wołowina", 1.toBigDecimal(), IngredientUnit.LITER),
                RecipeIngredient("Ser feta", 200.toBigDecimal(), IngredientUnit.GRAM, optional = true),
                RecipeIngredient("Twaróg"),
            ))
        assertEquals(27.75 + 1.6, recipe.proteinPerServing()!!, 1e-8) // includes stock, not beef
        assertEquals(1.6, recipe.copy(ingredients = recipe.ingredients.drop(2)).proteinPerServing()!!, 1e-8)
        assertNull(recipe.copy(ingredients = recipe.ingredients.drop(3)).macrosPerServing())
    }

    @Test fun dailyGoalsUseThreeEqualMealsAndRespectOtherFilters() {
        assertEquals(listOf(600,666,733,800), DailyGoal.entries.map { it.mealLimit })
        for (goal in DailyGoal.entries) {
            assertTrue(goal.matches(goal.mealLimit))
            assertFalse(goal.matches(goal.mealLimit + 1))
            assertFalse(goal.matches(null))
            assertFalse(goal.matches(0))
        }
    }

    @Test fun allBundledMealsHaveThreeMacrosAndScaleByServing() {
        val catalog = demoRecipes + parseStagedRecipes(File("src/main/assets/staged-recipes.json").readText())
        for (r in catalog) {
            val m = checkNotNull(r.macrosPerServing()) { r.id }
            assertEquals(r.id, 0, m.missing)
            assertTrue(r.id, listOf(m.protein,m.fat,m.carbs).all { it.isFinite() && it >= 0 } && m.energy > 0)
            val scaled = r.macrosPerServing(r.servings * 2)!!
            assertEquals(r.id, m.protein, scaled.protein, 1e-8)
            assertEquals(r.id, m.fat, scaled.fat, 1e-8)
            assertEquals(r.id, m.carbs, scaled.carbs, 1e-8)
        }
        assertTrue(catalog.single { it.id == "pl50-47" }.macrosPerServing()!!.fat < 40)
        val index = CatalogIndex(catalog)
        val hits = index.find(RecipeCatalogFilters(dailyGoal = DailyGoal.KCAL_1800, energy = EnergyFilter.LARGE), "")
        assertTrue(hits.isEmpty())
    }

    @Test fun actualCatalogSupportsCombinedFiltersSourceMacrosAndReset() {
        val catalog = (demoRecipes + parseStagedRecipes(File("src/main/assets/staged-recipes.json").readText())).map { it.forCatalog() }
        val index = CatalogIndex(catalog)
        val filters = RecipeCatalogFilters(category = RecipeCategory.BREAKFAST, cuisines = setOf(Cuisine.POLISH),
            protein = ProteinFilter.HIGH, energy = EnergyFilter.LIGHT)
        assertEquals(listOf("pl20-11"), index.find(filters, "twarożek").map { it.id })
        assertTrue(index.find(filters.copy(protein = ProteinFilter.GRAMS_25), "twarożek").isEmpty())
        val high = index.find(RecipeCatalogFilters(protein = ProteinFilter.HIGH), "")
        assertTrue(high.any { it.id == "american-chicken-gumbo-01" && it.proteinPerServing() == 48.0 })
        assertFalse(high.any { it.id == "japanese-souffle-pancakes-01" || it.id == "bonus-airfryer-crispy-chickpeas" })
        assertTrue(index.find(RecipeCatalogFilters(protein = ProteinFilter.SOURCE), "").containsAll(high))
        assertEquals(catalog, index.find(RecipeCatalogFilters(), ""))
    }
}
