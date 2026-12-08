package pl.ksiazkakucharska.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val servings: Int,
    val preparationMinutes: Int,
    val cookingMinutes: Int,
    val notes: String,
)

@Entity(
    tableName = "recipe_cuisines",
    primaryKeys = ["recipeId", "cuisine"],
    indices = [Index("cuisine")],
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class RecipeCuisineEntity(val recipeId: String, val cuisine: String)

@Entity(
    tableName = "recipe_ingredients",
    indices = [Index("recipeId")],
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class RecipeIngredientEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val name: String,
    /** Decimal stored as text to avoid floating-point rounding in scaling and shopping totals. */
    val quantity: String?,
    val unit: String,
    val preparation: String?,
    val optional: Boolean,
)

@Entity(
    tableName = "preparation_variants",
    indices = [Index("recipeId"), Index("device")],
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class PreparationVariantEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val device: String,
    val title: String,
    val totalMinutes: Int,
    val temperatureCelsius: Int?,
    val preheatMinutes: Int?,
    val verificationStatus: String,
)

@Entity(
    tableName = "device_settings",
    primaryKeys = ["variantId", "name"],
    foreignKeys = [ForeignKey(
        entity = PreparationVariantEntity::class,
        parentColumns = ["id"],
        childColumns = ["variantId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class DeviceSettingEntity(val variantId: String, val name: String, val value: String)

@Entity(
    tableName = "preparation_steps",
    primaryKeys = ["variantId", "stepOrder"],
    foreignKeys = [ForeignKey(
        entity = PreparationVariantEntity::class,
        parentColumns = ["id"],
        childColumns = ["variantId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class PreparationStepEntity(
    val variantId: String,
    val stepOrder: Int,
    val instruction: String,
    val durationMinutes: Int?,
    val temperatureCelsius: Int?,
    val tip: String?,
)

@Entity(
    tableName = "recipe_sources",
    indices = [Index("recipeId"), Index("variantId")],
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class RecipeSourceEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    /** Optional association lets device-specific claims carry their own evidence. */
    val variantId: String?,
    val title: String,
    val url: String?,
    val publisher: String?,
    val accessDate: String?,
    val verificationNote: String?,
    val usageNote: String?,
)
