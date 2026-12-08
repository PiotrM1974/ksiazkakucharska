package pl.ksiazkakucharska.domain.catalog

import java.math.BigDecimal

/** Broad browse dimensions. A recipe may belong to more than one cuisine. */
enum class RecipeCategory(val label: String) {
    BREAKFAST("Śniadania"),
    SOUP("Zupy"),
    MAIN("Dania główne"),
    SIDE("Dodatki"),
    SALAD("Sałatki"),
    DESSERT("Desery"),
    BAKING("Wypieki"),
    SNACK("Przekąski"),
    PRESERVES("Przetwory"),
}

enum class Cuisine(val label: String) {
    POLISH("Polska"),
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
    AIR_FRYER("Frytkownica beztłuszczowa"),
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

data class RecipeSummary(
    val id: String,
    val category: RecipeCategory,
    val cuisines: Set<Cuisine>,
    val totalMinutes: Int,
    val devices: Set<PreparationDevice>,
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
) {
    init {
        require(maximumMinutes == null || maximumMinutes >= 0) {
            "Maximum duration cannot be negative"
        }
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
        (filters.maximumMinutes == null || recipe.totalMinutes <= filters.maximumMinutes)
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
) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(servings > 0)
        require(preparationMinutes >= 0 && cookingMinutes >= 0)
        require(ingredients.isNotEmpty())
        require(preparationVariants.isNotEmpty())
    }
}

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
