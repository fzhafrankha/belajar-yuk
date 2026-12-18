package app.belajaryuk.android.lock

import android.webkit.ServiceWorkerClient
import android.webkit.ServiceWorkerController
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.belajaryuk.android.R
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.UnderlinedFieldFrame
import app.belajaryuk.android.ui.tabular
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.YouTubeDecision
import app.belajaryuk.core.typedAddress
import java.time.Duration

/** The study browser. Typed addresses pass the same gate as links; an empty [startUrl] opens a blank page. */
@Composable
fun BrowserScreen(
    web: WebAllow,
    startUrl: String,
    remaining: Duration,
    onPlay: (YouTubeDecision) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var blocked by remember { mutableStateOf<String?>(null) }
    var address by remember { mutableStateOf("") }
    // The gate outlives recompositions; these keep it calling the latest callbacks.
    val play by rememberUpdatedState(onPlay)
    val close by rememberUpdatedState(onClose)
    val gate = remember { WebGate(web, { play(it) }, { blocked = it }, onGone = { close() }) }
    val webView = remember {
        // Process-wide: set again whenever a browser opens, so it always holds this session's lists.
        ServiceWorkerController.getInstance().setServiceWorkerClient(gate.serviceWorkerClient)
        LockWebView(context).apply {
            // Hidden until the first page shows, so the dark lock and not a white page is seen; the gate shows it.
            alpha = 0f
            applyStudySettings()
            webViewClient = gate
            if (startUrl.isNotEmpty()) gate.open(this, startUrl)
        }
    }
    // The client is process-wide: without this the player would inherit the browser's gate.
    DisposableEffect(Unit) {
        onDispose { ServiceWorkerController.getInstance().setServiceWorkerClient(ServiceWorkerClient()) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { webView.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { webView.onResume() }
    BackHandler { if (webView.canGoBack()) webView.goBack() else onClose() }
    val keyboard = LocalSoftwareKeyboardController.current
    fun go() {
        keyboard?.hide()
        val url = typedAddress(address)
        blocked = if (url == null) address.trim() else null
        if (url != null) gate.open(webView, url)
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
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
            TextButton(onClick = { webView.reload() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.browser_reload)) }
            TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.browser_back_to_lock)) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            var focused by remember { mutableStateOf(false) }
            UnderlinedFieldFrame(stringResource(R.string.browser_address), focused, Modifier.weight(1f)) {
                BasicTextField(
                    address,
                    { address = it },
                    Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { go() }),
                )
            }
            Button(onClick = ::go, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.browser_open), style = PrimaryLabel) }
        }
        blocked?.let {
            Text(
                stringResource(R.string.browser_blocked, it),
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        // Clipped: a WebView with nothing loaded yet fills its whole canvas, which covered the toolbar.
        AndroidView({ webView }, Modifier.fillMaxWidth().weight(1f).clipToBounds(), onRelease = { it.destroy() })
    }
}
