package pl.ksiazkakucharska.domain.catalog

import java.math.BigDecimal
import pl.ksiazkakucharska.domain.nutrition.estimateCalories
import pl.ksiazkakucharska.domain.nutrition.proteinPerServing
import pl.ksiazkakucharska.domain.nutrition.needsNutritionReview

/** Broad browse dimensions. A recipe may belong to more than one cuisine. */
enum class RecipeCategory(val label: String) {
    BREAKFAST("Śniadania"),
    SOUP("Zupy"),
    MAIN("Dania główne"),
    SUPPER("Kolacje"),
    SIDE("Dodatki"),
    SALAD("Sałatki"),
    DESSERT("Desery"),
    BAKING("Wypieki"),
    SNACK("Przekąski"),
    DRINK("Napoje"),
    PRESERVES("Przetwory"),
}

enum class Cuisine(val label: String) {
    POLISH("Polska"),
    UKRAINIAN("Ukraińska"),
    ITALIAN("Włoska"),
    FRENCH("Francuska"),
    MEXICAN("Meksykańska"),
    INDIAN("Indyjska"),
    CHINESE("Chińska"),
    JAPANESE("Japońska"),
    THAI("Tajska"),
    MEDITERRANEAN("Śródziemnomorska"),
    AMERICAN("Amerykańska"),
    OTHER("Inna"),
}

enum class PreparationDevice(val label: String) {
    POT("Garnek"),
    PAN("Patelnia"),
    OVEN("Piekarnik"),
    AIR_FRYER("Airfryer"),
    MULTICOOKER("Multicooker"),
    PRESSURE_COOKER("Szybkowar"),
    STEAMER("Parowar"),
    GRILL("Grill"),
    MICROWAVE("Kuchenka mikrofalowa"),
    NO_COOKING("Bez gotowania"),
}

enum class PreparationVerification(val label: String) {
    UNVERIFIED("Niezweryfikowane"),
    SOURCE_SUPPORTED("Oparte na źródle producenta"),
    NEEDS_HOME_TRIAL("Wymaga próby domowej"),
    DEVICE_TESTED("Sprawdzone na tym urządzeniu"),
}

enum class MediaUsageStatus(val label: String) {
    PLACEHOLDER("Grafika zastępcza"),
    OWNED("Własne zdjęcie"),
    PERMISSION_CONFIRMED("Zgoda potwierdzona"),
    UNVERIFIED("Prawa do sprawdzenia"),
}

enum class ProteinFilter(val label: String) {
    HIGH("Wysokobiałkowe"),
    SOURCE("Źródło białka"),
    GRAMS_25("Min. 25 g białka");

    fun matches(grams: Double?, kcal: Int?): Boolean {
        if (grams == null || grams <= 0 || !grams.isFinite()) return false
        if (kcal != null && grams * 4 > kcal) return false
        if (this == GRAMS_25) return grams >= 25
        if (kcal == null || kcal <= 0) return false
        // EU 1924/2006, Annex. Compare before rounding grams for display.
        return grams * 400 >= kcal.toDouble() * (if (this == HIGH) 20 else 12)
    }
}

enum class EnergyFilter(val label: String, private val range: IntRange) {
    LIGHT("Do 400 kcal", 1..400),
    MEDIUM("401–600 kcal", 401..600),
    LARGE("Ponad 600 kcal", 601..Int.MAX_VALUE);

    fun matches(kcal: Int?) = kcal != null && kcal in range
}

enum class DailyGoal(val kcal: Int) {
    KCAL_1800(1800), KCAL_2000(2000), KCAL_2200(2200), KCAL_2400(2400);

    val mealLimit get() = kcal / 3
    fun matches(perServing: Int?) = perServing != null && perServing in 1..mealLimit
}

data class RecipeSummary(
    val id: String,
    val category: RecipeCategory,
    val cuisines: Set<Cuisine>,
    val totalMinutes: Int,
    val devices: Set<PreparationDevice>,
    val kcalPerServing: Int? = null,
    val proteinPerServing: Double? = null,
) {
    init {
        require(id.isNotBlank()) { "Recipe id cannot be blank" }
        require(totalMinutes >= 0) { "Recipe duration cannot be negative" }
        require(devices.isNotEmpty()) { "A recipe must have at least one preparation method" }
    }
}

data class RecipeCatalogFilters(
    val category: RecipeCategory? = null,
    /** Match any selected cuisine; an empty set means no cuisine restriction. */
    val cuisines: Set<Cuisine> = emptySet(),
    val device: PreparationDevice? = null,
    val maximumMinutes: Int? = null,
    val protein: ProteinFilter? = null,
    val energy: EnergyFilter? = null,
    val dailyGoal: DailyGoal? = null,
) : java.io.Serializable {
    init {
        require(maximumMinutes == null || maximumMinutes >= 0) {
            "Maximum duration cannot be negative"
        }
    }
}

