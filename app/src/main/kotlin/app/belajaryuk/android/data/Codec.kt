package app.belajaryuk.android.data

import app.belajaryuk.core.ClockReading
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.RunningSession
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.SessionTiming
import app.belajaryuk.core.Window
import app.belajaryuk.core.isStorable
import app.belajaryuk.core.isValid
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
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
        JSONObject()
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
        ).takeIf { isValid(time) }
    }

    fun encodeSession(s: ActiveSession): String {
        val timing = s.running.timing
        return putWindow(JSONObject(), s.running.window)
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
        ).takeIf { isStorable(running) }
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

    fun encodeHistory(list: List<HistoryEntry>): String = array(list) { e ->
        putWindow(JSONObject(), Window(e.start, e.end))
            .put("subject", e.subject)
            .put("outcome", e.outcome.name)
    }.toString()

    fun decodeHistory(json: String?): List<HistoryEntry> = list(json) { o ->
        val window = window(o)
        HistoryEntry(string(o, "subject"), window.start, window.end, Outcome.valueOf(string(o, "outcome")))
    }

    private fun <T> array(items: List<T>, encode: (T) -> JSONObject): JSONArray =
        JSONArray().also { array -> items.forEach { array.put(encode(it)) } }

    private fun <T : Any> list(json: String?, decode: (JSONObject) -> T?): List<T> {
        val array = runCatching { JSONArray(json.orEmpty()) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { runCatching { decode(array.getJSONObject(it)) }.getOrNull() }
    }

    private fun putWindow(o: JSONObject, w: Window): JSONObject =
        o.put("start", w.start.toEpochMilli()).put("end", w.end.toEpochMilli())

    private fun window(o: JSONObject) = Window(instant(o, "start"), instant(o, "end"))

    private fun instant(o: JSONObject, key: String): Instant = Instant.ofEpochMilli(number(o, key).toLong())

    private fun strings(values: Set<String>): JSONArray = JSONArray().also { array -> values.forEach { array.put(it) } }

    private fun stringSet(array: JSONArray): Set<String> = (0 until array.length()).map { typed<String>(array.get(it)) }.toSet()

    private inline fun <reified T> typed(value: Any?): T =
        value as? T ?: throw JSONException("Expected ${T::class.simpleName}")

    private fun string(o: JSONObject, key: String): String = typed(o.get(key))

    private fun number(o: JSONObject, key: String): Number = typed(o.get(key))
}
