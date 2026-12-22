package pl.ksiazkakucharska.ui

import org.junit.Assert.*
import org.junit.Test

class StepLayoutTest {
    @Test fun galleryPagesReachEveryImage() {
        for (count in 1..8) for (width in listOf(320,600,820,960,1260)) {
            val size = framesPerPage(count, width)
            assertTrue(size in 1..3)
            val pages = (0 until count step size).flatMap { (it until minOf(it+size, count)).toList() }
            assertEquals((0 until count).toList(), pages)
        }
        assertEquals(2, framesPerPage(4,960))
        assertEquals(3, framesPerPage(3,960))
    }

    @Test fun longDirectionsAreNeverDiscarded() {
        val text = "Sprawdź kosz. Ustaw temperaturę 200°C. Ułóż filety i piecz 10 minut."
        for (limit in 1..text.length) {
            val pages = readingPages(text) { minOf(it.length, limit) }
            assertEquals(text.filterNot(Char::isWhitespace), pages.joinToString("").filterNot(Char::isWhitespace))
            assertTrue(pages.all { it.length <= limit })
        }
    }

    @Test fun ingredientPagesKeepWholeRows() {
        assertEquals(listOf("Ryż · 300 g", "Mleko · 40 ml"), readingPages("Ryż · 300 g\nMleko · 40 ml") { 17 })
    }
}
