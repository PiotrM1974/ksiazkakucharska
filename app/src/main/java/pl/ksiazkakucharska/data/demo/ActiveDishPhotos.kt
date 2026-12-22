package pl.ksiazkakucharska.data.demo

import android.content.Context
import org.json.JSONArray
import pl.ksiazkakucharska.domain.catalog.MediaSource
import pl.ksiazkakucharska.domain.catalog.MediaUsageStatus
import pl.ksiazkakucharska.domain.catalog.Recipe

/** Use the same bundled photo manifest for the older recipes outside staging. */
fun loadActiveDishPhotos(context: Context, recipes: List<Recipe>): List<Recipe> {
    val json = pl.ksiazkakucharska.update.CatalogFiles.open(context,"photo-assignments.json")
        .bufferedReader(Charsets.UTF_8).use { it.readText().trimStart('\uFEFF') }
    val assignments = JSONArray(json)
    val photos = mutableMapOf<String, MediaSource>()
    for (index in 0 until assignments.length()) {
        val entry = assignments.getJSONObject(index)
        val id = entry.optString("recipeId")
        val photo = entry.optJSONObject("photo") ?: continue
        val path = photo.optString("path")
        if (id.isBlank() || path.isBlank()) continue
        photos[id] = MediaSource(
            id = "$id-dish-photo",
            title = "Zdjęcie poglądowe dania",
            localPath = "recipes/${path.substringAfterLast('/')}",
            url = photo.optString("source").takeIf { it.isNotBlank() },
            publisher = photo.optString("author").takeIf { it.isNotBlank() },
            license = photo.optString("license").takeIf { it.isNotBlank() },
            permissionStatus = MediaUsageStatus.PERMISSION_CONFIRMED,
            usageNote = photo.optString("usage").takeIf { it.isNotBlank() },
        )
    }
    return recipes.map { recipe ->
        photos[recipe.id]?.let { recipe.copy(mediaSources = listOf(it)) } ?: recipe
    }
}
