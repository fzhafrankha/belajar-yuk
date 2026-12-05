package app.belajaryuk.android.ui

import android.os.SystemClock
import android.view.ViewConfiguration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.QuizAnswers
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.quiz.loadQuiz
import app.belajaryuk.android.quiz.suggestionFor
import app.belajaryuk.core.Quiz
import app.belajaryuk.core.Technique
import app.belajaryuk.core.fillBreakPlan
import app.belajaryuk.core.suggest
import java.time.Instant

private const val INTRO = -1

/** Only known question/option pairs; null when none: a quiz with nothing answered is not stored. */
internal fun finishedAnswers(quiz: Quiz, answers: Map<String, String>, now: Instant): QuizAnswers? {
    val known = answers.filter { (questionId, optionId) ->
        quiz.questions.any { q -> q.id == questionId && q.options.any { it.id == optionId } }
    }
    return if (known.isEmpty()) null else QuizAnswers(quiz.version, now, known)
}

/** A double tap's second tap arrives after the next question is drawn, in the same place. */
internal fun tapAccepted(shownAt: Long, now: Long, window: Long): Boolean = now - shownAt >= window

/** Opens on the stored suggestion when there is one. Leaving before the last question stores nothing. */
@Composable
fun QuizScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val quiz = remember { loadQuiz(context) }
    val result = quiz.questions.size
    val stored = remember { store.quizAnswers?.takeIf { suggestionFor(quiz, it) != null } }
    // INTRO, a question index, or [result].
    var page by rememberSaveable { mutableIntStateOf(if (stored == null) INTRO else result) }
    // "question=option": a list of strings survives rotation and process death as it is.
    var chosen by rememberSaveable {
        mutableStateOf(ArrayList(stored?.answers.orEmpty().map { (q, o) -> "$q=$o" }))
    }
    val answers = chosen.associate { it.substringBefore('=') to it.substringAfter('=') }
    val language = stringResource(R.string.quiz_content_language)

    /** [index] is the question shown, so a second tap before the redraw does not skip one. */
    fun answer(index: Int, optionId: String?) {
        val questionId = quiz.questions[index].id
        val kept = ArrayList(chosen.filterNot { it.substringBefore('=') == questionId })
        if (optionId != null) kept.add("$questionId=$optionId")
        chosen = kept
        if (index + 1 == result) {
            val given = kept.associate { it.substringBefore('=') to it.substringAfter('=') }
            finishedAnswers(quiz, given, Instant.now())?.let { store.quizAnswers = it }
        }
        page = index + 1
    }

    BackHandler { if (page in 0 until result) page-- else onDone() }

    // Keyed, so each page starts at its top.
    key(page) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val shown = page
            when {
                shown == INTRO -> Intro(quiz, onStart = { page = 0 }, onSkip = onDone)
                shown < result -> {
                    val question = quiz.questions[shown]
                    val shownAt = remember { SystemClock.uptimeMillis() }
                    fun tap(optionId: String?) {
                        val window = ViewConfiguration.getDoubleTapTimeout().toLong()
                        if (tapAccepted(shownAt, SystemClock.uptimeMillis(), window)) answer(shown, optionId)
                    }
                    PageTitle(stringResource(R.string.quiz_progress, shown + 1, result))
                    Text(question.text.pick(language), style = MaterialTheme.typography.titleLarge)
                    RadioCard {
                        for (option in question.options) {
                            RadioOption(option.text.pick(language), answers[question.id] == option.id, enabled = true) {
                                tap(option.id)
                            }
                        }
                    }
                    OutlinedButton({ tap(null) }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.quiz_skip_question))
                    }
                    TextButton(onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_skip)) }
                }
                else -> Result(
                    quiz,
                    answers,
                    language,
                    onRetake = {
                        chosen = ArrayList()
                        page = INTRO
                    },
                    onHome = onDone,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Intro(quiz: Quiz, onStart: () -> Unit, onSkip: () -> Unit) {
    val count = quiz.questions.size
    PageTitle(stringResource(R.string.quiz_title))
    Text(pluralStringResource(R.plurals.quiz_intro, count, count))
    Muted(R.string.quiz_privacy)
    Muted(R.string.quiz_disclaimer)
    Button(onStart, Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_start)) }
    OutlinedButton(onSkip, Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_skip)) }
}

/** Never shows points. */
@Composable
private fun ColumnScope.Result(
    quiz: Quiz,
    answers: Map<String, String>,
    language: String,
    onRetake: () -> Unit,
    onHome: () -> Unit,
) {
    val suggestion = suggest(quiz, answers)
    if (suggestion == null) {
        PageTitle(stringResource(R.string.quiz_title))
        Text(pluralStringResource(R.plurals.quiz_too_few, quiz.minAnswered, quiz.minAnswered))
        Text(stringResource(R.string.quiz_choose_later))
    } else {
        PageTitle(stringResource(R.string.quiz_result_title))
        TechniqueCard(R.string.quiz_main_technique, suggestion.main, language)
        TechniqueCard(R.string.quiz_support_technique, suggestion.support, language)
        Text(stringResource(R.string.quiz_closing))
        Muted(R.string.quiz_disclaimer)
    }
    Button(onRetake, Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_retake)) }
    OutlinedButton(onHome, Modifier.fillMaxWidth()) { Text(stringResource(R.string.done_home)) }
}

@Composable
private fun TechniqueCard(label: Int, technique: Technique, language: String) {
    val plan = technique.breakPlan
    val minutes = technique.suggestedMinutes
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Muted(label)
            Text(
                technique.name.pick(language),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(stringResource(R.string.quiz_why), style = MaterialTheme.typography.titleMedium)
            Text(technique.why.pick(language))
            Text(stringResource(R.string.quiz_steps), style = MaterialTheme.typography.titleMedium)
            technique.steps.forEachIndexed { i, step ->
                Text("${i + 1}. " + fillBreakPlan(step.pick(language), plan))
            }
            Text(pluralStringResource(R.plurals.quiz_session_minutes, minutes, minutes))
            if (plan != null) Text(stringResource(R.string.quiz_break_plan, plan.studyMinutes, plan.breakMinutes))
        }
    }
}

@Composable
private fun PageTitle(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
}
