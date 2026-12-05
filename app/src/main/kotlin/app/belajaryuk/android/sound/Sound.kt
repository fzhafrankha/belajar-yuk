package app.belajaryuk.android.sound

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import app.belajaryuk.android.data.SoundSettings
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.system.readClock
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.FocusChange
import app.belajaryuk.core.NoiseColor
import app.belajaryuk.core.RepeatMode
import app.belajaryuk.core.SoundBoard
import app.belajaryuk.core.SoundSource
import app.belajaryuk.core.Window
import app.belajaryuk.core.next
import app.belajaryuk.core.remaining
import app.belajaryuk.core.skipAfterError
import app.belajaryuk.core.volumeGain
import java.util.concurrent.Executors

enum class SoundTrouble { NO_FILES, FILES_UNREADABLE, AMBIENCE_FAILED, NOISE_FAILED, FOCUS_REFUSED }

data class SoundView(
    val board: SoundBoard,
    val settings: SoundSettings,
    val ambience: List<Ambience>,
    val track: String?,
    val loadingFiles: Boolean,
    val trouble: Map<SoundSource, SoundTrouble>,
)

/** Sound belongs to one session window; anything else, no session included, means release. */
internal fun keepSound(owner: Window?, session: Window?): Boolean = owner != null && owner == session

/** Nothing playing, from the stored choices: for the panel before anything was tapped. */
fun silentView(context: Context): SoundView =
    SoundView(SoundBoard(), Store(context).sound, loadAmbience(context), null, false, emptyMap())

/**
 * Owns the players of one session. All public methods run on the main thread and never throw.
 * After [release] nothing here starts anything again, late callbacks included.
 */
class Sound(private val context: Context, val window: Window) {
    private val main = Handler(Looper.getMainLooper())
    private val focus = SoundFocus(context, main) { change ->
        guarded(null) {
            changeBoard(board.on(change))
            // Android 8 can still put the players back to full volume after this GAIN: set theirs again later.
            if (change == FocusChange.GAIN) main.postDelayed(::applyGains, CoreConfig.SOUND_REGAIN_DELAY_MS)
        }
    }
    private val loader = Executors.newSingleThreadExecutor()
    private val ambience = loadAmbience(context)
    private var settings = Store(context).sound
    private var board = SoundBoard()
    private val trouble = mutableMapOf<SoundSource, SoundTrouble>()
    private var released = false

    // Sources whose player was told to play; differs from board.playing while files load.
    private val started = mutableSetOf<SoundSource>()

    private var files: StreamPlayer? = null
    private var tracks: List<Track>? = null
    private var loadingFiles = false
    private var failuresInRow = 0

    private var stream: StreamPlayer? = null
    private var streamUrl: String? = null

    private var noise: NoisePlayer? = null

    fun view(): SoundView {
        val title = try {
            files?.let { tracks?.getOrNull(it.index)?.title }
        } catch (_: RuntimeException) {
            null
        }
        return SoundView(board, settings, ambience, title, loadingFiles, trouble.toMap())
    }

    fun play(source: SoundSource) = guarded(source) {
        trouble -= source
        // Checked before asking for focus, so another app's music is not paused for nothing.
        when (source) {
            SoundSource.FILES -> {
                if (settings.picks.isEmpty()) return@guarded fail(source, SoundTrouble.NO_FILES)
                if (tracks?.isEmpty() == true) return@guarded fail(source, SoundTrouble.FILES_UNREADABLE)
                failuresInRow = 0
            }
            SoundSource.AMBIENCE -> if (ambience.isEmpty()) return@guarded
            SoundSource.NOISE -> Unit
        }
        var next = board
        if (!focus.granted) {
            // Android sends no GAIN for a request granted at once.
            if (!focus.request()) {
                // The board is kept: sources waiting for a transient loss to end still come back.
                trouble[source] = SoundTrouble.FOCUS_REFUSED
                return@guarded
            }
            next = next.on(FocusChange.GAIN)
        }
        val again = source in started
        changeBoard(next.play(source))
        // A second tap restarts a list that ended with repeat off.
        if (again && source in started) start(source)
    }

