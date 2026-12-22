package pl.ksiazkakucharska.ui

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.matching.PantryStock

class PantryDraftTest {
    private val saved = PantryStock("Spaghetti", BigDecimal("100"), IngredientUnit.GRAM, "stock")

    @Test
    fun requiresNameAndAcceptsMissingQuantityOrPositiveDecimal() {
        assertNull(PantryDraft(" ", "100").stock())
        listOf("0", "-1", "3,4,5", "abc").forEach { assertNull(PantryDraft("ryż", it).stock()) }
        assertEquals(PantryStock("ryż", null, IngredientUnit.GRAM), PantryDraft(" ryż ").stock())
        assertEquals(BigDecimal("0.5"), PantryDraft("ryż", "0,5").stock()?.quantity)
    }

    @Test
    fun repeatedSearchReusesStockIncludingAliasesAndEquivalentMass() {
        val nameOnly = PantryDraft("makaron spaghetti").stock()!!
        val same = PantryDraft("spaghetti", "0,1", IngredientUnit.KILOGRAM).stock()!!
        for (request in listOf(nameOnly, same)) {
            assertEquals(saved, request.existingSupply(listOf(saved)))
            assertTrue(request.canReuseSupply(saved))
        }
    }

    @Test
    fun changedAmountRequiresExplicitEditWhichPreservesId() {
        val draft = PantryDraft("spaghetti", "200")
        val request = draft.stock()!!
        assertEquals(saved, request.existingSupply(listOf(saved)))
        assertFalse(request.canReuseSupply(saved))
        val edited = draft.copy(editingId = saved.id).stock()!!
        assertEquals(saved.id, edited.id)
        assertNull(edited.existingSupply(listOf(saved)))
    }

    @Test
    fun distinctMeasuresOfOneProductCanCoexist() {
        val heads = PantryStock("czosnek", BigDecimal.ONE, IngredientUnit.HEAD, "heads")
        val cloves = PantryDraft("czosnek", "2", IngredientUnit.CLOVE).stock()!!
        assertNull(cloves.existingSupply(listOf(heads)))
    }
}
