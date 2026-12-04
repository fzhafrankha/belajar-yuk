package app.belajaryuk.android.lock

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.belajaryuk.android.R
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.core.intentionMatches
import kotlinx.coroutines.delay
import java.time.Duration

/** What is left of the early-exit wait; both times are SystemClock.elapsedRealtime(). */
internal fun exitWaitLeft(sinceMillis: Long, nowMillis: Long, waitSeconds: Int): Duration =
    Duration.ofMillis((sinceMillis + waitSeconds * 1000L - nowMillis).coerceAtLeast(0))

internal fun canStop(waitLeft: Duration, intention: String, typed: String): Boolean =
    waitLeft.isZero && intentionMatches(intention, typed)

/**
 * Stopping early: wait, then retype the intention. The wait starts when this screen is first shown;
 * the caller drops the screen when the user leaves or the activity stops. The intention is a plain
 * Text, so it cannot be selected or copied.
 */
@Composable
fun ExitScreen(
    intention: String,
    waitSeconds: Int,
    remaining: Duration,
    onStay: () -> Unit,
    onStop: () -> Unit,
    onEmergency: () -> Unit,
) {
    BackHandler(onBack = onStay)
    val since = remember { SystemClock.elapsedRealtime() }
    var waitLeft by remember { mutableStateOf(exitWaitLeft(since, since, waitSeconds)) }
    var typed by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (!waitLeft.isZero) {
            delay(200)
            waitLeft = exitWaitLeft(since, SystemClock.elapsedRealtime(), waitSeconds)
        }
    }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.exit_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(stringResource(R.string.exit_time_left, formatRemaining(remaining)), textAlign = TextAlign.Center)
        if (!waitLeft.isZero) {
            val time = formatRemaining(waitLeft)
            val label = stringResource(R.string.exit_wait_left)
            Text(
                time,
                Modifier.semantics { contentDescription = "$label $time" },
                color = DarkAmber,
                fontSize = 48.sp,
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                stringResource(R.string.exit_wait),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                stringResource(R.string.exit_retype),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(intention, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            OutlinedTextField(
                typed,
                { typed = it },
                Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.start_now_intention)) },
            )
        }
        Button(onStay, Modifier.fillMaxWidth()) { Text(stringResource(R.string.exit_stay)) }
        FilledTonalButton(onEmergency, Modifier.fillMaxWidth()) { Text(stringResource(R.string.lock_emergency_call)) }
        if (waitLeft.isZero) {
            TextButton(
                onStop,
                enabled = canStop(waitLeft, intention, typed),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.exit_stop), style = MaterialTheme.typography.bodySmall) }
        }
    }
}
