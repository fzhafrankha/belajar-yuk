package app.belajaryuk.android.lock

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.content.Context
import android.net.Uri
import android.view.ActionMode
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.ServiceWorkerClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import app.belajaryuk.android.R
import app.belajaryuk.core.PageDecision
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.YouTubeDecision
import app.belajaryuk.core.decidePage
import app.belajaryuk.core.decideRedirect
import app.belajaryuk.core.isFrameAllowed
import app.belajaryuk.core.unwrapGoogleRedirect
import java.io.ByteArrayInputStream

private const val BLANK = "about:blank"

/**
 * The study browser's gate. Every top-level page must be exactly an address [decidePage] loads; frames
 * only load what [isFrameAllowed] lets through. The person at the keyboard is the one trying to get out,
 * so anything unknown is blocked.
 */
class WebGate(
    private val web: WebAllow,
    private val onPlay: (YouTubeDecision) -> Unit,
    private val onBlocked: (String) -> Unit,
    // A crashed renderer would otherwise take the whole app, and the lock with it.
    private val onGone: () -> Unit = {},
) : WebViewClient() {
    /** Sends [url] through the gate as a top-level page: load, play, or a message. */
    fun open(view: WebView, url: String) = act(view, url, decidePage(url, web))

    private fun act(view: WebView, url: String, decision: PageDecision) {
        when (decision) {
            is PageDecision.Load -> view.loadUrl(decision.url)
            is PageDecision.Play -> onPlay(decision.play)
            PageDecision.Block -> onBlocked(hostOf(url))
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url.toString()
        // Frames are only let through or stopped: loadUrl here would replace the whole page.
        if (!request.isForMainFrame) return !isFrameAllowed(url, web)
        if (loadsAsIs(url)) return false
        act(view, url, if (request.isRedirect) decideRedirect(url, web) else decidePage(url, web))
        return true
    }

    // Also sees form posts, which never reach shouldOverrideUrlLoading. Runs off the main thread.
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
        documentResponse(request)

    val serviceWorkerClient = object : ServiceWorkerClient() {
        override fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? = documentResponse(request)
    }

    // Backstops for a page that got past the checks above, such as a 307 redirect after a form post:
    // its request has already reached the other host, but the page is left at once.
    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) = backstop(view, url)

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) = backstop(view, url)

    // The browser starts see-through over the dark lock so it does not flash white before the first page.
    // Not a dark WebView background: a page without a background of its own would be dark text on dark.
    override fun onPageCommitVisible(view: WebView, url: String) = show(view, url)

    override fun onPageFinished(view: WebView, url: String) = show(view, url)

    private fun show(view: WebView, url: String) {
        if (url != BLANK) view.alpha = 1f
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        onGone()
        return true
    }

    private fun backstop(view: WebView, url: String) {
        if (url == BLANK || loadsAsIs(url)) return
        view.stopLoading()
        if (view.canGoBack()) view.goBack() else view.loadUrl(BLANK)
        onBlocked(hostOf(url))
    }

    private fun documentResponse(request: WebResourceRequest): WebResourceResponse? {
        val url = request.url.toString()
        val allowed = when {
            request.isForMainFrame -> loadsAsIs(url)
            isDocument(request) -> isFrameAllowed(url, web)
            else -> true
        }
        return if (allowed) null else blockedResponse()
    }

    private fun loadsAsIs(url: String) = decidePage(url, web) == PageDecision.Load(url)

    // shortcut: iframe dikenali dari header Accept; a frame request without one is treated as a page.
    private fun isDocument(request: WebResourceRequest): Boolean {
        val accept = request.requestHeaders.entries.firstOrNull { it.key.equals("Accept", ignoreCase = true) }?.value
        return accept == null || accept.contains("text/html", ignoreCase = true)
    }

    private fun blockedResponse() =
        WebResourceResponse("text/html", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

    // The host for web addresses, a Google result link's target included; the scheme otherwise,
    // so intent://scan names "intent", not "scan".
    private fun hostOf(url: String): String {
        val uri = Uri.parse(unwrapGoogleRedirect(url))
        return uri.host?.takeIf { uri.scheme == "http" || uri.scheme == "https" } ?: uri.scheme ?: url
    }
}

/**
 * A WebView that never starts a text-selection menu: its Web search and Share items start other apps,
 * and the lock must not be left that way (B3-08). Every WebView the lock creates is one of these.
 */
class LockWebView(context: Context) : WebView(context) {
    override fun startActionMode(callback: ActionMode.Callback?): ActionMode? = null
    override fun startActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? = null
}

/** JavaScript on; files, content, location, pop-up windows, third-party cookies and downloads off. */
// Study sites need JavaScript; no JavaScript interface is ever added, so pages reach nothing in the app.
@SuppressLint("SetJavaScriptEnabled")
fun WebView.applyStudySettings() {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setGeolocationEnabled(false)
    // A new window or target=_blank opens in this one, through shouldOverrideUrlLoading.
    settings.setSupportMultipleWindows(false)
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
    setDownloadListener { _, _, _, _, _ ->
        Toast.makeText(context, R.string.browser_downloads_off, Toast.LENGTH_SHORT).show()
    }
}
