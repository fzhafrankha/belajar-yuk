package app.belajaryuk.core

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** [OTHER] is a curriculum the app has no catalogue for; it scores on the scale the person picks, 0..100 by default. */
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
private val CUSTOM_NUMBER = Regex("""\d{1,${CoreConfig.MAX_SCALE_DIGITS}}([.,]\d{1,${CoreConfig.SCORE_DECIMALS}})?""")
private val MAX_CUSTOM = Math.pow(10.0, CoreConfig.MAX_SCALE_DIGITS.toDouble())

private fun plainNumber(input: String, pattern: Regex = PLAIN_NUMBER): Double? =
    pattern.matchEntire(input.trim())?.value?.replace(',', '.')?.toDoubleOrNull()

private fun clampPercent(percent: Double): Double = if (percent.isNaN()) 0.0 else percent.coerceIn(0.0, MAX_PERCENT)

/**
 * A grading scale as stored with an Other subject: a typed number from [min] to [max] when [labels] is empty, else
 * the [labels], best first. Use [GradeScale.of] to read it; a bad one reads as null.
 */
data class ScaleSpec(
    val min: Double = 0.0,
    val max: Double = MAX_PERCENT,
    val higherIsBetter: Boolean = true,
    val labels: List<String> = emptyList(),
)

data class ScalePreset(val id: String, val name: Bilingual, val spec: ScaleSpec)

enum class CustomScaleError { MIN_NOT_A_NUMBER, MAX_NOT_A_NUMBER, MIN_NOT_BELOW_MAX }

/** How scores are typed and shown. Everything is stored as a percent 0..100, where a higher percent is always better. */
sealed interface ScoreScale {
    /** Grades to pick, best first; empty for a scale that takes a typed number. */
    val labels: List<String>

    /** Percent: the narrowest half-width a forecast range is shown with. */
    val minHalfWidth: Double

    /** Null when [input] is not a valid score on this scale; typed numbers are plain digits with a dot or comma decimal. */
    fun toPercent(input: String): Double?

    /** As shown on Home and the chart. [percent] is clamped to 0..100 and NaN counts as 0, so it is never below the worst. */
    fun toLabel(percent: Double, locale: Locale = Locale.ROOT): String

    /** As typed: a grade, or the number with at most [CoreConfig.SCORE_DECIMALS] decimals. */
    fun toExact(percent: Double, locale: Locale = Locale.ROOT): String
}

data class NumericScale(val min: Double, val max: Double, val higherIsBetter: Boolean) : ScoreScale {
    override val labels: List<String> get() = emptyList()
    override val minHalfWidth: Double get() = CoreConfig.FORECAST_MIN_HALF_WIDTH

    /** Wide scales show whole numbers, as 0-100 always has; narrow ones keep decimals so 3.5 is not shown as 4. */
    val wholeNumbers: Boolean get() = max - min >= CoreConfig.WHOLE_NUMBER_SPAN

    // 0-100 is kept exact, so it parses and shows as it did before scales existed.
    private val isPercent get() = min == 0.0 && max == MAX_PERCENT && higherIsBetter

    /** The number on this scale for [percent], clamped like [toLabel]. */
    fun fromPercent(percent: Double): Double {
        val clamped = clampPercent(percent)
        if (isPercent) return clamped
        val span = (max - min) * clamped / MAX_PERCENT
        return if (higherIsBetter) min + span else max - span
    }

    override fun toPercent(input: String): Double? {
        val value = plainNumber(input)?.takeIf { it in min..max } ?: return null
        if (isPercent) return value
        val share = (if (higherIsBetter) value - min else max - value) / (max - min)
        return (share * MAX_PERCENT).coerceIn(0.0, MAX_PERCENT)
    }

    override fun toLabel(percent: Double, locale: Locale): String =
        if (wholeNumbers) Math.round(fromPercent(percent)).toString() else GradeScale.format(fromPercent(percent), locale)

    override fun toExact(percent: Double, locale: Locale): String = GradeScale.format(fromPercent(percent), locale)
}

/** [bands] are each grade and its percent, best first. */
data class LabelledScale(val bands: List<Pair<String, Double>>, override val minHalfWidth: Double) : ScoreScale {
    override val labels: List<String> get() = bands.map { it.first }

    override fun toPercent(input: String): Double? = input.trim().let { text -> bands.firstOrNull { it.first == text }?.second }

    override fun toLabel(percent: Double, locale: Locale): String = clampPercent(percent).let { p -> bands.minBy { Math.abs(it.second - p) }.first }

    override fun toExact(percent: Double, locale: Locale): String = toLabel(percent, locale)
}

/** Scores are stored as percent 0..100; IGCSE and A Level letter/number grades map to band midpoints. */
object GradeScale {
    val PERCENT = NumericScale(0.0, MAX_PERCENT, true)

