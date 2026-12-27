package app.belajaryuk.android.data

import app.belajaryuk.core.AudioPick
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.ClockReading
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.NoiseColor
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.RepeatMode
import app.belajaryuk.core.RunningSession
import app.belajaryuk.core.ScaleSpec
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.SessionTiming
import app.belajaryuk.core.Track
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.Window
import app.belajaryuk.core.YouTubeItem
import app.belajaryuk.core.isStorable
import app.belajaryuk.core.isValid
import app.belajaryuk.core.normalizeDomain
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * JSON for [Store]. Decoding never throws, and a null value is written by leaving its key out.
 * Android's org.json coerces types differently from the test copy, so scalars are read with get/opt
 * and type-checked, never with getString, getInt, optBoolean and the like.
 */
object Codec {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun encodeSchedules(list: List<Schedule>): String = array(list) { s ->
        val time = s.state.time
        putWeb(JSONObject(), s.web)
            .put("id", time.id)
            .put("days", JSONArray().also { days -> time.days.forEach { days.put(it.value) } })
            .put("start", time.start.format(timeFormat))
            .put("duration", time.durationMinutes)
            .put("enabled", time.enabled)
            .put("notBefore", s.state.notBefore.toEpochMilli())
            .put("handled", s.state.handled?.let { putWindow(JSONObject(), it) })
            .put("subject", s.subject)
            .put("intention", s.intention)
            .put("allowedApps", strings(s.allowedApps))
            .put("technique", s.technique)
            .put("breakPlan", s.breakPlan?.let(::breakJson))
    }.toString()

    /** A broken entry, or one failing [isValid], is skipped. */
    fun decodeSchedules(json: String?): List<Schedule> = list(json) { o ->
        val days = o.getJSONArray("days")
        val time = ScheduleTime(
            id = string(o, "id"),
            days = (0 until days.length()).map { DayOfWeek.of(typed<Number>(days.get(it)).toInt()) }.toSet(),
            start = LocalTime.parse(string(o, "start"), timeFormat),
            durationMinutes = number(o, "duration").toInt(),
            enabled = typed(o.get("enabled")),
        )
        Schedule(
            ScheduleState(
                time,
                notBefore = instant(o, "notBefore"),
                handled = if (o.has("handled")) window(o.getJSONObject("handled")) else null,
            ),
            subject = string(o, "subject"),
            intention = string(o, "intention"),
            allowedApps = stringSet(o.getJSONArray("allowedApps")),
            web = web(o),
            technique = (o.opt("technique") as? String)?.takeIf { it.isNotEmpty() },
            breakPlan = breakPlan(o),
        ).takeIf { isValid(time) }
    }

    fun encodeSession(s: ActiveSession): String {
        val timing = s.running.timing
        return putWeb(putWindow(JSONObject(), s.running.window), s.web)
            .put("scheduleId", s.running.scheduleId)
            .put("startedWall", timing.startedAt.wall.toEpochMilli())
            .put("startedElapsed", timing.startedAt.elapsedMillis)
            .put("bootCount", timing.startedAt.bootCount)
            .put("length", timing.length.toMillis())
            .put("subject", s.subject)
            .put("intention", s.intention)
            .put("allowedApps", strings(s.allowedApps))
            .put("lastSeenRemaining", s.lastSeenRemaining.toMillis())
            .put("permissionLost", s.permissionLost)
            .put("breakPlan", s.breakPlan?.let(::breakJson))
            .toString()
    }

    /** Null if broken or not [isStorable]. */
    fun decodeSession(json: String?): ActiveSession? = runCatching {
        val o = JSONObject(json.orEmpty())
        val startedAt = ClockReading(instant(o, "startedWall"), number(o, "startedElapsed").toLong(), number(o, "bootCount").toInt())
        val running = RunningSession(
            scheduleId = o.opt("scheduleId") as? String,
            window = window(o),
            timing = SessionTiming(startedAt, Duration.ofMillis(number(o, "length").toLong())),
        )
        ActiveSession(
            running,
            subject = string(o, "subject"),
            intention = string(o, "intention"),
            allowedApps = stringSet(o.getJSONArray("allowedApps")),
            lastSeenRemaining = Duration.ofMillis(number(o, "lastSeenRemaining").toLong()),
            permissionLost = o.opt("permissionLost") as? Boolean ?: false,
            web = web(o),
            breakPlan = breakPlan(o),
        ).takeIf { isStorable(running) }
    }.getOrNull()

    fun encodeWeb(w: WebAllow): String = putWeb(JSONObject(), w).toString()

