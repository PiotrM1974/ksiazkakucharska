package pl.ksiazkakucharska.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.catalog.RecipeStep

class UserRecipeVariantsTest {
    @Test
    fun savesInstructionsForEveryDeviceAndPreservesExistingTechnicalDetails() {
        val existing = PreparationVariant(
            id = "old-air-fryer", device = PreparationDevice.AIR_FRYER, title = "Air fryer", totalMinutes = 22,
            temperatureCelsius = 190, deviceModel = "EY8328E0", verification = PreparationVerification.SOURCE_SUPPORTED,
            steps = listOf(RecipeStep(1, "Old step")),
        )
        val result = buildUserRecipeVariants(
            listOf(
                UserRecipeVariantDraft(existing, PreparationDevice.AIR_FRYER, "Rozgrzej.\nPiecz przez 22 minuty."),
                UserRecipeVariantDraft(null, PreparationDevice.OVEN, "Nagrzej piekarnik.\nPiecz do miękkości."),
            ),
        )

        assertEquals(2, result.size)
        assertEquals(listOf(RecipeStep(1, "Rozgrzej."), RecipeStep(2, "Piecz przez 22 minuty.")), result[0].steps)
        assertEquals(22, result[0].totalMinutes)
        assertEquals(190, result[0].temperatureCelsius)
        assertEquals("EY8328E0", result[0].deviceModel)
        assertSame(PreparationVerification.SOURCE_SUPPORTED, result[0].verification)
        assertEquals(PreparationDevice.OVEN, result[1].device)
        assertNull(result[1].temperatureCelsius)
        assertEquals("Nagrzej piekarnik.", result[1].steps.first().instruction)
    }
}
