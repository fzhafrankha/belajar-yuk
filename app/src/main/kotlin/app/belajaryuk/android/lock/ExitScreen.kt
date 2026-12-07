package app.belajaryuk.android.lock

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.ui.CappedFontScale
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.ScreenWithBottomBar
import app.belajaryuk.android.ui.UnderlinedFieldFrame
import app.belajaryuk.android.ui.tabular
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
    // Keep studying is the one filled button; leaving is small text and only appears once the wait is over.
    ScreenWithBottomBar(
        modifier = Modifier.safeDrawingPadding(),
        bottomBar = {
            Button(onStay, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.exit_stay), style = PrimaryLabel) }
            TextButton(onEmergency, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.lock_emergency_call), style = MaterialTheme.typography.bodyMedium)
            }
            if (waitLeft.isZero) {
                TextButton(
                    onStop,
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    enabled = canStop(waitLeft, intention, typed),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.exit_stop), style = MaterialTheme.typography.bodySmall) }
            }
        },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.exit_title),
            Modifier.fillMaxWidth().semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.exit_time_left, formatRemaining(remaining)),
            Modifier.fillMaxWidth(),
            style = tabular(MaterialTheme.typography.bodyLarge),
            textAlign = TextAlign.Center,
        )
        if (!waitLeft.isZero) {
            val time = formatRemaining(waitLeft)
            val label = stringResource(R.string.exit_wait_left)
            CappedFontScale(1.5f) {
                Text(
                    time,
                    Modifier.fillMaxWidth().semantics { contentDescription = "$label $time" },
                    color = DarkAmber,
                    style = tabular(MaterialTheme.typography.displayMedium),
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                stringResource(R.string.exit_wait),
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                stringResource(R.string.exit_retype),
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(intention, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            var focused by remember { mutableStateOf(false) }
            UnderlinedFieldFrame(stringResource(R.string.start_now_intention), focused) {
                BasicTextField(
                    typed,
                    { typed = it },
                    Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}
