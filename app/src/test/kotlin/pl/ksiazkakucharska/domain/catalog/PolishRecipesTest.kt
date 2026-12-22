package pl.ksiazkakucharska.domain.catalog

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes
import pl.ksiazkakucharska.data.demo.parseStagedRecipes
import pl.ksiazkakucharska.ui.timerOptions

class PolishRecipesTest {
    private val recipes by lazy {
        val raw = File("src/main/assets/staged-recipes.json").readText()
        (demoRecipes + parseStagedRecipes(raw)).map { it.forCatalog() }
    }

    @Test fun polishDishesWorkWithSearchAndDeviceFilters() {
        val index = CatalogIndex(recipes)
        val polish = RecipeCatalogFilters(cuisines = setOf(Cuisine.POLISH))
        val found = index.find(polish, "")
        assertTrue(found.size >= 50)
        assertEquals(20, found.count { it.id.startsWith("pl20-") })
        listOf(
            Triple("krupnik", PreparationDevice.POT, "pl20-01"),
            Triple("mizeria", PreparationDevice.NO_COOKING, "pl20-13"),
            Triple("szarlotka", PreparationDevice.OVEN, "pl20-19"),
        ).forEach { (query, device, id) ->
            assertTrue(query, index.find(polish.copy(device = device), query).any { it.id == id })
        }
        assertFalse(index.find(polish.copy(device = PreparationDevice.AIR_FRYER), "")
            .any { it.id.startsWith("pl20-") })
    }

    @Test fun everyDishHasInstructionsAndAnOfflineCover() {
        val batch = recipes.filter { it.id.startsWith("pl20-") }
        assertEquals(20, batch.map { it.title }.distinct().size)
        for (r in batch) {
            assertTrue(r.id, r.servings > 0 && r.ingredients.isNotEmpty())
            assertTrue(r.id, r.sources.any { it.url?.startsWith("https://") == true })
            val cover = requireNotNull(r.mediaSources.first().localPath)
            assertTrue(r.id, File("src/main/assets", cover).length() > 0)
            val variant = r.preparationVariants.single()
            assertTrue(r.id, variant.steps.size >= 3)
            for (s in variant.steps) {
                val minutes = s.durationMinutes ?: continue
                assertTrue(r.id, timerOptions(s.instruction, minutes).any { minutes in it.range })
            }
        }
    }

    @Test fun chillingIsCountedAndConsecutiveTimersRemainAvailable() {
        val index = CatalogIndex(recipes)
        val quick = RecipeCatalogFilters(cuisines = setOf(Cuisine.POLISH), maximumMinutes = 60)
        assertFalse(index.find(quick, "chlodnik").any { it.id == "pl20-05" })
        assertTrue(index.find(quick, "mizeria").any { it.id == "pl20-13" })
        fun durations(id: String) = recipes.single { it.id == id }.preparationVariants.single().steps
            .flatMap { timerOptions(it.instruction, it.durationMinutes) }.map { it.range.first }
        assertEquals(listOf(10, 25), durations("pl20-01"))
        assertTrue(durations("pl20-05").contains(120))
        assertEquals(listOf(10, 8), durations("pl20-08"))
        fun actions(id: String) = recipes.single { it.id == id }.preparationVariants.single().steps
            .flatMap { timerOptions(it.instruction, it.durationMinutes) }.map { it.action }
        assertEquals("Schłódź", actions("pl20-19").first())
        assertEquals("Zasmażaj", actions("pl20-16").single())
        assertEquals(listOf("Gotuj", "Praż", "Zapiekaj", "Odstaw"), actions("pl20-18"))
    }
}
