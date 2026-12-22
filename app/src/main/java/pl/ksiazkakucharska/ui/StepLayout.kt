package pl.ksiazkakucharska.ui

/** Keep pages balanced, so four photographs on a wide display appear as two pairs. */
internal fun framesPerPage(count: Int, availableWidth: Int): Int = when {
    availableWidth < 610 || count < 2 -> 1
    availableWidth < 870 || count == 4 -> 2
    else -> 3
}

/** Break at an ingredient, sentence or word, keeping every non-space character.
 * The layout engine supplies the actual last line that fits the available height. */
internal fun readingPages(text: String, fitEnd: (String) -> Int): List<String> {
    val result = mutableListOf<String>()
    var rest = text.trim()
    while (rest.isNotEmpty()) {
        val end = fitEnd(rest).coerceIn(1, rest.length)
        if (end == rest.length) {
            result += rest
            break
        }
        val portion = rest.take(end)
        val line = portion.lastIndexOf('\n') + 1
        val sentence = portion.lastIndexOf(". ") + 1
        val word = portion.indexOfLast(Char::isWhitespace) + 1
        val cut = when {
            line > 0 -> line
            sentence > end / 2 -> sentence
            word > 0 -> word
            else -> end
        }
        result += rest.take(cut).trimEnd()
        rest = rest.drop(cut).trimStart()
    }
    return result.ifEmpty { listOf("") }
}
