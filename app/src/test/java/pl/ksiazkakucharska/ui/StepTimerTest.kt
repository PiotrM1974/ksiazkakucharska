package pl.ksiazkakucharska.ui

import org.junit.Assert.*
import org.junit.Test

class StepTimerTest {
    private val cake = "Ustaw program Bake, 150°C, 35 minut. Jeśli środek jest mokry, dopiekaj po 3–5 minut."

    @Test fun batterAndHalfYolkHints() {
        assertEquals(TimerOption("Ubij",4..5), timerOptions("Ubij masło z jajkami przez 4–5 minut.").single())
        assertTrue(yolkHint("Żółtka", "1.50".toBigDecimal()).contains("połowę"))
        assertTrue(yolkHint("Żółtka", "2.0".toBigDecimal()).isEmpty())
        assertTrue(yolkHint("Cytryny", "0.5".toBigDecimal()).isEmpty())
    }

    @Test fun optionalBakingRangeDoesNotReplaceTheMainTime() {
        assertNull(timerRange(cake))
        assertEquals(60..70, timerRange("Piecz w 160°C przez 60–70 minut."))
    }

    @Test fun cakeStartsWithBakingAndOffersExtraTimeSeparately() {
        val options = timerOptions(cake, 35)
        assertEquals(listOf(TimerOption("Piecz", 35..35), TimerOption("Dopiecz", 3..5)), options)
        assertEquals(options, timerOptions(cake, null))
    }

    @Test fun keepDistinctStagesIncludingEqualRanges() {
        val sides = timerOptions("Smaż 2–3 minuty. Odwróć i smaż kolejne 2–3 minuty.")
        assertEquals(listOf(2..3, 2..3), sides.map { it.range })
        assertNotEquals(sides.first().action, sides.last().action)
        assertEquals("Odstaw", timerOptions("Piecz 60 minut. Odstaw na 10–15 minut.").last().action)
        assertEquals("Łącznie", timerOptions("Po około 15 minutach dodaj szafran. Gotuj łącznie 18–20 minut.").last().action)
    }

    @Test fun rangeOffersRoundedMidpointWithoutDuplicates() {
        assertEquals(listOf(15, 18, 20), timerOptions("Piecz 15–20 minut.", 15).single().shortcuts)
        assertEquals(listOf(2, 3), timerOptions("Gotuj 2-3 min.").single().shortcuts)
    }

    @Test fun checkingIntervalIsNotAnotherStirringTimer() {
        val step = "Gotuj 40–60 minut, mieszając od czasu do czasu. Duś dalej, kontrolując co 10 minut."
        assertEquals("Sprawdzaj co", timerOptions(step).last().action)
    }

    @Test fun labelsDistinguishContinuationFromPerSideAndRestingTime() {
        val pie = timerOptions("Piecz 10 minut, zmniejsz temperaturę i piecz jeszcze 30–35 minut.")
        assertEquals(listOf("Piecz", "Piecz dalej"), pie.map { it.action })
        val cutlets = timerOptions("Smaż kotlety 4–5 minut z każdej strony. Dociśnij krawędź przez 2–3 minuty.")
        assertEquals(listOf("Smaż każdą stronę", "Dociśnij"), cutlets.map { it.action })
        val sauce = timerOptions("Po około 50 minutach dodaj piersi kurczaka i gotuj kolejne 30–40 minut.")
        assertEquals(listOf("Dodaj po", "Gotuj"), sauce.map { it.action })
    }

    @Test fun skipNonTimesAndNeverExtractSuffixesOfDecimalsOrBadRanges() {
        assertTrue(timerOptions("Piecz 8–10 kawałków w 150°C.").isEmpty())
        assertEquals(TimerOption("Gotuj", 90..90, true), timerOptions("Gotuj 1,5 minuty.").single())
        assertTrue(timerOptions("Gotuj 1,25 minuty.").isEmpty())
        assertTrue(timerOptions("Duś 18–10 minut.").isEmpty())
        assertTrue(timerOptions("Piecz 1441 minut.").isEmpty())
        assertEquals(90..90, timerOptions("Odstaw na 1 godzinę 30 minut.").single().range)
        assertEquals(120..180, timerOptions("Piecz 2–3 godziny.").single().range)
        assertEquals(14..14, timerOptions("Piecz do zrumienienia.", 14).single().range)
    }

    @Test fun invalidInputDisablesStart() {
        listOf("", "0", "1441", "3,5", "1a", "-3", "10000", "+15").forEach { assertNull(timerMinutes(it)) }
        assertEquals(1, timerMinutes("1"))
        assertEquals(1440, timerMinutes("1440"))
    }

    @Test fun suggestHalfwayOnlyForAnExplicitInstruction() {
        assertEquals("Potrząśnij koszem", halfwayAction("Piecz 15–20 minut, potrząsając koszem w połowie."))
        assertEquals("Potrząśnij garnkiem", halfwayAction("W połowie potrząśnij garnkiem."))
        assertEquals("Obróć", halfwayAction("Smaż 18–20 minut, obracając w połowie."))
        assertEquals("Obróć", halfwayAction("Piecz 25 minut.", "Odwróć filety w połowie czasu."))
        assertNull(halfwayAction("Potrząśnij 4 razy w trakcie pieczenia."))
        assertNull(halfwayAction("Rozgrzej urządzenie.", "Piecz 15 minut, obracając w połowie."))
    }

    @Test fun reminderUsesSelectedTimeAndSurvivesPause() {
        val running = KitchenTimer.start(3, 15, 1000L, "Obróć")
        val paused = running.toggle(101000L)
        assertFalse(paused.reminderDue(990000L))
        val resumed = paused.toggle(990000L)
        assertFalse(resumed.reminderDue(1339999L))
        assertTrue(resumed.reminderDue(1340000L))
        assertFalse(resumed.copy(reminder = null).reminderDue(1340001L))
        assertFalse(resumed.reminderDue(1790000L))
    }
}
