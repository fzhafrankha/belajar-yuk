package app.belajaryuk.android.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.PracticeSource
import app.belajaryuk.android.practice.ChapterResult
import app.belajaryuk.android.practice.IndexResult
import app.belajaryuk.android.practice.PearsonPdfSource
import app.belajaryuk.android.practice.PracticeRepository
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.HairlineRow
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.RadioOption
import app.belajaryuk.android.ui.bottomHairline
import app.belajaryuk.android.ui.formatNumber
import app.belajaryuk.android.ui.tabular
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.PracticeChapter
import app.belajaryuk.core.PracticePack
import app.belajaryuk.core.chaptersFor
import app.belajaryuk.core.pearsonLinksFor
import app.belajaryuk.core.practicePercent
import java.time.Duration
import java.time.Instant

private val ProgressSaver = Saver<PracticeProgress, String>({ it.toSaved() }, ::practiceProgressFromSaved)

/**
 * Practice inside the locked session, in place of the lock screen's content. Pack text is shown only as plain text, and
 * nothing here opens another app, a page or a link. The chapter list is fetched when this screen opens and a chapter
 * when it is tapped; leaving the screen or the session ending cancels either. Back leads from a chapter to the chapter
 * list, dropping its answers, and from the list to the lock. Only a finished practice is passed to [onSave], once.
 * IGCSE and A Level subjects with official past papers in [pearsonLinks] also get those, in [PearsonScreen].
 */
@Composable
fun PracticeScreen(
    courses: List<Course>,
    repository: PracticeRepository,
    pearsonLinks: List<PearsonLink>,
    pearsonSource: PearsonPdfSource,
    remaining: Duration,
    onSave: (PracticeResult) -> Unit,
    onClose: () -> Unit,
) {
    var courseId by rememberSaveable { mutableStateOf(courses.singleOrNull()?.id) }
    var progress by rememberSaveable(stateSaver = ProgressSaver) { mutableStateOf(NO_PRACTICE) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    // Saveable: the list of papers downloads nothing until one is tapped.
    var papersOpen by rememberSaveable { mutableStateOf(false) }
    // Here and not in the list, so coming back from a chapter does not fetch the list again.
    val indexResult by produceState<IndexResult?>(null) { value = repository.loadIndex() }
    val index = when (val r = indexResult) {
        is IndexResult.Fresh -> r.index
        is IndexResult.Stored -> r.index
        else -> null
    }
    val course = courses.firstOrNull { it.id == courseId }
    val catalogId = course?.catalogId
    val chapters = if (index != null && course != null && catalogId != null) {
        chaptersFor(index, course.track, catalogId, course.grade)
    } else {
        emptyList()
    }
    // After a restore the saved chapter is found again through the list; an id no longer listed shows the list.
    val chapter = chapters.firstOrNull { it.id == progress.chapterId }
    val papers = if (course != null && catalogId != null) pearsonLinksFor(pearsonLinks, course.track, catalogId) else emptyList()
    if (papersOpen && chapter == null && papers.isNotEmpty()) {
        // In place of this screen: the pages need a lazy list, which cannot sit in this screen's scroll.
        PearsonScreen(papers, pearsonSource, remaining, onLeave = { papersOpen = false }, onClose = onClose)
        return
    }
    val leaveChapter = {
        progress = NO_PRACTICE
        page = 0
    }
    BackHandler { if (chapter != null) leaveChapter() else onClose() }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        SessionTopRow(remaining, onClose)
        // Not keyed: that would open the chapter again for every question. Each question and the summary start at their top.
        val scroll = rememberScrollState()
        LaunchedEffect(chapter?.id, page, progress.finished) { scroll.scrollTo(0) }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (course != null && chapter != null) {
                ChapterRun(
                    chapter,
                    repository,
                    progress,
                    page,
                    onAnswer = { q, option -> progress = progress.answer(q, option) },
                    onPage = { page = it },
                    onFinish = { pack ->
                        // Read again at the tap: a second tap before the summary is drawn finds it saved.
                        if (!progress.saved) {
                            val done = progress.finish().markSaved()
                            progress = done
                            if (done.hasAnswers) onSave(PracticeResult(course.id, chapter.id, practicePercent(pack, done.choices), Instant.now(), PracticeSource.APP))
                        }
                    },
                    onLeave = leaveChapter,
                    onClose = onClose,
                )
            } else {
                ChapterList(
                    courses,
                    course,
                    indexResult,
                    chapters,
                    papers,
                    onCourse = { courseId = it },
                    onPapers = { papersOpen = true },
                    onChapter = {
                        progress = PracticeProgress(it.id, emptyMap(), finished = false, saved = false)
                        page = 0
                    },
                )
            }
        }
    }
}

