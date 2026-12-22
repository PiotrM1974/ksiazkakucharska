package pl.ksiazkakucharska.data

import androidx.room.withTransaction
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import pl.ksiazkakucharska.data.local.CatalogRevisionEntity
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

class RecipeRepository(internal val database: CookbookDatabase) {
    private val dao = database.recipeDao()
    private val recipesFlow = dao.observeChanges().map { snapshotRecipes() }.flowOn(Dispatchers.IO)

    fun observeRecipes(): Flow<List<Recipe>> = recipesFlow

    suspend fun snapshotRecipes(): List<Recipe> = database.withTransaction { readCatalog(false) }

    // APK updates replace the bundled assets. On a normal launch avoid loading any JSON at all.
    suspend fun seedBuiltIns(revision: String, load: () -> List<Recipe>) = withContext(Dispatchers.IO) {
        require(revision.isNotBlank())
        val marker = CatalogRevisionEntity(digest = "apk:$revision")
        if (dao.revision() != marker.digest) synchronizeBuiltIns(load().filterNot { it.isUserCreated }, marker)
    }

    suspend fun seedBuiltIns(recipes: List<Recipe>) = withContext(Dispatchers.Default) {
        val bundled = recipes.filterNot { it.isUserCreated }
        if (bundled.isEmpty()) return@withContext
        val digest = MessageDigest.getInstance("SHA-256")
        bundled.forEach { digest.update(it.toString().toByteArray()) }
        val revision = CatalogRevisionEntity(digest = digest.digest().joinToString("") { "%02x".format(it) })
        synchronizeBuiltIns(bundled, revision)
    }

    private suspend fun synchronizeBuiltIns(bundled: List<Recipe>, revision: CatalogRevisionEntity) {
        require(bundled.isNotEmpty())
        database.withTransaction {
            if (dao.revision() == revision.digest) return@withTransaction
            // Catalog changes must never recalculate an existing shopping list or overwrite a
            // personal recipe. Compare inside the same transaction so a mismatch rolls back.
            val userData = UserDataRepository(database)
            val before = userData.backupSnapshot()
            val personal = dao.getRecipes(false).filter { it.isUserCreated }.associateBy { it.id }
            val ownRecipes = if (personal.isEmpty()) emptyMap() else
                readCatalog(false).filter { it.isUserCreated }.associateBy { it.id }
            writeRecipes(bundled.filterNot { it.id in personal })
            dao.setRevision(revision)
            check(before == userData.backupSnapshot())
            check(personal == dao.getRecipes(false).filter { it.isUserCreated }.associateBy { it.id })
            if (personal.isNotEmpty()) {
                check(ownRecipes == readCatalog(false).filter { it.isUserCreated }.associateBy { it.id })
            }
        }
    }

    suspend fun save(recipe: Recipe) = database.withTransaction {
        require(recipe.isUserCreated && dao.getRecipe(recipe.id)?.isUserCreated != false)
        writeRecipes(listOf(recipe))
        CookbookCoordinator(this@RecipeRepository).refreshShopping()
    }

    suspend fun delete(recipeId: String) = database.withTransaction {
        dao.deleteRecipe(recipeId)
        CookbookCoordinator(this@RecipeRepository).refreshShopping()
    }

    // Always called inside a transaction. Keep the parent row to preserve favorites and shopping plans.
    internal suspend fun writeRecipes(recipes: List<Recipe>) {
        if (recipes.isEmpty()) return
        val rows = recipes.map(::toRows)
        recipes.map { it.id }.chunked(500).forEach { ids ->
            dao.clearCuisines(ids)
            dao.clearIngredients(ids)
            dao.clearSources(ids)
            dao.clearVariants(ids)
            dao.clearMediaSources(ids)
        }
        dao.putRecipes(rows.map { it.recipe })
        dao.putCuisines(rows.flatMap { it.cuisines })
        dao.putIngredients(rows.flatMap { it.ingredients })
        dao.putVariants(rows.flatMap { it.variants })
        dao.putSettings(rows.flatMap { it.settings })
        dao.putSteps(rows.flatMap { it.steps })
        dao.putSources(rows.flatMap { it.sources })
        dao.putMediaSources(rows.flatMap { it.media })
    }

