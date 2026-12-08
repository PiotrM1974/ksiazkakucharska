package pl.ksiazkakucharska.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE")
    fun observeRecipes(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipe(recipeId: String): RecipeEntity?

    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE")
    suspend fun getAllRecipeRows(): List<RecipeEntity>

    @Query("SELECT * FROM recipe_cuisines WHERE recipeId = :recipeId ORDER BY cuisine")
    suspend fun getCuisines(recipeId: String): List<RecipeCuisineEntity>

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId ORDER BY rowid")
    suspend fun getIngredients(recipeId: String): List<RecipeIngredientEntity>

    @Query("SELECT * FROM preparation_variants WHERE recipeId = :recipeId ORDER BY device, title")
    suspend fun getPreparationVariants(recipeId: String): List<PreparationVariantEntity>

    @Query("SELECT * FROM preparation_steps WHERE variantId = :variantId ORDER BY stepOrder")
    suspend fun getSteps(variantId: String): List<PreparationStepEntity>

    @Query("SELECT * FROM device_settings WHERE variantId = :variantId ORDER BY name")
    suspend fun getDeviceSettings(variantId: String): List<DeviceSettingEntity>

    @Query("SELECT * FROM recipe_sources WHERE recipeId = :recipeId ORDER BY title")
    suspend fun getSources(recipeId: String): List<RecipeSourceEntity>

    @Query("SELECT * FROM media_sources WHERE recipeId = :recipeId ORDER BY title")
    suspend fun getMediaSources(recipeId: String): List<MediaSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putRecipes(items: List<RecipeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCuisines(items: List<RecipeCuisineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putIngredients(items: List<RecipeIngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putVariants(items: List<PreparationVariantEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSettings(items: List<DeviceSettingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSteps(items: List<PreparationStepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSources(items: List<RecipeSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMediaSources(items: List<MediaSourceEntity>)

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipe(recipeId: String)

    @Transaction
    suspend fun replaceRecipe(
        recipe: RecipeEntity,
        cuisines: List<RecipeCuisineEntity>,
        ingredients: List<RecipeIngredientEntity>,
        variants: List<PreparationVariantEntity>,
        settings: List<DeviceSettingEntity>,
        steps: List<PreparationStepEntity>,
        sources: List<RecipeSourceEntity>,
        mediaSources: List<MediaSourceEntity> = emptyList(),
    ) {
        putRecipes(listOf(recipe))
        putCuisines(cuisines)
        putIngredients(ingredients)
        putVariants(variants)
        putSettings(settings)
        putSteps(steps)
        putSources(sources)
        putMediaSources(mediaSources)
    }
}
