package pl.ksiazkakucharska.ui

import java.io.Serializable
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.matching.canonicalIngredientName
import pl.ksiazkakucharska.domain.matching.convertIngredientQuantity

internal data class PantryDraft(
    val name: String = "",
    val amount: String = "",
    val unit: IngredientUnit = IngredientUnit.GRAM,
    val editingId: String? = null,
) : Serializable {
    val started get() = name.isNotBlank() || amount.isNotBlank()
    val amountValid get() = amount.isBlank() || positiveQuantity(amount) != null

    fun stock(): PantryStock? {
        if (name.isBlank() || !amountValid) return null
        return PantryStock(name.trim(), positiveQuantity(amount), unit, editingId)
    }
}

// A name-only search can use an existing measured supply without losing its quantity.
internal fun PantryStock.existingSupply(pantry: List<PantryStock>): PantryStock? {
    val key = canonicalIngredientName(name)
    return pantry.firstOrNull { other ->
        (id == null || id != other.id) && canonicalIngredientName(other.name) == key &&
            (quantity == null || other.quantity == null || unit == other.unit ||
                convertIngredientQuantity(quantity, unit, other.unit) != null)
    }
}

internal fun PantryStock.canReuseSupply(other: PantryStock): Boolean {
    val amount = quantity ?: return true
    val existing = other.quantity ?: return false
    val converted = if (unit == other.unit) amount else convertIngredientQuantity(amount, unit, other.unit)
    return converted?.compareTo(existing) == 0
}
