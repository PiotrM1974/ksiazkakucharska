package pl.ksiazkakucharska.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogNormalizationTest {
    @Test fun leadingUnitTakesPriorityAndOriginalPackageIsRetained() {
        for (detail in listOf("1 puszka", "mała puszka", "2 łyżeczki")) {
            val value = "ml; $detail"
            val unit = parseIngredientUnit(value)
            assertEquals(IngredientUnit.MILLILITER, unit)
            assertEquals(detail, ingredientPreparation(null, value, unit))
        }
        assertEquals(IngredientUnit.GRAM, parseIngredientUnit("g; 2 ząbki"))
        assertEquals(IngredientUnit.CUSTOM, parseIngredientUnit("kawałek"))
        assertEquals("kawałek", ingredientPreparation(null,"kawałek", IngredientUnit.CUSTOM))
    }

    @Test fun keepsDifferentCountsAndCategoryNames() {
        assertEquals("ząbek", parseIngredientUnit("ząbków").label)
        assertEquals("plaster", parseIngredientUnit("plastry").label)
        assertEquals("kromka", parseIngredientUnit("kromki").label)
        assertEquals(RecipeCategory.SIDE, stagedCategory("Dodatki"))
        assertEquals(RecipeCategory.MAIN, stagedCategory("Dania główne i dodatki"))
        assertEquals(RecipeCategory.DRINK, stagedCategory("Napoje"))
    }
}