private val polishMarks = Regex("\\p{Mn}+")
private val space = Regex("\\s+")
private val applianceSpelling = Regex("air[ -]+fryer")
internal fun searchKey(text: String): String = java.text.Normalizer.normalize(
    text.lowercase().replace('ł', 'l'), java.text.Normalizer.Form.NFD
).replace(polishMarks, "").replace(applianceSpelling, "airfryer").trim().replace(space, " ")

internal class CatalogIndex(recipes: List<Recipe>) {
    val categories = RecipeCategory.entries.filter { option -> recipes.any { it.category == option } }
    val cuisines = Cuisine.entries.filter { option -> recipes.any { option in it.cuisines } }
    val devices = PreparationDevice.entries.filter { option ->
        recipes.any { recipe -> recipe.preparationVariants.any { it.device == option } }
    }
    private val byId = recipes.associateBy { it.id }
    private val summaries = recipes.map { recipe ->
        RecipeSummary(recipe.id, recipe.category, recipe.cuisines, recipe.preparationMinutes + recipe.cookingMinutes,
            recipe.preparationVariants.map { it.device }.toSet())
    }
    private val nutritionalSummaries by lazy {
        summaries.map { row ->
            val recipe = byId.getValue(row.id)
            row.copy(
                kcalPerServing = estimateCalories(recipe).kcalPerServing ?: recipe.sourceKcalPerServing.takeUnless { recipe.needsNutritionReview() },
                proteinPerServing = recipe.proteinPerServing(),
            )
        }
    }

    fun prepareNutrition() { nutritionalSummaries }

    private val words = recipes.associate { recipe ->
        recipe.id to searchKey(buildString {
            append(recipe.title).append(' ').append(recipe.category.label)
            append(' ').append(recipe.category.mealKeywords())
            recipe.cuisines.forEach { append(' ').append(it.label) }
            recipe.preparationVariants.forEach { append(' ').append(it.device.label) }
            recipe.ingredients.forEach { append(' ').append(it.name) }
            append(' ').append(recipe.description)
        })
    }

    fun find(filters: RecipeCatalogFilters, query: String): List<Recipe> {
        val tokens = searchKey(query).split(' ').filter(String::isNotEmpty)
        val rows = if (filters.protein == null && filters.energy == null && filters.dailyGoal == null) summaries else nutritionalSummaries
        val hits = filterRecipes(rows, filters).filter { row ->
            tokens.all { it in words.getValue(row.id) }
        }
        val ordered = if (filters.dailyGoal == null) hits else hits.sortedByDescending { it.kcalPerServing }
        return ordered.map { byId.getValue(it.id) }
    }
}

/** Filters compose with AND across dimensions and preserve catalog order. */
fun filterRecipes(
    recipes: List<RecipeSummary>,
    filters: RecipeCatalogFilters,
): List<RecipeSummary> = recipes.filter { recipe ->
    (filters.category == null || recipe.category == filters.category) &&
        (filters.cuisines.isEmpty() || recipe.cuisines.any(filters.cuisines::contains)) &&
        (filters.device == null || filters.device in recipe.devices) &&
        (filters.maximumMinutes == null || recipe.totalMinutes <= filters.maximumMinutes) &&
        filters.dailyGoal?.matches(recipe.kcalPerServing) != false &&
        filters.energy?.matches(recipe.kcalPerServing) != false &&
        filters.protein?.matches(recipe.proteinPerServing, recipe.kcalPerServing) != false
}

/** Full recipe content is independent of any one appliance variant. */
data class Recipe(
    val id: String,
    val title: String,
    val description: String,
    val category: RecipeCategory,
    val cuisines: Set<Cuisine>,
    val servings: Int,
    val preparationMinutes: Int,
    val cookingMinutes: Int,
    val ingredients: List<RecipeIngredient>,
    val preparationVariants: List<PreparationVariant>,
    val notes: String = "",
    val sources: List<RecipeSource> = emptyList(),
    val mediaSources: List<MediaSource> = emptyList(),
    val isUserCreated: Boolean = false,
    /** Source-provided estimate used when the local ingredient table cannot fully resolve this recipe. */
    val sourceKcalPerServing: Int? = null,
    val calorieBasis: String? = null,
) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(servings > 0)
        require(preparationMinutes >= 0 && cookingMinutes >= 0)
        require(ingredients.isNotEmpty())
        require(preparationVariants.isNotEmpty())
    }
}