    /** What an Other subject can pick, the default first. */
    val PRESETS: List<ScalePreset> = listOf(
        ScalePreset("percent", Bilingual("Persen 0–100", "Percent 0–100"), ScaleSpec()),
        ScalePreset("gpa4", Bilingual("IPK 0–4", "GPA 0–4"), ScaleSpec(0.0, 4.0, true)),
        ScalePreset("letters", Bilingual("Huruf A, B, C, D, F", "Letters A, B, C, D, F"), ScaleSpec(labels = listOf("A", "B", "C", "D", "F"))),
        ScalePreset(
            "letters_plus",
            Bilingual("Huruf A+ sampai F", "Letters A+ to F"),
            ScaleSpec(labels = listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F")),
        ),
        ScalePreset("ib", Bilingual("IB 1–7", "IB 1–7"), ScaleSpec(labels = (7 downTo 1).map(Int::toString))),
        ScalePreset("ap", Bilingual("AP 1–5", "AP 1–5"), ScaleSpec(labels = (5 downTo 1).map(Int::toString))),
        ScalePreset("germany", Bilingual("Jerman 1–6 (1 terbaik)", "Germany 1–6 (1 is best)"), ScaleSpec(1.0, 6.0, false)),
        ScalePreset("france", Bilingual("Prancis dan Belgia 0–20", "France and Belgium 0–20"), ScaleSpec(0.0, 20.0, true)),
        ScalePreset("points10", Bilingual("Poin 0–10", "Points 0–10"), ScaleSpec(0.0, 10.0, true)),
    )

    /** The scale of [track]; only Other takes [spec], and a missing or bad one means 0..100. */
    fun of(track: Track, spec: ScaleSpec? = null): ScoreScale {
        GRADE_BANDS[track]?.let { return LabelledScale(it, CoreConfig.GRADE_HALF_BAND) }
        return if (track == Track.OTHER) spec?.let(::of) ?: PERCENT else PERCENT
    }

    /**
     * Null when [spec] is unusable: a number scale needs finite min < max, at most [CoreConfig.MAX_SCALE_DIGITS] digits and
     * no sign; labels need 2 to [CoreConfig.MAX_SCALE_LABELS] distinct, short, non-blank ones. A label of n is the
     * midpoint of its band of 100/n points.
     */
    fun of(spec: ScaleSpec): ScoreScale? {
        val labels = spec.labels
        if (labels.isEmpty()) {
            val ok = spec.min.isFinite() && spec.max.isFinite() && spec.min >= 0.0 && spec.max < MAX_CUSTOM && spec.min < spec.max
            return if (ok) NumericScale(spec.min, spec.max, spec.higherIsBetter) else null
        }
        val ok = labels.size in 2..CoreConfig.MAX_SCALE_LABELS && labels.toSet().size == labels.size &&
            labels.all { it.isNotBlank() && it == it.trim() && it.length <= CoreConfig.MAX_SCALE_LABEL_CHARS }
        if (!ok) return null
        val n = labels.size
        val bands = labels.mapIndexed { i, label -> label to MAX_PERCENT * (n - 1 - i + 0.5) / n }
        return LabelledScale(bands, MAX_PERCENT / n / 2)
    }

    /** The first problem with a typed custom scale, or null when [min] and [max] make one. */
    fun customScaleError(min: String, max: String): CustomScaleError? {
        val low = plainNumber(min, CUSTOM_NUMBER) ?: return CustomScaleError.MIN_NOT_A_NUMBER
        val high = plainNumber(max, CUSTOM_NUMBER) ?: return CustomScaleError.MAX_NOT_A_NUMBER
        return if (low < high) null else CustomScaleError.MIN_NOT_BELOW_MAX
    }

    fun customScale(min: String, max: String, higherIsBetter: Boolean): ScaleSpec? =
        if (customScaleError(min, max) != null) null
        else ScaleSpec(plainNumber(min, CUSTOM_NUMBER)!!, plainNumber(max, CUSTOM_NUMBER)!!, higherIsBetter)

    /** [value] with the [locale]'s decimal separator, at most [CoreConfig.SCORE_DECIMALS] decimals, no exponent and no trailing zeros. */
    fun format(value: Double, locale: Locale): String =
        DecimalFormat(NUMBER_PATTERN, DecimalFormatSymbols(locale)).apply { roundingMode = RoundingMode.HALF_UP }.format(value)

    private val NUMBER_PATTERN = "0." + "#".repeat(CoreConfig.SCORE_DECIMALS)

    /** A typed percent 0..100: plain digits with a dot or comma decimal, whatever the track. Null otherwise. */
    fun parsePercent(input: String): Double? = PERCENT.toPercent(input)

    /** Grades the user can pick, best first. Empty for Merdeka and Other, which take a typed number. */
    fun labels(track: Track): List<String> = of(track).labels

    /** Null when [input] is not a valid score or grade for [track]; typed scores are plain digits, with a dot or comma decimal. */
    fun toPercent(track: Track, input: String): Double? = of(track).toPercent(input)

    /** [percent] is clamped to 0..100 and NaN counts as 0, so the result is always the lowest label or higher. */
    fun toLabel(track: Track, percent: Double): String = of(track).toLabel(percent)
}
