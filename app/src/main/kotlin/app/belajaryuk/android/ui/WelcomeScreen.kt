package app.belajaryuk.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R

@Composable
fun WelcomeScreen(onLanguage: (String) -> Unit, onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(R.string.welcome_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        LanguageChoice(enabled = true, onLanguage)
        Spacer(Modifier.height(16.dp))
        Button(onStart, Modifier.fillMaxWidth()) { Text(stringResource(R.string.welcome_start)) }
    }
}

/** Marks the language of the strings in use, so it is right even while the app follows the phone. */
@Composable
internal fun LanguageChoice(enabled: Boolean, onChoose: (String) -> Unit) {
    val shown = stringResource(R.string.language_code)
    RadioCard {
        RadioOption(stringResource(R.string.language_indonesian), shown == "in", enabled) { onChoose("in") }
        RadioOption(stringResource(R.string.language_english), shown == "en", enabled) { onChoose("en") }
    }
}
