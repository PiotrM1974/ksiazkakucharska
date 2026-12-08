package pl.ksiazkakucharska.data

import org.json.JSONArray
import org.json.JSONObject
import pl.ksiazkakucharska.data.local.FavoriteEntity
import pl.ksiazkakucharska.data.local.PantryItemEntity
import pl.ksiazkakucharska.data.local.ShoppingItemEntity
import pl.ksiazkakucharska.data.local.ShoppingRecipeSelectionEntity
import pl.ksiazkakucharska.domain.catalog.*

data class DecodedCookbookBackup(val recipes: List<Recipe>, val userData: UserDataBackupSnapshot)

/** Versioned, self-contained JSON backup. JSON is validated before any data is written. */
object CookbookBackupCodec {
    fun encode(recipes: List<Recipe>, userData: UserDataBackupSnapshot): String = JSONObject().apply {
        put("format", "ksiazkakucharska-backup")
        put("version", 1)
        put("recipes", JSONArray().also { array -> recipes.forEach { array.put(it.toJson()) } })
        put("favorites", JSONArray().also { array -> userData.favorites.forEach { array.put(JSONObject().put("recipeId", it.recipeId).put("addedAt", it.addedAtEpochMillis)) } })
        put("pantry", JSONArray().also { array -> userData.pantry.forEach { row ->
            array.put(JSONObject().put("id", row.id).put("name", row.displayName).put("canonical", row.canonicalName)
                .putNullable("quantity", row.quantity).put("unit", row.unit).put("updatedAt", row.updatedAtEpochMillis))
        } })
        put("shopping", JSONArray().also { array -> userData.shopping.forEach { row ->
            array.put(JSONObject().put("id", row.id).put("name", row.displayName).put("canonical", row.canonicalName)
                .putNullable("quantity", row.quantity).put("unit", row.unit).put("checked", row.checked)
                .put("isManual", row.isManual).put("manuallyEdited", row.manuallyEdited).put("origin", row.origin).put("order", row.displayOrder))
        } })
        put("selectedRecipes", JSONArray().also { array -> userData.selectedRecipes.forEach { row ->
            array.put(JSONObject().put("recipeId", row.recipeId).put("servings", row.servings).put("order", row.displayOrder))
        } })
    }.toString(2)

    fun decode(text: String): DecodedCookbookBackup {
        val root = JSONObject(text)
        require(root.optString("format") == "ksiazkakucharska-backup") { "To nie jest kopia Książki Kucharskiej." }
        require(root.optInt("version") == 1) { "Wersja kopii nie jest obsługiwana." }
        val recipes = root.getJSONArray("recipes").objects().map { it.toRecipe() }
        require(recipes.map { it.id }.distinct().size == recipes.size) { "Kopia zawiera powtórzone identyfikatory przepisów." }
        val favorites = root.optJSONArray("favorites").orEmpty().objects().map {
            FavoriteEntity(it.getString("recipeId"), it.optLong("addedAt", System.currentTimeMillis()))
        }
        val pantry = root.optJSONArray("pantry").orEmpty().objects().map {
            PantryItemEntity(it.getString("id"), it.getString("name"), it.getString("canonical"), it.nullableString("quantity"), it.getString("unit"), it.optLong("updatedAt"))
        }
        val shopping = root.optJSONArray("shopping").orEmpty().objects().map {
            ShoppingItemEntity(it.getString("id"), it.getString("name"), it.getString("canonical"), it.nullableString("quantity"),
                it.getString("unit"), it.optBoolean("checked"), it.optBoolean("isManual"), it.optBoolean("manuallyEdited"), it.optString("origin"), it.optInt("order"))
        }
        val selected = root.optJSONArray("selectedRecipes").orEmpty().objects().map {
            ShoppingRecipeSelectionEntity(it.getString("recipeId"), it.getInt("servings"), it.optInt("order"))
        }
        require(pantry.all { it.displayName.isNotBlank() && it.id.isNotBlank() })
        require(shopping.all { it.displayName.isNotBlank() && it.id.isNotBlank() })
        require(selected.all { it.servings > 0 })
        val knownIds = recipes.map { it.id }.toSet()
        require(favorites.all { it.recipeId in knownIds } && selected.all { it.recipeId in knownIds }) {
            "Ulubione lub zakupy odwołują się do brakującego przepisu."
        }
        return DecodedCookbookBackup(recipes, UserDataBackupSnapshot(favorites, pantry, shopping, selected))
    }

