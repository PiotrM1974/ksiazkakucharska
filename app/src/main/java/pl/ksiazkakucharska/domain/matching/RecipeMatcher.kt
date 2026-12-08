package pl.ksiazkakucharska.domain.matching

import java.math.BigDecimal
import java.math.MathContext
import java.text.Normalizer
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient

data class PantryStock(
    val name: String,
    val quantity: BigDecimal? = null,
    val unit: IngredientUnit = IngredientUnit.CUSTOM,
    val id: String? = null,
)

enum class MatchTier { HAS_EVERYTHING, MISSING_ONE_OR_TWO, OTHER }

enum class MissingReason {
    NOT_IN_PANTRY,
    INSUFFICIENT_QUANTITY,
    PANTRY_QUANTITY_UNKNOWN,
    UNMATCHED_UNITS,
}

data class MissingIngredient(
    val name: String,
    val quantity: BigDecimal?,
    val unit: IngredientUnit,
    val availableQuantity: BigDecimal?,
    val reason: MissingReason,
)

data class RecipeMatch(
    val recipeId: String,
    val tier: MatchTier,
    val missing: List<MissingIngredient>,
    val optionalIngredients: List<String>,
)

/** Approved aliases are intentionally explicit; unknown names are compared after simple text folding. */
private val canonicalNames = buildMap {
    alias("jajko", "jajka", "jajek", "jajkami")
    alias("mleko", "mleka", "mlekiem")
    alias("cebula", "cebule", "cebuli", "cebulą")
    alias("czosnek", "czosnku", "ząbek czosnku", "ząbki czosnku")
    alias("ziemniaki", "ziemniak", "ziemniaków")
    alias("pomidor", "pomidory", "pomidorów")
    alias("cukinia", "cukinie", "cukinii")
    alias("bakłażan", "bakłażana", "bakłażany")
    alias("papryka", "papryki", "paprykę")
    alias("marchew", "marchewka", "marchewki", "marchwi")
    alias("mąka pszenna", "mąka", "mąki", "mąki pszennej")
    alias("ryż", "ryzu", "ryżu")
    alias("spaghetti", "makaron spaghetti")
    alias("pomidory krojone", "krojone pomidory")
    alias("filet z piersi kurczaka", "filety z piersi kurczaka", "filet z kurczaka", "filety z kurczaka", "pierś z kurczaka", "piersi kurczaka")
    alias("łosoś", "losos", "filet z łososia", "filety z łososia")
    alias("oliwa z oliwek", "oliwa")
    alias("śmietanka", "smietanka", "śmietanki", "smietanki")
}

private fun MutableMap<String, String>.alias(canonical: String, vararg names: String) {
    val key = fold(canonical)
    names.forEach { put(fold(it), key) }
    put(key, key)
}

fun canonicalIngredientName(name: String): String {
    val normalized = fold(name)
    return canonicalNames[normalized] ?: normalized
}

private fun fold(value: String): String = Normalizer.normalize(value.trim().lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "")
    .replace(Regex("\\s+"), " ")

internal enum class UnitFamily { MASS, VOLUME, COUNT, OTHER }

internal data class BaseQuantity(val value: BigDecimal, val family: UnitFamily)

internal fun toBase(quantity: BigDecimal, unit: IngredientUnit): BaseQuantity? = when (unit) {
    IngredientUnit.GRAM -> BaseQuantity(quantity, UnitFamily.MASS)
    IngredientUnit.KILOGRAM -> BaseQuantity(quantity.multiply(BigDecimal("1000")), UnitFamily.MASS)
    IngredientUnit.MILLILITER -> BaseQuantity(quantity, UnitFamily.VOLUME)
    IngredientUnit.LITER -> BaseQuantity(quantity.multiply(BigDecimal("1000")), UnitFamily.VOLUME)
    IngredientUnit.TEASPOON -> BaseQuantity(quantity.multiply(BigDecimal("5")), UnitFamily.VOLUME)
    IngredientUnit.TABLESPOON -> BaseQuantity(quantity.multiply(BigDecimal("15")), UnitFamily.VOLUME)
    IngredientUnit.PIECE -> BaseQuantity(quantity, UnitFamily.COUNT)
    IngredientUnit.PINCH -> BaseQuantity(quantity, UnitFamily.OTHER)
    else -> null
}

internal fun fromBase(quantity: BigDecimal, unit: IngredientUnit): BigDecimal? = when (unit) {
    IngredientUnit.GRAM, IngredientUnit.MILLILITER -> quantity
    IngredientUnit.KILOGRAM, IngredientUnit.LITER -> quantity.divide(BigDecimal("1000"), MathContext.DECIMAL128)
    IngredientUnit.TEASPOON -> quantity.divide(BigDecimal("5"), MathContext.DECIMAL128)
    IngredientUnit.TABLESPOON -> quantity.divide(BigDecimal("15"), MathContext.DECIMAL128)
    IngredientUnit.PIECE -> quantity
    IngredientUnit.PINCH -> quantity
    else -> null
}

