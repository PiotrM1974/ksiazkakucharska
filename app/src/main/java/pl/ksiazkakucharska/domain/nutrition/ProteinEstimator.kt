package pl.ksiazkakucharska.domain.nutrition

import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.searchKey

// Approximate protein per 100 g (or 100 ml for liquids), typical edible mass per piece.
// References: https://www.mp.pl/pacjent/dieta/zasady/69819 and https://fdc.nal.usda.gov/
// Keep exact names: stocks, marinades and products with bones cannot inherit meat values.
// export-catalog-rules.js mirrors these rows to the preview.
private data class Protein(val grams: Double, val piece: Int, val liquid: Boolean)
private val proteinTable = buildMap {
    fun food(grams: Double, piece: Int, names: String, liquid: Boolean = false) {
        val value = Protein(grams, piece, liquid)
        names.split('|').forEach { put(searchKey(it), value) }
    }
    food(12.5, 50, "jajko|jajka|jajo|jaja|jaja kurze|jajka ugotowane|jajko na twardo|duże jajka|jaja duże|jajka do ciasta|jajko do farszu|jajka pasteryzowane w skorupkach, rozmiar m")
    food(10.5, 32, "białka|białka jaj|białko jaja|białko jajka")
    food(15.0, 17, "żółtko|żółtka|żółtka jaj|żółtka jaj średnich")
    food(3.2, 0, "mleko|mleko pełne|mleko 2%|mleko 3,2%|mleko do budyniu|mleko do beszamelu", true)
    food(3.5, 0, "jogurt|jogurt naturalny|jogurt naturalny niesłodzony|jogurt grecki|kefir|maślanka", true)
    food(10.0, 0, "skyr|skyr naturalny|serek wiejski|twaróg sernikowy")
    food(18.7, 0, "twaróg półtłusty|twaróg półtłusty w kostce|twaróg chudy")
    food(16.0, 0, "twaróg|twaróg tłusty|twaróg mielony|ser biały")
    food(23.0, 0, "ser żółty|ser cheddar|cheddar|ser gruyère|ser comté|gouda|ser gouda|ser fontina")
    food(30.0, 0, "parmezan|parmezan tarty|tarty parmezan|pecorino romano")
    food(17.0, 125, "mozzarella|mozzarella tarta|mozzarella fior di latte|serek mozzarella")
    food(14.0, 0, "ser feta|feta|ser typu feta|ser paneer")
    food(21.5, 150, "pierś z kurczaka|pierś kurczaka|filet z kurczaka|filet z piersi kurczaka|filety z piersi kurczaka|piersi z kurczaka|duże piersi z kurczaka|piersi kurczaka|pierś kurczaka bez skóry|pierś kurczaka bez skóry i kości|piersi kurczaka bez skóry|piersi z kurczaka bez skóry|polędwiczki z kurczaka|polędwiczki z piersi kurczaka|pierś z indyka|filet z indyka|mielony filet z indyka")
    food(18.0, 75, "udka kurczaka bez skóry i kości|udka kurczaka bez kości i skóry|udka kurczaka bez kości|filety z udek kurczaka bez skóry i kości|mięso z udek kurczaka bez kości i skóry")
    food(18.0, 0, "mielone mięso z indyka|mięso mielone z indyka|kurczak wędzony|chuda wieprzowina mielona|łopatka wieprzowa bez kości|wołowina mielona|mielona wołowina|szynka|szynka wędzona|szynka gotowana")
    food(16.0, 0, "wieprzowina mielona|mięso mielone wieprzowe|mięso mielone wieprzowo-wołowe|mielona łopatka wieprzowa|łopatka wieprzowa mielona|jagnięcina mielona")
    food(20.0, 0, "wołowina|wołowina na gulasz|wołowina gulaszowa|wołowina do duszenia|wołowina zrazowa|wołowina cienko krojona|wołowina mielona chuda|chuda wołowina|stek wołowy|stek wołowy do szybkiego smażenia|stek z rostbefu|stek z polędwicy rostbefowej|stek z polędwicy wołowej|stek rump wołowy, oczyszczony z tłuszczu|polędwiczka wieprzowa|schab bez kości|schab")
    food(24.0, 0, "wołowina gotowana|pierś kurczaka ugotowana")
    food(20.0, 125, "łosoś|filet z łososia|filety z łososia|filety z łososia bez skóry|filet z łososia bez skóry|łosoś świeży bez skóry i ości|łosoś ze skórą|łosoś bez skóry i ości|łosoś wędzony|filety pstrąga")
    food(16.0, 0, "dorsz|filet z dorsza|polędwiczki z dorsza|filet z białej ryby|biała ryba, np. dorsz lub mintaj|filety z mintaja mrożone|filety pollock bez skóry i ości|biała ryba o zwartym mięsie|filety z okonia morskiego lub dorady|mieszane filety rybne bez skóry|filety mieszanych ryb śródziemnomorskich|filety makreli saba ze skórą|filety śledziowe|filety śledziowe solone|śledzie z oleju")
    food(22.0, 0, "tuńczyk|tuńczyk odsączony|tuńczyk w sosie własnym, odsączony|tuńczyk w oliwie")
    food(18.0, 0, "krewetki|krewetki surowe|surowe krewetki|surowe mrożone krewetki|krewetki surowe, obrane|krewetki surowe jumbo|krewetki duże|duże krewetki|krewetki gotowane obrane|krewetki tygrysie surowe, obrane")
    food(8.0, 0, "tofu|tofu naturalne|tofu naturalne, twarde|tofu twarde|tofu wędzone")
    food(5.0, 0, "tofu jedwabiste")
    food(7.0, 0, "fasola czerwona|fasola kidney z puszki|fasola borlotti ugotowana|ciecierzyca|ciecierzyca z puszki|ciecierzyca z puszki, odsączona (około 2 puszek po 400 g)|ciecierzyca odsączona|ciecierzyca ugotowana|soczewica ugotowana|mieszanka fasoli i soczewicy z puszki")
    food(22.0, 0, "soczewica czerwona sucha|sucha fasola haricot|soczewica sucha|mąka z ciecierzycy")
    food(11.9, 0, "płatki owsiane|płatki owsiane górskie")
    food(10.0, 0, "mąka pszenna|mąka pszenna typ 500|mąka pszenna tortowa|makaron pszenny suchy|kasza gryczana")
    food(6.0, 40, "chleb|chleb żytni|chleb razowy|chleb pszenny|chleb pełnoziarnisty|chleb tostowy")
    food(2.3, 0, "ryż ugotowany|ryż biały gotowany")
    food(2.0, 0, "ziemniaki|ziemniaki ugotowane|pieczarki|brokuły|brokuł")
    food(15.0, 0, "orzechy włoskie|migdały|migdały mielone")
    food(23.0, 0, "masło orzechowe|orzeszki ziemne|pestki dyni")
}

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