    fun pause(source: SoundSource) = guarded(source) { changeBoard(board.pause(source)) }

    /** Like a permanent focus loss: nothing comes back on its own. */
    fun pauseAll() = guarded(null) { changeBoard(board.on(FocusChange.LOSS)) }

    fun next() = guarded(SoundSource.FILES) { files?.next() }

    fun cycleRepeat() = guarded(SoundSource.FILES) {
        val repeat = settings.repeat.next()
        choose { it.copy(repeat = repeat) }
        files?.setRepeat(repeat)
    }

    fun setVolume(source: SoundSource, volume: Int, save: Boolean) = guarded(source) {
        val v = volume.coerceIn(0, 100)
        val set = { s: SoundSettings ->
            when (source) {
                SoundSource.FILES -> s.copy(fileVolume = v)
                SoundSource.AMBIENCE -> s.copy(ambienceVolume = v)
                SoundSource.NOISE -> s.copy(noiseVolume = v)
            }
        }
        settings = set(settings)
        if (save) Store(context).let { it.sound = set(it.sound) }
        val gain = volumeGain(v)
        when (source) {
            SoundSource.FILES -> files?.setGain(gain)
            SoundSource.AMBIENCE -> stream?.setGain(gain)
            SoundSource.NOISE -> noise?.setGain(gain)
        }
    }

    private fun applyGains() = guarded(null) {
        files?.setGain(volumeGain(settings.fileVolume))
        stream?.setGain(volumeGain(settings.ambienceVolume))
    }

    fun chooseAmbience(id: String) = guarded(SoundSource.AMBIENCE) {
        if (ambience.none { it.id == id }) return@guarded
        choose { it.copy(ambience = id) }
        if (SoundSource.AMBIENCE in started) start(SoundSource.AMBIENCE)
    }

    fun chooseNoise(color: NoiseColor) = guarded(SoundSource.NOISE) {
        choose { it.copy(noise = color) }
        if (SoundSource.NOISE in started) start(SoundSource.NOISE)
    }

    /** Every player, the noise wake lock, focus, the noisy receiver and the loader. Safe to call twice. */
    fun release() {
        if (released) return
        released = true
        board = SoundBoard()
        started.clear()
        quietly { main.removeCallbacksAndMessages(null) }
        quietly { focus.abandon() }
        quietly { files?.release() }
        quietly { stream?.release() }
        quietly { noise?.release() }
        quietly { loader.shutdownNow() }
        files = null
        stream = null
        noise = null
    }

    private fun changeBoard(next: SoundBoard) {
        board = next
        for (source in SoundSource.entries) {
            try {
                val want = source in board.playing
                if (want && source !in started && start(source)) started += source
                if (!want && source in started) {
                    started -= source
                    stop(source)
                }
            } catch (_: RuntimeException) {
                fail(source, troubleOf(source))
            }
        }
        if (!board.holdsFocus) focus.abandon()
    }

    /** False while there is nothing to play yet: the files list is still loading. */
    private fun start(source: SoundSource): Boolean = when (source) {
        SoundSource.FILES -> startFiles()
        SoundSource.AMBIENCE -> startAmbience()
        SoundSource.NOISE -> startNoise()
    }

    private fun stop(source: SoundSource) = when (source) {
        SoundSource.FILES -> files?.pause()
        SoundSource.AMBIENCE -> stream?.pause()
        SoundSource.NOISE -> noise?.pause()
    }

    private fun startFiles(): Boolean {
        val list = tracks
        if (list == null) {
            if (!loadingFiles) load()
            return false
        }
        val player = files ?: StreamPlayer(
            context,
            C.WAKE_MODE_LOCAL,
            onError = ::filesError,
            onPlaying = { failuresInRow = 0 },
            onEnded = ::filesEnded,
        ).also {
            files = it
            it.setItems(list.map(Track::uri), settings.repeat)
        }
        player.setGain(volumeGain(settings.fileVolume))
        player.play()
        return true
    }

