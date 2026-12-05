package app.belajaryuk.android.sound

import androidx.media3.common.PlaybackException
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AmbienceCacheTest {
    @Test fun onlyNetworkTroubleKeepsTheCachedCopy() {
        assertFalse(dropsCachedCopy(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED))
        assertFalse(dropsCachedCopy(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))
        assertTrue(dropsCachedCopy(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED))
        assertTrue(dropsCachedCopy(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
    }
}
