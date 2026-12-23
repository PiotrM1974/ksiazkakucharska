package pl.ksiazkakucharska.domain.nutrition

import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.searchKey

import kotlin.math.roundToInt
import org.json.JSONObject

// Older imports store the original serving macros in the basis text. Only accept an
// explicit pair on the same serving basis, never a later note about a different yield.
private val portionMacros = Regex("""^.+?: (?:szacunkowo )?(\d+) kcal na [^.;\n]{1,60}?[,;] (?:z |w tym |autor podaje )?(\d+(?:[,.]\d+)?) g białka\b""")

fun Recipe.sourceProteinPerServing(): Double? {
    val match = portionMacros.find(calorieBasis ?: return null) ?: return null
    if (match.groupValues[1].toIntOrNull() != sourceKcalPerServing) return null
    return match.groupValues[2].replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
}

internal fun Recipe.needsNutritionReview(): Boolean =
    calorieBasis?.let { "przeliczenia przed użyciem" in it || "przeliczyć z masy odsączonej" in it } == true

data class ServingMacros(
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    val missing: Int,
    val sourceProtein: Boolean,
    val missingNames: List<String> = emptyList(),
) {
    val energy: Int get() = (4 * (protein + carbs) + 9 * fat).roundToInt()
}

private object MacroTable {
    private val data = checkNotNull(javaClass.getResourceAsStream("/macro-rules.json"))
        .bufferedReader().use { JSONObject(it.readText()) }
    val aliases = data.getJSONObject("aliases")
    val foods = data.getJSONObject("foods")
    val measures = data.getJSONObject("measures")
    val edible = data.getJSONObject("edible")
    val adjustments = data.getJSONObject("adjustments")
}

/** Per serving. A manual weight is edible grams per piece or total grams for other units. */
fun Recipe.macrosPerServing(
    servingCount: Int = servings,
    weights: Map<Int, Double> = emptyMap(),
): ServingMacros? {
    require(servingCount > 0)
    val scale = servingCount.toDouble() / servings
    val totals = DoubleArray(3)
    var counted = 0
    val missing = mutableListOf<String>()
    val adjustments = if (isUserCreated) null else MacroTable.adjustments.optJSONObject(id)
    ingredients.forEachIndexed { index, item ->
        if (item.optional) return@forEachIndexed
        val name = searchKey(item.name)
        val raw = item.quantity?.toDouble() ?: 0.0
        val qty = raw * scale
        val weight = weights[index]?.takeIf { it.isFinite() && it > 0 }
        val unit = item.unit
        val measure = MacroTable.measures.optJSONObject(name)
        val adjustment = adjustments?.optJSONArray(name)?.takeIf {
            weight == null && raw == it.getDouble(0) && unit.label == it.getString(1)
        }
        val key = adjustment?.optInt(3, -1)?.takeIf { it > 0 } ?: MacroTable.aliases.optInt(name, -1)
        val food = MacroTable.foods.optJSONArray(key.toString())
        val density = measure?.optDouble("ml", 1.0) ?: 1.0
        val equivalent = measure?.optDouble(unit.label)?.takeIf { it.isFinite() }
        val mass = when {
            weight != null -> weight * (if (unit == IngredientUnit.PIECE && item.quantity != null) qty else 1.0)
            adjustment != null -> adjustment.getDouble(2) * scale
            qty <= 0 -> null
            unit == IngredientUnit.GRAM || unit == IngredientUnit.KILOGRAM ->
                qty * (if (unit == IngredientUnit.KILOGRAM) 1000 else 1) * MacroTable.edible.optDouble(name, 1.0)
            unit == IngredientUnit.MILLILITER || unit == IngredientUnit.LITER ->
                if (isUserCreated && measure?.has("ml") != true) null
                else qty * density * (if (unit == IngredientUnit.LITER) 1000 else 1)
            equivalent != null -> qty * equivalent
            unit == IngredientUnit.TABLESPOON -> qty * 15 * density
            unit == IngredientUnit.TEASPOON -> qty * 5 * density
            unit in setOf(IngredientUnit.PINCH, IngredientUnit.SPRIG, IngredientUnit.LEAF) -> qty * 0.5
            !isUserCreated && unit == IngredientUnit.CUSTOM -> measure?.optDouble("szt.")?.times(qty)
            else -> null
        }
        if (food == null || mass == null || !mass.isFinite()) {
            if (raw > 0 || weight != null || (isUserCreated && unit != IngredientUnit.TO_TASTE)) missing += item.name
            return@forEachIndexed
        }
        counted++
        for (i in totals.indices) totals[i] += mass * food.getDouble(i) / 100
    }
    if (counted == 0) return null
    val source = if (weights.values.any { it.isFinite() && it > 0 }) null else sourceProteinPerServing()
    return ServingMacros(source ?: (totals[0] / servingCount), totals[1] / servingCount,
        totals[2] / servingCount, missing.size, source != null, missing)
}

fun Recipe.proteinPerServing(): Double? =
    macrosPerServing()?.protein?.takeIf { it > 0 && !needsNutritionReview() }

/** Only fall back to complete macros. Frying oil in the pan is not the amount consumed. */
internal fun Recipe.weightedEnergy(macros: ServingMacros?): Int? =
    macros?.takeIf { it.missing == 0 && !it.sourceProtein &&
        (!isUserCreated || ingredients.none { item -> !item.optional && item.preparation == "do głębokiego smażenia" })
    }?.energy
