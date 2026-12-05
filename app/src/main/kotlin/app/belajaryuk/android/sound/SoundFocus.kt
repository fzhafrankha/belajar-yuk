package app.belajaryuk.android.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import app.belajaryuk.core.FocusChange

/** Ducking is left out: with setWillPauseWhenDucked(false) Android lowers the volume itself. */
internal fun focusChangeOf(code: Int): FocusChange? = when (code) {
    AudioManager.AUDIOFOCUS_GAIN -> FocusChange.GAIN
    AudioManager.AUDIOFOCUS_LOSS -> FocusChange.LOSS
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> FocusChange.LOSS_TRANSIENT
    else -> null
}

/** Shared by the focus request and the noise track, so Android treats both as the same music. */
internal fun mediaAttributes(): AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

/**
 * The one owner of audio focus and of the "becoming noisy" receiver. Call it on [handler]'s thread,
 * where [onChange] also runs. Never throws.
 */
class SoundFocus(private val context: Context, private val handler: Handler, private val onChange: (FocusChange) -> Unit) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(mediaAttributes())
        .setWillPauseWhenDucked(false)
        .setAcceptsDelayedFocusGain(false)
        .setOnAudioFocusChangeListener({ code -> focusChangeOf(code)?.let(::changed) }, handler)
        .build()
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) changed(FocusChange.BECOMING_NOISY)
        }
    }
    // From the first grant to abandon(): stays true through a transient loss, so the receiver is registered once.
    private var active = false

    /** Focus is held now: true after a grant or GAIN, false after LOSS, LOSS_TRANSIENT or [abandon]. */
    var granted = false
        private set

    /** True when granted; the first grant also registers the noisy receiver. */
    fun request(): Boolean {
        granted = try {
            audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } catch (_: RuntimeException) {
            false
        }
        if (granted && !active) {
            active = true
            listen()
        }
        return granted
    }

    /** Safe to call again and again. */
    fun abandon() {
        granted = false
        try {
            audio.abandonAudioFocusRequest(focusRequest)
        } catch (_: RuntimeException) {
            // Nothing held to give back.
        }
        if (!active) return
        active = false
        try {
            context.unregisterReceiver(noisy)
        } catch (_: IllegalArgumentException) {
            // Its registration had failed.
        }
    }

    private fun listen() {
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        try {
            // System broadcasts still reach a receiver that is not exported.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(noisy, filter, null, handler, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(noisy, filter, null, handler)
            }
        } catch (_: RuntimeException) {
            // Without the receiver, unplugged headphones keep playing; focus still works.
        }
    }

    private fun changed(change: FocusChange) {
        // A change queued before abandon() would otherwise mark focus as held again.
        if (!active) return
        when (change) {
            FocusChange.GAIN -> granted = true
            FocusChange.LOSS, FocusChange.LOSS_TRANSIENT -> granted = false
            FocusChange.BECOMING_NOISY -> Unit
        }
        try {
            onChange(change)
        } catch (_: RuntimeException) {
            // Sound trouble never reaches the lock.
        }
    }
}
