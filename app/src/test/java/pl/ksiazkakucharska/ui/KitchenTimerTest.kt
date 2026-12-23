package pl.ksiazkakucharska.ui

import org.junit.Assert.*
import org.junit.Test

class KitchenTimerTest {
    @Test fun elapsedTimeContinuesAcrossSteps() {
        val timer = KitchenTimer(2, 601000)
        assertEquals(600L, timer.seconds(1001))
        assertEquals(580L, timer.seconds(21000))
        assertEquals(0L, timer.seconds(800000))
    }
    @Test fun pauseKeepsSubseconds() {
        val paused = KitchenTimer(2, 601000).toggle(21234)
        assertEquals(579766L, paused.remaining(990000))
        val resumed = paused.toggle(990000)
        assertEquals(2, resumed.step)
        assertEquals(1L, resumed.seconds(1569765))
        assertEquals(0L, resumed.seconds(1569766))
    }
    @Test fun rejectInvalidAmountsBeforeModel() {
        for (text in listOf("-1", "0", "abc", "1.2.3", "1e90", "2 kg")) {
            assertFalse(IngredientDraft(name = "Mąka", quantity = text).valid)
        }
        assertNull(IngredientDraft(name = "Sól").ingredient().quantity)
        assertEquals("1.25", IngredientDraft(name = "Mąka", quantity = "1,25").ingredient().quantity?.toPlainString())
    }
    @Test fun boundedServings() {
        for (s in listOf("0","-1","100","", "2.3")) assertNull(validServings(s))
        assertEquals(99, validServings("99"))
    }
    @Test fun timerNamesTheTimedActionAfterPreparation() {
        assertEquals("Schłodź", timerOptions("Zagnieć ciasto. Schłodź przez 20 minut.").single().action)
        assertEquals("Podpiecz", timerOptions("Dociśnij i podpiecz w 160°C przez 3 minuty.").single().action)
        assertEquals("Obgotuj", timerOptions("Strąki obgotuj przez 3 minuty.").single().action)
    }
    @Test fun rangeRequiresChoice() {
        assertEquals(10..15, timerRange("Piecz 10–15 minut."))
        assertNull(timerRange("8–10 kawałków, piecz 15 minut."))
    }
}
