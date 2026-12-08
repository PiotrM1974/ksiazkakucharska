package pl.ksiazkakucharska.domain.nutrition

import java.math.BigDecimal
import java.math.RoundingMode
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.matching.canonicalIngredientName

data class CalorieEstimate(
    val totalKcal: Int?,
    val kcalPerServing: Int?,
    val includedIngredients: Int,
    val omittedIngredients: List<String>,
) {
    val isComplete: Boolean get() = omittedIngredients.isEmpty()
}

private data class NutritionReference(
    val kcalPer100g: BigDecimal? = null,
    val kcalPer100ml: BigDecimal? = null,
    val kcalPerPiece: BigDecimal? = null,
)

/** Local average values. Unmatched foods/units are surfaced instead of silently guessed. */
private val references = mapOf(
    "pomidory" to NutritionReference(kcalPer100g = 18.bd), "pomidor" to NutritionReference(kcalPer100g = 18.bd),
    "ziemniaki" to NutritionReference(kcalPer100g = 77.bd), "ziemniak" to NutritionReference(kcalPer100g = 77.bd),
    "ciecierzyca" to NutritionReference(kcalPer100g = 139.bd), "tofu" to NutritionReference(kcalPer100g = 55.bd),
    "miso" to NutritionReference(kcalPer100g = 198.bd), "szpinak" to NutritionReference(kcalPer100g = 23.bd),
    "pomidory krojone" to NutritionReference(kcalPer100g = 24.bd), "mrozone frytki" to NutritionReference(kcalPer100g = 153.bd), "ryz" to NutritionReference(kcalPer100g = 365.bd),
    "makaron" to NutritionReference(kcalPer100g = 371.bd), "spaghetti" to NutritionReference(kcalPer100g = 371.bd),
    "maka pszenna" to NutritionReference(kcalPer100g = 364.bd), "mleko" to NutritionReference(kcalPer100ml = 61.bd),
    "mleko kokosowe" to NutritionReference(kcalPer100ml = 197.bd), "cukier" to NutritionReference(kcalPer100g = 387.bd),
    "maslo" to NutritionReference(kcalPer100g = 717.bd), "oliwa" to NutritionReference(kcalPer100ml = 805.bd),
    "oliwa z oliwek" to NutritionReference(kcalPer100ml = 805.bd), "olej" to NutritionReference(kcalPer100ml = 884.bd),
    "bulion warzywny" to NutritionReference(kcalPer100ml = 5.bd), "marchew" to NutritionReference(kcalPerPiece = 25.bd),
    "czosnek" to NutritionReference(kcalPerPiece = 4.bd), "jajka" to NutritionReference(kcalPerPiece = 72.bd),
    "cukinia" to NutritionReference(kcalPerPiece = 33.bd), "baklazan" to NutritionReference(kcalPerPiece = 20.bd),
    "papryka" to NutritionReference(kcalPerPiece = 31.bd), "cebula" to NutritionReference(kcalPerPiece = 44.bd),
    "natka pietruszki" to NutritionReference(kcalPer100g = 36.bd), "smietanka" to NutritionReference(kcalPer100ml = 193.bd),
    "piers kurczaka" to NutritionReference(kcalPer100g = 120.bd), "filet z kurczaka" to NutritionReference(kcalPer100g = 120.bd), "filet z piersi kurczaka" to NutritionReference(kcalPer100g = 120.bd),
    "losos" to NutritionReference(kcalPer100g = 208.bd), "kielbasa" to NutritionReference(kcalPer100g = 301.bd),
)

fun estimateCalories(recipe: Recipe): CalorieEstimate {
    var total = BigDecimal.ZERO
    var included = 0
    val omitted = mutableListOf<String>()
    recipe.ingredients.filterNot { it.optional }.forEach { ingredient ->
        val name = canonicalIngredientName(ingredient.name)
        val reference = references[name] ?: references.entries.firstOrNull { (key, _) -> name.contains(key) || key.contains(name) }?.value
        val quantity = ingredient.quantity
        val kcal = when {
            reference == null || quantity == null -> null
            ingredient.unit == IngredientUnit.GRAM -> reference.kcalPer100g?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP)
            ingredient.unit == IngredientUnit.KILOGRAM -> reference.kcalPer100g?.multiply(quantity)?.multiply(10.bd)
            ingredient.unit == IngredientUnit.MILLILITER -> reference.kcalPer100ml?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP)
            ingredient.unit == IngredientUnit.LITER -> reference.kcalPer100ml?.multiply(quantity)?.multiply(10.bd)
            ingredient.unit == IngredientUnit.PIECE -> reference.kcalPerPiece?.multiply(quantity)
            else -> null
        }
        if (kcal == null) omitted += ingredient.name else { total += kcal; included++ }
    }
    val whole = total.setScale(0, RoundingMode.HALF_UP).toInt()
    val perServing = total.divide(BigDecimal(recipe.servings), 0, RoundingMode.HALF_UP).toInt()
    return CalorieEstimate(whole.takeIf { included > 0 }, perServing.takeIf { included > 0 }, included, omitted.distinct())
}

private val Int.bd: BigDecimal get() = BigDecimal(this)
