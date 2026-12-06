package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Codec
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.quiz.loadQuiz
import app.belajaryuk.android.quiz.suggestionFor
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.intentionMatches

/**
 * [onStart] returns null once the session started, else the string saying why not. The allow lists and
 * the technique are copied from a schedule or chosen here.
 */
@Composable
fun StartNowScreen(
    onStart: (
        subject: String,
        intention: String,
        minutes: Int,
        allowedApps: Set<String>,
        web: WebAllow,
        breakPlan: BreakPlan?,
    ) -> Int?,
    onSetup: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val schedules = remember { Store(context).schedules.filter { it.allowedApps.isNotEmpty() || !it.web.isEmpty } }
    var apps by rememberSaveable { mutableStateOf(ArrayList<String>()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var webText by rememberSaveable { mutableStateOf(Codec.encodeWeb(WebAllow())) }
    var editingWeb by rememberSaveable { mutableStateOf(false) }
    val web = remember(webText) { Codec.decodeWeb(webText) }
    var subject by rememberSaveable { mutableStateOf("") }
    var intention by rememberSaveable { mutableStateOf("") }
    var minutesText by rememberSaveable { mutableStateOf(CoreConfig.DEFAULT_NOW_MINUTES.toString()) }
    val quiz = remember { loadQuiz(context) }
    var technique by rememberSaveable { mutableStateOf(suggestionFor(quiz, Store(context).quizAnswers)?.main?.id) }
    var studyText by rememberSaveable {
        mutableStateOf(quiz.technique(technique)?.breakPlan?.studyMinutes?.toString().orEmpty())
    }
    var restText by rememberSaveable {
        mutableStateOf(quiz.technique(technique)?.breakPlan?.breakMinutes?.toString().orEmpty())
    }
    val breakPlan = breakPlanFrom(quiz.technique(technique), studyText, restText)
    val planOk = quiz.technique(technique)?.breakPlan == null || breakPlan != null
    var failure by rememberSaveable { mutableStateOf<Int?>(null) }
    val intentionOk = intentionMatches(intention, intention)
    val minutes = minutesText.toIntOrNull()?.takeIf { it in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES }
    if (picking) {
        AppPicker(apps, { apps = ArrayList(it) }, onDone = { picking = false })
        return
    }
    if (editingWeb) {
        WebAllowEditor(web, { webText = Codec.encodeWeb(it) }, onDone = { editingWeb = false })
        return
    }
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.home_start_now),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        OutlinedTextField(
            subject,
            { subject = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.start_now_subject)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        CourseNameChips(subject, enabled = true) { subject = it }
        OutlinedTextField(
            intention,
            { intention = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.start_now_intention)) },
            supportingText = { Text(stringResource(R.string.start_now_intention_hint)) },
            isError = intention.isNotEmpty() && !intentionOk,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            minutesText,
            { minutesText = it.filter(Char::isDigit).take(4) },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.start_now_minutes)) },
            supportingText = {
                Text(stringResource(R.string.start_now_minutes_range, CoreConfig.MIN_DURATION_MINUTES, CoreConfig.MAX_DURATION_MINUTES))
            },
            isError = minutes == null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        )
        TechniqueField(
            technique, studyText, restText,
            enabled = true,
            onTechnique = { technique = it },
            onStudy = { studyText = it },
            onRest = { restText = it },
        )
        Text(pluralStringResource(R.plurals.apps_allowed_count, apps.size, apps.size), style = MaterialTheme.typography.titleMedium)
        if (schedules.isNotEmpty()) {
            Text(stringResource(R.string.start_now_copy), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in schedules) {
                    FilterChip(
                        selected = apps.toSet() == s.allowedApps && web == s.web &&
                            technique == s.technique && breakPlan == s.breakPlan,
                        onClick = {
                            apps = ArrayList(s.allowedApps)
                            webText = Codec.encodeWeb(s.web)
                            technique = s.technique
                            val plan = s.breakPlan ?: quiz.technique(s.technique)?.breakPlan
                            studyText = plan?.studyMinutes?.toString().orEmpty()
                            restText = plan?.breakMinutes?.toString().orEmpty()
                        },
                        label = { Text(s.subject.ifBlank { stringResource(R.string.session_untitled) }) },
                    )
                }
            }
        }
        OutlinedButton({ picking = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.apps_choose)) }
        Text(stringResource(R.string.apps_always), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton({ editingWeb = true }, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.web_button, web.entryCount))
        }
        failure?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error)
            if (it == R.string.start_now_failed) {
                OutlinedButton(onSetup, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_open_setup)) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Button(
            { failure = onStart(subject, intention, checkNotNull(minutes), apps.toSet(), web, breakPlan) },
            Modifier.fillMaxWidth(),
            enabled = intentionOk && minutes != null && planOk,
        ) { Text(stringResource(R.string.start_now_start)) }
        OutlinedButton(onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_cancel)) }
    }
}
