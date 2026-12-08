package pl.ksiazkakucharska.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.ksiazkakucharska.data.local.CookbookDatabase
import pl.ksiazkakucharska.data.local.DeviceSettingEntity
import pl.ksiazkakucharska.data.local.MediaSourceEntity
import pl.ksiazkakucharska.data.local.PreparationStepEntity
import pl.ksiazkakucharska.data.local.PreparationVariantEntity
import pl.ksiazkakucharska.data.local.RecipeCuisineEntity
import pl.ksiazkakucharska.data.local.RecipeEntity
import pl.ksiazkakucharska.data.local.RecipeIngredientEntity
import pl.ksiazkakucharska.data.local.RecipeSourceEntity
import pl.ksiazkakucharska.domain.catalog.Cuisine
import pl.ksiazkakucharska.domain.catalog.DeviceSetting
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.MediaSource
import pl.ksiazkakucharska.domain.catalog.MediaUsageStatus
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.catalog.RecipeCategory
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.catalog.RecipeSource
import pl.ksiazkakucharska.domain.catalog.RecipeStep

class RecipeRepository(private val database: CookbookDatabase) {
    private val dao = database.recipeDao()

    fun observeRecipes(): Flow<List<Recipe>> = dao.observeRecipes().map { rows ->
        val recipes = mutableListOf<Recipe>()
        for (row in rows) readRecipe(row.id)?.let(recipes::add)
        recipes
    }

    suspend fun snapshotRecipes(): List<Recipe> = dao.getAllRecipeRows().mapNotNull { readRecipe(it.id) }

    suspend fun seedIfEmpty(recipes: List<Recipe>) {
        database.withTransaction {
            if (dao.getAllRecipeRows().isEmpty()) {
                recipes.forEach { writeRecipe(it) }
            }
        }
    }

    suspend fun save(recipe: Recipe) {
        database.withTransaction { writeRecipe(recipe) }
    }

    suspend fun delete(recipeId: String) = dao.deleteRecipe(recipeId)

    private suspend fun writeRecipe(recipe: Recipe) {
        val recipeRow = RecipeEntity(
            id = recipe.id,
            title = recipe.title,
            description = recipe.description,
            category = recipe.category.name,
            servings = recipe.servings,
            preparationMinutes = recipe.preparationMinutes,
            cookingMinutes = recipe.cookingMinutes,
            notes = recipe.notes,
            isUserCreated = recipe.isUserCreated,
        )
        val cuisines = recipe.cuisines.map { RecipeCuisineEntity(recipe.id, it.name) }
        val ingredients = recipe.ingredients.mapIndexed { index, item ->
            RecipeIngredientEntity(
                id = "${recipe.id}-ingredient-$index",
                recipeId = recipe.id,
                name = item.name,
                quantity = item.quantity?.toPlainString(),
                unit = item.unit.name,
                preparation = item.preparation,
                optional = item.optional,
            )
        }
        val variants = recipe.preparationVariants.map { variant ->
            PreparationVariantEntity(
                id = variant.id,
                recipeId = recipe.id,
                device = variant.device.name,
                title = variant.title,
                totalMinutes = variant.totalMinutes,
                minimumMinutes = variant.minimumMinutes,
                maximumMinutes = variant.maximumMinutes,
                temperatureCelsius = variant.temperatureCelsius,
                preheatMinutes = variant.preheatMinutes,
                deviceModel = variant.deviceModel,
                verificationStatus = variant.verification.name,
            )
        }
        val settings = recipe.preparationVariants.flatMap { variant ->
            variant.settings.map { DeviceSettingEntity(variant.id, it.name, it.value) }
        }
        val steps = recipe.preparationVariants.flatMap { variant ->
            variant.steps.map { step ->
                PreparationStepEntity(
                    variantId = variant.id,
                    stepOrder = step.order,
                    instruction = step.instruction,
                    durationMinutes = step.durationMinutes,
                    temperatureCelsius = step.temperatureCelsius,
                    tip = step.tip,
                )
            }
        }
        val sources = buildList {
            recipe.sources.forEachIndexed { index, source -> add(source.toEntity("${recipe.id}-source-$index", recipe.id, null)) }
            recipe.preparationVariants.forEach { variant ->
                variant.source?.let { add(it.toEntity("${recipe.id}-${variant.id}-source", recipe.id, variant.id)) }
            }
        }
        val media = recipe.mediaSources.map { source ->
            MediaSourceEntity(
                id = source.id,
                recipeId = recipe.id,
                title = source.title,
                localPath = source.localPath,
                url = source.url,
                publisher = source.publisher,
                license = source.license,
                permissionStatus = source.permissionStatus.name,
                usageNote = source.usageNote,
                accessDate = source.accessDate,
            )
        }
        dao.replaceRecipe(recipeRow, cuisines, ingredients, variants, settings, steps, sources, media)
    }

