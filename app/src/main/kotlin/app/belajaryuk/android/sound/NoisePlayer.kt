package app.belajaryuk.android.sound

import android.content.Context
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.NoiseColor
import app.belajaryuk.core.NoiseGenerator
import java.time.Duration

private const val FLOAT_BYTES = 4
private const val NOISE_STOP_TRIES = 5
private const val WAKE_LOCK_TAG = "belajaryuk:noise"

/** Mono float samples for [bufferMs], never below the platform's [minBufferBytes]. */
internal fun noiseBufferBytes(minBufferBytes: Int, sampleRate: Int, bufferMs: Int): Int =
    maxOf(minBufferBytes, sampleRate * bufferMs / 1000 * FLOAT_BYTES)

/**
 * Generated noise through an AudioTrack owned by one daemon thread per play. Call it on the main thread,
 * where [onFailure] also runs; the main thread never waits for the noise thread.
 */
class NoisePlayer(context: Context, private val onFailure: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val wakeLock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
        .apply { setReferenceCounted(false) }
    private var current: Run? = null

    // Read by the noise thread between chunks.
    @Volatile private var gain = 1f

    /** Keeps a run of the same color; another color stops the old thread and starts a new one. */
    fun play(color: NoiseColor, gain: Float, wakeFor: Duration) {
        this.gain = gain
        // Not reference counted: a second acquire only moves the timeout.
        wakeLock.acquire(wakeFor.toMillis() + CoreConfig.SOUND_WAKE_LOCK_MARGIN_MS)
        if (current?.color == color) return
        current?.halt()
        current = Run(color).also { it.start() }
    }

    fun setGain(gain: Float) {
        this.gain = gain
    }

    fun pause() {
        current?.halt()
        current = null
        wakeLock.release()
    }

    fun release() = pause()

    private fun failed(run: Run) {
        // A run that was stopped or replaced is not this player's failure.
        if (current !== run) return
        current = null
        wakeLock.release()
        try {
            onFailure()
        } catch (_: RuntimeException) {
            // Sound trouble never reaches the lock.
        }
    }

    private inner class Run(val color: NoiseColor) : Thread("noise") {
        // Both volatile, written before the other is read on each side: halt() or the thread always sees the other.
        @Volatile private var stopped = false
        @Volatile private var track: AudioTrack? = null

        init {
            isDaemon = true
        }

        /** From the main thread: never joins, only makes a blocked write return. */
        fun halt() {
            stopped = true
            interrupt { it.pause() }
            stopLater(NOISE_STOP_TRIES)
        }

        // A pause landing just as write() starts waiting, or before a starved thread gets there, can be missed;
        // a later stop interrupts it again. Capped: nothing clears this Handler.
        private fun stopLater(tries: Int) {
            main.postDelayed(
                {
                    interrupt { it.stop() }
                    if (tries > 1 && isAlive) stopLater(tries - 1)
                },
                CoreConfig.NOISE_CHUNK_MS.toLong(),
            )
        }

        private fun interrupt(call: (AudioTrack) -> Unit) {
            try {
                track?.let(call)
            } catch (_: IllegalStateException) {
                // Not initialized, or the thread has just released it.
            }
        }

        override fun run() {
            try {
                try {
                    stream()
                } finally {
                    track?.release()
                }
            } catch (_: Throwable) {
                // Errors too: one uncaught on this thread would kill the lock's process.
                if (!stopped) main.post { failed(this@Run) }
            }
        }

        private fun stream() {
            val rate = CoreConfig.NOISE_SAMPLE_RATE
            val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
            check(min > 0) { "no noise buffer size: $min" }
            val t = AudioTrack.Builder()
                .setAudioAttributes(mediaAttributes())
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(noiseBufferBytes(min, rate, CoreConfig.NOISE_BUFFER_MS))
                .build()
            // Published before the state check, so a half-built track is still released.
            track = t
            check(t.state == AudioTrack.STATE_INITIALIZED) { "noise track not initialized" }
            val generator = NoiseGenerator(color, System.nanoTime())
            val chunk = FloatArray(rate * CoreConfig.NOISE_CHUNK_MS / 1000)
            var applied = gain
            t.setVolume(applied)
            if (stopped) return
            t.play()
            while (!stopped) {
                if (gain != applied) {
                    applied = gain
                    t.setVolume(applied)
                }
                generator.fill(chunk)
                val written = t.write(chunk, 0, chunk.size, AudioTrack.WRITE_BLOCKING)
                // Short or negative after halt() is the pause working, not an error.
                check(written >= 0 || stopped) { "noise write failed: $written" }
            }
        }
    }
}