/** The subject choice (when there is more than one), the state of the chapter list, and its chapters. */
@Composable
private fun ChapterList(
    courses: List<Course>,
    course: Course?,
    indexResult: IndexResult?,
    chapters: List<PracticeChapter>,
    papers: List<PearsonLink>,
    onCourse: (String) -> Unit,
    onPapers: () -> Unit,
    onChapter: (PracticeChapter) -> Unit,
) {
    if (courses.size > 1) {
        PracticeTitle(stringResource(R.string.practice_subject))
        Column(Modifier.selectableGroup()) {
            for (c in courses) RadioOption(c.name, c.id == course?.id, enabled = true) { onCourse(c.id) }
        }
    }
    if (course == null) return
    PracticeTitle(stringResource(R.string.practice_chapters))
    when (indexResult) {
        null -> Text(stringResource(R.string.practice_loading))
        is IndexResult.Unavailable -> if (indexResult.offline) {
            Text(stringResource(R.string.practice_index_offline))
        } else {
            Text(stringResource(R.string.practice_index_failed), color = MaterialTheme.colorScheme.error)
        }
        is IndexResult.Stored -> PracticeMuted(stringResource(R.string.practice_index_stored))
        is IndexResult.Fresh -> Unit
    }
    if (indexResult !is IndexResult.Unavailable && indexResult != null && chapters.isEmpty()) {
        Text(stringResource(R.string.practice_no_chapters))
    }
    val language = stringResource(R.string.quiz_content_language)
    Column(Modifier.fillMaxWidth()) {
        for (c in chapters) PracticeRow(c.title.pick(language)) { onChapter(c) }
    }
    if (papers.isNotEmpty()) {
        PracticeTitle(stringResource(R.string.pearson_title))
        PracticeMuted(stringResource(R.string.pearson_source))
        PracticeRow(stringResource(R.string.pearson_open), onPapers)
    }
}

/** Opens [chapter] through the repository (the stored copy when there is one) and runs its questions. */
@Composable
private fun ChapterRun(
    chapter: PracticeChapter,
    repository: PracticeRepository,
    progress: PracticeProgress,
    page: Int,
    onAnswer: (String, Int) -> Unit,
    onPage: (Int) -> Unit,
    onFinish: (PracticePack) -> Unit,
    onLeave: () -> Unit,
    onClose: () -> Unit,
) {
    val result by produceState<ChapterResult?>(null, chapter) { value = repository.openChapter(chapter) }
    PracticeTitle(chapter.title.pick(stringResource(R.string.quiz_content_language)))
    when (val r = result) {
        null -> Text(stringResource(R.string.practice_loading))
        ChapterResult.Offline -> {
            Text(stringResource(R.string.practice_chapter_offline))
            TextButton(onClick = onLeave, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_back_to_chapters)) }
        }
        ChapterResult.Failed, ChapterResult.Blocked -> {
            Text(stringResource(R.string.practice_chapter_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onLeave, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_back_to_chapters)) }
        }
        is ChapterResult.Ready -> if (progress.finished) {
            Summary(r.pack, progress, onLeave, onClose)
        } else {
            Question(r.pack, progress, page, onAnswer, onPage, onFinish)
        }
    }
}

