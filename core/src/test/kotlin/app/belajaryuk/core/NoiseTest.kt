package app.belajaryuk.core

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SIMULATED_SECONDS = 600
private const val CHUNK = 4410

class NoiseTest {
    private class Stats {
        var samples = 0L
        var outOfRange = 0L
        var clamped = 0L
        var sum = 0.0
        var squares = 0.0
        var lagProducts = 0.0
        var worstBlockMean = 0.0
        val rms get() = sqrt(squares / samples)
        val r1 get() = lagProducts / squares // every color has a mean of about zero
    }

    // One pass per color, shared by the tests: 10 minutes is 26 million samples.
    private companion object {
        val stats: Map<NoiseColor, Stats> by lazy { NoiseColor.entries.associateWith(::measure) }

        fun measure(color: NoiseColor): Stats {
            val generator = NoiseGenerator(color, 1)
            val chunk = FloatArray(CHUNK)
            val result = Stats()
            var blockSum = 0.0
            var blockSamples = 0
            var previous = 0.0
            repeat(SIMULATED_SECONDS * CoreConfig.NOISE_SAMPLE_RATE / CHUNK) {
                generator.fill(chunk)
                for (sample in chunk) {
                    val x = sample.toDouble()
                    if (!(abs(x) <= 1.0)) result.outOfRange++
                    if (abs(x) == 1.0) result.clamped++
                    result.samples++
                    result.sum += x
                    result.squares += x * x
                    result.lagProducts += x * previous
                    previous = x
                    blockSum += x
                    if (++blockSamples == CoreConfig.NOISE_SAMPLE_RATE) {
                        result.worstBlockMean = maxOf(result.worstBlockMean, abs(blockSum / blockSamples))
                        blockSum = 0.0
                        blockSamples = 0
                    }
                }
            }
            return result
        }
    }

    @Test fun everyColorStaysInRangeForTenMinutes() {
        stats.forEach { (color, s) ->
            assertEquals(0L, s.outOfRange, "$color")
            val share = s.clamped.toDouble() / s.samples
            assertTrue(share < 1e-4, "$color clamped share=$share")
        }
    }

    @Test fun noColorDrifts() {
        stats.forEach { (color, s) ->
            assertTrue(s.worstBlockMean < 0.1, "$color worst 1 s mean=${s.worstBlockMean}")
        }
    }

    @Test fun colorsAreAboutEquallyLoud() {
        stats.forEach { (color, s) -> assertTrue(s.rms in 0.15..0.25, "$color rms=${s.rms}") }
    }

    @Test fun colorsHaveTheirShape() {
        val white = stats.getValue(NoiseColor.WHITE).r1
        val pink = stats.getValue(NoiseColor.PINK).r1
        val brown = stats.getValue(NoiseColor.BROWN).r1
        assertTrue(abs(white) < 0.02, "WHITE r1=$white")
        assertTrue(pink in 0.7..0.9, "PINK r1=$pink")
        assertTrue(brown > 0.95, "BROWN r1=$brown")
    }

    @Test fun filterStateCarriesAcrossFills() {
        for (color in listOf(NoiseColor.BROWN, NoiseColor.PINK)) {
            val whole = FloatArray(200).also { NoiseGenerator(color, 7).fill(it) }
            val generator = NoiseGenerator(color, 7)
            val first = FloatArray(100).also(generator::fill)
            val second = FloatArray(100).also(generator::fill)
            assertTrue(whole.contentEquals(first + second), "$color")
        }
    }

    @Test fun sameSeedSameSamples() {
        fun samples(seed: Long) = FloatArray(CHUNK).also { NoiseGenerator(NoiseColor.BROWN, seed).fill(it) }
        assertTrue(samples(7).contentEquals(samples(7)))
        assertFalse(samples(7).contentEquals(samples(8)))
    }
}
