package app.belajaryuk.android.sound

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import app.belajaryuk.core.RepeatMode

/** The closest other volume in 0..1; above 1 would be clamped back to the same value. */
internal fun neighbourGain(gain: Float): Float = if (gain < 1f) Math.nextUp(gain) else Math.nextDown(gain)

/**
 * One ExoPlayer for files or an ambience stream. Audio focus and unplugged headphones are left to
 * SoundFocus, so ExoPlayer handles neither. Call everything on the main thread.
 */
class StreamPlayer(
    context: Context,
    wakeMode: Int,
    private val onError: () -> Unit,
    private val onPlaying: () -> Unit,
    // Reached only with repeat off, after the last item.
    private val onEnded: () -> Unit = {},
    // For https items only: what is read is kept here and read from here next time.
    @OptIn(UnstableApi::class)
    private val cache: Cache? = null,
) {
    private val player = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            false,
        )
        .setHandleAudioBecomingNoisy(false)
        .setWakeMode(wakeMode)
        .cached(context, cache)
        .build()

    init {
        player.addListener(
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    if (dropsCachedCopy(error.errorCode)) guarded(::dropCachedCopy)
                    guarded(onError)
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) guarded(onPlaying)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) guarded(onEnded)
                }
            },
        )
    }

    /** The item now playing or next to play. */
    val index: Int get() = player.currentMediaItemIndex

    fun setItems(uris: List<String>, repeat: RepeatMode) {
        player.setMediaItems(uris.map(MediaItem::fromUri))
        setRepeat(repeat)
        player.prepare()
    }

    fun play() {
        // play() alone does nothing when idle after an error, or ended after the last item with repeat off.
        when (player.playbackState) {
            Player.STATE_IDLE -> player.prepare()
            Player.STATE_ENDED -> player.seekToDefaultPosition(0)
            else -> Unit
        }
        player.play()
    }

    fun pause() = player.pause()

    /** The next item, from the last back to the first whatever the repeat mode. */
    fun next() {
        val count = player.mediaItemCount
        if (count > 0) player.seekToDefaultPosition((player.currentMediaItemIndex + 1) % count)
    }

    /** After an error: on to the next item and play it. */
    fun retryNext() {
        next()
        player.prepare()
        player.play()
    }

    fun setRepeat(mode: RepeatMode) {
        player.repeatMode = when (mode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setGain(gain: Float) {
        // Android 8 was seen at full volume after a call, and media3 ignores an unchanged value: change it first.
        player.volume = neighbourGain(gain)
        player.volume = gain
    }

    fun release() = player.release()

    // The key CacheDataSource uses by default is the item's address, before any redirect.
    @OptIn(UnstableApi::class)
    private fun dropCachedCopy() {
        val uri = player.currentMediaItem?.localConfiguration?.uri ?: return
        cache?.removeResource(uri.toString())
    }

    private fun guarded(callback: () -> Unit) {
        try {
            callback()
        } catch (_: RuntimeException) {
            // Sound trouble never reaches the lock.
        }
    }
}

@OptIn(UnstableApi::class)
private fun ExoPlayer.Builder.cached(context: Context, cache: Cache?): ExoPlayer.Builder {
    if (cache == null) return this
    val sources = CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(DefaultHttpDataSource.Factory())
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    return setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(sources))
}
