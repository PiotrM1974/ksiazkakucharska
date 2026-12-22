package pl.ksiazkakucharska.ui

import pl.ksiazkakucharska.domain.catalog.Cuisine

/** The five visible phases in the guided recipe flow. */
internal enum class GuidedStage {
    CUISINE,
    RECIPE,
    DOPASUJ,
    COOK,
    DONE,
}

/** The two pages share one visible progress phase to keep the flow compact. */
internal enum class GuidedSetupPage {
    SETTINGS,
    INGREDIENTS,
}

/** Root-owned choices let the user move backward without losing setup work. */
internal data class GuidedCookState(
    val stage: GuidedStage = GuidedStage.CUISINE,
    val setupPage: GuidedSetupPage = GuidedSetupPage.SETTINGS,
    val cuisine: Cuisine? = null,
    val recipeId: String? = null,
    val variantId: String? = null,
    val servings: Int? = null,
    val ingredientWeights: Map<Int, String> = emptyMap(),
    val preparedIngredients: Set<Int> = emptySet(),
    val stepIndex: Int = 0,
    val returnStage: GuidedStage? = null,
)

internal fun advanceGuidedStage(state: GuidedCookState): GuidedCookState = when (state.stage) {
    GuidedStage.CUISINE -> state.copy(stage = GuidedStage.RECIPE)
    GuidedStage.RECIPE -> state.copy(stage = GuidedStage.DOPASUJ, setupPage = GuidedSetupPage.SETTINGS)
    GuidedStage.DOPASUJ -> when (state.setupPage) {
        GuidedSetupPage.SETTINGS -> state.copy(setupPage = GuidedSetupPage.INGREDIENTS)
        GuidedSetupPage.INGREDIENTS -> state.copy(stage = GuidedStage.COOK, stepIndex = 0)
    }
    GuidedStage.COOK -> state.copy(stage = GuidedStage.DONE)
    GuidedStage.DONE -> state
}

internal fun retreatGuidedStage(state: GuidedCookState): GuidedCookState = when (state.stage) {
    GuidedStage.CUISINE -> state
    GuidedStage.RECIPE -> state.copy(stage = GuidedStage.CUISINE)
    GuidedStage.DOPASUJ -> when (state.setupPage) {
        GuidedSetupPage.INGREDIENTS -> state.copy(setupPage = GuidedSetupPage.SETTINGS)
        GuidedSetupPage.SETTINGS -> state.copy(stage = GuidedStage.RECIPE)
    }
    GuidedStage.COOK -> state.copy(stage = GuidedStage.DOPASUJ, setupPage = GuidedSetupPage.SETTINGS)
    GuidedStage.DONE -> state.copy(stage = GuidedStage.COOK)
}
