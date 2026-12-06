package app.belajaryuk.android.data

import app.belajaryuk.core.AudioPick
import app.belajaryuk.core.Bilingual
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
import app.belajaryuk.core.Track
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.Window
import app.belajaryuk.core.YouTubeItem
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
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

    private val start = LocalDate.of(2026, 7, 1)
    private val end = LocalDate.of(2026, 12, 15)

    private fun course(id: String, name: String = "Matematika", periodEnd: LocalDate = end, catalogId: String? = null) =
        Course(id, name, Track.MERDEKA, 10, start, periodEnd, LocalDate.of(2026, 12, 10), 85.5, catalogId)

    private val curricula = listOf(
        Curriculum(
            Track.MERDEKA,
            listOf(
                Subject("mathematics", Bilingual("Matematika", "Mathematics"), true),
                Subject("physics", Bilingual("Fisika", "Physics"), true),
            ),
        ),
        Curriculum(Track.IGCSE, listOf(Subject("art", Bilingual("Seni", "Art"), false))),
    )

    private var nextId = 0

    private fun rawCourse(name: Any? = "Fisika", track: String = "IGCSE", periodEnd: String = "2026-12-15", id: String = "c${nextId++}"): JSONObject =
        JSONObject().put("id", id).put("track", track).put("periodStart", "2026-07-01").put("periodEnd", periodEnd)
            .also { if (name != null) it.put("name", name) }

    private fun rawScore(percent: Any, kind: String = "UH", id: String = "s${nextId++}"): JSONObject =
        JSONObject().put("id", id).put("courseId", "c").put("kind", kind).put("percent", percent).put("date", "2026-09-01")

    private fun rawPractice(percent: Any, source: String = "APP"): JSONObject =
        JSONObject().put("courseId", "c").put("chapter", "Bab 1").put("percent", percent).put("at", 1_000).put("source", source)

    @Test
    fun coursesRoundTrip() {
        val list = listOf(
            course("a"),
            Course("b", "Fisika", Track.ALEVEL, null, start, start, null, null),
        )

        assertEquals(list, Codec.decodeCourses(Codec.encodeCourses(list)))
        assertEquals(setOf("id", "name", "track", "periodStart", "periodEnd"), JSONObject(JSONArray(Codec.encodeCourses(list.drop(1))).get(0).toString()).keys().asSequence().toSet())
    }

    @Test
    fun catalogIdRoundTripsAndIsWrittenOnlyWhenSet() {
        val list = listOf(course("a", catalogId = "mathematics"), course("b", name = "Seni Rupa"))

        assertEquals(list, Codec.decodeCourses(Codec.encodeCourses(list), curricula))
        val written = JSONArray(Codec.encodeCourses(list))
        assertEquals("mathematics", written.getJSONObject(0).getString("catalog"))
        assertEquals(false, written.getJSONObject(1).has("catalog"))
    }

    @Test
    fun oldCoursesWithoutCatalogAreMatchedByNameInTheirOwnTrack() {
        fun catalogOf(name: String, track: String = "MERDEKA") = Codec.decodeCourses(
            JSONArray().put(rawCourse(name = name, track = track)).toString(), curricula,
        ).single().catalogId

        assertEquals("mathematics", catalogOf("matematika"))
        assertEquals("mathematics", catalogOf(" Mathematics "))
        assertEquals("physics", catalogOf("FISIKA"))
        assertEquals(null, catalogOf("Seni Rupa"))
        assertEquals(null, catalogOf("Fisika", track = "IGCSE"))
        assertEquals(null, catalogOf("Fisika", track = "OTHER"))
    }

    @Test
    fun noCurriculaOrAWrongTypedCatalogGivesNullWithoutThrowing() {
        val old = JSONArray().put(rawCourse(name = "Fisika", track = "MERDEKA")).toString()
        assertEquals(null, Codec.decodeCourses(old).single().catalogId)
        val wrong = JSONArray().put(rawCourse(name = "Fisika", track = "MERDEKA").put("catalog", 5)).toString()
        assertEquals(null, Codec.decodeCourses(wrong, curricula).single().catalogId)
        val stored = JSONArray().put(rawCourse(name = "Seni Rupa", track = "MERDEKA").put("catalog", "physics")).toString()
        assertEquals("physics", Codec.decodeCourses(stored, curricula).single().catalogId)
    }

    @Test
    fun scoresRoundTrip() {
        val list = listOf(
            SchoolScore("s1", "a", ScoreKind.UH, 78.5, LocalDate.of(2026, 9, 1)),
            SchoolScore("s2", "a", ScoreKind.SAS, 0.0, LocalDate.of(2026, 12, 1)),
        )

        assertEquals(list, Codec.decodeScores(Codec.encodeScores(list)))
    }

    @Test
    fun practiceRoundTrip() {
        val list = listOf(
            PracticeResult("a", "Bab 1", 60.0, now, PracticeSource.APP),
            PracticeResult("a", "Bab 2", 100.0, now.plusSeconds(5), PracticeSource.MANUAL),
        )

        assertEquals(list, Codec.decodePractice(Codec.encodePractice(list)))
    }

    @Test
    fun brokenCourseIsSkippedNotFatal() {
        val json = JSONArray()
            .put(rawCourse(name = null))
            .put(rawCourse(periodEnd = "2026-06-30"))
            .put(rawCourse(name = ""))
            .put(rawCourse(name = "   "))
            .put(rawCourse(name = "x".repeat(CoreConfig.MAX_COURSE_NAME + 1)))
            .put(rawCourse(name = 5))
            .put(rawCourse(name = "x".repeat(CoreConfig.MAX_COURSE_NAME)))
            .put(rawCourse(periodEnd = "bukan tanggal"))
            .put(rawCourse(name = "Kimia"))
            .toString()

        assertEquals(
            listOf("x".repeat(CoreConfig.MAX_COURSE_NAME), "Kimia"),
            Codec.decodeCourses(json).map { it.name },
        )
    }

    @Test
    fun invalidPercentIsSkipped() {
        val bad = listOf(-1, 101, "80")
        val scores = JSONArray().also { a -> bad.forEach { a.put(rawScore(it)) } }.put(rawScore(100)).put(rawScore(0)).toString()
        val practice = JSONArray().also { a -> bad.forEach { a.put(rawPractice(it)) } }.put(rawPractice(55)).toString()

        assertEquals(listOf(100.0, 0.0), Codec.decodeScores(scores).map { it.percent })
        assertEquals(listOf(55.0), Codec.decodePractice(practice).map { it.percent })
        // org.json cannot put NaN, so it comes in as text; however the parser takes it, nothing is kept.
        val nan = """[{"id":"n","courseId":"c","kind":"UH","percent":NaN,"date":"2026-09-01"}]"""
        assertEquals(emptyList(), Codec.decodeScores(nan))
    }

    @Test
    fun gradeThatOnlyFitsAfterWrappingIsDropped() {
        // 4294967306 is 2^32 + 10: toInt() would wrap it to a valid grade 10.
        for (grade in listOf(4294967306L, 4294967297L, 9L, 13L)) {
            val json = JSONArray().put(rawCourse(track = "MERDEKA").put("grade", grade)).toString()
            assertNull(Codec.decodeCourses(json).single().grade, grade.toString())
        }
        val ok = JSONArray().put(rawCourse(track = "MERDEKA").put("grade", 12)).toString()
        assertEquals(12, Codec.decodeCourses(ok).single().grade)
    }

    @Test
    fun encodingNeverThrowsOnNonFinitePercents() {
        val bad = listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
        val scores = bad.mapIndexed { i, p -> SchoolScore("b$i", "a", ScoreKind.UH, p, start) } + SchoolScore("ok", "a", ScoreKind.UH, 70.0, start)
        val practice = bad.map { PracticeResult("a", "Bab 1", it, now, PracticeSource.APP) } + PracticeResult("a", "Bab 2", 40.0, now, PracticeSource.APP)
        val courses = bad.mapIndexed { i, t -> course("t$i").copy(target = t) }

        assertEquals(listOf("ok"), Codec.decodeScores(Codec.encodeScores(scores)).map { it.id })
        assertEquals(listOf(40.0), Codec.decodePractice(Codec.encodePractice(practice)).map { it.percent })
        assertEquals(List(3) { null }, Codec.decodeCourses(Codec.encodeCourses(courses)).map { it.target })
    }

    @Test
    fun unknownTrackOrKindIsSkipped() {
        val courses = JSONArray().put(rawCourse(track = "SMP")).put(rawCourse(track = "MERDEKA")).toString()
        val scores = JSONArray().put(rawScore(50, kind = "QUIZ")).put(rawScore(50, kind = "PTS")).toString()
        val practice = JSONArray().put(rawPractice(50, source = "WEB")).put(rawPractice(50, source = "MANUAL")).toString()

        assertEquals(listOf(Track.MERDEKA), Codec.decodeCourses(courses).map { it.track })
        assertEquals(listOf(ScoreKind.PTS), Codec.decodeScores(scores).map { it.kind })
        assertEquals(listOf(PracticeSource.MANUAL), Codec.decodePractice(practice).map { it.source })
    }

    @Test
    fun garbageOrMissingJsonDecodesEmpty() {
        for (json in listOf(null, "", "{", "[1,2]")) {
            assertEquals(emptyList(), Codec.decodeCourses(json))
            assertEquals(emptyList(), Codec.decodeScores(json))
            assertEquals(emptyList(), Codec.decodePractice(json))
        }
    }

    @Test
    fun courseTargetOutsideRangeBecomesNull() {
        fun target(value: Any) = Codec.decodeCourses(JSONArray().put(rawCourse().put("target", value)).toString()).single().target

        assertNull(target(150))
        assertNull(target(-5))
        assertEquals(0.0, target(0))
        assertEquals(100.0, target(100))
    }

    @Test
    fun badOptionalExamDateKeepsTheCourse() {
        val course = Codec.decodeCourses(JSONArray().put(rawCourse().put("examDate", "bukan tanggal")).toString()).single()

        assertNull(course.examDate)
    }

    @Test
    fun gradeIsKeptOnlyFor10To12() {
        fun grade(value: Any) = Codec.decodeCourses(JSONArray().put(rawCourse().put("grade", value)).toString()).single().grade

        assertEquals(listOf(10, 11, 12), listOf(10, 11, 12).map { grade(it) })
        assertNull(grade(9))
        assertNull(grade(13))
        assertNull(grade(1_000_000_000_000L))
    }

    @Test
    fun duplicateIdsKeepTheFirst() {
        val courses = JSONArray().put(rawCourse("Satu", id = "same")).put(rawCourse("Dua", id = "same")).toString()
        val scores = JSONArray().put(rawScore(10, id = "same")).put(rawScore(20, id = "same")).toString()

        assertEquals(listOf("Satu"), Codec.decodeCourses(courses).map { it.name })
        assertEquals(listOf(10.0), Codec.decodeScores(scores).map { it.percent })
    }
}
