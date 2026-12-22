package pl.ksiazkakucharska.domain.photo

internal enum class PhotoAction { SAVE, REMOVE, SEND }

/** A system result is bound to the current screen instance and exactly one action. */
internal class PhotoApproval(private val now: () -> Long) {
    private var requested: PhotoAction? = null
    private var approved: PhotoAction? = null
    private var deadline = 0L

    @Synchronized fun begin(action: PhotoAction) {
        requested = action
        approved = null
        deadline = now() + 90_000
    }

    @Synchronized fun finish(ok: Boolean): Boolean {
        approved = requested?.takeIf { ok && now() <= deadline }
        requested = null
        return approved != null
    }

    @Synchronized fun consume(action: PhotoAction): Boolean {
        val valid = approved == action && now() <= deadline
        approved = null
        return valid
    }
}

internal object PhotoBudget {
    const val LIMIT = 5
    fun reserve(previous: List<Long>, now: Long): List<Long>? {
        if (previous.any { it > now || now - it < 30_000 }) return null
        val recent = previous.filter { now - it < 86_400_000 }
        return if (recent.size < LIMIT) recent + now else null
    }
}
