package app.belajaryuk.android.system

import app.belajaryuk.android.R
import kotlin.test.Test
import kotlin.test.assertEquals

class AutostartHintTest {
    @Test fun makersMapToTheirHintWhateverTheCase() {
        val expected = mapOf(
            "Xiaomi" to R.string.autostart_xiaomi, "POCO" to R.string.autostart_xiaomi,
            "OPPO" to R.string.autostart_oppo, "realme" to R.string.autostart_oppo, "OnePlus" to R.string.autostart_oppo,
            "vivo" to R.string.autostart_vivo, "iQOO" to R.string.autostart_vivo,
            "HUAWEI" to R.string.autostart_huawei, "HONOR" to R.string.autostart_huawei,
            "samsung" to R.string.autostart_samsung,
            "Google" to R.string.autostart_other, "" to R.string.autostart_other,
        )
        for ((maker, hint) in expected) assertEquals(hint, autostartHint(maker), maker)
    }
}
