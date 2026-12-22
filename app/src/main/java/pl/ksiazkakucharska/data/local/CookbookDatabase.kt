package pl.ksiazkakucharska.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.AutoMigration
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecipeEntity::class,
        RecipeCuisineEntity::class,
        RecipeIngredientEntity::class,
        PreparationVariantEntity::class,
        DeviceSettingEntity::class,
        PreparationStepEntity::class,
        RecipeSourceEntity::class,
        MediaSourceEntity::class,
        FavoriteEntity::class,
        PantryItemEntity::class,
        ShoppingItemEntity::class,
        ShoppingRecipeSelectionEntity::class,
        ShoppingOmissionEntity::class,
        ShoppingAdjustmentEntity::class,
        CatalogRevisionEntity::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
    exportSchema = true,
)
abstract class CookbookDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun userDataDao(): UserDataDao

    companion object {
        @Volatile
        private var instance: CookbookDatabase? = null

        fun getInstance(context: Context): CookbookDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                CookbookDatabase::class.java,
                "cookbook.db",
            ).build().also { instance = it }
        }
    }
}
