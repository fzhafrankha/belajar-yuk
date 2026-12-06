package app.belajaryuk.core

/** [OTHER] is a curriculum the app has no catalogue for; it scores 0..100 like Merdeka. */
enum class Track { MERDEKA, IGCSE, ALEVEL, OTHER }

// A fixed approximation (each grade is the midpoint of a 10-point band), not the official Pearson
// boundaries, which change per exam series. Best grade first: ties in toLabel go to the higher grade.
private val GRADE_BANDS: Map<Track, List<Pair<String, Double>>> = mapOf(
    Track.IGCSE to listOf("9" to 95.0, "8" to 85.0, "7" to 75.0, "6" to 65.0, "5" to 55.0, "4" to 45.0, "3" to 35.0, "2" to 25.0, "1" to 15.0),
    Track.ALEVEL to listOf("A*" to 95.0, "A" to 85.0, "B" to 75.0, "C" to 65.0, "D" to 55.0, "E" to 45.0),
)

private const val MAX_PERCENT = 100.0

// Digits with an optional decimal part of at most SCORE_DECIMALS digits; no sign, exponent, suffix or hex, which toDoubleOrNull would take.
private val PLAIN_NUMBER = Regex("""\d+([.,]\d{1,${CoreConfig.SCORE_DECIMALS}})?""")

/** Scores are stored as percent 0..100; IGCSE and A Level letter/number grades map to band midpoints. */
object GradeScale {
    /** A typed percent 0..100: plain digits with a dot or comma decimal, whatever the track. Null otherwise. */
    fun parsePercent(input: String): Double? =
        PLAIN_NUMBER.matchEntire(input.trim())?.value?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it in 0.0..MAX_PERCENT }

    /** Grades the user can pick, best first. Empty for Merdeka and Other, which take a typed number. */
    fun labels(track: Track): List<String> = GRADE_BANDS[track].orEmpty().map { it.first }

    /** Null when [input] is not a valid score or grade for [track]; typed scores are plain digits, with a dot or comma decimal. */
    fun toPercent(track: Track, input: String): Double? {
        val bands = GRADE_BANDS[track] ?: return parsePercent(input)
        val text = input.trim()
        return bands.firstOrNull { it.first == text }?.second
    }

    /** [percent] is clamped to 0..100 and NaN counts as 0, so the result is always the lowest label or higher. */
    fun toLabel(track: Track, percent: Double): String {
        val clamped = if (percent.isNaN()) 0.0 else percent.coerceIn(0.0, MAX_PERCENT)
        val bands = GRADE_BANDS[track] ?: return Math.round(clamped).toString()
        return bands.minBy { Math.abs(it.second - clamped) }.first
    }
}
