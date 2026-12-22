package pl.ksiazkakucharska.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.Cuisine

class GuidedCookStateTest {
    @Test
    fun `forward path includes settings and ingredient checklist`() {
        var state = GuidedCookState()
        state = advanceGuidedStage(state)
        assertEquals(GuidedStage.RECIPE, state.stage)
        state = advanceGuidedStage(state)
        assertEquals(GuidedStage.DOPASUJ, state.stage)
        assertEquals(GuidedSetupPage.SETTINGS, state.setupPage)
        state = advanceGuidedStage(state)
        assertEquals(GuidedSetupPage.INGREDIENTS, state.setupPage)
        state = advanceGuidedStage(state)
        assertEquals(GuidedStage.COOK, state.stage)
        state = advanceGuidedStage(state)
        assertEquals(GuidedStage.DONE, state.stage)
    }

    @Test
    fun `retreat path returns through setup without losing selections`() {
        val original = GuidedCookState(
            stage = GuidedStage.COOK,
            setupPage = GuidedSetupPage.INGREDIENTS,
            cuisine = Cuisine.ITALIAN,
            recipeId = "lasagne",
            variantId = "oven",
            servings = 4,
            ingredientWeights = mapOf(0 to "650", 2 to "120"),
            preparedIngredients = setOf(0, 2),
            stepIndex = 3,
        )
        val backToSettings = retreatGuidedStage(original)
        assertEquals(GuidedStage.DOPASUJ, backToSettings.stage)
        assertEquals(GuidedSetupPage.SETTINGS, backToSettings.setupPage)
        val backToRecipe = retreatGuidedStage(backToSettings)
        assertEquals(GuidedStage.RECIPE, backToRecipe.stage)
        assertEquals(Cuisine.ITALIAN, backToRecipe.cuisine)
        assertEquals("lasagne", backToRecipe.recipeId)
        assertEquals("oven", backToRecipe.variantId)
        assertEquals(4, backToRecipe.servings)
        assertEquals(mapOf(0 to "650", 2 to "120"), backToRecipe.ingredientWeights)
        assertEquals(setOf(0, 2), backToRecipe.preparedIngredients)
        assertEquals(3, backToRecipe.stepIndex)
    }

    @Test
    fun `cuisine and recipe stages are preserved when going back and forward`() {
        val selected = GuidedCookState(
            stage = GuidedStage.RECIPE,
            cuisine = Cuisine.POLISH,
            recipeId = "pierogi",
        )
        val cuisine = retreatGuidedStage(selected)
        assertEquals(GuidedStage.CUISINE, cuisine.stage)
        assertEquals(Cuisine.POLISH, cuisine.cuisine)
        val restored = advanceGuidedStage(cuisine)
        assertEquals(GuidedStage.RECIPE, restored.stage)
        assertEquals("pierogi", restored.recipeId)
    }
}
