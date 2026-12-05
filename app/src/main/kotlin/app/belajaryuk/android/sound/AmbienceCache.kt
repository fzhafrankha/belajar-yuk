package app.belajaryuk.android.sound

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import app.belajaryuk.core.CoreConfig
import java.io.File

@UnstableApi
private var cache: Cache? = null

/**
 * Where ambience recordings are kept once downloaded, or null: they then stream. One per process and never
 * released, as SimpleCache allows one instance per folder.
 */
@OptIn(UnstableApi::class)
@Synchronized
fun ambienceCache(context: Context): Cache? = cache ?: runCatching {
    val app = context.applicationContext
    val built = SimpleCache(
        File(app.cacheDir, "ambience"),
        LeastRecentlyUsedCacheEvictor(CoreConfig.AMBIENCE_CACHE_BYTES),
        StandaloneDatabaseProvider(app),
    )
    // The constructor only records a failure; thrown here, and the folder unlocked for a later try.
    runCatching { built.checkInitialization() }.onFailure { built.release() }.getOrThrow()
    built
}.getOrNull()?.also { cache = it }

/** After a player error: false only for a lost or slow network, which says nothing against the cached copy. */
internal fun dropsCachedCopy(errorCode: Int): Boolean =
    errorCode != PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED &&
        errorCode != PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
