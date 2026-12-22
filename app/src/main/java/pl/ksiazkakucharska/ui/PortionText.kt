package pl.ksiazkakucharska.ui

import org.json.JSONObject
import java.math.RoundingMode

// A rule only applies to the reviewed text of that recipe. Never multiply
// temperatures, pot sizes, per-piece amounts or manufacturer limits by guessing.
private object PortionRules {
    @Volatile var data = checkNotNull(javaClass.getResourceAsStream("/portion-rules.json"))
        .bufferedReader().use { JSONObject(it.readText()) }
    val token = Regex("""\{([^{}]+)\}""")
}

internal fun replacePortionRules(data: JSONObject) { PortionRules.data = data }

internal fun portionText(id: String, text: String, servings: Int, base: Int): String {
    if (servings == base || servings <= 0 || base <= 0) return text
    val template = PortionRules.data.optJSONObject(id)?.optString(text)?.takeIf { it.isNotEmpty() } ?: return text
    return PortionRules.token.replace(template) { match ->
        val parts = match.groupValues[1].split('|')
        val value = checkNotNull(scaleIngredientQuantity(parts.first().replace(',', '.').toBigDecimal(), servings, base))
        if (parts.size == 1) value.toPlainString().replace('.', ',')
        else {
            val n = value.setScale(0, RoundingMode.HALF_UP).toInt().coerceAtLeast(1)
            val word = when {
                n == 1 -> parts[1]
                n % 10 in 2..4 && n % 100 !in 12..14 -> parts[2]
                else -> parts[3]
            }
            "$n $word"
        }
    }
}
