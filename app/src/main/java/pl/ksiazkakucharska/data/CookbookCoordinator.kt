package pl.ksiazkakucharska.data

import androidx.room.withTransaction
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.ksiazkakucharska.data.local.*
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.Recipe
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.toBase
import pl.ksiazkakucharska.domain.shopping.*

class CookbookCoordinator(private val recipes: RecipeRepository) {
    private val db = recipes.database
    private val dao = db.userDataDao()

    suspend fun addRecipeToShopping(recipeId: String, servings: Int) = db.withTransaction {
        require(servings > 0 && db.recipeDao().getRecipe(recipeId) != null)
        val current = dao.getShoppingRecipeSelections()
        val order = current.firstOrNull { it.recipeId == recipeId }?.displayOrder ?: current.size
        dao.putShoppingRecipeSelections(listOf(ShoppingRecipeSelectionEntity(recipeId, servings, order)))
        dao.restoreOmissions(recipeId)
        refreshShopping()
    }

    private suspend fun needs(): List<ShoppingNeed> {
        val selections = dao.getShoppingRecipeSelections()
        if (selections.isEmpty()) return emptyList()
        val selected = recipes.readCatalog(true).associateBy { it.id }
        return calculateShoppingNeeds(
            selections.map { RecipePortion(selected.getValue(it.recipeId), it.servings) },
            dao.getPantryItems().map { PantryStock(it.displayName, it.quantity?.toBigDecimal(), IngredientUnit.valueOf(it.unit)) },
            dao.getOmissions().map { it.recipeId to it.needId }.toSet(),
            dao.getAdjustments().associate { it.needId to ShoppingAdjustment(it.recipeId, it.delta.toBigDecimal(), IngredientUnit.valueOf(it.unit)) },
        )
    }

    // All callers hold the same transaction as the change which triggered this recalculation.
    internal suspend fun refreshShopping(previous: List<ShoppingItemEntity>? = null) {
        val persisted = dao.getShoppingItems()
        val source = previous ?: persisted
        val plan = needs()
        // v4 only kept a final amount. Convert it once to a delta so it remains editable in v5.
        val corrections = source.filter { !it.isManual && it.manuallyEdited && !it.id.startsWith("plan:") }
            .mapNotNull { old ->
                val match = plan.singleOrNull { !it.adjusted && it.canonicalName == old.canonicalName &&
                    (it.unit.name == old.unit || it.unit.label == old.unit) } ?: return@mapNotNull null
                adjustmentFor(match, old, null)
            }
        if (corrections.isNotEmpty()) dao.putAdjustments(corrections)
        val rebuilt = reconcileShopping(if (corrections.isEmpty()) plan else needs(), source)
        if (rebuilt != persisted) dao.replaceShoppingItems(rebuilt)
    }

    suspend fun updateShoppingItems(before: List<ShoppingItemEntity>, after: List<ShoppingItemEntity>) = db.withTransaction {
        val current = dao.getShoppingItems().associateBy { it.id }.toMutableMap()
        val prior = before.associateBy { it.id }
        val next = after.associateBy { it.id }
        require(next.size == after.size)
        val changes = before.filter { next[it.id]?.copy(displayOrder = it.displayOrder) != it }
        val plan = if (changes.any { !it.isManual }) needs().associateBy { it.id } else emptyMap()
        for (old in changes) {
            val row = current[old.id] ?: continue
            val edited = next[row.id]
            val need = plan[row.id]
            if (edited == null) {
                current.remove(row.id)
                if (need != null) omit(need)
            } else if (old.copy(checked = edited.checked, displayOrder = edited.displayOrder) == edited) {
                current[row.id] = row.copy(checked = edited.checked)
            } else if (need == null || row.isManual) {
                current[row.id] = edited.copy(isManual = true)
            } else {
                val adjustment = adjustmentFor(need, edited, dao.getAdjustments().find { it.needId == row.id })
                if (adjustment != null) {
                    dao.putAdjustments(listOf(adjustment))
                    current[row.id] = edited
                } else {
                    omit(need)
                    current.remove(row.id)
                    val id = UUID.randomUUID().toString()
                    current[id] = edited.copy(id = id, isManual = true, origin = "Ręczna zmiana")
                }
            }
        }
        after.filter { it.id !in prior }.forEach {
            require(it.isManual && it.id !in current)
            current[it.id] = it
        }
        refreshShopping(current.values.toList())
    }

