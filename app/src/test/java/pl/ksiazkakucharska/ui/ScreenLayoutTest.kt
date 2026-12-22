package pl.ksiazkakucharska.ui

import org.junit.Assert.*
import org.junit.Test

class ScreenLayoutTest {
    @Test fun tabletReflowsAfterRotation() {
        val portrait = ScreenLayout(600f, 1006f, 1f)
        val landscape = ScreenLayout(1006f, 600f, 1f)
        assertEquals(2, portrait.columns)
        assertTrue(portrait.stackedTimer)
        assertFalse(portrait.wide)
        assertEquals(4, landscape.columns)
        assertTrue(landscape.wide)
        assertFalse(landscape.stackedTimer)
    }

    @Test fun phoneLandscapeLeavesRoomForPhotos() {
        val phone = ScreenLayout(568f, 320f, 1.25f)
        assertTrue(phone.topIcons)
        assertTrue(phone.compactButtons)
        assertTrue(phone.compactTimer)
        assertFalse(phone.stackedTimer)
    }

    @Test fun largerTypeNeverAddsColumns() {
        for (width in listOf(320f, 360f, 480f, 600f, 800f, 1024f, 1280f, 1920f)) {
            val layouts = listOf(1f, 1.15f, 1.3f, 1.5f, 2f).map { ScreenLayout(width, 720f, it) }
            assertTrue(layouts.zipWithNext().all { (a,b) -> a.columns >= b.columns })
            assertTrue(layouts.all { it.columns == 1 || it.readingWidth / it.columns >= 240 })
        }
    }

    @Test fun imageBudgetDependsOnHardware() {
        assertEquals(8 shl 20, coverBudget(128L shl 20))
        assertEquals(24 shl 20, coverBudget(1024L shl 20))
        assertEquals(720, photoTarget(1600, 1340, true))
        assertEquals(1340, photoTarget(1600, 1340, false))
        assertEquals(256, photoTarget(256, 1340, false))
    }
}
