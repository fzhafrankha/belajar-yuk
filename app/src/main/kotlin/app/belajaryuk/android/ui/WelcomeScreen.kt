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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R

@Composable
fun WelcomeScreen(onLanguage: (String) -> Unit, onStart: () -> Unit) {
    // Read from the strings in use, so the mark is right even while the app follows the phone.
    val shown = stringResource(R.string.language_code)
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
        LanguageOption(stringResource(R.string.language_indonesian), shown == "in") { onLanguage("in") }
        LanguageOption(stringResource(R.string.language_english), shown == "en") { onLanguage("en") }
        Spacer(Modifier.height(16.dp))
        Button(onStart, Modifier.fillMaxWidth()) { Text(stringResource(R.string.welcome_start)) }
    }
}

@Composable
private fun LanguageOption(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().semantics { selected = isSelected }
    // The check mark keeps the choice visible without relying on the soft fill alone.
    if (isSelected) {
        FilledTonalButton(onClick, modifier) { Text("✓ $label") }
    } else {
        OutlinedButton(onClick, modifier) { Text(label) }
    }
}
