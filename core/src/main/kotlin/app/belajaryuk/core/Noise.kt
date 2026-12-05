package app.belajaryuk.core

import kotlin.random.Random

enum class NoiseColor { BROWN, PINK, WHITE }

// Fixed by the sound of each color, not settings: the scales give every color an RMS of about 0.2.
private const val WHITE_SCALE = 0.35f

// Paul Kellet's pink filter.
private val pinkPoles = floatArrayOf(0.99886f, 0.99332f, 0.96900f, 0.86650f, 0.55000f, -0.7616f)
private val pinkWeights = floatArrayOf(0.0555179f, 0.0750759f, 0.1538520f, 0.3104856f, 0.5329522f, -0.0168980f)
private const val PINK_DIRECT_WEIGHT = 0.5362f
private const val PINK_DELAYED_WEIGHT = 0.115926f
private const val PINK_SCALE = 0.11f

// A leaky integrator, so brown cannot drift away.
private const val BROWN_STEP = 0.02f
private const val BROWN_LEAK = 1.02f
private const val BROWN_SCALE = 3.5f

/** Mono samples in -1..1 at about the same loudness for every color; the same seed gives the same samples. */
class NoiseGenerator(val color: NoiseColor, seed: Long) {
    private val random = Random(seed)
    private val pink = FloatArray(pinkPoles.size)
    private var pinkDelayed = 0f
    private var brown = 0f

    fun fill(out: FloatArray) {
        for (i in out.indices) {
            val white = random.nextFloat() * 2 - 1
            val sample = when (color) {
                NoiseColor.WHITE -> white * WHITE_SCALE
                NoiseColor.PINK -> nextPink(white)
                NoiseColor.BROWN -> nextBrown(white)
            }
            out[i] = sample.coerceIn(-1f, 1f)
        }
    }

    private fun nextPink(white: Float): Float {
        var sum = 0f
        for (i in pink.indices) {
            pink[i] = pinkPoles[i] * pink[i] + white * pinkWeights[i]
            sum += pink[i]
        }
        val sample = (sum + pinkDelayed + white * PINK_DIRECT_WEIGHT) * PINK_SCALE
        pinkDelayed = white * PINK_DELAYED_WEIGHT
        return sample
    }

    private fun nextBrown(white: Float): Float {
        brown = (brown + BROWN_STEP * white) / BROWN_LEAK
        return brown * BROWN_SCALE
    }
}