@Composable
private fun Question(
    pack: PracticePack,
    progress: PracticeProgress,
    page: Int,
    onAnswer: (String, Int) -> Unit,
    onPage: (Int) -> Unit,
    onFinish: (PracticePack) -> Unit,
) {
    val last = pack.questions.lastIndex
    val shown = page.coerceIn(0, last)
    val q = pack.questions[shown]
    Text(
        stringResource(R.string.practice_progress, shown + 1, pack.questions.size),
        color = DarkAmber,
        style = tabular(MaterialTheme.typography.labelLarge),
    )
    if (!q.reviewed) PracticeMuted(stringResource(R.string.practice_not_reviewed))
    Text(q.text, style = MaterialTheme.typography.titleLarge)
    Column(Modifier.selectableGroup()) {
        q.options.forEachIndexed { i, option ->
            RadioOption(option, progress.choices[q.id] == i, enabled = true) { onAnswer(q.id, i) }
        }
    }
    // Wraps at the largest font size.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shown > 0) TextButton(onClick = { onPage(shown - 1) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_previous)) }
        if (shown < last) {
            Button(onClick = { onPage(shown + 1) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_next), style = PrimaryLabel) }
        } else {
            Button(onClick = { onFinish(pack) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_finish), style = PrimaryLabel) }
        }
    }
    if (shown == last) PracticeMuted(stringResource(R.string.practice_unanswered_wrong))
}

/** The percent and, for each wrong or unanswered question, the answers and the explanation. Neutral colours: the lock does not know the target. */
@Composable
private fun Summary(pack: PracticePack, progress: PracticeProgress, onLeave: () -> Unit, onClose: () -> Unit) {
    val percent = formatNumber(practicePercent(pack, progress.choices), LocalConfiguration.current.locales[0])
    Text(
        stringResource(R.string.practice_result, percent),
        Modifier.semantics { heading() },
        style = tabular(MaterialTheme.typography.displayMedium),
    )
    val wrong = pack.questions.filter { progress.choices[it.id] != it.key }
    if (wrong.isEmpty()) {
        Text(stringResource(R.string.practice_all_correct))
    } else {
        PracticeTitle(stringResource(R.string.practice_review))
        for (q in wrong) {
            Column(Modifier.fillMaxWidth().bottomHairline().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!q.reviewed) PracticeMuted(stringResource(R.string.practice_not_reviewed))
                Text(q.text, style = MaterialTheme.typography.titleMedium)
                val chosen = progress.choices[q.id]?.let(q.options::getOrNull)
                PracticeMuted(if (chosen == null) stringResource(R.string.practice_no_answer) else stringResource(R.string.practice_your_answer, chosen))
                Text(stringResource(R.string.practice_correct_answer, q.options[q.key]))
                if (q.explanation.isNotBlank()) PracticeMuted(q.explanation)
            }
        }
    }
    TextButton(onClick = onLeave, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_back_to_chapters)) }
    Button(onClick = onClose, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.browser_back_to_lock), style = PrimaryLabel) }
}

/** Outside any scroll: the way back to the lock, and so to the emergency call, stays on screen. */
@Composable
internal fun SessionTopRow(remaining: Duration, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val time = formatRemaining(remaining)
        val timeLeft = stringResource(R.string.lock_time_left)
        Text(
            time,
            Modifier.weight(1f).semantics { contentDescription = "$timeLeft $time" },
            color = DarkAmber,
            style = tabular(MaterialTheme.typography.titleLarge),
        )
        TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.browser_back_to_lock)) }
    }
}

/** A tappable list row, no card; plain text inside. */
@Composable
internal fun PracticeRow(label: String, onClick: () -> Unit) {
    HairlineRow(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun PracticeTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun PracticeMuted(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}
