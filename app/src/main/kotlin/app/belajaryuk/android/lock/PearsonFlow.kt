package app.belajaryuk.android.lock

/**
 * The past-paper pages to keep drawn: from the first one on screen ([first]..[last]) to the one after the last, so
 * scrolling down finds it ready. Never more than [maxCached], so a page bitmap off screen is let go; inputs out of
 * range are clamped, and an empty document keeps nothing.
 */
fun pagesToKeep(first: Int, last: Int, pageCount: Int, maxCached: Int): IntRange {
    if (pageCount <= 0 || maxCached <= 0) return IntRange.EMPTY
    val start = first.coerceIn(0, pageCount - 1)
    val end = (maxOf(start, last) + 1).coerceAtMost(pageCount - 1)
    return start..minOf(end, start + maxCached - 1)
}
