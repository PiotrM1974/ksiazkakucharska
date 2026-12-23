package pl.ksiazkakucharska.data.demo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import pl.ksiazkakucharska.domain.catalog.*
import java.math.BigDecimal

/** Reads the source-controlled recipe batches without requiring a network connection. */
fun loadStagedRecipes(context: Context): List<Recipe> {
    val json = pl.ksiazkakucharska.update.CatalogFiles.open(context,"staged-recipes.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    return parseStagedRecipes(json)
}

internal fun parseStagedRecipes(json: String): List<Recipe> {
    val root = JSONObject(json)
    require(root.optString("format") == "ksiazkakucharska-staged-catalog")
    val records = root.getJSONArray("recipes").objects()
    val recipes = records.map(JSONObject::toRecipe)
    require(recipes.map { it.id }.distinct().size == recipes.size) { "Katalog staging zawiera powtórzone ID." }
    return recipes
}

private fun JSONObject.toRecipe(): Recipe {
    val id = getString("id")
    val ingredients = getJSONArray("ingredients").objects().map { item ->
        val rawUnit = item.stringOrNull("unit").orEmpty()
        val unit = parseIngredientUnit(rawUnit)
        val quantity = item.numberOrNull("quantity")
        val preparation = ingredientPreparation(item.stringOrNull("preparation"), rawUnit, unit)
        RecipeIngredient(
            name = item.optString("name").ifBlank { "Składnik" },
            quantity = quantity,
            unit = unit,
            preparation = preparation,
            optional = item.optBoolean("optional"),
        )
    }
    val variants = (optJSONArray("variants") ?: optJSONArray("deviceVariants") ?: JSONArray()).objects().mapIndexed { variantIndex, variant ->
        val time = variant.optJSONObject("timeMinutes")
        val minTime = time?.numberOrNull("min")?.toInt()
        val maxTime = time?.numberOrNull("max")?.toInt()
        val singleTime = variant.numberOrNull("timeMinutes")?.toInt()
        val minutes = when {
            minTime != null && maxTime != null -> (minTime + maxTime) / 2
            singleTime != null -> singleTime
            else -> {
                val times = getJSONObject("sourceTimesMinutes")
                val low = times.optInt("cookingMin", times.optInt("cooking", 0))
                val high = times.optInt("cookingMax", low)
                (low + high) / 2
            }
        }.coerceAtLeast(0)
        val deviceName = variant.optString("device").lowercase()
        val device = when {
            deviceName.contains("airfryer") || deviceName.contains("air fryer") || deviceName.contains("air-fryer") || deviceName.contains("frytkown") ||
                deviceName.contains("tefal easy fry") -> PreparationDevice.AIR_FRYER
            deviceName.contains("piekarnik") || deviceName.contains("oven") -> PreparationDevice.OVEN
            deviceName.contains("pateln") || deviceName.contains("wok") || deviceName.contains("pan") -> PreparationDevice.PAN
            deviceName.contains("grill") -> PreparationDevice.GRILL
            deviceName.contains("mikrofal") || deviceName.contains("microwave") -> PreparationDevice.MICROWAVE
            deviceName.contains("multicooker") || deviceName.contains("instant pot") -> PreparationDevice.MULTICOOKER
            deviceName.contains("pressure cooker") || deviceName.contains("szybkowar") -> PreparationDevice.PRESSURE_COOKER
            deviceName.contains("steamer") || deviceName.contains("parowar") -> PreparationDevice.STEAMER
            deviceName.contains("bez gotowania") || deviceName.contains("no-cook") -> PreparationDevice.NO_COOKING
            else -> PreparationDevice.POT
        }
        val verificationText = variant.optString("verification").ifBlank { variant.optString("status") }
        val verification = when {
            verificationText.contains("prób", ignoreCase = true) || verificationText.contains("wymaga test", ignoreCase = true) -> PreparationVerification.NEEDS_HOME_TRIAL
            verificationText.contains("źród", ignoreCase = true) || verificationText.contains("tabeli", ignoreCase = true) || verificationText.contains("producent", ignoreCase = true) -> PreparationVerification.SOURCE_SUPPORTED
            else -> PreparationVerification.UNVERIFIED
        }
        val settings = buildList {
            variant.stringOrNull("program")?.let { add(DeviceSetting("Program", it)) }
            variant.stringOrNull("heatingSchedule")?.let { add(DeviceSetting("Etapy pieczenia", it)) }
            variant.stringOrNull("extraBatchTime")?.let { add(DeviceSetting("Kolejna partia", it)) }
            variant.optJSONObject("batchMassGrams")?.let { mass ->
                val low = mass.numberOrNull("min")?.stripTrailingZeros()?.toPlainString()
                val high = mass.numberOrNull("max")?.stripTrailingZeros()?.toPlainString()
                val label = listOfNotNull(low, high).distinct().joinToString("–")
                if (label.isNotBlank()) add(DeviceSetting("Masa partii", "$label g"))
            }
        }
        val timers = variant.optJSONObject("stepTimersMinutes")
        val steps = variant.getJSONArray("steps").strings().mapIndexed { index, text ->
            val duration = timers?.optInt((index + 1).toString())?.takeIf { it > 0 }
            RecipeStep(index + 1, text, durationMinutes = duration)
        }
        val source = RecipeSource(
            title = "Weryfikacja wariantu ${variant.optString("device").ifBlank { "przygotowania"}}",
            publisher = "Książka Kucharska — katalog źródłowy",
            verificationNote = verificationText.takeIf { it.isNotBlank() },
            usageNote = variant.optString("program").takeIf { it.isNotBlank() }?.let { "Program: $it" },
        )
        PreparationVariant(
            id = "$id-${variantIndex + 1}-${variant.optString("id", "method")}",
            device = device,
            title = variant.optString("program").takeIf { it.isNotBlank() } ?: variant.optString("device").ifBlank { device.label },
            totalMinutes = minutes,
            minimumMinutes = minTime,
            maximumMinutes = maxTime,
            temperatureCelsius = variant.numberOrNull("temperatureCelsius")?.toInt(),
            deviceModel = variant.stringOrNull("deviceModel"),
            verification = verification,
            settings = settings,
            steps = steps,
            source = source,
        )
    }
    val recipeSources = optJSONArray("sources").orEmpty().objects().map { source ->
        RecipeSource(
            title = source.optString("title").ifBlank { "Źródło przepisu" },
            url = source.stringOrNull("url"),
            publisher = source.stringOrNull("publisher"),
            accessDate = source.stringOrNull("accessDate"),
            verificationNote = source.optJSONArray("usedFor")?.strings()?.joinToString("; "),
        )
    }
    val photo = optJSONObject("media")?.optJSONObject("dishPhoto")
    val photoPath = photo?.stringOrNull("path")?.substringAfterLast('/')?.let { "recipes/$it" }
    val recipeTitle = optString("title").ifBlank { id }
    val media = if (photoPath != null) listOf(
        MediaSource(
            id = "$id-dish-photo",
            title = recipeTitle,
            localPath = photoPath,
            url = photo?.stringOrNull("source"),
            publisher = photo?.stringOrNull("author"),
            license = photo?.stringOrNull("license"),
            permissionStatus = if (photo?.stringOrNull("permissionStatus") == "UNVERIFIED")
                MediaUsageStatus.UNVERIFIED else MediaUsageStatus.PERMISSION_CONFIRMED,
            usageNote = photo?.stringOrNull("usage"),
        ),
    ) else emptyList()
    val nutrition = optJSONObject("nutrition")
    val category = stagedCategory(optString("category"))
    val cuisine = when (optString("cuisine").lowercase()) {
        "polska" -> Cuisine.POLISH
        "ukraińska" -> Cuisine.UKRAINIAN
        "włoska" -> Cuisine.ITALIAN
        "francuska" -> Cuisine.FRENCH
        "meksykańska" -> Cuisine.MEXICAN
        "indyjska" -> Cuisine.INDIAN
        "chińska" -> Cuisine.CHINESE
        "japońska" -> Cuisine.JAPANESE
        "tajska" -> Cuisine.THAI
        "śródziemnomorska" -> Cuisine.MEDITERRANEAN
        "amerykańska" -> Cuisine.AMERICAN
        else -> Cuisine.OTHER
    }
    val times = getJSONObject("sourceTimesMinutes")
    val preparationMinutes = times.optInt("preparation", 0).coerceAtLeast(0)
    val cookingMin = times.optInt("cookingMin", times.optInt("cooking", 0)).coerceAtLeast(0)
    val cookingMax = times.optInt("cookingMax", cookingMin).coerceAtLeast(cookingMin)
    val sourceKcal = (nutrition?.numberOrNull("kcalPerServingSource")
        ?: nutrition?.numberOrNull("kcalPerServingEstimate"))?.toInt()
    val yield = optJSONObject("yield")?.let { "Wydajność: ${it.optString("quantity")} ${it.optString("unit")}." }
    val coverageGaps = optJSONArray("coverageGaps")?.strings().orEmpty()
    val notes = listOfNotNull(yield, nutrition?.stringOrNull("basis"), nutrition?.stringOrNull("status")) + coverageGaps
    return Recipe(
        id = id,
        title = recipeTitle,
        description = "Przepis źródłowy · ${recipeSources.firstOrNull()?.publisher ?: "zachowano źródła w szczegółach"}",
        category = category,
        cuisines = setOf(cuisine),
        servings = optInt("servings", 1).coerceAtLeast(1),
        preparationMinutes = preparationMinutes,
        cookingMinutes = if (cookingMax > 0) (cookingMin + cookingMax) / 2 else variants.firstOrNull()?.totalMinutes ?: 0,
        ingredients = ingredients,
        preparationVariants = variants,
        notes = notes.filter { it.isNotBlank() }.distinct().joinToString("\n"),
        sources = recipeSources,
        mediaSources = media,
        sourceKcalPerServing = sourceKcal,
        calorieBasis = nutrition?.stringOrNull("basis") ?: nutrition?.stringOrNull("status"),
    )
}

private fun JSONObject.numberOrNull(name: String): BigDecimal? =
    if (isNull(name)) null else runCatching { BigDecimal(get(name).toString()) }.getOrNull()

private fun JSONObject.stringOrNull(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() && it != "null" }

private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
private fun JSONArray.strings() = (0 until length()).map { getString(it) }
private fun JSONArray?.orEmpty() = this ?: JSONArray()
