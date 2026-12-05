package app.belajaryuk.android.data

import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.RunningSession
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.WebAllow
import java.time.Duration
import java.time.Instant

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

data class Schedule(
    val state: ScheduleState,
    val subject: String,
    val intention: String,
    val allowedApps: Set<String>,
    val web: WebAllow = WebAllow(),
    val technique: String? = null,
    val breakPlan: BreakPlan? = null,
)

data class ActiveSession(
    val running: RunningSession,
    val subject: String,
    val intention: String,
    val allowedApps: Set<String>,
    val lastSeenRemaining: Duration,
    val permissionLost: Boolean = false,
    val web: WebAllow = WebAllow(),
    val breakPlan: BreakPlan? = null,
)

data class AppSettings(
    val language: String? = null,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val exitWaitSeconds: Int = CoreConfig.DEFAULT_EXIT_WAIT_SECONDS,
    val messenger: String? = null,
    val welcomed: Boolean = false,
)

/** Question id to chosen option id, from the quiz data of [version]. */
data class QuizAnswers(val version: Int, val completedAt: Instant, val answers: Map<String, String>)

data class HistoryEntry(val subject: String, val start: Instant, val end: Instant, val outcome: Outcome)
