package app.belajaryuk.android.lock

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerLinkTest {
    @Test
    fun onlyWebLinksLeaveThePlayer() {
        for (scheme in listOf("http", "https", "HTTPS")) assertTrue(forwardsLink(scheme), scheme)
        for (scheme in listOf("intent", "market", "tel", "file", "javascript", "data", "about", "vnd.youtube", "", null)) {
            assertFalse(forwardsLink(scheme), "$scheme")
        }
    }
}