    private suspend fun omit(need: ShoppingNeed) {
        dao.removeAdjustment(need.id)
        dao.putOmissions(need.recipeIds.map { ShoppingOmissionEntity(it, need.id) })
    }

    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        val snapshot = db.withTransaction { recipes.readCatalog(false) to UserDataRepository(db).backupSnapshot() }
        CookbookBackupCodec.encode(snapshot.first, snapshot.second)
    }

    suspend fun previewBackup(json: String): String = withContext(Dispatchers.IO) {
        val decoded = CookbookBackupCodec.decode(json)
        val plan = db.withTransaction { planImport(decoded) }
        val data = plan.userData
        "Nowe własne przepisy: ${plan.recipes.size}. Ulubione: ${data.favorites.size}. " +
            "Produkty w spiżarni: ${data.pantry.size}. Pozycje zakupów: ${data.shopping.size}. " +
            "Dania do zakupów: ${data.selectedRecipes.size}. Niczego nie nadpiszemy. Zakupy przeliczymy ze spiżarnią."
    }

    private suspend fun planImport(source: DecodedCookbookBackup) =
        additions(source, recipes.readCatalog(false), UserDataRepository(db).backupSnapshot())

    suspend fun importBackup(json: String): Int = withContext(Dispatchers.IO) {
        val decoded = CookbookBackupCodec.decode(json)
        db.withTransaction {
            val plan = planImport(decoded)
            recipes.writeRecipes(plan.recipes)
            val data = plan.userData
            dao.putFavorites(data.favorites)
            dao.putPantryItems(data.pantry)
            dao.putShoppingRecipeSelections(data.selectedRecipes)
            dao.putOmissions(data.omissions)
            dao.putAdjustments(data.adjustments)
            refreshShopping(dao.getShoppingItems() + data.shopping)
            plan.recipes.size
        }
    }
}

internal fun adjustmentFor(need: ShoppingNeed, edited: ShoppingItemEntity, prior: ShoppingAdjustmentEntity?): ShoppingAdjustmentEntity? {
    if (need.displayName != edited.displayName) return null
    val unit = IngredientUnit.entries.find { it.name == edited.unit || it.label == edited.unit } ?: return null
    val target = toBase(edited.quantity?.toBigDecimalOrNull() ?: return null, unit) ?: return null
    val existing = toBase(need.quantity ?: return null, need.unit) ?: return null
    if (existing.family != target.family) return null
    val delta = target.value - existing.value + (prior?.delta?.toBigDecimal() ?: BigDecimal.ZERO)
    return ShoppingAdjustmentEntity(need.id, need.recipeIds.first(), delta.toPlainString(), unit.name)
}

