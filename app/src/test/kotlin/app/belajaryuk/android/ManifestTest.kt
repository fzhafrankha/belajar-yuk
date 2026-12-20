package app.belajaryuk.android

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ManifestTest {
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test
    fun soundAddsOnlyTheWakeLock() {
        assertTrue("android.permission.WAKE_LOCK" in manifest)
        for (banned in listOf(
            "mediaPlayback", "FOREGROUND_SERVICE_MEDIA_PLAYBACK", "ACCESS_NETWORK_STATE",
            "READ_EXTERNAL_STORAGE", "READ_MEDIA_AUDIO", "MANAGE_EXTERNAL_STORAGE", "MediaSessionService",
        )) {
            assertFalse(banned in manifest, banned)
        }
    }

    @Test
    fun cameraIsAnOptionalFeature() {
        assertTrue("android.permission.CAMERA" in manifest)
        val feature = Regex("""<uses-feature[^>]*android.hardware.camera"[^>]*/>""").find(manifest)?.value
        assertTrue(feature != null && "android:required=\"false\"" in feature)
    }

    @Test
    fun plainHttpIsForDebugAndOnlyToThisComputer() {
        assertFalse("usesCleartextTraffic" in manifest)
        assertFalse("networkSecurityConfig" in manifest)
        val debug = File("src/debug/res/xml/network_security_debug.xml").readText()
        val domains = Regex("<domain[^>]*>([^<]+)</domain>").findAll(debug).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("localhost", "10.0.2.2"), domains)
        assertTrue("""<base-config cleartextTrafficPermitted="false"""" in debug)
    }

    @Test
    fun theAuthLinkOpensOnlyTheRedirectActivity() {
        val filters = Regex("""<activity[^>]*android:name="([^"]+)"(?:(?!</activity>).)*android:scheme="belajaryuk"""", RegexOption.DOT_MATCHES_ALL)
            .findAll(manifest).map { it.groupValues[1] }.toList()
        assertEquals(listOf(".AuthRedirectActivity"), filters)
    }
}
