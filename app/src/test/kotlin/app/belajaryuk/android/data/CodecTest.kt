package app.belajaryuk.android.data

import app.belajaryuk.core.AudioPick
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.ClockReading
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.NoiseColor
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.RepeatMode
import app.belajaryuk.core.RunningSession
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.SessionTiming
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.Window
import app.belajaryuk.core.YouTubeItem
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
    private val web = WebAllow(setOf("example.org"), true, listOf(YouTubeItem("jNQXAC9IVRw", false, "Bab 1"), YouTubeItem("PL1", true)))

    private fun schedule(id: String, handled: Window? = null) = Schedule(
        ScheduleState(
            ScheduleTime(id, setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), LocalTime.of(7, 5), 45, enabled = handled != null),
            notBefore = now,
            handled = handled,
        ),
        subject = "Matematika",
        intention = "Saya mau \"belajar\"",
        allowedApps = setOf("com.example.kamus", "com.example.kalkulator"),
        web = web,
    )

    private fun session(scheduleId: String?, length: Duration = Duration.ofMinutes(25)) = ActiveSession(
        RunningSession(scheduleId, window, SessionTiming(ClockReading(now, 9_000_000_000, 12), length)),
        subject = "IPA",
        intention = "Saya mau belajar",
        allowedApps = setOf("com.example.kamus"),
        lastSeenRemaining = Duration.ofMillis(61_001),
        permissionLost = scheduleId != null,
        web = web,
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
    fun part2DataStillDecodes() {
        val schedule = """[{"id":"a","days":[1],"start":"19:30","duration":60,"enabled":true,"notBefore":0,"subject":"s","intention":"i","allowedApps":["x"]}]"""
        val decoded = Codec.decodeSchedules(schedule).single()
        assertEquals(setOf("x"), decoded.allowedApps)
        assertEquals(WebAllow(), decoded.web)
        val session = """{"start":0,"end":60000,"startedWall":0,"startedElapsed":0,"bootCount":1,"length":60000,"subject":"s","intention":"i","allowedApps":[],"lastSeenRemaining":60000,"permissionLost":false}"""
        assertEquals(WebAllow(), checkNotNull(Codec.decodeSession(session)).web)
    }

    @Test
    fun part3DataStillDecodes() {
        val web = """"sites":["a.org"],"google":true,"youtube":[]"""
        val schedules = """[{"id":"a","days":[1],"start":"19:30","duration":60,"enabled":true,"notBefore":0,"subject":"s","intention":"i","allowedApps":["x"],$web}]"""
        val schedule = Codec.decodeSchedules(schedules).single()
        val session = checkNotNull(
            Codec.decodeSession(
                """{"start":0,"end":60000,"startedWall":0,"startedElapsed":0,"bootCount":1,"length":60000,"subject":"s","intention":"i","allowedApps":[],"lastSeenRemaining":60000,"permissionLost":false,$web}""",
            ),
        )

        assertNull(schedule.technique)
        assertNull(schedule.breakPlan)
        assertNull(session.breakPlan)
        assertEquals(WebAllow(setOf("a.org"), true, emptyList()), schedule.web)
        assertEquals(schedule.web, session.web)
    }

    @Test
    fun techniqueAndBreakPlanRoundTrip() {
        val schedules = listOf(schedule("a").copy(technique = "pomodoro", breakPlan = BreakPlan(25, 5)))
        val session = session("a").copy(breakPlan = BreakPlan(50, 10))

        assertEquals(schedules, Codec.decodeSchedules(Codec.encodeSchedules(schedules)))
        assertEquals(session, Codec.decodeSession(Codec.encodeSession(session)))
    }

    // As raw JSON text, so "x" stays a string and "25" is not coerced.
    private val badBreakPlans = listOf("""{"study":0,"break":5}""", "\"x\"", """{"study":"25","break":5}""", """{"study":25}""")

    private fun withRaw(encoded: String, field: String) = encoded.removeSuffix("}") + ",$field}"

    @Test
    fun brokenBreakPlanKeepsTheSchedule() {
        val good = schedule("a")
        val encoded = Codec.encodeSchedules(listOf(good)).removeSurrounding("[", "]")
        fun decoded(field: String) = Codec.decodeSchedules("[${withRaw(encoded, field)}]")

        for (bad in badBreakPlans) assertEquals(listOf(good), decoded("\"breakPlan\":$bad"), bad)
        assertEquals(listOf(good), decoded("\"technique\":5"))
        assertEquals(listOf(good), decoded("\"technique\":\"\""))
    }

    // A throwing BreakPlan must never cost the session: that would drop the lock.
    @Test
    fun brokenBreakPlanKeepsTheSession() {
        val good = session("a")
        val encoded = Codec.encodeSession(good)

        for (bad in badBreakPlans) {
            assertEquals(good, Codec.decodeSession(withRaw(encoded, "\"breakPlan\":$bad")), bad)
        }
    }

    @Test
    fun quizAnswersRoundTrip() {
        val answers = QuizAnswers(2, now, mapOf("goal" to "a", "exam" to "c"))

        assertEquals(answers, Codec.decodeQuizAnswers(Codec.encodeQuizAnswers(answers)))
    }

    @Test
    fun brokenQuizAnswers() {
        assertNull(Codec.decodeQuizAnswers("x"))
        assertNull(Codec.decodeQuizAnswers(null))
        assertNull(Codec.decodeQuizAnswers("""{"completedAt":1,"answers":{}}"""))
        assertNull(Codec.decodeQuizAnswers("""{"version":1,"completedAt":"1","answers":{}}"""))
        assertEquals(
            mapOf("goal" to "a"),
            Codec.decodeQuizAnswers("""{"version":1,"completedAt":1,"answers":{"goal":"a","exam":3}}""")?.answers,
        )
    }

    @Test
    fun webListsRoundTrip() {
        val web = WebAllow(setOf("example.org"), true, listOf(YouTubeItem("jNQXAC9IVRw", false, "Bab 1"), YouTubeItem("PL1", true)))
        assertEquals(web, Codec.decodeWeb(Codec.encodeWeb(web)))
    }

    @Test
    fun oneBrokenWebEntryDoesNotDropTheRest() {
        val web = Codec.decodeWeb("""{"sites":["a.org",5],"google":"yes","youtube":[{"id":"PL1","playlist":true},{"playlist":true},7]}""")
        assertEquals(WebAllow(setOf("a.org"), false, listOf(YouTubeItem("PL1", true))), web)
    }

    // Storage is a trust boundary: only what registration could have produced comes back.
    @Test
    fun entriesRegistrationCouldNotProduceAreSkipped() {
        val decoded = Codec.decodeWeb(
            """{"sites":["a.org","www.a.org","A.org","a.org/x","https://a.org","youtube.com","google.com","localhost"],
                "youtube":[{"id":"x');alert(1)//","playlist":false},{"id":"","playlist":true},{"id":"UUabc","playlist":true},
                    {"id":"UUabcdefghi","playlist":false},{"id":"PL1","playlist":true}]}""",
        )

        val videos = listOf(YouTubeItem("UUabcdefghi", false), YouTubeItem("PL1", true))
        assertEquals(WebAllow(setOf("a.org"), false, videos), decoded)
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

    private val sound = SoundSettings(
        fileVolume = 10,
        ambienceVolume = 0,
        noiseVolume = 100,
        ambience = "rain",
        noise = NoiseColor.PINK,
        repeat = RepeatMode.ONE,
        picks = listOf(AudioPick("content://audio/1", folder = false), AudioPick("content://tree/2", folder = true)),
    )

    @Test
    fun soundRoundTrip() {
        assertEquals(sound, Codec.decodeSound(Codec.encodeSound(sound)))
        assertEquals(SoundSettings(), Codec.decodeSound(Codec.encodeSound(SoundSettings())))
    }

    @Test
    fun brokenSoundFieldsTakeDefaults() {
        assertEquals(
            SoundSettings(ambienceVolume = 100, noiseVolume = 0),
            Codec.decodeSound(
                """{"fileVolume":"x","ambienceVolume":150,"noiseVolume":-5,"ambience":5,"noise":"PURPLE","repeat":3,"picks":"x"}""",
            ),
        )
        assertEquals(
            listOf(AudioPick("a", folder = false)),
            Codec.decodeSound(
                """{"picks":[{"folder":true},{"uri":"a","folder":false},{"uri":"a","folder":true},5,{"uri":"b","folder":"true"},{"uri":7,"folder":true}]}""",
            ).picks,
        )
        val many = (1..25).map { AudioPick("u$it", folder = false) }
        assertEquals(
            many.take(CoreConfig.MAX_AUDIO_PICKS),
            Codec.decodeSound(Codec.encodeSound(SoundSettings(picks = many))).picks,
        )
        assertEquals(SoundSettings(), Codec.decodeSound(null))
        assertEquals(SoundSettings(), Codec.decodeSound("x"))
    }

    // What is playing is never stored, so a restarted app is silent.
    @Test
    fun storedSoundNeverPlays() {
        val keys = setOf("fileVolume", "ambienceVolume", "noiseVolume", "ambience", "noise", "repeat", "picks")
        fun keysOf(s: SoundSettings) = JSONObject(Codec.encodeSound(s)).keys().asSequence().toSet()

        assertEquals(keys, keysOf(sound))
        assertEquals(keys - "ambience", keysOf(SoundSettings()))
        val playing = JSONObject(Codec.encodeSound(sound)).put("playing", JSONArray().put("NOISE")).toString()
        assertEquals(sound, Codec.decodeSound(playing))
    }

    @Test
    fun part4DataStillDecodes() {
        val plan = """"breakPlan":{"study":25,"break":5}"""
        val schedule = Codec.decodeSchedules(
            """[{"id":"a","days":[1],"start":"19:30","duration":60,"enabled":true,"notBefore":0,"subject":"s","intention":"i","allowedApps":["x"],"sites":["a.org"],"google":true,"youtube":[],"technique":"pomodoro",$plan}]""",
        ).single()
        val session = checkNotNull(
            Codec.decodeSession(
                """{"start":0,"end":60000,"startedWall":0,"startedElapsed":0,"bootCount":1,"length":60000,"subject":"s","intention":"i","allowedApps":[],"lastSeenRemaining":60000,"permissionLost":false,"sites":[],"google":false,"youtube":[],$plan}""",
            ),
        )

        assertEquals("pomodoro", schedule.technique)
        assertEquals(BreakPlan(25, 5), schedule.breakPlan)
        assertEquals(WebAllow(setOf("a.org"), true, emptyList()), schedule.web)
        assertEquals(BreakPlan(25, 5), session.breakPlan)
        assertEquals(Duration.ofMinutes(1), session.lastSeenRemaining)
        assertEquals(
            AppSettings("in", ThemeChoice.LIGHT, 120, "x", welcomed = true),
            Codec.decodeSettings("""{"language":"in","theme":"LIGHT","exitWaitSeconds":120,"messenger":"x","welcomed":true}"""),
        )
    }
}
