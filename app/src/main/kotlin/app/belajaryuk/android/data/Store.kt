package app.belajaryuk.android.data

import android.content.Context
import app.belajaryuk.core.CoreConfig

/** [new] added at the end; past [CoreConfig.PRACTICE_LIMIT] the oldest are dropped. */
internal fun withPractice(list: List<PracticeResult>, new: PracticeResult): List<PracticeResult> =
    (list + new).takeLast(CoreConfig.PRACTICE_LIMIT)

/**
 * Keeps no copy in memory: activity, service and receivers each make their own Store. The session,
 * the Do-Not-Disturb snapshot and the pending done screen use commit(), so they are on disk if the
 * process dies next.
 */
class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("belajaryuk", Context.MODE_PRIVATE)

    var schedules: List<Schedule>
        get() = Codec.decodeSchedules(prefs.getString(SCHEDULES, null))
        set(value) = prefs.edit().putString(SCHEDULES, Codec.encodeSchedules(value)).apply()

    var session: ActiveSession?
        get() = Codec.decodeSession(prefs.getString(SESSION, null))
        set(value) = commit(SESSION, value?.let(Codec::encodeSession))

    var settings: AppSettings
        get() = Codec.decodeSettings(prefs.getString(SETTINGS, null))
        set(value) = prefs.edit().putString(SETTINGS, Codec.encodeSettings(value)).apply()

    var sound: SoundSettings
        get() = Codec.decodeSound(prefs.getString(SOUND, null))
        set(value) = prefs.edit().putString(SOUND, Codec.encodeSound(value)).apply()

    var quizAnswers: QuizAnswers?
        get() = Codec.decodeQuizAnswers(prefs.getString(QUIZ_ANSWERS, null))
        set(value) = prefs.edit().putString(QUIZ_ANSWERS, value?.let(Codec::encodeQuizAnswers)).apply()

    var zenSnapshot: String?
        get() = prefs.getString(ZEN_SNAPSHOT, null)
        set(value) = commit(ZEN_SNAPSHOT, value)

    /** A completed session whose done screen has not been shown yet. */
    var pendingDone: HistoryEntry?
        get() = Codec.decodeHistory(prefs.getString(PENDING_DONE, null)).firstOrNull()
        set(value) = commit(PENDING_DONE, value?.let { Codec.encodeHistory(listOf(it)) })

    /** The schedule occurrence whose 5-minute warning was already posted. */
    var warned: String?
        get() = prefs.getString(WARNED, null)
        set(value) = commit(WARNED, value)

    val history: List<HistoryEntry>
        get() = Codec.decodeHistory(prefs.getString(HISTORY, null))

    fun addHistory(e: HistoryEntry) {
        val kept = (history + e).takeLast(CoreConfig.HISTORY_LIMIT)
        prefs.edit().putString(HISTORY, Codec.encodeHistory(kept)).apply()
    }

    var courses: List<Course>
        get() = Codec.decodeCourses(prefs.getString(COURSES, null), loadSubjects(context))
        set(value) = prefs.edit().putString(COURSES, Codec.encodeCourses(value)).apply()

    var scores: List<SchoolScore>
        get() = Codec.decodeScores(prefs.getString(SCORES, null))
        set(value) = prefs.edit().putString(SCORES, Codec.encodeScores(value)).apply()

    var practice: List<PracticeResult>
        get() = Codec.decodePractice(prefs.getString(PRACTICE, null))
        set(value) = prefs.edit().putString(PRACTICE, Codec.encodePractice(value)).apply()

    fun addPractice(r: PracticeResult) {
        practice = withPractice(practice, r)
    }

    /** The raw stored strings of courses, scores, practice and history, unparsed: equal lists mean the dashboard input is unchanged. */
    fun rawKey(): List<String?> = listOf(COURSES, SCORES, PRACTICE, HISTORY).map { prefs.getString(it, null) }

    /** A null [value] removes the key. */
    private fun commit(key: String, value: String?) {
        prefs.edit().putString(key, value).commit()
    }

    private companion object {
        const val SCHEDULES = "schedules"
        const val SESSION = "session"
        const val SETTINGS = "settings"
        const val ZEN_SNAPSHOT = "zenSnapshot"
        const val HISTORY = "history"
        const val PENDING_DONE = "pendingDone"
        const val WARNED = "warned"
        const val QUIZ_ANSWERS = "quizAnswers"
        const val SOUND = "sound"
        const val COURSES = "courses"
        const val SCORES = "scores"
        const val PRACTICE = "practice"
    }
}
