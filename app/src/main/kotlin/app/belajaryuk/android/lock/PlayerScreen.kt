package app.belajaryuk.android.lock

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.belajaryuk.android.R
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.tabular
import app.belajaryuk.android.ui.webViewVersion
import app.belajaryuk.core.YouTubeDecision
import app.belajaryuk.core.playerHtml
import app.belajaryuk.core.webViewSupportsPlayer
import java.io.ByteArrayInputStream
import java.time.Duration

// YouTube's smallest allowed embedded player viewport, in each direction.
private val MIN_PLAYER_SIZE = 200.dp

// What the embed's own frames may navigate to.
private val FRAME_SCHEMES = setOf("http", "https", "about", "data", "blob")

/** Only web addresses are handed to other apps; intent:, market:, tel:, file: and the rest open nothing. */
internal fun forwardsLink(scheme: String?): Boolean =
    scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)

/**
 * The official YouTube embed for one video or playlist of the session. Nothing is drawn over the
 * player and nothing inside it is blocked; links that leave it go to the system, where the lock
 * treats the target app like any other.
 */
@Composable
fun PlayerScreen(play: YouTubeDecision, remaining: Duration, onClose: () -> Unit) {
    val context = LocalContext.current
    val activity = checkNotNull(LocalActivity.current)
    val close by rememberUpdatedState(onClose)
    val supported = remember { webViewSupportsPlayer(webViewVersion()) }
    // The app's identity for YouTube: both the origin parameter and the Referer.
    val origin = "https://" + context.packageName
    val html = remember(play) { playerHtml(play, origin) }
    if (html == null) {
        DisposableEffect(Unit) {
            close()
            onDispose {}
        }
        return
    }
    val chrome = remember { PlayerChrome(activity) }
    val webView = remember {
        if (!supported) return@remember null
        LockWebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
            // The player page is black too, so nothing flashes white before it shows.
            setBackgroundColor(Color.BLACK)
            applyPlayerSettings()
            webViewClient = PlayerClient { close() }
            webChromeClient = chrome
            loadDataWithBaseURL(origin, html, "text/html", "utf-8", null)
        }
    }
    BackHandler { if (!chrome.exitFullScreen()) close() }
    // The lock can be back in front after Home before the activity ever stops, so a pause is what
    // silences the video then.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { webView?.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { webView?.onResume() }
    // No playback in the background. Recomposition waits until the screen is back, so the page is
    // dropped here and not left to disposal.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        chrome.exitFullScreen()
        webView?.loadUrl("about:blank")
        close()
    }
    DisposableEffect(Unit) { onDispose { chrome.release() } }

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
            Button(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.browser_back_to_lock), style = PrimaryLabel) }
        }
        if (webView == null) {
            Text(stringResource(R.string.web_youtube_update_webview), Modifier.padding(24.dp))
            return@Column
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            // Full width at 16:9, shorter where the screen is, as in landscape, but never under the minimum.
            val height = (maxWidth * 9 / 16).coerceAtMost(maxHeight).coerceAtLeast(MIN_PLAYER_SIZE)
            // Clipped: a WebView with nothing loaded yet fills its whole canvas.
            AndroidView({ webView }, Modifier.fillMaxWidth().height(height).clipToBounds(), onRelease = { it.destroy() })
        }
    }
}

/**
 * JavaScript on; files, content, location and third-party cookies off. No JavaScript interface, and
 * the platform's tap-to-play requirement stays as it is.
 */
@SuppressLint("SetJavaScriptEnabled")
private fun WebView.applyPlayerSettings() {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setGeolocationEnabled(false)
    // So a link for a new window reaches onCreateWindow and can leave the app.
    settings.setSupportMultipleWindows(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
}

private fun forward(context: Context, url: Uri) {
    if (!forwardsLink(url.scheme)) return
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, url)
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        // No app for web links on this phone: the player stays.
    } catch (_: SecurityException) {
        // The target app does not accept the link from us.
    }
}

private fun emptyResponse() =
    WebResourceResponse("text/html", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

/** The player page is never left: a web address for the whole page goes to the system instead. */
private class PlayerClient(private val onGone: () -> Unit) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return request.url.scheme !in FRAME_SCHEMES
        forward(view.context, request.url)
        return true
    }

    // Form posts never reach shouldOverrideUrlLoading, and no youtube.com page may load as the page here.
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
        if (request.isForMainFrame && forwardsLink(request.url.scheme)) emptyResponse() else null

    // A crashed renderer would otherwise take the whole app, and the lock with it.
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        onGone()
        return true
    }
}

/** A throwaway window, only there to learn the address a new window was opened for. It loads nothing. */
private class PopupClient : WebViewClient() {
    private var done = false

    private fun leave(view: WebView, url: Uri) {
        if (done || url.toString() == "about:blank") return
        done = true
        view.stopLoading()
        forward(view.context, url)
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        leave(view, request.url)
        return true
    }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
        if (forwardsLink(request.url.scheme)) emptyResponse() else null

    // Some window.open loads never reach shouldOverrideUrlLoading.
    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) = leave(view, Uri.parse(url))

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean = true
}

/** Full screen and new windows. The full screen view covers the window; the player page stays composed. */
private class PlayerChrome(private val activity: Activity) : WebChromeClient() {
    private var fullScreen: View? = null
    private var hidden: CustomViewCallback? = null
    private var popup: WebView? = null

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        if (fullScreen != null) return callback.onCustomViewHidden()
        fullScreen = view
        hidden = callback
        view.setBackgroundColor(Color.BLACK)
        (activity.window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        // System bars would lie over the player.
        bars().systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars().hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onHideCustomView() {
        val view = fullScreen ?: return
        fullScreen = null
        hidden = null
        (activity.window.decorView as ViewGroup).removeView(view)
        bars().show(WindowInsetsCompat.Type.systemBars())
    }

    /** False when not in full screen. */
    fun exitFullScreen(): Boolean {
        val callback = hidden ?: return false
        onHideCustomView()
        callback.onCustomViewHidden()
        return true
    }

    override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
        val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
        popup?.destroy()
        val window = LockWebView(view.context).apply {
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = PopupClient()
        }
        popup = window
        transport.webView = window
        resultMsg.sendToTarget()
        return true
    }

    /** The full screen view and the last pop-up must not outlive the player. */
    fun release() {
        exitFullScreen()
        popup?.destroy()
        popup = null
    }

    private fun bars() = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
}