    private data class Rows(
        val recipe: RecipeEntity,
        val cuisines: List<RecipeCuisineEntity>,
        val ingredients: List<RecipeIngredientEntity>,
        val variants: List<PreparationVariantEntity>,
        val settings: List<DeviceSettingEntity>,
        val steps: List<PreparationStepEntity>,
        val sources: List<RecipeSourceEntity>,
        val media: List<MediaSourceEntity>,
    )

    private fun toRows(recipe: Recipe): Rows {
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
            sourceKcalPerServing = recipe.sourceKcalPerServing,
            calorieBasis = recipe.calorieBasis,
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
        val media = recipe.mediaSources.map { it.toMediaEntity(recipe.id) }
        return Rows(recipeRow, cuisines, ingredients, variants, settings, steps, sources, media)
    }

    private fun MediaSource.toMediaEntity(recipeId: String) = MediaSourceEntity(
        id = id,
        recipeId = recipeId,
        title = title,
        localPath = localPath,
        url = url,
        publisher = publisher,
        license = license,
        permissionStatus = permissionStatus.name,
        usageNote = usageNote,
        accessDate = accessDate,
    )

    internal suspend fun readCatalog(selectedOnly: Boolean): List<Recipe> {
        val recipes = dao.getRecipes(selectedOnly)
        if (recipes.isEmpty()) return emptyList()
        val cuisines = dao.getCuisines(selectedOnly).groupBy { it.recipeId }
        val ingredients = dao.getIngredients(selectedOnly).groupBy { it.recipeId }
        val variantsByRecipe = dao.getVariants(selectedOnly).groupBy { it.recipeId }
        val settings = dao.getSettings(selectedOnly).groupBy { it.variantId }
        val steps = dao.getSteps(selectedOnly).groupBy { it.variantId }
        val sources = dao.getSources(selectedOnly).groupBy { it.recipeId }
        val mediaSources = dao.getMediaSources(selectedOnly).groupBy { it.recipeId }
        return recipes.mapNotNull recipe@ { row ->
            val id = row.id
            val variants = variantsByRecipe[id].orEmpty().mapNotNull { variant ->
                val device = enumOrNull<PreparationDevice>(variant.device) ?: return@mapNotNull null
                val settingRows = settings[variant.id].orEmpty()
                val stepRows = steps[variant.id].orEmpty()
                val stepList = stepRows.map { step ->
                    RecipeStep(step.stepOrder, step.instruction, step.durationMinutes, step.temperatureCelsius, step.tip)
                }
                val source = sources[id].orEmpty().firstOrNull { it.variantId == variant.id }?.toDomain()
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
            val category = enumOrNull<RecipeCategory>(row.category) ?: return@recipe null
            Recipe(
                id = row.id,
                title = row.title,
                description = row.description,
                category = category,
                cuisines = cuisines[id].orEmpty().mapNotNull { enumOrNull<Cuisine>(it.cuisine) }.toSet(),
                servings = row.servings,
                preparationMinutes = row.preparationMinutes,
                cookingMinutes = row.cookingMinutes,
                ingredients = ingredients[id].orEmpty().mapNotNull { ingredient ->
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
                sources = sources[id].orEmpty().filter { it.variantId == null }.map { it.toDomain() },
                mediaSources = mediaSources[id].orEmpty().mapNotNull { media ->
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
                sourceKcalPerServing = row.sourceKcalPerServing,
                calorieBasis = row.calorieBasis,
            ).takeIf { it.ingredients.isNotEmpty() && it.preparationVariants.isNotEmpty() }
        }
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
