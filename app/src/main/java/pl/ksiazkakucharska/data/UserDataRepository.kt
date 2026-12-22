package pl.ksiazkakucharska.data

import java.util.UUID
import androidx.room.withTransaction
import pl.ksiazkakucharska.data.local.ShoppingOmissionEntity
import pl.ksiazkakucharska.data.local.ShoppingAdjustmentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.ksiazkakucharska.data.local.CookbookDatabase
import pl.ksiazkakucharska.data.local.FavoriteEntity
import pl.ksiazkakucharska.data.local.PantryItemEntity
import pl.ksiazkakucharska.data.local.ShoppingItemEntity
import pl.ksiazkakucharska.data.local.ShoppingRecipeSelectionEntity
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.canonicalIngredientName

class UserDataRepository(private val database: CookbookDatabase) {
    private val dao = database.userDataDao()

    internal suspend fun backupSnapshot() = UserDataBackupSnapshot(
        favorites = dao.getFavorites(), pantry = dao.getPantryItems(), shopping = dao.getShoppingItems(),
        selectedRecipes = dao.getShoppingRecipeSelections(), omissions = dao.getOmissions(),
        adjustments = dao.getAdjustments(),
    )

    private val favoritesFlow = dao.observeFavoriteIds().map { it.toSet() }
    fun observeFavoriteIds(): Flow<Set<String>> = favoritesFlow

    suspend fun addFavorite(recipeId: String) {
        dao.putFavorite(FavoriteEntity(recipeId, System.currentTimeMillis()))
    }

    suspend fun removeFavorite(recipeId: String) {
        dao.removeFavorite(recipeId)
    }

    private val pantryFlow = dao.observePantry().map { rows ->
        rows.mapNotNull { row ->
            val unit = enumOrNull<IngredientUnit>(row.unit) ?: return@mapNotNull null
            PantryStock(
                name = row.displayName,
                quantity = row.quantity?.toBigDecimalOrNull(),
                unit = unit,
                id = row.id,
            )
        }
    }

    fun observePantry(): Flow<List<PantryStock>> = pantryFlow

    suspend fun savePantry(item: PantryStock) = database.withTransaction {
        val name = item.name.trim()
        require(name.isNotEmpty())
        require(item.quantity == null || item.quantity >= java.math.BigDecimal.ZERO)
        dao.putPantryItem(
            PantryItemEntity(
                id = item.id ?: UUID.randomUUID().toString(),
                displayName = name,
                canonicalName = canonicalIngredientName(name),
                quantity = item.quantity?.toPlainString(),
                unit = item.unit.name,
                updatedAtEpochMillis = System.currentTimeMillis(),
            ),
        )
        CookbookCoordinator(RecipeRepository(database)).refreshShopping()
    }

    suspend fun removePantry(id: String) = database.withTransaction {
        dao.removePantryItem(id)
        CookbookCoordinator(RecipeRepository(database)).refreshShopping()
    }

    private val shoppingFlow = dao.observeShoppingItems()
    private val selectionsFlow = dao.observeShoppingRecipeSelections()
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>> = shoppingFlow
    fun observeShoppingRecipeSelections(): Flow<List<ShoppingRecipeSelectionEntity>> = selectionsFlow

    suspend fun clearShoppingList() = dao.clearShoppingList()

    private inline fun <reified T : Enum<T>> enumOrNull(value: String): T? =
        runCatching { enumValueOf<T>(value) }.getOrNull()
}

data class UserDataBackupSnapshot(
    val favorites: List<FavoriteEntity>,
    val pantry: List<PantryItemEntity>,
    val shopping: List<ShoppingItemEntity>,
    val selectedRecipes: List<ShoppingRecipeSelectionEntity>,
    val omissions: List<ShoppingOmissionEntity> = emptyList(),
    val adjustments: List<ShoppingAdjustmentEntity> = emptyList(),
)