internal fun reconcileShopping(needs: List<ShoppingNeed>, previous: List<ShoppingItemEntity>): List<ShoppingItemEntity> {
    val old = previous.filterNot { it.isManual }.associateBy { it.id }.toMutableMap()
    val result = needs.map { need ->
        val unit = need.customUnit ?: need.unit.name
        val prev = old.remove(need.id) ?: old.values.firstOrNull {
            !it.id.startsWith("plan:") && it.canonicalName == need.canonicalName &&
                (it.unit == unit || it.unit == need.unit.label) &&
                (!it.manuallyEdited || need.adjusted && it.displayName == need.displayName)
        }?.also { old.remove(it.id) }
        val amount = need.quantity?.let { if (it.scale() > 5) it.setScale(5, RoundingMode.CEILING) else it }
        val previousAmount = prev?.quantity?.toBigDecimalOrNull()
        val checked = prev?.checked == true && prev.unit == unit &&
            (amount == null || previousAmount != null && previousAmount >= amount)
        val origin = listOfNotNull(need.recipeTitles.joinToString(", "), need.note)
            .joinToString(" · ")
        ShoppingItemEntity(need.id, need.displayName, need.canonicalName, amount?.stripTrailingZeros()?.toPlainString(),
            unit, checked, false, need.adjusted, origin, 0)
    }
    // v4 generated a single CUSTOM row for several incompatible measures. If v5
    // rebuilt that ingredient from its recipes, do not also keep the obsolete total.
    val legacy = old.values.filterNot { row ->
        row.id.startsWith("plan:") || (!row.manuallyEdited && row.unit == "CUSTOM" &&
            row.id == "recipe-${row.canonicalName}-CUSTOM" && needs.any { it.canonicalName == row.canonicalName })
    }.map { it.copy(isManual = true) }
    return (result + previous.filter { it.isManual } + legacy).mapIndexed { i, row -> row.copy(displayOrder = i) }
}

internal fun additions(source: DecodedCookbookBackup, recipes: List<Recipe>, local: UserDataBackupSnapshot): DecodedCookbookBackup {
    val conflict = "Kopia i tablet mają różne dane pod tym samym identyfikatorem. Nie wprowadzono zmian."
    val existing = recipes.associateBy { it.id }
    val added = source.recipes.filter { incoming ->
        val current = existing[incoming.id]
        if (incoming.isUserCreated) {
            require(current == null || current == incoming) { conflict }
            current == null
        } else {
            require(current?.isUserCreated != true) { conflict }
            false
        }
    }
    val variantIds = recipes.flatMap { it.preparationVariants }.map { it.id }.toSet()
    val mediaIds = recipes.flatMap { it.mediaSources }.map { it.id }.toSet()
    require(added.none { recipe -> recipe.preparationVariants.any { it.id in variantIds } ||
        recipe.mediaSources.any { it.id in mediaIds } }) { conflict }
    val available = existing.keys + added.map { it.id }
    val incoming = source.userData
    require(incoming.favorites.all { it.recipeId in available } && incoming.selectedRecipes.all { it.recipeId in available }) {
        "Brakuje przepisu powiązanego z zakupami lub ulubionymi."
    }
    val favorites = local.favorites.map { it.recipeId }.toSet()
    val pantry = local.pantry.associateBy { it.id }
    val shopping = local.shopping.associateBy { it.id }
    val selections = local.selectedRecipes.associateBy { it.recipeId }
    val adjustments = local.adjustments.associateBy { it.needId }
    val omissions = local.omissions.toSet()
    require(incoming.adjustments.none { ShoppingOmissionEntity(it.recipeId, it.needId) in omissions } &&
        incoming.omissions.none { adjustments[it.needId]?.recipeId == it.recipeId }) { conflict }
    val data = UserDataBackupSnapshot(
        favorites = incoming.favorites.filterNot { it.recipeId in favorites },
        pantry = incoming.pantry.filter { row ->
            val current = pantry[row.id]
            require(current == null || current == row) { conflict }
            current == null
        },
        shopping = incoming.shopping.filter { row ->
            val current = shopping[row.id]
            require(current == null || current.copy(displayOrder = row.displayOrder) == row ||
                (!row.isManual && !current.isManual && current.checked == row.checked && row.id.startsWith("plan:"))) { conflict }
            current == null
        },
        selectedRecipes = incoming.selectedRecipes.filter { row ->
            val current = selections[row.recipeId]
            require(current == null || current.servings == row.servings) { conflict }
            current == null
        }.mapIndexed { i, item -> item.copy(displayOrder = selections.size + i) },
        omissions = incoming.omissions.filterNot { it in omissions },
        adjustments = incoming.adjustments.filter { row ->
            val current = adjustments[row.needId]
            require(current == null || current == row) { conflict }
            current == null
        },
    )
    return DecodedCookbookBackup(added, data)
}
