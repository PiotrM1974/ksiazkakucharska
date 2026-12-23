package pl.ksiazkakucharska.ui

import java.io.Serializable
import java.math.BigDecimal

internal data class KitchenTimer(
    val step: Int,
    val deadline: Long?,
    val pausedMs: Long = 0L,
    val reminder: String? = null,
    val halfwayMs: Long = 0L,
    val initialSeconds: Int = 0,
) : Serializable {
    fun remaining(now: Long) = (deadline?.minus(now) ?: pausedMs).coerceAtLeast(0L)
    fun seconds(now: Long) = (remaining(now) + 999L) / 1000L
    fun toggle(now: Long) = if (deadline == null) copy(deadline = now + pausedMs, pausedMs = 0L)
        else copy(deadline = null, pausedMs = remaining(now))

    fun reminderDue(now: Long) = reminder != null && remaining(now) in 1L..halfwayMs

    companion object {
        fun start(step: Int, minutes: Int, now: Long, reminder: String?): KitchenTimer {
            require(minutes in 1..1440)
            return startSeconds(step, minutes * 60, now, reminder)
        }

        fun startSeconds(step: Int, seconds: Int, now: Long, reminder: String?): KitchenTimer {
            require(seconds in 1..86400)
            val duration = seconds * 1000L
            return KitchenTimer(step, now + duration, reminder = reminder, halfwayMs = duration / 2, initialSeconds = seconds)
        }
    }
}

internal fun positiveQuantity(text: String): BigDecimal? = text.trim()
    .takeIf { it.matches(Regex("""[0-9]{1,9}([.,][0-9]{1,6})?""")) }
    ?.replace(',', '.')?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }

internal fun validServings(text: String) = text.toIntOrNull()?.takeIf { it in 1..99 }

internal fun timerMinutes(text: String) = text.takeIf { it.all(Char::isDigit) }
    ?.toIntOrNull()?.takeIf { it in 1..1440 }

internal data class TimerOption(val action: String, val range: IntRange, val inSeconds: Boolean = false) {
    val unit get() = if (inSeconds) "s" else "min"
    val firstSeconds get() = range.first * if (inSeconds) 1 else 60
    val fixed get() = range.first == range.last
    val label get() = if (fixed) "${range.first} $unit" else "${range.first}–${range.last} $unit"
    val shortcuts get() = listOf(range.first, (range.first + range.last + 1) / 2, range.last).distinct()
}

private const val minutesUnit = """min(?:ut(?:a|y|ę|ach)?|ucie)?(?!\p{L})"""
private val timePattern = Regex(
    """(?<![.,–—-])\b(\d{1,4}(?:[.,]5)?)(?:\s*[-–—]\s*(\d{1,4}(?:[.,]5)?))?\s*""" +
        """(?:$minutesUnit|godz(?:in(?:a|y|ę|ach)?)?(?!\p{L})(?:\s+(?:i\s+)?(\d{1,2})\s*$minutesUnit)?)""",
    RegexOption.IGNORE_CASE,
)

// Keep each stage in instruction order, even when both sides take the same time.
internal fun timerOptions(text: String, duration: Int? = null): List<TimerOption> = buildList {
    var previousEnd = 0
    for (match in timePattern.findAll(text)) {
        val before = text.substring(previousEnd, match.range.first).trim().lowercase()
        previousEnd = match.range.last + 1
        val multiplier = if (match.value.contains("godz", ignoreCase = true)) 60 else 1
        val extra = match.groups[3]?.value?.toInt() ?: 0
        val fractional = match.groupValues.take(3).drop(1).any { ',' in it || '.' in it }
        if (fractional && multiplier != 1) continue
        val factor = if (fractional) 60 else multiplier
        fun parse(value: String) = (value.replace(',', '.').toDouble() * factor).toInt()
        val first = parse(match.groupValues[1]) + extra
        val last = match.groups[2]?.value?.let(::parse) ?: first
        val limit = if (fractional) 86400 else 1440
        if (extra >= 60 || first !in 1..limit || last !in first..limit) continue
        val after = text.substring(previousEnd).trimStart().lowercase()
        val action = when {
            "studź" in before && "budyń" in before -> "Studź budyń"
            "schłódź" in before && "blaty" in before -> "Schłódź ciasto"
            after.startsWith("każdy blat") -> "Piecz blat"
            else -> timerAction(before, after)
        }
        val repeat = lastOrNull()?.action == action && action in listOf("Piecz", "Smaż", "Gotuj", "Duś", "Ubijaj")
        add(TimerOption(if (repeat) "$action dalej" else action, first..last, fractional))
    }
    if (isEmpty() && duration != null && duration in 1..1440) add(TimerOption("Minutnik", duration..duration))
}

internal fun timerRange(text: String) = timerOptions(text).firstOrNull()?.takeUnless { it.fixed || it.inSeconds }?.range

