package pl.ksiazkakucharska.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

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
    @ColumnInfo(defaultValue = "0") val isUserCreated: Boolean = false,
    val sourceKcalPerServing: Int? = null,
    val calorieBasis: String? = null,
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
    val minimumMinutes: Int?,
    val maximumMinutes: Int?,
    val temperatureCelsius: Int?,
    val preheatMinutes: Int?,
    val deviceModel: String?,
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

@Entity(
    tableName = "media_sources",
    indices = [Index("recipeId")],
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class MediaSourceEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val title: String,
    val localPath: String?,
    val url: String?,
    val publisher: String?,
    val license: String?,
    val permissionStatus: String,
    val usageNote: String?,
    val accessDate: String?,
)

@Entity(
    tableName = "favorites",
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class FavoriteEntity(@androidx.room.PrimaryKey val recipeId: String, val addedAtEpochMillis: Long)

@Entity(tableName = "pantry_items", indices = [Index("canonicalName")])
data class PantryItemEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val canonicalName: String,
    val quantity: String?,
    val unit: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "shopping_items", indices = [Index("canonicalName"), Index("displayOrder")])
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val canonicalName: String,
    val quantity: String?,
    val unit: String,
    val checked: Boolean,
    val isManual: Boolean,
    val manuallyEdited: Boolean,
    val origin: String,
    val displayOrder: Int,
)

@Entity(
    tableName = "shopping_recipe_selections",
    indices = [Index("displayOrder")],
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class ShoppingRecipeSelectionEntity(
    @PrimaryKey val recipeId: String,
    val servings: Int,
    val displayOrder: Int,
)

/** A dismissal belongs to the contributions for that recipe, never to the product globally. */
@Entity(
    tableName = "shopping_omissions",
    primaryKeys = ["recipeId", "needId"],
    foreignKeys = [ForeignKey(
        entity = ShoppingRecipeSelectionEntity::class, parentColumns = ["recipeId"],
        childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE,
    )],
)
data class ShoppingOmissionEntity(val recipeId: String, val needId: String)

/** Adjustments are expressed in the base unit (grams, millilitres, etc.) before pantry deductions. */
@Entity(
    tableName = "shopping_adjustments",
    indices = [Index("recipeId")],
    foreignKeys = [ForeignKey(
        entity = ShoppingRecipeSelectionEntity::class, parentColumns = ["recipeId"],
        childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE,
    )],
)
data class ShoppingAdjustmentEntity(@PrimaryKey val needId: String, val recipeId: String, val delta: String, val unit: String)

@Entity(tableName = "catalog_revision")
data class CatalogRevisionEntity(@PrimaryKey val id: Int = 1, val digest: String)