    private fun load() {
        val picks = settings.picks
        // Throwable, so loaded() always runs and loadingFiles cannot stay true, even after an Error.
        loader.submit(
            Runnable {
                val list = try {
                    playlist(context, picks)
                } catch (_: Throwable) {
                    emptyList()
                }
                main.post { guarded(SoundSource.FILES) { loaded(list) } }
            },
        )
        loadingFiles = true
    }

    private fun loaded(list: List<Track>) {
        loadingFiles = false
        tracks = list
        if (list.isEmpty()) return fail(SoundSource.FILES, SoundTrouble.FILES_UNREADABLE)
        // Starts only if still wanted: the user may have paused, or focus gone, while it loaded.
        changeBoard(board)
    }

    private fun filesError() = guarded(SoundSource.FILES) {
        // Paused: play() prepares again later.
        if (SoundSource.FILES !in started) return@guarded
        failuresInRow++
        if (skipAfterError(failuresInRow, tracks.orEmpty().size)) {
            files?.retryNext()
        } else {
            failuresInRow = 0
            fail(SoundSource.FILES, SoundTrouble.FILES_UNREADABLE)
        }
    }

    /**
     * The list ran out with repeat off: FILES leaves the board, waiting-for-focus included, so a focus
     * gain or another source's tap never replays it. Only a tap on Play starts it again, from item 1.
     */
    private fun filesEnded() = guarded(SoundSource.FILES) {
        if (SoundSource.FILES in started) changeBoard(board.pause(SoundSource.FILES))
    }

    private fun startAmbience(): Boolean {
        val item = ambience.firstOrNull { it.id == settings.ambience } ?: ambience.firstOrNull() ?: return false
        // No onEnded: with RepeatMode.ONE the recording never ends.
        val player = stream ?: StreamPlayer(
            context,
            C.WAKE_MODE_NETWORK,
            onError = { guarded(SoundSource.AMBIENCE) { fail(SoundSource.AMBIENCE, SoundTrouble.AMBIENCE_FAILED) } },
            onPlaying = {},
            cache = ambienceCache(context),
        ).also { stream = it }
        if (streamUrl != item.url) {
            // ONE: the recording loops, whatever the files' repeat mode.
            player.setItems(listOf(item.url), RepeatMode.ONE)
            streamUrl = item.url
        }
        player.setGain(volumeGain(settings.ambienceVolume))
        player.play()
        return true
    }

    private fun startNoise(): Boolean {
        val session = Store(context).session ?: return false
        val player = noise ?: NoisePlayer(context) {
            guarded(SoundSource.NOISE) { fail(SoundSource.NOISE, SoundTrouble.NOISE_FAILED) }
        }.also { noise = it }
        player.play(settings.noise, volumeGain(settings.noiseVolume), remaining(session.running.timing, readClock(context)))
        return true
    }

    /** Pauses [source] with [problem]; never throws, so it is safe inside a catch. */
    private fun fail(source: SoundSource, problem: SoundTrouble) {
        trouble[source] = problem
        board = board.pause(source)
        if (started.remove(source)) quietly { stop(source) }
        if (!board.holdsFocus) focus.abandon()
    }

    private fun choose(change: (SoundSettings) -> SoundSettings) {
        settings = change(settings)
        // Read again before writing: only this one choice changes in the store.
        Store(context).let { it.sound = change(it.sound) }
    }

    private inline fun guarded(source: SoundSource?, block: () -> Unit) {
        if (released) return
        try {
            block()
        } catch (_: RuntimeException) {
            // Sound trouble never reaches the lock: only that source stops.
            if (source != null) quietly { fail(source, troubleOf(source)) }
        }
    }

    private inline fun quietly(block: () -> Unit) {
        try {
            block()
        } catch (_: RuntimeException) {
            // Ignored: nothing more can be done for this part.
        }
    }

    private fun troubleOf(source: SoundSource): SoundTrouble = when (source) {
        SoundSource.FILES -> SoundTrouble.FILES_UNREADABLE
        SoundSource.AMBIENCE -> SoundTrouble.AMBIENCE_FAILED
        SoundSource.NOISE -> SoundTrouble.NOISE_FAILED
    }
}
