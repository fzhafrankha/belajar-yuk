package app.belajaryuk.android.ui

import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.PracticeSource
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.pearsonChapter
import java.time.Instant

/**
 * A past-paper score typed outside the session, after checking against the mark scheme. Always a percent, also on the
 * Edexcel tracks whose school scores are grades; null when [input] is not 0..100.
 */
fun pearsonScore(courseId: String, link: PearsonLink, input: String, at: Instant): PracticeResult? =
    GradeScale.parsePercent(input)?.let { PracticeResult(courseId, pearsonChapter(link), it, at, PracticeSource.MANUAL) }
