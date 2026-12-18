package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.HistoryEntry
import java.time.Duration

/** To the nearest minute: a session starts a moment after its window does. */
internal fun studiedMinutes(entry: HistoryEntry): Int =
    ((Duration.between(entry.start, entry.end).toMillis() + 30_000) / 60_000).toInt().coerceAtLeast(0)

/** Shown once after a completed session. */
@Composable
fun DoneScreen(entry: HistoryEntry, onHome: () -> Unit) {
    BackHandler(onBack = onHome)
    val minutes = studiedMinutes(entry)
    ScreenWithBottomBar(
        bottomBar = {
            Button(onHome, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.done_home), style = PrimaryLabel)
            }
        },
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(R.string.done_title),
            Modifier.semantics { heading() },
            color = doneGreen,
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(pluralStringResource(R.plurals.done_minutes, minutes, minutes), style = tabular(MaterialTheme.typography.titleLarge))
        Text(
            entry.subject.ifBlank { stringResource(R.string.session_untitled) },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
