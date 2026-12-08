package pl.ksiazkakucharska.domain.shopping

import java.math.BigDecimal
import java.math.MathContext
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.UnitFamily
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
)

private data class ScaledIngredient(
    val canonicalName: String,
    val displayName: String,
    val quantity: BigDecimal?,
    val unit: IngredientUnit,
    val recipeTitle: String,
)

/** Sums compatible units only and subtracts pantry amounts within the same unit family. */
fun calculateShoppingNeeds(
    recipePortions: List<RecipePortion>,
    pantry: List<PantryStock>,
): List<ShoppingNeed> {
    val requested = recipePortions.flatMap { portion ->
        val factor = BigDecimal(portion.servings).divide(BigDecimal(portion.recipe.servings), MathContext.DECIMAL128)
        portion.recipe.ingredients.filterNot { it.optional }.map { ingredient ->
            ScaledIngredient(
                canonicalName = canonicalIngredientName(ingredient.name),
                displayName = ingredient.name,
                quantity = ingredient.quantity?.multiply(factor),
                unit = ingredient.unit,
                recipeTitle = portion.recipe.title,
            )
        }
    }
    val stockByName = pantry.groupBy { canonicalIngredientName(it.name) }
    val needs = mutableListOf<ShoppingNeed>()

    requested.groupBy { it.canonicalName }.forEach { (canonical, sameIngredient) ->
        val stock = stockByName[canonical].orEmpty()
        val measured = sameIngredient.filter { it.quantity != null }
        val unmeasured = sameIngredient.filter { it.quantity == null }

        measured.filter { toBase(it.quantity!!, it.unit) == null }.forEach { item ->
            needs += ShoppingNeed(
                canonicalName = canonical,
                displayName = item.displayName,
                quantity = item.quantity,
                unit = item.unit,
                recipeTitles = setOf(item.recipeTitle),
                note = "Jednostka wymaga doprecyzowania; nie została zsumowana.",
            )
        }

        val convertible = measured.mapNotNull { item ->
            val base = toBase(item.quantity!!, item.unit) ?: return@mapNotNull null
            item to base
        }
        convertible.groupBy { it.second.family }.forEach { (family, rows) ->
            val requiredBase = rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.second.value }
            val outputUnit = rows.first().first.unit
            val availableBase = stock.mapNotNull { item ->
                item.quantity?.let { toBase(it, item.unit) }
            }.filter { it.family == family }.fold(BigDecimal.ZERO) { sum, item -> sum + item.value }
            val remaining = (requiredBase - availableBase).max(BigDecimal.ZERO)
            if (remaining > BigDecimal.ZERO) {
                val incompatibleMeasured = stock.any { item ->
                    item.quantity?.let { toBase(it, item.unit)?.family != family } == true
                }
                needs += ShoppingNeed(
                    canonicalName = canonical,
                    displayName = rows.first().first.displayName,
                    quantity = fromBase(remaining, outputUnit),
                    unit = outputUnit,
                    recipeTitles = rows.map { it.first.recipeTitle }.toSet(),
                    note = if (incompatibleMeasured) "Nie odjęto ilości w niezgodnej jednostce." else null,
                )
            }
        }

        unmeasured.groupBy { it.unit }.forEach { (unit, rows) ->
            if (stock.isEmpty()) {
                needs += ShoppingNeed(
                    canonicalName = canonical,
                    displayName = rows.first().displayName,
                    quantity = null,
                    unit = unit,
                    recipeTitles = rows.map { it.recipeTitle }.toSet(),
                )
            }
        }
    }
    return needs
}