    private fun Recipe.toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("description", description); put("category", category.name)
        put("cuisines", JSONArray(cuisines.map { it.name })); put("servings", servings)
        put("preparationMinutes", preparationMinutes); put("cookingMinutes", cookingMinutes); put("notes", notes); put("isUserCreated", isUserCreated)
        put("ingredients", JSONArray().also { array -> ingredients.forEach { item -> array.put(JSONObject()
            .put("name", item.name).putNullable("quantity", item.quantity?.toPlainString()).put("unit", item.unit.name)
            .putNullable("preparation", item.preparation).put("optional", item.optional)) } })
        put("variants", JSONArray().also { array -> preparationVariants.forEach { v -> array.put(JSONObject()
            .put("id", v.id).put("device", v.device.name).put("title", v.title).put("totalMinutes", v.totalMinutes)
            .putNullable("minimumMinutes", v.minimumMinutes).putNullable("maximumMinutes", v.maximumMinutes)
            .putNullable("temperatureCelsius", v.temperatureCelsius).putNullable("preheatMinutes", v.preheatMinutes)
            .putNullable("deviceModel", v.deviceModel).put("verification", v.verification.name)
            .put("settings", JSONArray().also { list -> v.settings.forEach { list.put(JSONObject().put("name", it.name).put("value", it.value)) } })
            .put("steps", JSONArray().also { list -> v.steps.forEach { list.put(JSONObject().put("order", it.order).put("instruction", it.instruction)
                .putNullable("durationMinutes", it.durationMinutes).putNullable("temperatureCelsius", it.temperatureCelsius).putNullable("tip", it.tip)) } })
            .putNullable("source", v.source?.toJson())) } })
        put("sources", JSONArray().also { array -> sources.forEach { array.put(it.toJson()) } })
        put("media", JSONArray().also { array -> mediaSources.forEach { m -> array.put(JSONObject().put("id", m.id).put("title", m.title)
            .putNullable("localPath", m.localPath).putNullable("url", m.url).putNullable("publisher", m.publisher).putNullable("license", m.license)
            .put("permissionStatus", m.permissionStatus.name).putNullable("usageNote", m.usageNote).putNullable("accessDate", m.accessDate)) } })
    }

    private fun RecipeSource.toJson() = JSONObject().put("title", title).putNullable("url", url).putNullable("publisher", publisher)
        .putNullable("accessDate", accessDate).putNullable("verificationNote", verificationNote).putNullable("usageNote", usageNote)

    private fun JSONObject.toRecipe() = Recipe(
        id = getString("id"), title = getString("title"), description = optString("description"),
        category = enumValueOf(getString("category")), cuisines = getJSONArray("cuisines").strings().map { enumValueOf<Cuisine>(it) }.toSet(),
        servings = getInt("servings"), preparationMinutes = getInt("preparationMinutes"), cookingMinutes = getInt("cookingMinutes"),
        notes = optString("notes"), isUserCreated = optBoolean("isUserCreated"),
        ingredients = getJSONArray("ingredients").objects().map { item -> RecipeIngredient(item.getString("name"), item.nullableString("quantity")?.toBigDecimal(),
            enumValueOf(item.getString("unit")), item.nullableString("preparation"), item.optBoolean("optional")) },
        preparationVariants = getJSONArray("variants").objects().map { v -> PreparationVariant(
            id = v.getString("id"), device = enumValueOf(v.getString("device")), title = v.getString("title"), totalMinutes = v.getInt("totalMinutes"),
            minimumMinutes = v.nullableInt("minimumMinutes"), maximumMinutes = v.nullableInt("maximumMinutes"),
            temperatureCelsius = v.nullableInt("temperatureCelsius"), preheatMinutes = v.nullableInt("preheatMinutes"),
            deviceModel = v.nullableString("deviceModel"), verification = enumValueOf(v.getString("verification")),
            settings = v.getJSONArray("settings").objects().map { DeviceSetting(it.getString("name"), it.getString("value")) },
            steps = v.getJSONArray("steps").objects().map { RecipeStep(it.getInt("order"), it.getString("instruction"), it.nullableInt("durationMinutes"), it.nullableInt("temperatureCelsius"), it.nullableString("tip")) },
            source = v.nullableObject("source")?.toSource(),
        ) },
        sources = getJSONArray("sources").objects().map { it.toSource() },
        mediaSources = getJSONArray("media").objects().map { m -> MediaSource(m.getString("id"), m.getString("title"), m.nullableString("localPath"), m.nullableString("url"),
            m.nullableString("publisher"), m.nullableString("license"), enumValueOf(m.getString("permissionStatus")), m.nullableString("usageNote"), m.nullableString("accessDate")) },
    )

    private fun JSONObject.toSource() = RecipeSource(getString("title"), nullableString("url"), nullableString("publisher"), nullableString("accessDate"), nullableString("verificationNote"), nullableString("usageNote"))
    private fun JSONObject.putNullable(name: String, value: Any?): JSONObject = put(name, value ?: JSONObject.NULL)
    private fun JSONObject.nullableString(name: String): String? = if (isNull(name)) null else optString(name).takeIf { it != "null" }
    private fun JSONObject.nullableInt(name: String): Int? = if (isNull(name)) null else optInt(name)
    private fun JSONObject.nullableObject(name: String): JSONObject? = if (isNull(name)) null else optJSONObject(name)
    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.strings() = (0 until length()).map { getString(it) }
    private fun JSONArray?.orEmpty() = this ?: JSONArray()
}