private val actionPattern = Regex(
    """\b(piecz|podpiecz|dopiekaj|dopiecz|smaż|podsmaż|obsmaż|zasmażaj|praż|zapiekaj|gotuj|ugotuj|obgotuj|duś|odstaw|pozostaw|wyrabiaj|""" +
        """zagnieć|paruj|grilluj|wytapiaj|podgrzewaj|dociśnij|ubij|ubijaj|mieszaj|marynuj|schładzaj|schłodź|schłódź|studź|ostudź|wystudź|chłodź|blanszuj|zblanszuj)(?!\p{L})"""
)

private fun timerAction(before: String, after: String): String = when {
    after.startsWith("z każdej strony") && "obsmaż" in before -> "Obsmaż każdą stronę"
    before == "do" -> "Do"
    after.startsWith("dla średniego") -> "Średnio wypieczone"
    after.startsWith("dla dobrze wypieczonego") -> "Dobrze wypieczone"
    after.startsWith("łącznie") -> "Łącznie"
    "odpocznij" in before -> "Odstaw ciasto"
    "wyjmij kaczkę z lodówki" in before -> "Przed pieczeniem"
    "namocz ryż i poha" in before -> "Namocz ryż"
    "namocz urad dal" in before -> "Namocz soczewicę"
    "bez kurczaka źródło" in before -> "Bez kurczaka"
    "mocz ptaka" in before -> "Namocz"
    "albo kurę" in before -> "Gotuj kurę"
    "jajka na twardo przez" in before -> "Gotuj jajka"
    "truskawkową warstwę" in before -> "Truskawkowa"
    "cytrynową i chłodź" in before -> "Cytrynowa"
    "agrestową przez" in before -> "Agrestowa"
    "maksymalnie" in before -> "Maksymalnie"
    before.endsWith("na") && (after.startsWith("do lodówki") ||
        (after.startsWith("włóż") && "do lodówki" in after.substringBefore('.'))) -> "Schłódź"
    before.endsWith("łącznie około") || before.endsWith("łącznie") -> "Łącznie"
    before.endsWith("na ostatnie") -> "Ostatnie"
    before.endsWith(" co") -> when {
        "kontrolując" in before || "sprawdzaj" in before -> "Sprawdzaj co"
        "obrac" in before -> "Obracaj co"
        "miesz" in before || after.startsWith("zamieszaj") -> "Mieszaj co"
        else -> "Sprawdzaj co"
    }
    after.startsWith("z każdej strony") && "smaż" in before -> "Smaż każdą stronę"
    before.endsWith("po około") || before.endsWith(" po") || before == "po" -> when {
        after.startsWith("dodaj") -> "Dodaj po"
        "obrac" in before || after.startsWith("obróć") || after.startsWith("odwróć") -> "Obróć po"
        "dopiekaj" in before -> "Dopiecz"
        else -> "Sprawdź po"
    }
    "jeśli mrożone" in before -> "Piecz mrożone"
    "odwróć" in before || "przewróć" in before || after.startsWith("z drugiej") -> "Druga strona"
    "ręcznie" in before -> "Wyrabiaj ręcznie"
    "mikserem" in before && "wyrabiaj" in before -> "Wyrabiaj mikserem"
    "schłodzić i pozostawić" in before -> "Schłódź"
    "zwiększ ponownie" in before && "dopiec" in after -> "Dopiecz"
    "program bake" in before || "do piekarnika" in before -> "Piecz"
    else -> when (val verb = actionPattern.findAll(before).lastOrNull()?.value) {
        "dopiekaj" -> "Dopiecz"
        null -> "Minutnik"
        else -> verb.replaceFirstChar { it.uppercase() }
    }
}

internal fun halfwayAction(text: String, nextInstruction: String? = null): String? {
    val next = nextInstruction.orEmpty().trim().lowercase().substringBefore('.')
    val instruction = when {
        text.contains("w połowie", ignoreCase = true) -> text.lowercase()
        "w połowie" in next && listOf("w połowie", "potrząśnij", "odwróć", "obróć").any(next::startsWith) -> next
        else -> return null
    }
    return when {
        "obróć" in instruction && "przemieszaj cebulę" in instruction -> "Obróć kiełbasy i przemieszaj cebulę"
        "potrzą" in instruction && "garnkiem" in instruction -> "Potrząśnij garnkiem"
        "potrzą" in instruction && "kosz" in instruction -> "Potrząśnij koszem"
        "potrzą" in instruction -> "Potrząśnij"
        "w połowie sprawdź" in instruction -> "Sprawdź potrawę"
        "bez obracania" in instruction || "nie obracaj" in instruction -> null
        "obrac" in instruction || "obróć" in instruction || "odwróć" in instruction -> "Obróć"
        else -> null
    }
}
