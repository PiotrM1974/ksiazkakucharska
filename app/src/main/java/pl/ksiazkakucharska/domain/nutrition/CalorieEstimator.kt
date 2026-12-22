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
    val kcalPerTeaspoon: BigDecimal? = null,
    val kcalPerTablespoon: BigDecimal? = null,
    val kcalPerPinch: BigDecimal? = null,
    val gramsPerPiece: BigDecimal? = null,
    val gramsPerTeaspoon: BigDecimal? = null,
    val gramsPerTablespoon: BigDecimal? = null,
    val gramsPerPinch: BigDecimal? = null,
)

/** Local average values. Unmatched foods/units are surfaced instead of silently guessed. */
private val references = mapOf(
    // Generic FoodData Central-style values. Piece weights are defaults only;
    // the web detail lets the cook replace them with the edible weight of their food.
    "pomidory krojone" to NutritionReference(kcalPer100g = 24.bd),
    "pomidory" to NutritionReference(kcalPer100g = 18.bd, kcalPerPiece = 22.bd, gramsPerPiece = 123.bd),
    "pomidor" to NutritionReference(kcalPer100g = 18.bd, kcalPerPiece = 22.bd, gramsPerPiece = 123.bd),
    "dojrzale pomidory sliwkowe" to NutritionReference(kcalPer100g = 18.bd, gramsPerPiece = 123.bd),
    "ziemniaki" to NutritionReference(kcalPer100g = 77.bd), "ziemniak" to NutritionReference(kcalPer100g = 77.bd),
    "ciecierzyca" to NutritionReference(kcalPer100g = 139.bd), "tofu" to NutritionReference(kcalPer100g = 55.bd),
    "miso" to NutritionReference(kcalPer100g = 198.bd), "szpinak" to NutritionReference(kcalPer100g = 23.bd),
    "mrozone frytki" to NutritionReference(kcalPer100g = 153.bd), "ryz" to NutritionReference(kcalPer100g = 365.bd),
    "makaron" to NutritionReference(kcalPer100g = 371.bd), "spaghetti" to NutritionReference(kcalPer100g = 371.bd),
    "maka pszenna" to NutritionReference(kcalPer100g = 364.bd), "mleko" to NutritionReference(kcalPer100ml = 61.bd),
    "mleko kokosowe" to NutritionReference(kcalPer100ml = 197.bd), "krem kokosowy" to NutritionReference(kcalPer100g = 330.bd),
    "cukier" to NutritionReference(kcalPer100g = 387.bd), "cukier puder" to NutritionReference(kcalPer100g = 389.bd),
    "maslo" to NutritionReference(kcalPer100g = 717.bd), "oliwa" to NutritionReference(kcalPer100ml = 805.bd),
    "oliwa z oliwek" to NutritionReference(kcalPer100ml = 805.bd), "olej" to NutritionReference(kcalPer100ml = 884.bd),
    "bulion warzywny" to NutritionReference(kcalPer100ml = 5.bd), "bulion wolowy" to NutritionReference(kcalPer100ml = 5.bd),
    "marchew" to NutritionReference(kcalPer100g = 41.bd, kcalPerPiece = 25.bd, gramsPerPiece = 61.bd),
    "czosnek" to NutritionReference(kcalPer100g = 149.bd, kcalPerPiece = 4.bd, gramsPerPiece = 3.bd),
    "jajko" to NutritionReference(kcalPer100g = 143.bd, kcalPerPiece = 72.bd, gramsPerPiece = 50.bd),
    "jajka" to NutritionReference(kcalPer100g = 143.bd, kcalPerPiece = 72.bd, gramsPerPiece = 50.bd),
    "cukinia" to NutritionReference(kcalPer100g = 17.bd, kcalPerPiece = 34.bd, gramsPerPiece = 200.bd),
    "baklazan" to NutritionReference(kcalPer100g = 25.bd, kcalPerPiece = 75.bd, gramsPerPiece = 300.bd),
    "papryka" to NutritionReference(kcalPer100g = 31.bd, kcalPerPiece = 47.bd, gramsPerPiece = 150.bd),
    "cebula" to NutritionReference(kcalPer100g = 40.bd, kcalPerPiece = 44.bd, gramsPerPiece = 110.bd),
    "natka pietruszki" to NutritionReference(kcalPer100g = 36.bd, gramsPerTablespoon = 4.bd),
    "bazylia" to NutritionReference(kcalPer100g = 23.bd), "bazylia swieza" to NutritionReference(kcalPer100g = 23.bd),
    "kolendra" to NutritionReference(kcalPer100g = 23.bd), "kolendra swieza" to NutritionReference(kcalPer100g = 23.bd),
    "smietanka" to NutritionReference(kcalPer100ml = 193.bd), "smietanka 18%" to NutritionReference(kcalPer100ml = 193.bd),
    "maka samorosnaca" to NutritionReference(kcalPer100g = 364.bd), "platki owsiane" to NutritionReference(kcalPer100g = 389.bd),
    "jablko" to NutritionReference(kcalPer100g = 52.bd, kcalPerPiece = 95.bd, gramsPerPiece = 180.bd),
    "buraki" to NutritionReference(kcalPer100g = 43.bd),
    "burak" to NutritionReference(kcalPer100g = 43.bd),
    "szczypiorek" to NutritionReference(kcalPer100g = 30.bd),
    "cebula dymka" to NutritionReference(kcalPer100g = 32.bd, gramsPerPiece = 15.bd),
    "czerwona cebula" to NutritionReference(kcalPer100g = 40.bd, gramsPerPiece = 110.bd),
    "mala cebula" to NutritionReference(kcalPer100g = 40.bd, gramsPerPiece = 70.bd),
    "ocet winny czerwony" to NutritionReference(kcalPer100ml = 19.bd), "ocet balsamiczny" to NutritionReference(kcalPer100ml = 88.bd),
    "pieczarki" to NutritionReference(kcalPer100g = 22.bd), "borowiki suszone" to NutritionReference(kcalPer100g = 286.bd),
    "wino biale" to NutritionReference(kcalPer100ml = 82.bd), "biale wino" to NutritionReference(kcalPer100ml = 82.bd),
    "parmezan" to NutritionReference(kcalPer100g = 431.bd),
    "fasola czerwona" to NutritionReference(kcalPer100g = 127.bd), "kukurydza" to NutritionReference(kcalPer100g = 86.bd),
    "soczewica czerwona" to NutritionReference(kcalPer100g = 358.bd), "groszek" to NutritionReference(kcalPer100g = 81.bd),
    "sos sojowy" to NutritionReference(kcalPer100ml = 53.bd), "ogorek" to NutritionReference(kcalPer100g = 15.bd, kcalPerPiece = 45.bd, gramsPerPiece = 300.bd),
    "ser feta" to NutritionReference(kcalPer100g = 264.bd), "oliwki" to NutritionReference(kcalPer100g = 115.bd),
    "kasza gryczana" to NutritionReference(kcalPer100g = 343.bd),
    "bulka" to NutritionReference(kcalPer100g = 266.bd, kcalPerPiece = 106.bd, gramsPerPiece = 40.bd),
    "chleb" to NutritionReference(kcalPer100g = 266.bd, kcalPerPiece = 106.bd, gramsPerPiece = 40.bd),
    "piers kurczaka" to NutritionReference(kcalPer100g = 120.bd, gramsPerPiece = 150.bd),
    "filet z kurczaka" to NutritionReference(kcalPer100g = 120.bd, gramsPerPiece = 150.bd),
    "filet z piersi kurczaka" to NutritionReference(kcalPer100g = 120.bd, gramsPerPiece = 150.bd),
    "filety z piersi kurczaka" to NutritionReference(kcalPer100g = 120.bd, gramsPerPiece = 150.bd),
    "udka kurczaka" to NutritionReference(kcalPer100g = 121.bd, gramsPerPiece = 75.bd),
    "udko z kurczaka" to NutritionReference(kcalPer100g = 121.bd, gramsPerPiece = 75.bd),
    "losos" to NutritionReference(kcalPer100g = 208.bd, gramsPerPiece = 125.bd),
    "filety z lososia" to NutritionReference(kcalPer100g = 208.bd, gramsPerPiece = 125.bd),
    "kielbasa" to NutritionReference(kcalPer100g = 301.bd, gramsPerPiece = 50.bd),
    "kielbaski" to NutritionReference(kcalPer100g = 301.bd, gramsPerPiece = 50.bd),
    "papryczka chili" to NutritionReference(kcalPer100g = 40.bd, gramsPerPiece = 15.bd),
    "serek kremowy" to NutritionReference(kcalPer100g = 342.bd), "jogurt naturalny" to NutritionReference(kcalPer100g = 61.bd),
    "serek mozzarella" to NutritionReference(kcalPer100g = 280.bd), "mozzarella" to NutritionReference(kcalPer100g = 280.bd, gramsPerPiece = 125.bd),
    "ocet" to NutritionReference(kcalPer100ml = 19.bd), "koncentrat pomidorowy" to NutritionReference(kcalPer100g = 82.bd),
    "sok z cytryny" to NutritionReference(kcalPer100ml = 22.bd), "cytryna" to NutritionReference(kcalPer100g = 29.bd, gramsPerPiece = 58.bd),
    "boczek wedzony" to NutritionReference(kcalPer100g = 541.bd, gramsPerPiece = 20.bd),
    "spod z ciasta kruchego" to NutritionReference(kcalPer100g = 420.bd, gramsPerPiece = 250.bd),
    "ser gruyere" to NutritionReference(kcalPer100g = 413.bd),
    "ryz ugotowany" to NutritionReference(kcalPer100g = 130.bd),
    "wolowina mielona" to NutritionReference(kcalPer100g = 250.bd),
    "katsuobushi" to NutritionReference(kcalPer100g = 330.bd), "kombu" to NutritionReference(kcalPer100g = 43.bd),
    "wakame" to NutritionReference(kcalPer100g = 45.bd), "woda" to NutritionReference(kcalPer100ml = 0.bd),
    "soda oczyszczona" to NutritionReference(kcalPerPinch = 0.bd),
    "proszek do pieczenia" to NutritionReference(kcalPer100g = 53.bd, gramsPerTeaspoon = 4.bd),
    "wanilia" to NutritionReference(kcalPer100g = 288.bd, gramsPerTeaspoon = 4.bd),
    "ekstrakt waniliowy" to NutritionReference(kcalPer100g = 288.bd, gramsPerTeaspoon = 4.bd),
    "kumin mielony" to NutritionReference(kcalPer100g = 375.bd, gramsPerTeaspoon = 2.1.bd),
    "kolendra mielona" to NutritionReference(kcalPer100g = 298.bd, gramsPerTeaspoon = 1.8.bd),
    "cynamon" to NutritionReference(kcalPer100g = 247.bd, gramsPerTeaspoon = 2.6.bd, gramsPerPinch = 0.65.bd),
    "garam masala" to NutritionReference(kcalPer100g = 379.bd), "imbir" to NutritionReference(kcalPer100g = 80.bd),
    "sos rybny" to NutritionReference(kcalPer100ml = 35.bd), "czerwona pasta curry" to NutritionReference(kcalPer100g = 100.bd, gramsPerTeaspoon = 5.bd),
    "trawa cytrynowa" to NutritionReference(kcalPer100g = 99.bd, gramsPerPiece = 15.bd),
    "liscie limonki kaffir" to NutritionReference(kcalPer100g = 40.bd, gramsPerPiece = 1.bd),
    "chili" to NutritionReference(kcalPer100g = 40.bd, gramsPerTeaspoon = 2.6.bd),
    "pieprz" to NutritionReference(kcalPer100g = 251.bd, gramsPerTeaspoon = 2.3.bd),
    "galka muszkatolowa" to NutritionReference(kcalPer100g = 525.bd, gramsPerPinch = 0.1.bd),
    "sol" to NutritionReference(kcalPer100g = 0.bd, gramsPerPinch = 0.bd),
    "sol i pieprz" to NutritionReference(kcalPer100g = 0.bd, gramsPerPinch = 0.bd),
)