    fun decodeWeb(json: String?): WebAllow =
        runCatching { JSONObject(json.orEmpty()) }.getOrNull()?.let(::web) ?: WebAllow()

    fun encodeQuizAnswers(a: QuizAnswers): String = JSONObject()
        .put("version", a.version)
        .put("completedAt", a.completedAt.toEpochMilli())
        .put("answers", JSONObject().also { o -> a.answers.forEach { (question, option) -> o.put(question, option) } })
        .toString()

    /** Null if broken; an answer that is not text is skipped on its own. */
    fun decodeQuizAnswers(json: String?): QuizAnswers? = runCatching {
        val o = JSONObject(json.orEmpty())
        val answers = mutableMapOf<String, String>()
        (o.opt("answers") as? JSONObject)?.let { stored ->
            // keys() is the one way to list them that Android and the test jar share.
            for (question in stored.keys()) (stored.opt(question) as? String)?.let { answers[question] = it }
        }
        QuizAnswers(number(o, "version").toInt(), instant(o, "completedAt"), answers)
    }.getOrNull()

    fun encodeSettings(s: AppSettings): String = JSONObject()
        .put("language", s.language)
        .put("theme", s.theme.name)
        .put("exitWaitSeconds", s.exitWaitSeconds)
        .put("messenger", s.messenger)
        .put("welcomed", s.welcomed)
        .toString()

    /** Each missing or broken field takes its default on its own. */
    fun decodeSettings(json: String?): AppSettings {
        val o = runCatching { JSONObject(json.orEmpty()) }.getOrNull() ?: return AppSettings()
        val defaults = AppSettings()
        return AppSettings(
            language = o.opt("language") as? String,
            theme = ThemeChoice.entries.firstOrNull { it.name == o.opt("theme") } ?: defaults.theme,
            // Bounded so that bad data can never make early exit instant.
            exitWaitSeconds = ((o.opt("exitWaitSeconds") as? Number)?.toInt() ?: defaults.exitWaitSeconds)
                .coerceIn(CoreConfig.MIN_EXIT_WAIT_SECONDS, CoreConfig.MAX_EXIT_WAIT_SECONDS),
            messenger = o.opt("messenger") as? String,
            welcomed = o.opt("welcomed") as? Boolean ?: defaults.welcomed,
        )
    }

    fun encodeSound(s: SoundSettings): String = JSONObject()
        .put("fileVolume", s.fileVolume)
        .put("ambienceVolume", s.ambienceVolume)
        .put("noiseVolume", s.noiseVolume)
        .put("ambience", s.ambience)
        .put("noise", s.noise.name)
        .put("repeat", s.repeat.name)
        .put("picks", array(s.picks) { JSONObject().put("uri", it.uri).put("folder", it.folder) })
        .toString()

    /** Each missing or broken field takes its default on its own; a broken pick is skipped on its own. */
    fun decodeSound(json: String?): SoundSettings {
        val o = runCatching { JSONObject(json.orEmpty()) }.getOrNull() ?: return SoundSettings()
        val defaults = SoundSettings()
        fun volume(key: String, default: Int) = ((o.opt(key) as? Number)?.toInt() ?: default).coerceIn(0, 100)
        return SoundSettings(
            fileVolume = volume("fileVolume", defaults.fileVolume),
            ambienceVolume = volume("ambienceVolume", defaults.ambienceVolume),
            noiseVolume = volume("noiseVolume", defaults.noiseVolume),
            ambience = o.opt("ambience") as? String,
            noise = NoiseColor.entries.firstOrNull { it.name == o.opt("noise") } ?: defaults.noise,
            repeat = RepeatMode.entries.firstOrNull { it.name == o.opt("repeat") } ?: defaults.repeat,
            picks = elements(o, "picks").filterIsInstance<JSONObject>().mapNotNull(::audioPick)
                .distinctBy { it.uri }
                .take(CoreConfig.MAX_AUDIO_PICKS),
        )
    }

    fun encodeHistory(list: List<HistoryEntry>): String = array(list) { e ->
        putWindow(JSONObject(), Window(e.start, e.end))
            .put("subject", e.subject)
            .put("outcome", e.outcome.name)
    }.toString()

    fun decodeHistory(json: String?): List<HistoryEntry> = list(json) { o ->
        val window = window(o)
        HistoryEntry(string(o, "subject"), window.start, window.end, Outcome.valueOf(string(o, "outcome")))
    }