/** Present bundled recipes the same way on existing installations and on first launch.
 * The original model and its source stay in storage. Gallery keys use the original IDs.
 */
internal fun Recipe.forCatalog(): Recipe {
    if (isUserCreated) return this
    if (id == "polish-pierogi-ruskie-01") return copy(cuisines = cuisines + Cuisine.UKRAINIAN)
    val airCount = preparationVariants.count { it.device == PreparationDevice.AIR_FRYER }
    if (airCount == 0) return this
    return copy(
        description = description.replace(" dla urządzenia EY8328E0", "").replace(" EY8328E0", ""),
        preparationVariants = preparationVariants.map { variant ->
            if (variant.device != PreparationDevice.AIR_FRYER) return@map variant
            val label = variant.device.label
            variant.copy(
                title = if (airCount > 1 && variant.temperatureCelsius != null)
                    "$label · ${variant.temperatureCelsius}°C" else label,
                deviceModel = null,
                steps = variant.steps.map { step ->
                    step.copy(instruction = step.instruction.replace("instrukcja Tefal", "instrukcja producenta")
                        .replace("tabeli Tefal", "tabeli producenta"))
                },
            )
        },
    )
}

internal fun Recipe.variantFor(device: PreparationDevice?) =
    preparationVariants.firstOrNull { it.device == device } ?: preparationVariants.first()

data class RecipeIngredient(
    val name: String,
    val quantity: BigDecimal? = null,
    val unit: IngredientUnit = IngredientUnit.CUSTOM,
    val preparation: String? = null,
    val optional: Boolean = false,
) {
    init {
        require(name.isNotBlank())
        require(quantity == null || quantity >= BigDecimal.ZERO)
    }
}

enum class IngredientUnit(val label: String) {
    GRAM("g"),
    KILOGRAM("kg"),
    MILLILITER("ml"),
    LITER("l"),
    TEASPOON("łyżeczka"),
    TABLESPOON("łyżka"),
    PIECE("szt."),
    CLOVE("ząbek"),
    BREAD_SLICE("kromka"),
    SLICE("plaster"),
    HEAD("główka"),
    SPRIG("gałązka"),
    STALK("łodyga"),
    BUNCH("pęczek"),
    LEAF("liść"),
    SHEET("arkusz"),
    POD("strąk"),
    PACK("opakowanie"),
    PINCH("szczypta"),
    TO_TASTE("do smaku"),
    CUSTOM(""),
}

/** Complete, separately authored instructions and settings for one method/device. */
data class PreparationVariant(
    val id: String,
    val device: PreparationDevice,
    val title: String,
    val totalMinutes: Int,
    val minimumMinutes: Int? = null,
    val maximumMinutes: Int? = null,
    val temperatureCelsius: Int? = null,
    val preheatMinutes: Int? = null,
    val deviceModel: String? = null,
    val verification: PreparationVerification = PreparationVerification.UNVERIFIED,
    val settings: List<DeviceSetting> = emptyList(),
    val steps: List<RecipeStep>,
    val source: RecipeSource? = null,
) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(totalMinutes >= 0)
        require((minimumMinutes == null) == (maximumMinutes == null))
        require(minimumMinutes == null || maximumMinutes == null || minimumMinutes <= maximumMinutes)
        require(temperatureCelsius == null || temperatureCelsius in 0..300)
        require(preheatMinutes == null || preheatMinutes >= 0)
        require(steps.isNotEmpty()) { "Each preparation variant needs its own steps" }
    }
}

data class DeviceSetting(
    val name: String,
    val value: String,
) {
    init { require(name.isNotBlank() && value.isNotBlank()) }
}

data class RecipeStep(
    val order: Int,
    val instruction: String,
    val durationMinutes: Int? = null,
    val temperatureCelsius: Int? = null,
    val tip: String? = null,
) {
    init {
        require(order > 0 && instruction.isNotBlank())
        require(durationMinutes == null || durationMinutes >= 0)
    }
}

/** Source is retained per fact/variant so unverified settings are not presented as proven. */
data class RecipeSource(
    val title: String,
    val url: String? = null,
    val publisher: String? = null,
    val accessDate: String? = null,
    val verificationNote: String? = null,
    val usageNote: String? = null,
) {
    init { require(title.isNotBlank()) }
}

data class MediaSource(
    val id: String,
    val title: String,
    val localPath: String? = null,
    val url: String? = null,
    val publisher: String? = null,
    val license: String? = null,
    val permissionStatus: MediaUsageStatus = MediaUsageStatus.UNVERIFIED,
    val usageNote: String? = null,
    val accessDate: String? = null,
) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(permissionStatus != MediaUsageStatus.PLACEHOLDER || localPath != null)
    }
}
