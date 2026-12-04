package app.belajaryuk.android.data

import app.belajaryuk.core.ClockReading
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.RunningSession
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.SessionTiming
import app.belajaryuk.core.Window
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CodecTest {
    private val now = Instant.ofEpochMilli(1_796_374_800_123)
    private val window = Window(now, now.plusSeconds(1_500))

    private fun schedule(id: String, handled: Window? = null) = Schedule(
        ScheduleState(
            ScheduleTime(id, setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), LocalTime.of(7, 5), 45, enabled = handled != null),
            notBefore = now,
            handled = handled,
        ),
        subject = "Matematika",
        intention = "Saya mau \"belajar\"",
        allowedApps = setOf("com.example.kamus", "com.example.kalkulator"),
    )

    private fun session(scheduleId: String?, length: Duration = Duration.ofMinutes(25)) = ActiveSession(
        RunningSession(scheduleId, window, SessionTiming(ClockReading(now, 9_000_000_000, 12), length)),
        subject = "IPA",
        intention = "Saya mau belajar",
        allowedApps = setOf("com.example.kamus"),
        lastSeenRemaining = Duration.ofMillis(61_001),
        permissionLost = scheduleId != null,
    )

    @Test
    fun schedulesRoundTrip() {
        val list = listOf(schedule("a", handled = window), schedule("b"))

        assertEquals(list, Codec.decodeSchedules(Codec.encodeSchedules(list)))
    }

    @Test
    fun sessionRoundTrip() {
        for (s in listOf(session("a"), session(null))) {
            assertEquals(s, Codec.decodeSession(Codec.encodeSession(s)))
        }
    }

    @Test
    fun settingsAndHistoryRoundTrip() {
        val settings = AppSettings("en", ThemeChoice.DARK, 300, "com.example.chat", welcomed = true)
        val history = Outcome.entries.map { HistoryEntry("IPS", window.start, window.end, it) }

        assertEquals(settings, Codec.decodeSettings(Codec.encodeSettings(settings)))
        assertEquals(AppSettings(), Codec.decodeSettings(Codec.encodeSettings(AppSettings())))
        assertEquals(history, Codec.decodeHistory(Codec.encodeHistory(history)))
    }

    @Test
    fun negativeLengthSessionIsRejected() {
        assertNull(Codec.decodeSession(Codec.encodeSession(session("a", Duration.ofMinutes(-1)))))
    }

    @Test
    fun garbageNeverThrows() {
        assertEquals(emptyList(), Codec.decodeSchedules("{"))
        assertEquals(emptyList(), Codec.decodeSchedules(null))
        assertEquals(emptyList(), Codec.decodeHistory("{"))
        assertNull(Codec.decodeSession("[]"))
        assertNull(Codec.decodeSession(null))
        assertEquals(AppSettings(), Codec.decodeSettings(null))
        assertEquals(AppSettings(), Codec.decodeSettings("[]"))
    }

    @Test
    fun oneBadScheduleDoesNotLoseTheOthers() {
        val good = listOf(schedule("a"), schedule("b"))
        val encoded = Codec.encodeSchedules(good)
        val badDay = Codec.encodeSchedules(listOf(schedule("c"))).removeSurrounding("[", "]")
            .replace(Regex("\"days\":\\[[^]]*]"), "\"days\":[9]")

        val json = "[{\"id\":\"x\"},7,$badDay,${encoded.removePrefix("[")}"

        assertEquals(good, Codec.decodeSchedules(json))
    }

    @Test
    fun invalidScheduleIsSkipped() {
        val good = schedule("a")
        fun with(change: (ScheduleTime) -> ScheduleTime) =
            good.copy(state = good.state.copy(time = change(good.state.time)))
        val invalid = listOf(
            with { it.copy(days = emptySet()) },
            with { it.copy(durationMinutes = CoreConfig.MIN_DURATION_MINUTES - 1) },
            with { it.copy(durationMinutes = CoreConfig.MAX_DURATION_MINUTES + 1) },
        )

        assertEquals(listOf(good), Codec.decodeSchedules(Codec.encodeSchedules(invalid + good)))
    }

    // Android's getString, getInt and the like coerce differently from the test jar, so no type is coerced.
    @Test
    fun wrongTypedSettingsUseDefaults() {
        assertEquals(
            AppSettings(welcomed = true),
            Codec.decodeSettings("{\"language\":5,\"messenger\":true,\"theme\":5,\"welcomed\":true}"),
        )
        assertEquals(AppSettings(), Codec.decodeSettings("{\"exitWaitSeconds\":\"300\",\"welcomed\":\"true\"}"))
    }

    @Test
    fun wrongTypedScheduleIsSkipped() {
        val good = schedule("a", handled = window)
        val encoded = Codec.encodeSchedules(listOf(good))
        val wrong = mapOf(
            "id" to 5,
            "days" to JSONArray().put("1"),
            "start" to 705,
            "duration" to "45",
            "enabled" to "true",
            "notBefore" to "1",
            "handled" to JSONObject().put("start", "1").put("end", 2),
            "subject" to JSONObject.NULL,
            "intention" to false,
            "allowedApps" to JSONArray().put(5),
        )

        for ((key, value) in wrong) {
            val bad = JSONArray(encoded).getJSONObject(0).put(key, value)
            val json = JSONArray().put(bad).put(JSONArray(encoded).getJSONObject(0)).toString()

            assertEquals(listOf(good), Codec.decodeSchedules(json), key)
        }
    }

    @Test
    fun wrongTypedSessionIsRejected() {
        val encoded = Codec.encodeSession(session("a"))
        fun decoded(key: String, value: Any) = Codec.decodeSession(JSONObject(encoded).put(key, value).toString())

        val required = listOf("start", "end", "startedWall", "startedElapsed", "bootCount", "length", "lastSeenRemaining")
        for (key in required) assertNull(decoded(key, JSONObject(encoded).get(key).toString()), key)
        assertNull(decoded("subject", 5))
        assertNull(decoded("intention", JSONObject.NULL))
        assertNull(decoded("allowedApps", JSONArray().put(1)))
        assertEquals(session("a").copy(permissionLost = false), decoded("permissionLost", "true"))
        assertNull(decoded("scheduleId", 5)?.running?.scheduleId)
    }

    @Test
    fun wrongTypedHistoryEntryIsSkipped() {
        val encoded = Codec.encodeHistory(listOf(HistoryEntry("IPS", window.start, window.end, Outcome.STOPPED)))

        for ((key, value) in mapOf("subject" to 5, "start" to "1", "end" to "2", "outcome" to 1)) {
            val bad = JSONArray(encoded).getJSONObject(0).put(key, value)

            assertEquals(emptyList(), Codec.decodeHistory(JSONArray().put(bad).toString()), key)
        }
    }

    @Test
    fun missingSettingsFieldsUseDefaults() {
        assertEquals(AppSettings(language = "in"), Codec.decodeSettings("{\"language\":\"in\"}"))
    }

    @Test
    fun badSettingsFieldDoesNotResetTheOthers() {
        assertEquals(
            AppSettings(welcomed = true),
            Codec.decodeSettings("{\"theme\":\"PINK\",\"exitWaitSeconds\":\"x\",\"language\":null,\"welcomed\":true}"),
        )
    }

    @Test
    fun exitWaitIsKeptWithinBounds() {
        fun decoded(seconds: Int) = Codec.decodeSettings("{\"exitWaitSeconds\":$seconds}").exitWaitSeconds

        assertEquals(CoreConfig.MIN_EXIT_WAIT_SECONDS, decoded(0))
        assertEquals(CoreConfig.MIN_EXIT_WAIT_SECONDS, decoded(-5))
        assertEquals(CoreConfig.MAX_EXIT_WAIT_SECONDS, decoded(99_999))
    }
}