    fun encodeCourses(list: List<Course>): String = array(list) { c ->
        JSONObject()
            .put("id", c.id)
            .put("name", c.name)
            .put("track", c.track.name)
            .put("grade", c.grade)
            .put("periodStart", c.periodStart.toString())
            .put("periodEnd", c.periodEnd.toString())
            .put("examDate", c.examDate?.toString())
            .put("target", c.target?.takeIf { it.isFinite() })
            .put("catalog", c.catalogId)
            .put("scale", c.scale?.let(::scaleJson))
    }.toString()

    private fun scaleJson(s: ScaleSpec): JSONObject =
        if (s.labels.isEmpty()) {
            JSONObject().put("kind", "numeric").put("min", s.min).put("max", s.max).put("higherIsBetter", s.higherIsBetter)
        } else {
            JSONObject().put("kind", "labels").put("labels", JSONArray(s.labels))
        }

    /** Null for anything but a usable scale, so a bad one reads as 0..100. */
    private fun scaleSpec(value: Any?): ScaleSpec? {
        val o = value as? JSONObject ?: return null
        val spec = when (o.opt("kind")) {
            "numeric" -> ScaleSpec(
                min = (o.opt("min") as? Number)?.toDouble() ?: return null,
                max = (o.opt("max") as? Number)?.toDouble() ?: return null,
                higherIsBetter = o.opt("higherIsBetter") as? Boolean ?: return null,
            )
            "labels" -> {
                val a = o.opt("labels") as? JSONArray ?: return null
                ScaleSpec(labels = List(a.length()) { a.opt(it) as? String ?: return null })
            }
            else -> return null
        }
        return spec.takeIf { GradeScale.of(it) != null }
    }

