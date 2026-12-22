package pl.ksiazkakucharska.ui

/** Dimensions in dp, after subtracting cutouts. Keep touch targets independent of font size. */
internal data class ScreenLayout(val width: Float, val height: Float, val fontScale: Float) {
    val readingWidth = width / fontScale.coerceAtLeast(1f)
    val short = height < 420f
    val wide = readingWidth >= 900f
    val topIcons = !wide && short && width >= 480f
    val columns = when {
        readingWidth >= 1000 -> 4
        readingWidth >= 740 -> 3
        readingWidth >= 480 -> 2
        else -> 1
    }
    val stackedTimer = !short && readingWidth < 800f
    val compactTimer = if (stackedTimer) readingWidth < 380f else readingWidth < 620f
    val compactButtons = readingWidth < 350f || (short && readingWidth < 760f)
}

internal fun coverBudget(heap: Long): Int =
    (heap / 16).coerceIn(2L * 1024 * 1024, 24L * 1024 * 1024).toInt()

internal fun photoTarget(requested: Int, screenPixels: Int, lowRam: Boolean): Int =
    minOf(requested, screenPixels.coerceAtLeast(256), if (lowRam) 720 else 1800)
