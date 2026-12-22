package pl.ksiazkakucharska.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT COUNT(*) FROM recipes")
    fun observeChanges(): Flow<Int>

    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipe(recipeId: String): RecipeEntity?

    @Query("SELECT digest FROM catalog_revision WHERE id = 1")
    suspend fun revision(): String?

    @Upsert
    suspend fun setRevision(revision: CatalogRevisionEntity)

    @Query("SELECT * FROM recipes WHERE :selectedOnly = 0 OR id IN (SELECT recipeId FROM shopping_recipe_selections) ORDER BY title COLLATE NOCASE")
    suspend fun getRecipes(selectedOnly: Boolean): List<RecipeEntity>

    @Query("SELECT * FROM recipe_cuisines WHERE :selectedOnly = 0 OR recipeId IN (SELECT recipeId FROM shopping_recipe_selections) ORDER BY cuisine")
    suspend fun getCuisines(selectedOnly: Boolean): List<RecipeCuisineEntity>

    @Query("SELECT * FROM recipe_ingredients WHERE :selectedOnly = 0 OR recipeId IN (SELECT recipeId FROM shopping_recipe_selections) ORDER BY rowid")
    suspend fun getIngredients(selectedOnly: Boolean): List<RecipeIngredientEntity>

    @Query("SELECT * FROM preparation_variants WHERE :selectedOnly = 0 OR recipeId IN (SELECT recipeId FROM shopping_recipe_selections) ORDER BY device, title")
    suspend fun getVariants(selectedOnly: Boolean): List<PreparationVariantEntity>

    @Query("SELECT * FROM device_settings WHERE :selectedOnly = 0 OR variantId IN (SELECT id FROM preparation_variants WHERE recipeId IN (SELECT recipeId FROM shopping_recipe_selections)) ORDER BY name")
    suspend fun getSettings(selectedOnly: Boolean): List<DeviceSettingEntity>

    @Query("SELECT * FROM preparation_steps WHERE :selectedOnly = 0 OR variantId IN (SELECT id FROM preparation_variants WHERE recipeId IN (SELECT recipeId FROM shopping_recipe_selections)) ORDER BY stepOrder")
    suspend fun getSteps(selectedOnly: Boolean): List<PreparationStepEntity>

    @Query("SELECT * FROM recipe_sources WHERE :selectedOnly = 0 OR recipeId IN (SELECT recipeId FROM shopping_recipe_selections) ORDER BY title")
    suspend fun getSources(selectedOnly: Boolean): List<RecipeSourceEntity>

    @Query("SELECT * FROM media_sources WHERE :selectedOnly = 0 OR recipeId IN (SELECT recipeId FROM shopping_recipe_selections) ORDER BY title")
    suspend fun getMediaSources(selectedOnly: Boolean): List<MediaSourceEntity>

    @Upsert
    suspend fun putRecipes(items: List<RecipeEntity>)

    @Insert
    suspend fun putCuisines(items: List<RecipeCuisineEntity>)

    @Query("DELETE FROM recipe_cuisines WHERE recipeId IN (:ids)")
    suspend fun clearCuisines(ids: List<String>)

    @Insert
    suspend fun putIngredients(items: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId IN (:ids)")
    suspend fun clearIngredients(ids: List<String>)

    @Insert
    suspend fun putVariants(items: List<PreparationVariantEntity>)

    @Query("DELETE FROM preparation_variants WHERE recipeId IN (:ids)")
    suspend fun clearVariants(ids: List<String>)

    @Insert
    suspend fun putSettings(items: List<DeviceSettingEntity>)

    @Insert
    suspend fun putSteps(items: List<PreparationStepEntity>)

    @Insert
    suspend fun putSources(items: List<RecipeSourceEntity>)

    @Query("DELETE FROM recipe_sources WHERE recipeId IN (:ids)")
    suspend fun clearSources(ids: List<String>)

    @Insert
    suspend fun putMediaSources(items: List<MediaSourceEntity>)

    @Query("DELETE FROM media_sources WHERE recipeId IN (:ids)")
    suspend fun clearMediaSources(ids: List<String>)

    @Query("DELETE FROM recipes WHERE id = :recipeId AND isUserCreated = 1")
    suspend fun deleteRecipe(recipeId: String)
}
