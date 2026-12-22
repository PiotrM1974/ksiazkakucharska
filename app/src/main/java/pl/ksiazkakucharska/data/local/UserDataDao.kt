package pl.ksiazkakucharska.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDataDao {
    @Query("SELECT * FROM favorites")
    suspend fun getFavorites(): List<FavoriteEntity>
    @Query("SELECT recipeId FROM favorites ORDER BY addedAtEpochMillis DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putFavorite(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE recipeId = :recipeId")
    suspend fun removeFavorite(recipeId: String)

    @Query("SELECT * FROM pantry_items ORDER BY displayName COLLATE NOCASE")
    fun observePantry(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items")
    suspend fun getPantryItems(): List<PantryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPantryItem(item: PantryItemEntity)

    @Query("DELETE FROM pantry_items WHERE id = :id")
    suspend fun removePantryItem(id: String)

    @Query("SELECT * FROM shopping_items ORDER BY displayOrder, displayName COLLATE NOCASE")
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items ORDER BY displayOrder")
    suspend fun getShoppingItems(): List<ShoppingItemEntity>

    @Query("DELETE FROM shopping_items")
    suspend fun clearShoppingItems()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putShoppingItems(items: List<ShoppingItemEntity>)

    @Transaction
    suspend fun replaceShoppingItems(items: List<ShoppingItemEntity>) {
        clearShoppingItems()
        putShoppingItems(items)
    }

    @Query("SELECT * FROM shopping_recipe_selections ORDER BY displayOrder")
    fun observeShoppingRecipeSelections(): Flow<List<ShoppingRecipeSelectionEntity>>

    @Query("SELECT * FROM shopping_recipe_selections ORDER BY displayOrder")
    suspend fun getShoppingRecipeSelections(): List<ShoppingRecipeSelectionEntity>

    @Query("DELETE FROM shopping_recipe_selections")
    suspend fun clearShoppingRecipeSelections()

    @Transaction
    suspend fun clearShoppingList() {
        clearShoppingItems()
        clearShoppingRecipeSelections()
    }

    @Upsert
    suspend fun putShoppingRecipeSelections(items: List<ShoppingRecipeSelectionEntity>)

    @Query("SELECT * FROM shopping_omissions")
    suspend fun getOmissions(): List<ShoppingOmissionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun putOmissions(items: List<ShoppingOmissionEntity>)

    @Query("DELETE FROM shopping_omissions WHERE recipeId = :recipeId")
    suspend fun restoreOmissions(recipeId: String)

    @Query("SELECT * FROM shopping_adjustments")
    suspend fun getAdjustments(): List<ShoppingAdjustmentEntity>

    @Upsert
    suspend fun putAdjustments(items: List<ShoppingAdjustmentEntity>)

    @Query("DELETE FROM shopping_adjustments WHERE needId = :id")
    suspend fun removeAdjustment(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putFavorites(items: List<FavoriteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPantryItems(items: List<PantryItemEntity>)
}