private val longestFirst = references.keys.sortedByDescending(String::length)

fun estimateCalories(recipe: Recipe, pieceWeightsGrams: Map<Int, BigDecimal> = emptyMap()): CalorieEstimate {
    var total = BigDecimal.ZERO
    var included = 0
    val omitted = mutableListOf<String>()
    recipe.ingredients.forEachIndexed { index, ingredient ->
        if (ingredient.optional) return@forEachIndexed
        val name = canonicalIngredientName(ingredient.name).replace(',', ' ')
        val reference = references[name] ?: longestFirst.firstOrNull { " $it " in " $name " }?.let(references::get)
        val quantity = ingredient.quantity
        val kcal = when {
            // The shopping quantity fills the pan. Absorption is only estimated in the recipe.
            ingredient.preparation == "do głębokiego smażenia" -> null
            reference == null -> null
            ingredient.unit == IngredientUnit.TO_TASTE && (name.contains("sol") || name.contains("pieprz") || name.contains("galka muszkatolowa")) -> BigDecimal.ZERO
            ingredient.unit == IngredientUnit.PINCH && reference.kcalPerPinch != null -> reference.kcalPerPinch
            ingredient.unit == IngredientUnit.PINCH && (name.contains("sol") || name.contains("pieprz")) -> BigDecimal.ZERO
            ingredient.unit == IngredientUnit.PINCH && quantity != null && reference.gramsPerPinch != null && reference.kcalPer100g != null ->
                reference.kcalPer100g.multiply(reference.gramsPerPinch).multiply(quantity).divide(100.bd, 4, RoundingMode.HALF_UP)
            quantity == null -> null
            ingredient.unit == IngredientUnit.GRAM -> reference.kcalPer100g?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP)
            ingredient.unit == IngredientUnit.KILOGRAM -> reference.kcalPer100g?.multiply(quantity)?.multiply(10.bd)
            ingredient.unit == IngredientUnit.MILLILITER -> reference.kcalPer100ml?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP)
            ingredient.unit == IngredientUnit.LITER -> reference.kcalPer100ml?.multiply(quantity)?.multiply(10.bd)
            ingredient.unit == IngredientUnit.CLOVE && name == "czosnek" -> reference.kcalPerPiece?.multiply(quantity)
            ingredient.unit == IngredientUnit.BREAD_SLICE && "chleb" in name -> reference.kcalPerPiece?.multiply(quantity)
            ingredient.unit == IngredientUnit.PIECE -> pieceWeightsGrams[index]?.let { grams ->
                reference.kcalPer100g?.multiply(grams)?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP)
            } ?: reference.kcalPerPiece?.multiply(quantity)
                ?: reference.gramsPerPiece?.let { grams ->
                    reference.kcalPer100g?.multiply(grams)?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP)
                }
            ingredient.unit == IngredientUnit.TEASPOON -> reference.kcalPerTeaspoon?.multiply(quantity)
                ?: reference.gramsPerTeaspoon?.let { grams -> reference.kcalPer100g?.multiply(grams)?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP) }
            ingredient.unit == IngredientUnit.TABLESPOON -> reference.kcalPerTablespoon?.multiply(quantity)
                ?: reference.gramsPerTablespoon?.let { grams -> reference.kcalPer100g?.multiply(grams)?.multiply(quantity)?.divide(100.bd, 4, RoundingMode.HALF_UP) }
            else -> null
        }
        if (kcal == null) omitted += ingredient.name else { total += kcal; included++ }
    }
    val whole = total.setScale(0, RoundingMode.HALF_UP).toInt()
    val perServing = total.divide(BigDecimal(recipe.servings), 0, RoundingMode.HALF_UP).toInt()
    val complete = omitted.isEmpty() && included > 0
    return CalorieEstimate(whole.takeIf { complete }, perServing.takeIf { complete }, included, omitted.distinct())
}

private val Number.bd: BigDecimal get() = BigDecimal(toString())
