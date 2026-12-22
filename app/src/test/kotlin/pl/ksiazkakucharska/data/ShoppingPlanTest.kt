package pl.ksiazkakucharska.data

import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes
import pl.ksiazkakucharska.data.local.ShoppingItemEntity
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient
import pl.ksiazkakucharska.domain.matching.PantryStock
import pl.ksiazkakucharska.domain.shopping.*

class ShoppingPlanTest {
    private val dish = demoRecipes.first().copy(
        ingredients = listOf(RecipeIngredient("Mleko", BigDecimal("500"), IngredientUnit.MILLILITER)),
    )
    private val manual = ShoppingItemEntity("m", "Kawa", "kawa", "1", "PACK", true, true, false, "Ręcznie", 1)

    @Test fun obsoleteCustomAmountDoesNotDuplicateRebuiltMeasure() {
        val old = ShoppingItemEntity("recipe-mleko-CUSTOM", "Mleko", "mleko", "160", "CUSTOM", false, false, false, "Zupa", 0)
        val plan = calculateShoppingNeeds(listOf(RecipePortion(dish)), emptyList())
        assertEquals("500", reconcileShopping(plan, listOf(old)).single().quantity)
        assertEquals(2, reconcileShopping(plan, listOf(old.copy(manuallyEdited = true))).size)
    }

    @Test
    fun keepsManualPurchasesAndResetsCheckOnlyWhenDemandIncreases() {
        val portions = listOf(RecipePortion(dish))
        val need = calculateShoppingNeeds(portions, emptyList()).single()
        val checked = reconcileShopping(listOf(need), emptyList()).single().copy(checked = true)
        val less = calculateShoppingNeeds(portions, listOf(PantryStock("Mleko", BigDecimal("250"), IngredientUnit.MILLILITER)))
        val rows = reconcileShopping(less, listOf(checked, manual))
        assertEquals("250", rows.first().quantity)
        assertTrue(rows.first().checked)
        assertEquals(manual, rows.last())
        val more = reconcileShopping(listOf(need), rows)
        assertFalse(more.first().checked)
        assertEquals(manual, more.last())
        assertEquals(manual.copy(displayOrder = 0), reconcileShopping(emptyList(), more).single())
    }

    @Test
    fun absoluteEditBecomesOnePersistentCorrectionEvenAfterChangingUnits() {
        val need = calculateShoppingNeeds(listOf(RecipePortion(dish)), emptyList()).single()
        val row = reconcileShopping(listOf(need), emptyList()).single()
        val correction = adjustmentFor(need, row.copy(quantity = "0.75", unit = "LITER"), null)!!
        assertEquals(0, BigDecimal("250").compareTo(correction.delta.toBigDecimal()))
        val adjusted = calculateShoppingNeeds(listOf(RecipePortion(dish)), emptyList(), adjustments = mapOf(
            need.id to ShoppingAdjustment(dish.id, correction.delta.toBigDecimal(), IngredientUnit.LITER)
        )).single()
        val again = adjustmentFor(adjusted, row.copy(quantity = "600"), correction)!!
        assertEquals(0, BigDecimal("100").compareTo(again.delta.toBigDecimal()))
        assertNull(adjustmentFor(need, row.copy(unit = "GRAM"), null))
        assertNull(adjustmentFor(need, row.copy(displayName = "Masło"), null))
    }
}