fun convertIngredientQuantity(quantity: BigDecimal, from: IngredientUnit, to: IngredientUnit): BigDecimal? {
    val base = toBase(quantity, from) ?: return null
    val target = toBase(BigDecimal.ONE, to) ?: return null
    if (base.family != target.family) return null
    return base.value.divide(target.value, MathContext.DECIMAL128)
}

private data class RequiredGroup(val canonicalName: String, val items: List<RecipeIngredient>)

private fun requiredGroups(ingredients: List<RecipeIngredient>): List<RequiredGroup> =
    ingredients.filterNot { it.optional }.groupBy { canonicalIngredientName(it.name) }
        .map { (name, items) -> RequiredGroup(name, items) }

fun matchRecipe(
    recipe: Recipe,
    pantry: List<PantryStock>,
    targetServings: Int = recipe.servings,
): RecipeMatch {
    require(targetServings > 0) { "Target servings must be positive" }
    val factor = BigDecimal(targetServings).divide(BigDecimal(recipe.servings), MathContext.DECIMAL128)
    val pantryByName = pantry.groupBy { canonicalIngredientName(it.name) }
    val missing = requiredGroups(recipe.ingredients).mapNotNull { group ->
        val stock = pantryByName[group.canonicalName].orEmpty()
        val requirements = group.items
        val measuredRequirements = requirements.filter { it.quantity != null }
        if (measuredRequirements.isEmpty()) {
            return@mapNotNull if (stock.isEmpty()) {
                MissingIngredient(requirements.first().name, null, requirements.first().unit, null, MissingReason.NOT_IN_PANTRY)
            } else null
        }
        val requiredUnits = measuredRequirements.map { it.unit }.distinct()
        val requiredBase = measuredRequirements.mapNotNull { item -> item.quantity?.multiply(factor)?.let { toBase(it, item.unit) } }
        val canCombine = requiredBase.size == requirements.count { it.quantity != null } &&
            requiredBase.map { it.family }.distinct().size == 1 && requiredUnits.all { toBase(BigDecimal.ONE, it) != null }
        val requiredQuantity = if (canCombine && requiredBase.isNotEmpty()) requiredBase.fold(BigDecimal.ZERO) { sum, item -> sum + item.value } else null
        val targetUnit = measuredRequirements.first().unit
        val knownAvailable = stock.mapNotNull { item -> item.quantity?.let { toBase(it, item.unit) } }
        val family = requiredBase.firstOrNull()?.family
        val availableForFamily = if (family == null) emptyList() else knownAvailable.filter { it.family == family }
        val hasIncompatibleMeasured = knownAvailable.isNotEmpty() && family != null && knownAvailable.none { it.family == family }
        val unknownAmount = stock.any { it.quantity == null }
        val compatibleAvailable = if (availableForFamily.isEmpty()) null else availableForFamily.fold(BigDecimal.ZERO) { sum, item -> sum + item.value }

        when {
            stock.isEmpty() -> MissingIngredient(requirements.first().name, requiredQuantity?.let { fromBase(it, targetUnit) }, targetUnit, null, MissingReason.NOT_IN_PANTRY)
            !canCombine -> MissingIngredient(requirements.first().name, null, targetUnit, null, MissingReason.UNMATCHED_UNITS)
            requiredQuantity == null -> null
            compatibleAvailable != null && compatibleAvailable >= requiredQuantity -> null
            compatibleAvailable != null -> {
                val absentBase = requiredQuantity - compatibleAvailable
                MissingIngredient(requirements.first().name, fromBase(absentBase, targetUnit), targetUnit, fromBase(compatibleAvailable, targetUnit), MissingReason.INSUFFICIENT_QUANTITY)
            }
            hasIncompatibleMeasured -> MissingIngredient(requirements.first().name, fromBase(requiredQuantity, targetUnit), targetUnit, null, MissingReason.UNMATCHED_UNITS)
            unknownAmount -> MissingIngredient(requirements.first().name, fromBase(requiredQuantity, targetUnit), targetUnit, null, MissingReason.PANTRY_QUANTITY_UNKNOWN)
            else -> MissingIngredient(requirements.first().name, fromBase(requiredQuantity, targetUnit), targetUnit, null, MissingReason.PANTRY_QUANTITY_UNKNOWN)
        }
    }
    val tier = when {
        missing.isEmpty() -> MatchTier.HAS_EVERYTHING
        missing.size <= 2 -> MatchTier.MISSING_ONE_OR_TWO
        else -> MatchTier.OTHER
    }
    return RecipeMatch(
        recipeId = recipe.id,
        tier = tier,
        missing = missing,
        optionalIngredients = recipe.ingredients.filter { it.optional }.map { it.name },
    )
}
