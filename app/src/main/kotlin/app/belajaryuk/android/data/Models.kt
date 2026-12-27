package app.belajaryuk.android.data

import app.belajaryuk.core.AudioPick
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.NoiseColor
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.RepeatMode
import app.belajaryuk.core.RunningSession
import app.belajaryuk.core.ScaleSpec
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScoreScale
import app.belajaryuk.core.Track
import app.belajaryuk.core.WebAllow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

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

/** Sound choices only. What is playing is never stored, so a restarted app is silent. */
data class SoundSettings(
    val fileVolume: Int = CoreConfig.DEFAULT_FILE_VOLUME,
    val ambienceVolume: Int = CoreConfig.DEFAULT_AMBIENCE_VOLUME,
    val noiseVolume: Int = CoreConfig.DEFAULT_NOISE_VOLUME,
    val ambience: String? = null, // id in ambience.json; null = first item
    val noise: NoiseColor = NoiseColor.BROWN,
    val repeat: RepeatMode = RepeatMode.ALL,
    val picks: List<AudioPick> = emptyList(),
)

/** Question id to chosen option id, from the quiz data of [version]. */
data class QuizAnswers(val version: Int, val completedAt: Instant, val answers: Map<String, String>)

data class HistoryEntry(val subject: String, val start: Instant, val end: Instant, val outcome: Outcome)

/** School years a Merdeka subject can be in. */
val SCHOOL_GRADES = 10..12

enum class ScoreKind { UH, TUGAS, PTS, SAS }

enum class PracticeSource { APP, MANUAL }

/**
 * [grade] is the school year; [examDate] and [target] (a percent) are optional. [catalogId] is the shipped subject it was picked from.
 * [scale] is the grading scale of an Other subject; null is 0..100.
 */
data class Course(
    val id: String,
    val name: String,
    val track: Track,
    val grade: Int?,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val examDate: LocalDate?,
    val target: Double?,
    val catalogId: String? = null,
    val scale: ScaleSpec? = null,
)

/** How this subject's scores are typed and shown. */
val Course.gradeScale: ScoreScale get() = GradeScale.of(track, scale)

/** A school score as a percent, 0..100. */
data class SchoolScore(val id: String, val courseId: String, val kind: ScoreKind, val percent: Double, val date: LocalDate)

data class PracticeResult(val courseId: String, val chapter: String, val percent: Double, val at: Instant, val source: PracticeSource)
