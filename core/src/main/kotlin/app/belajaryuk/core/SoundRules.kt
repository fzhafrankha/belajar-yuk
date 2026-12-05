package app.belajaryuk.core

enum class SoundSource { FILES, AMBIENCE, NOISE }

enum class RepeatMode { OFF, ALL, ONE }

enum class FocusChange { GAIN, LOSS, LOSS_TRANSIENT, BECOMING_NOISY }

data class AudioPick(val uri: String, val folder: Boolean)

/** Which sources are sounding, and which wait for audio focus to come back. */
data class SoundBoard(val playing: Set<SoundSource> = emptySet(), val resumeOnGain: Set<SoundSource> = emptySet()) {
    val holdsFocus: Boolean get() = playing.isNotEmpty() || resumeOnGain.isNotEmpty()

    fun play(source: SoundSource): SoundBoard = copy(playing = playing + source)

    fun pause(source: SoundSource): SoundBoard = SoundBoard(playing - source, resumeOnGain - source)

    fun on(change: FocusChange): SoundBoard = when (change) {
        FocusChange.GAIN -> SoundBoard(playing + resumeOnGain)
        FocusChange.LOSS_TRANSIENT -> SoundBoard(resumeOnGain = resumeOnGain + playing)
        FocusChange.LOSS, FocusChange.BECOMING_NOISY -> SoundBoard()
    }
}

/** Squared, so the lower half of a volume slider is not almost as loud as the top. */
fun volumeGain(volume: Int): Float {
    val level = volume.coerceIn(0, 100) / 100f
    return level * level
}

fun RepeatMode.next(): RepeatMode = RepeatMode.entries[(ordinal + 1) % RepeatMode.entries.size]

/** [failuresInRow] counts this failure; true = try the next track, false = give up on files. */
fun skipAfterError(failuresInRow: Int, tracks: Int): Boolean = failuresInRow < tracks
