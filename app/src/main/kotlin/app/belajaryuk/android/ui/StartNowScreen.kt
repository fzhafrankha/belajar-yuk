package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.intentionMatches

/** [onStart] returns false when the session could not start (required permissions missing). */
@Composable
fun StartNowScreen(
    onStart: (subject: String, intention: String, minutes: Int) -> Boolean,
    onSetup: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var subject by rememberSaveable { mutableStateOf("") }
    var intention by rememberSaveable { mutableStateOf("") }
    var minutesText by rememberSaveable { mutableStateOf(CoreConfig.DEFAULT_NOW_MINUTES.toString()) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val intentionOk = intentionMatches(intention, intention)
    val minutes = minutesText.toIntOrNull()?.takeIf { it in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES }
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
        Text(stringResource(R.string.start_now_allowed), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (failed) {
            Text(stringResource(R.string.start_now_failed), color = MaterialTheme.colorScheme.error)
            OutlinedButton(onSetup, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_open_setup)) }
        }
        Spacer(Modifier.height(4.dp))
        Button(
            { failed = !onStart(subject, intention, checkNotNull(minutes)) },
            Modifier.fillMaxWidth(),
            enabled = intentionOk && minutes != null,
        ) { Text(stringResource(R.string.start_now_start)) }
        OutlinedButton(onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_cancel)) }
    }
}