/** Count only measured, non-optional sources. Unknown ingredients never add protein. */
fun Recipe.proteinPerServing(useSource: Boolean = true): Double? {
    if (useSource) {
        sourceProteinPerServing()?.let { return it }
        if (needsNutritionReview()) return null
    }
    val total = ingredients.sumOf { item ->
        if (item.optional) return@sumOf 0.0
        val qty = item.quantity?.toDouble() ?: return@sumOf 0.0
        val name = searchKey(item.name)
        // The two catalog dals weigh lentils dry. Do not assume dry weight for personal recipes.
        val key = if (!isUserCreated && ((id == "indian-red-lentil-dal" && name == "soczewica czerwona") ||
                (id == "indian-makhani-dhal-01" && name == "czarna soczewica"))) "soczewica sucha" else name
        val ref = proteinTable[key] ?: return@sumOf 0.0
        val mass = when (item.unit) {
            IngredientUnit.GRAM -> qty
            IngredientUnit.KILOGRAM -> qty * 1000
            IngredientUnit.MILLILITER -> if (ref.liquid) qty else 0.0
            IngredientUnit.LITER -> if (ref.liquid) qty * 1000 else 0.0
            IngredientUnit.PIECE -> qty * ref.piece
            IngredientUnit.BREAD_SLICE -> if (ref.piece == 40) qty * 40 else 0.0
            else -> 0.0
        }
        mass * ref.grams / 100
    }
    return (total / servings).takeIf { it.isFinite() && it > 0 }
}
