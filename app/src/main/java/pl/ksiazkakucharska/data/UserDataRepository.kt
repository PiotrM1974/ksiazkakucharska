package pl.ksiazkakucharska.data

import java.util.UUID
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

class UserDataRepository(database: CookbookDatabase) {
    private val dao = database.userDataDao()

    suspend fun backupSnapshot() = UserDataBackupSnapshot(
        favorites = dao.getFavorites(), pantry = dao.getPantryItems(), shopping = dao.getShoppingItems(),
        selectedRecipes = dao.getShoppingRecipeSelections(),
    )

    suspend fun mergeBackup(snapshot: UserDataBackupSnapshot) {
        dao.putFavorites(snapshot.favorites)
        dao.putPantryItems(snapshot.pantry)
        dao.putShoppingItems(snapshot.shopping)
        dao.putShoppingRecipeSelections(snapshot.selectedRecipes)
    }

    fun observeFavoriteIds(): Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    suspend fun addFavorite(recipeId: String) {
        dao.putFavorite(FavoriteEntity(recipeId, System.currentTimeMillis()))
    }

    suspend fun removeFavorite(recipeId: String) {
        dao.removeFavorite(recipeId)
    }

    fun observePantry(): Flow<List<PantryStock>> = dao.observePantry().map { rows ->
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

    suspend fun savePantry(item: PantryStock) {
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
    }

    suspend fun removePantry(id: String) {
        dao.removePantryItem(id)
    }

    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>> = dao.observeShoppingItems()

    suspend fun replaceShoppingItems(items: List<ShoppingItemEntity>) {
        dao.replaceShoppingItems(items)
    }

    fun observeShoppingRecipeSelections(): Flow<List<ShoppingRecipeSelectionEntity>> =
        dao.observeShoppingRecipeSelections()

    suspend fun replaceShoppingRecipeSelections(items: List<ShoppingRecipeSelectionEntity>) {
        dao.replaceShoppingRecipeSelections(items)
    }

    private inline fun <reified T : Enum<T>> enumOrNull(value: String): T? =
        runCatching { enumValueOf<T>(value) }.getOrNull()
}

data class UserDataBackupSnapshot(
    val favorites: List<FavoriteEntity>,
    val pantry: List<PantryItemEntity>,
    val shopping: List<ShoppingItemEntity>,
    val selectedRecipes: List<ShoppingRecipeSelectionEntity>,
)