    private suspend fun readRecipe(id: String): Recipe? {
        val row = dao.getRecipe(id) ?: return null
        val variants = dao.getPreparationVariants(id).mapNotNull { variant ->
            val device = enumOrNull<PreparationDevice>(variant.device) ?: return@mapNotNull null
            val settingRows = dao.getDeviceSettings(variant.id)
            val stepRows = dao.getSteps(variant.id)
            val stepList = stepRows.map { step ->
                RecipeStep(step.stepOrder, step.instruction, step.durationMinutes, step.temperatureCelsius, step.tip)
            }
            val source = dao.getSources(id).firstOrNull { it.variantId == variant.id }?.toDomain()
            PreparationVariant(
                id = variant.id,
                device = device,
                title = variant.title,
                totalMinutes = variant.totalMinutes,
                minimumMinutes = variant.minimumMinutes,
                maximumMinutes = variant.maximumMinutes,
                temperatureCelsius = variant.temperatureCelsius,
                preheatMinutes = variant.preheatMinutes,
                deviceModel = variant.deviceModel,
                verification = enumOrNull<PreparationVerification>(variant.verificationStatus)
                    ?: PreparationVerification.UNVERIFIED,
                settings = settingRows.map { DeviceSetting(it.name, it.value) },
                steps = stepList,
                source = source,
            )
        }
        val category = enumOrNull<RecipeCategory>(row.category) ?: return null
        return Recipe(
            id = row.id,
            title = row.title,
            description = row.description,
            category = category,
            cuisines = dao.getCuisines(id).mapNotNull { enumOrNull<Cuisine>(it.cuisine) }.toSet(),
            servings = row.servings,
            preparationMinutes = row.preparationMinutes,
            cookingMinutes = row.cookingMinutes,
            ingredients = dao.getIngredients(id).mapNotNull { ingredient ->
                val unit = enumOrNull<IngredientUnit>(ingredient.unit) ?: return@mapNotNull null
                RecipeIngredient(
                    name = ingredient.name,
                    quantity = ingredient.quantity?.toBigDecimalOrNull(),
                    unit = unit,
                    preparation = ingredient.preparation,
                    optional = ingredient.optional,
                )
            },
            preparationVariants = variants,
            notes = row.notes,
            isUserCreated = row.isUserCreated,
            sources = dao.getSources(id).filter { it.variantId == null }.map { it.toDomain() },
            mediaSources = dao.getMediaSources(id).mapNotNull { media ->
                val permission = enumOrNull<MediaUsageStatus>(media.permissionStatus) ?: return@mapNotNull null
                MediaSource(
                    id = media.id,
                    title = media.title,
                    localPath = media.localPath,
                    url = media.url,
                    publisher = media.publisher,
                    license = media.license,
                    permissionStatus = permission,
                    usageNote = media.usageNote,
                    accessDate = media.accessDate,
                )
            },
        ).takeIf { it.ingredients.isNotEmpty() && it.preparationVariants.isNotEmpty() }
    }

    private fun RecipeSource.toEntity(id: String, recipeId: String, variantId: String?) = RecipeSourceEntity(
        id = id,
        recipeId = recipeId,
        variantId = variantId,
        title = title,
        url = url,
        publisher = publisher,
        accessDate = accessDate,
        verificationNote = verificationNote,
        usageNote = usageNote,
    )

    private fun RecipeSourceEntity.toDomain() = RecipeSource(
        title = title,
        url = url,
        publisher = publisher,
        accessDate = accessDate,
        verificationNote = verificationNote,
        usageNote = usageNote,
    )

    private inline fun <reified T : Enum<T>> enumOrNull(value: String): T? =
        runCatching { enumValueOf<T>(value) }.getOrNull()
}
