package pl.ksiazkakucharska.domain.shopping

import java.math.BigDecimal
import java.math.MathContext
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.canonicalIngredientName
import pl.ksiazkakucharska.domain.matching.fromBase
import pl.ksiazkakucharska.domain.matching.toBase

data class RecipePortion(val recipe: Recipe, val servings: Int = recipe.servings) {
    init { require(servings > 0) }
}

data class ShoppingNeed(
    val canonicalName: String,
    val displayName: String,
    val quantity: BigDecimal?,
    val unit: IngredientUnit,
    val recipeTitles: Set<String>,
    val note: String? = null,
    val id: String,
    val recipeIds: Set<String>,
    val adjusted: Boolean,
    val customUnit: String? = null,
)

data class ShoppingAdjustment(val recipeId: String, val baseDelta: BigDecimal, val unit: IngredientUnit)

private data class Contribution(
    val id: String,
    val canonical: String,
    val recipe: Recipe,
    val item: pl.ksiazkakucharska.domain.catalog.RecipeIngredient,
    val amount: BigDecimal?,
)

/** Group before subtracting pantry stock so each gram can only be used once. */
fun calculateShoppingNeeds(
    recipePortions: List<RecipePortion>,
    pantry: List<PantryStock>,
    omitted: Set<Pair<String, String>> = emptySet(),
    adjustments: Map<String, ShoppingAdjustment> = emptyMap(),
): List<ShoppingNeed> {
    val requested = recipePortions.flatMap { portion ->
        val recipe = portion.recipe
        recipe.ingredients.mapIndexedNotNull { index, item ->
            if (item.optional) return@mapIndexedNotNull null
            val canonical = canonicalIngredientName(item.name)
            val amount = item.quantity?.multiply(BigDecimal(portion.servings))
                ?.divide(BigDecimal(recipe.servings), MathContext.DECIMAL128)
            val family = toBase(BigDecimal.ONE, item.unit)?.family
            val id = when {
                amount == null -> "plan:unknown:${item.unit}:$canonical"
                family != null -> "plan:$family:$canonical"
                else -> "plan:custom:${recipe.id.length}:${recipe.id}:$index:$canonical"
            }
            if (recipe.id to id in omitted) null else Contribution(id, canonical, recipe, item, amount)
        }
    }
    val stockByName = pantry.filter { it.quantity == null || it.quantity.signum() > 0 }
        .groupBy { canonicalIngredientName(it.name) }
    return requested.groupBy { it.id }.mapNotNull { (id, rows) ->
        val first = rows.first()
        val stock = stockByName[first.canonical].orEmpty()
        val family = toBase(BigDecimal.ONE, first.item.unit)?.family
        val ids = rows.map { it.recipe.id }.toSet()
        val adjustment = adjustments[id]?.takeIf {
            family != null && it.recipeId in ids && toBase(BigDecimal.ONE, it.unit)?.family == family
        }
        val outputUnit = adjustment?.unit ?: first.item.unit
        var note: String? = null
        val quantity = when {
            first.amount == null -> {
                if (stock.isNotEmpty()) return@mapNotNull null
                null
            }
            family == null -> {
                note = "Sprawdź jednostkę."
                first.amount
            }
            else -> {
                val total = rows.sumOf { checkNotNull(toBase(it.amount!!, it.item.unit)).value }
                val supply = stock.sumOf { item ->
                    val base = item.quantity?.let { toBase(it, item.unit) }
                    if (base?.family == family) base.value else {
                        note = "Sprawdź zapas w spiżarni."
                        BigDecimal.ZERO
                    }
                }
                val remaining = total + (adjustment?.baseDelta ?: BigDecimal.ZERO) - supply
                if (remaining.signum() <= 0) return@mapNotNull null
                fromBase(remaining, outputUnit)
            }
        }
        ShoppingNeed(
            canonicalName = first.canonical, displayName = first.item.name, quantity = quantity,
            unit = outputUnit, recipeTitles = rows.map { it.recipe.title }.toSet(),
            note = note, id = id, recipeIds = ids, adjusted = adjustment != null,
            customUnit = first.item.preparation.takeIf { outputUnit == IngredientUnit.CUSTOM },
        )
    }
}
