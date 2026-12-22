package pl.ksiazkakucharska.domain.catalog

// Exported to the preview by catalog-staging/export-catalog-rules.js.
// Resolve complete tokens only. "g; 2 ząbki" is a mass, not two cloves.
internal val unitAliases = mapOf(
    IngredientUnit.GRAM to "g gram gramy gramów",
    IngredientUnit.KILOGRAM to "kg kilogram kilogramy kilogramów",
    IngredientUnit.MILLILITER to "ml mililitr mililitry mililitrów",
    IngredientUnit.LITER to "l litr litry litrów",
    IngredientUnit.PIECE to "szt szt. sztuka sztuki sztuk",
    IngredientUnit.TEASPOON to "łyżeczka łyżeczki łyżeczek tsp",
    IngredientUnit.TABLESPOON to "łyżka łyżki łyżek tbsp",
    IngredientUnit.PINCH to "szczypta szczypty szczypt",
    IngredientUnit.CLOVE to "ząbek ząbka ząbki ząbków",
    IngredientUnit.BREAD_SLICE to "kromka kromki kromek",
    IngredientUnit.SLICE to "plaster plastra plastry plastrów plasterek plasterki plasterków",
    IngredientUnit.HEAD to "główka główki główek",
    IngredientUnit.SPRIG to "gałązka gałązki gałązek",
    IngredientUnit.STALK to "łodyga łodygi łodyg",
    IngredientUnit.BUNCH to "pęczek pęczki pęczków",
    IngredientUnit.LEAF to "liść liście liści",
    IngredientUnit.SHEET to "arkusz arkusze arkuszy",
    IngredientUnit.POD to "strąk strąki strąków strączków",
    IngredientUnit.PACK to "opakowanie opakowania opakowań",
)
internal const val sizeWords = "mały mała małe małych średnia średni średnie duży duża duże dużych dużego"
internal const val measureWords = "cienkie grube grubych płaska płaskie płaskiej czubate łagodna"
private val byToken = unitAliases.flatMap { (unit, aliases) -> aliases.split(' ').map { it to unit } }.toMap()
private val sizes = sizeWords.split(' ').toSet()
private val qualifiers = measureWords.split(' ').toSet() + sizes
private val separators = Regex("[,;:\\s]+")

fun parseIngredientUnit(value: String): IngredientUnit {
    val text = value.trim().lowercase()
    if (text == "do smaku" || text.startsWith("do smaku;") || text.startsWith("do smaku,")) return IngredientUnit.TO_TASTE
    val tokens = text.split(separators, limit = 3)
    val first = tokens.first()
    byToken[first]?.let { return it }
    if (first in qualifiers && tokens.size > 1) byToken[tokens[1]]?.let { return it }
    return if (first in sizes && (tokens.size == 1 || tokens[1] == "lub")) IngredientUnit.PIECE else IngredientUnit.CUSTOM
}

internal fun ingredientPreparation(preparation: String?, raw: String, unit: IngredientUnit): String? {
    val text = raw.trim()
    val parts = text.split(separators, limit = 2)
    val detail = when {
        unit == IngredientUnit.TO_TASTE -> text.drop(8).trimStart(' ', ',', ';')
        byToken[parts.first().lowercase()] == unit -> parts.getOrNull(1)
        else -> text
    }
    return listOfNotNull(preparation, detail).filter(String::isNotBlank).distinct().joinToString(", ").ifBlank { null }
}

internal fun RecipeCategory.mealKeywords(): String = when (this) {
    RecipeCategory.BREAKFAST -> "śniadanie"
    RecipeCategory.MAIN -> "obiady"
    RecipeCategory.SUPPER -> "kolacja kolację"
    RecipeCategory.SNACK -> "przekąska przekąskę"
    else -> ""
}

internal val categoryAliases = mapOf(
    RecipeCategory.SUPPER to "kolacje|kolacja",
    RecipeCategory.MAIN to "obiady|obiad|dania główne",
    RecipeCategory.SOUP to "zupy|zupa",
    RecipeCategory.DESSERT to "desery|deser|ciasta i desery|ciastka",
    RecipeCategory.BAKING to "ciasta|pizza|wypieki|pieczywo",
    RecipeCategory.SALAD to "sałatki|salad|drób i sałatki",
    RecipeCategory.BREAKFAST to "śniadania|breakfast|kanapki i śniadania",
    RecipeCategory.SNACK to "przekąski|przystawki|snack|szaszłyki i przekąski|owoce morza i przekąski|kanapki i dania piknikowe",
    RecipeCategory.SIDE to "dodatki|dodatek|side|warzywa i dodatki",
    RecipeCategory.PRESERVES to "przetwory",
    RecipeCategory.DRINK to "napoje",
)
private val byCategory = categoryAliases.flatMap { (category, aliases) -> aliases.split('|').map { it to category } }.toMap()
internal fun stagedCategory(raw: String): RecipeCategory {
    val key = raw.trim().lowercase()
    return byCategory[key] ?: byCategory[key.substringBefore(" ")] ?: RecipeCategory.MAIN
}
