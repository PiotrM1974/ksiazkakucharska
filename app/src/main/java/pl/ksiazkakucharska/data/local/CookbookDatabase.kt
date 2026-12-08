package pl.ksiazkakucharska.data.local

import android.content.Context
import androidx.room.Database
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
    ],
    version = 1,
    exportSchema = true,
)
abstract class CookbookDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao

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