    /**
     * A broken entry, one with a bad name or period, an unknown track, or a repeated id is skipped.
     * A bad optional field (exam date, grade, target, catalog, scale) becomes null on its own; a scale is kept for Other only.
     * A course saved before catalog ids existed (no "catalog" key) gets the id of the subject in its own
     * track's [curricula] whose Indonesian or English name matches, ignoring case and outer spaces.
     */
    fun decodeCourses(json: String?, curricula: List<Curriculum> = emptyList()): List<Course> = list(json) { o ->
        val name = string(o, "name")
        val periodStart = date(o, "periodStart")
        val periodEnd = date(o, "periodEnd")
        val track = Track.valueOf(string(o, "track"))
        Course(
            id = string(o, "id"),
            name = name,
            track = track,
            grade = (o.opt("grade") as? Number)?.toLong()?.takeIf { it in SCHOOL_GRADES.first.toLong()..SCHOOL_GRADES.last.toLong() }?.toInt(),
            periodStart = periodStart,
            periodEnd = periodEnd,
            examDate = (o.opt("examDate") as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            target = (o.opt("target") as? Number)?.toDouble()?.takeIf { it.isFinite() && it in 0.0..100.0 },
            catalogId = if (o.has("catalog")) (o.opt("catalog") as? String)?.takeIf { it.isNotBlank() } else catalogIdByName(curricula, track, name),
            scale = scaleSpec(o.opt("scale")).takeIf { track == Track.OTHER },
        ).takeIf { name.isNotBlank() && name.length <= CoreConfig.MAX_COURSE_NAME && !periodEnd.isBefore(periodStart) }
    }.distinctBy { it.id }

    private fun catalogIdByName(curricula: List<Curriculum>, track: Track, name: String): String? {
        val wanted = name.trim().lowercase()
        return curricula.firstOrNull { it.track == track }?.subjects?.firstOrNull { s ->
            wanted == s.name.indonesian.trim().lowercase() || wanted == s.name.english.trim().lowercase()
        }?.id
    }

    /** A score or practice result with a NaN or infinite percent is left out: org.json would throw, and decoding skips it anyway. */
    fun encodeScores(list: List<SchoolScore>): String = array(list.filter { it.percent.isFinite() }) { s ->
        JSONObject()
            .put("id", s.id)
            .put("courseId", s.courseId)
            .put("kind", s.kind.name)
            .put("percent", s.percent)
            .put("date", s.date.toString())
    }.toString()

    /** A broken entry, an unknown kind, a percent outside 0..100, or a repeated id is skipped. */
    fun decodeScores(json: String?): List<SchoolScore> = list(json) { o ->
        SchoolScore(
            id = string(o, "id"),
            courseId = string(o, "courseId"),
            kind = ScoreKind.valueOf(string(o, "kind")),
            percent = percent(o),
            date = date(o, "date"),
        )
    }.distinctBy { it.id }

    fun encodePractice(list: List<PracticeResult>): String = array(list.filter { it.percent.isFinite() }) { r ->
        JSONObject()
            .put("courseId", r.courseId)
            .put("chapter", r.chapter)
            .put("percent", r.percent)
            .put("at", r.at.toEpochMilli())
            .put("source", r.source.name)
    }.toString()

    /** A broken entry, an unknown source, or a percent outside 0..100 is skipped. */
    fun decodePractice(json: String?): List<PracticeResult> = list(json) { o ->
        PracticeResult(
            courseId = string(o, "courseId"),
            chapter = string(o, "chapter"),
            percent = percent(o),
            at = instant(o, "at"),
            source = PracticeSource.valueOf(string(o, "source")),
        )
    }

    private fun <T> array(items: List<T>, encode: (T) -> JSONObject): JSONArray =
        JSONArray().also { array -> items.forEach { array.put(encode(it)) } }

    private fun <T : Any> list(json: String?, decode: (JSONObject) -> T?): List<T> {
        val array = runCatching { JSONArray(json.orEmpty()) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { runCatching { decode(array.getJSONObject(it)) }.getOrNull() }
    }

    private fun putWeb(o: JSONObject, w: WebAllow): JSONObject = o
        .put("sites", strings(w.sites))
        .put("google", w.google)
        .put(
            "youtube",
            array(w.youtube) { JSONObject().put("id", it.id).put("playlist", it.isPlaylist).put("label", it.label) },
        )

    /**
     * Never throws: a broken entry, or one registration could not have produced, is skipped on its own,
     * so its schedule or session stays.
     */
    private fun web(o: JSONObject): WebAllow = WebAllow(
        sites = elements(o, "sites").filterIsInstance<String>().filter { normalizeDomain(it) == it }.toSet(),
        google = o.opt("google") as? Boolean ?: false,
        youtube = elements(o, "youtube").filterIsInstance<JSONObject>().mapNotNull(::youTubeItem).filter(::isStorable),
    )

    private fun youTubeItem(o: JSONObject): YouTubeItem? {
        val id = o.opt("id") as? String ?: return null
        val isPlaylist = o.opt("playlist") as? Boolean ?: return null
        return YouTubeItem(id, isPlaylist, o.opt("label") as? String ?: "")
    }

    private fun audioPick(o: JSONObject): AudioPick? {
        val uri = o.opt("uri") as? String ?: return null
        val folder = o.opt("folder") as? Boolean ?: return null
        return AudioPick(uri, folder)
    }

    private fun elements(o: JSONObject, key: String): List<Any?> {
        val array = o.opt(key) as? JSONArray ?: return emptyList()
        return (0 until array.length()).map { array.opt(it) }
    }

    private fun breakJson(p: BreakPlan): JSONObject = JSONObject().put("study", p.studyMinutes).put("break", p.breakMinutes)

    /** Never throws, not even for a value [BreakPlan] refuses: its schedule or session stays. */
    private fun breakPlan(o: JSONObject): BreakPlan? {
        val plan = o.opt("breakPlan") as? JSONObject ?: return null
        val study = plan.opt("study") as? Number ?: return null
        val rest = plan.opt("break") as? Number ?: return null
        return runCatching { BreakPlan(study.toInt(), rest.toInt()) }.getOrNull()
    }

    private fun putWindow(o: JSONObject, w: Window): JSONObject =
        o.put("start", w.start.toEpochMilli()).put("end", w.end.toEpochMilli())

    private fun window(o: JSONObject) = Window(instant(o, "start"), instant(o, "end"))

    private fun date(o: JSONObject, key: String): LocalDate = LocalDate.parse(string(o, key))

    /** Throws, so the entry is skipped, unless the percent is finite and within 0..100. */
    private fun percent(o: JSONObject): Double =
        number(o, "percent").toDouble().also { if (!it.isFinite() || it !in 0.0..100.0) throw JSONException("Percent out of range") }

    private fun instant(o: JSONObject, key: String): Instant = Instant.ofEpochMilli(number(o, key).toLong())

    private fun strings(values: Set<String>): JSONArray = JSONArray().also { array -> values.forEach { array.put(it) } }

    private fun stringSet(array: JSONArray): Set<String> = (0 until array.length()).map { typed<String>(array.get(it)) }.toSet()

    private inline fun <reified T> typed(value: Any?): T =
        value as? T ?: throw JSONException("Expected ${T::class.simpleName}")

    private fun string(o: JSONObject, key: String): String = typed(o.get(key))

    private fun number(o: JSONObject, key: String): Number = typed(o.get(key))
}
