package pl.ksiazkakucharska.domain.catalog

import java.io.File
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes
import pl.ksiazkakucharska.data.demo.parseStagedRecipes
import pl.ksiazkakucharska.domain.nutrition.estimateCalories
import pl.ksiazkakucharska.ui.timerOptions
import pl.ksiazkakucharska.ui.portionText

class PolishMealsTest {
    private val catalog by lazy {
        (demoRecipes + parseStagedRecipes(File("src/main/assets/staged-recipes.json").readText())).map { it.forCatalog() }
    }
    private val polish = RecipeCatalogFilters(cuisines = setOf(Cuisine.POLISH))

    @Test fun bundledRecipesHaveDistinctIdsAndTitlesAcrossCuisines() {
        val byId = catalog.groupBy { it.id }
        val byTitle = catalog.groupBy { searchKey(it.title).filter(Char::isLetterOrDigit) }
        for (keys in listOf(byId, byTitle)) {
            val duplicates = keys.filter { (key, recipes) -> key.isBlank() || recipes.size > 1 }
            assertTrue(duplicates.mapValues { it.value.map(Recipe::id) }.toString(), duplicates.isEmpty())
        }
    }

    @Test fun mealNamesWorkBothAsCategoriesAndSearchTerms() {
        checkPolishMeals("pl50-", 10, includeSnacks = true)
    }

    @Test fun polishBatchOfEightyWorksWithMealDeviceAndTimeFilters() {
        checkPolishMeals("pl80-", 20, includeSnacks = false)
    }

    private fun checkPolishMeals(prefix: String, count: Int, includeSnacks: Boolean) {
        val categories = mapOf(
            RecipeCategory.BREAKFAST to "sniadanie",
            RecipeCategory.MAIN to "obiad",
            RecipeCategory.SUPPER to "kolacja",
            RecipeCategory.SNACK to "przekaska",
            RecipeCategory.DESSERT to "deser",
        )
        val index = CatalogIndex(catalog)
        assertTrue(index.find(polish, "").size >= 180)
        val added = index.find(polish, "").filter { it.id.startsWith(prefix) }
        assertEquals(count * (if (includeSnacks) 5 else 4), added.map { it.title }.distinct().size)
        for ((category, term) in categories) {
            val filter = polish.copy(category = category)
            val group = index.find(filter, term).filter { it.id.startsWith(prefix) }
            val expected = if (category == RecipeCategory.SNACK && !includeSnacks) 0 else count
            assertEquals(category.label, expected, group.size)
            for (r in group) {
                val method = r.preparationVariants.single()
                val minutes = r.preparationMinutes + r.cookingMinutes
                val atLimit = filter.copy(device = method.device, maximumMinutes = minutes)
                assertTrue(r.id, index.find(atLimit, r.title).any { it.id == r.id })
                assertFalse(r.id, index.find(atLimit.copy(maximumMinutes = minutes - 1), "").any { it.id == r.id })
            }
        }
    }

    @Test fun deepFryOilStaysOnTheListButIsNotAllEaten() {
        for (id in listOf("pl50-12", "pl50-40", "pl50-47", "pl50-48")) {
            val r = catalog.single { it.id == id }
            val oil = r.ingredients.single { it.preparation == "do głębokiego smażenia" }
            assertTrue(id, !oil.optional && oil.quantity!!.toInt() >= 500)
            assertNull(id, estimateCalories(r).kcalPerServing)
            assertTrue(id, (r.sourceKcalPerServing ?: 0) > 0)
        }
    }

    @Test fun coolingTimerUsesTheLastAction() {
        assertEquals("Schłódź", timerOptions("Dociśnij i schłódź 120 minut.").single().action)
    }

    private fun instruction(number: Int, step: Int, portions: Int? = null): String {
        val recipe = catalog.single { it.id == "pl80-" + number.toString().padStart(2, '0') }
        val text = recipe.preparationVariants.single().steps[step - 1].instruction
        return portionText(recipe.id, text, portions ?: recipe.servings, recipe.servings)
    }

    @Test fun changingPortionsKeepsEggFractionsSeparateAndPanSizesFixed() {
        assertTrue(instruction(39, 1, 3).contains("(1 szt.)"))
        assertTrue(instruction(39, 2, 3).contains("(1 szt.)"))
        assertTrue(instruction(61, 2, 2).contains("0,5 szt."))
        assertTrue(instruction(78, 2, 6).contains("2,5 szt."))
        assertTrue(instruction(78, 3, 6).contains("2,5 szt."))
        assertTrue(instruction(22, 2, 2).contains("6 pulpetów"))
        assertTrue(instruction(43, 3, 2).contains("4 kotlety"))
        for (portions in listOf(1, 2, 6, 24, 99)) {
            assertEquals(instruction(72, 1), instruction(72, 1, portions))
            assertEquals(instruction(23, 3), instruction(23, 3, portions))
        }
    }

    @Test fun timersDistinguishBakingAndCoolingFromEarlierActions() {
        fun options(number: Int, step: Int) = timerOptions(instruction(number, step))
        assertEquals(listOf("Piecz", "Dopiecz"), options(2, 3).map { it.action })
        assertEquals(listOf("Smaż", "Obsmaż"), options(26, 2).map { it.action })
        assertEquals("Chłodź", options(42, 5).single().action)
        assertEquals(360..360, options(42, 5).single().range)
        assertEquals("Piecz", options(64, 3).single().action)
        assertEquals(60..70, options(64, 3).single().range)
        for ((n, step) in listOf(49 to 1, 69 to 4, 76 to 1)) {
            assertTrue(options(n, step).any { it.range == 60..60 })
        }
        for ((n, step) in listOf(12 to 2, 14 to 2, 28 to 2, 33 to 4, 38 to 1, 46 to 1)) {
            assertTrue(options(n, step).any { it.range == 1..1 && !it.inSeconds })
        }
    }

    @Test fun illustrationsFollowTheParsedDeviceOfEachStep() {
        fun inBatch(id: String) = id.startsWith("pl50-") || id.startsWith("pl80-")
        val raw = JSONArray(File("src/main/assets/step-photo-assignments.json").readText())
        val rows = (0 until raw.length()).map { raw.getJSONObject(it) }
            .filter { inBatch(it.getString("recipeId")) }
            .groupBy { Triple(it.getString("recipeId"), it.getString("deviceKind"), it.getInt("stepIndex")) }
        val added = catalog.filter { inBatch(it.id) }
        assertEquals(130, added.size)
        assertEquals(added.sumOf { it.preparationVariants.single().steps.size }, rows.size)
        for (r in added) {
            val method = r.preparationVariants.single()
            assertTrue(r.id, method.steps.size >= 3)
            assertTrue(r.id, r.sources.any { it.url?.startsWith("https://") == true })
            assertTrue(r.id, (r.sourceKcalPerServing ?: 0) > 0)
            for ((i, step) in method.steps.withIndex()) {
                val frames = rows[Triple(r.id, method.device.name, i)].orEmpty()
                assertTrue(r.id, frames.isNotEmpty())
                assertTrue(frames.all { File("src/main/assets", it.getString("path")).length() > 0 })
                val duration = step.durationMinutes ?: continue
                assertTrue(r.id, timerOptions(step.instruction).any { duration in it.range })
            }
        }
    }
}
