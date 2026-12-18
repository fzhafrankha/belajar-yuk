package app.belajaryuk.android

import java.io.File
import kotlin.test.Test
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
}
