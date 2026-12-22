package pl.ksiazkakucharska.domain.photo

import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes

class PhotoPolicyTest {
    @Test fun approvalIsBoundToOneActionAndExpires() {
        var clock = 0L
        val gate = PhotoApproval { clock }
        assertFalse(gate.finish(true))
        gate.begin(PhotoAction.SEND)
        assertFalse(gate.finish(false))
        assertFalse(gate.consume(PhotoAction.SEND))
        gate.begin(PhotoAction.SAVE)
        assertTrue(gate.finish(true))
        assertFalse(gate.consume(PhotoAction.SEND))
        gate.begin(PhotoAction.SEND)
        clock += 91_000
        assertFalse(gate.finish(true))
        gate.begin(PhotoAction.REMOVE)
        assertTrue(gate.finish(true))
        assertTrue(gate.consume(PhotoAction.REMOVE))
        assertFalse(gate.consume(PhotoAction.REMOVE))
    }

    @Test fun rateLimitCountsAllReservedAttemptsEvenIfOffline() {
        var prior = listOf<Long>()
        repeat(5) { prior = requireNotNull(PhotoBudget.reserve(prior, it * 30_000L)) }
        assertNull(PhotoBudget.reserve(prior, 150_000L))
        assertNull(PhotoBudget.reserve(prior, 0L))
        assertNull(PhotoBudget.reserve(listOf(0L), 29_999L))
        assertEquals(5, PhotoBudget.reserve(prior, 86_400_000L)?.size)
    }

    @Test fun orderingIsStableAndSeasoningIsInsufficient() {
        fun ids(vararg names: String) = MealIndex(demoRecipes).suggest(FoodLabels("", names.toList())).map { it.recipe.id }
        assertTrue(ids("sól","pieprz czarny","woda","cynamon").isEmpty())
        assertEquals(ids("jajka","masło","szczypiorek"), ids("szczypiorek","sól","masło","jajka"))
        assertEquals(ids("jajka","masło"), ids("masło","jajo","jajka"))
    }
}
