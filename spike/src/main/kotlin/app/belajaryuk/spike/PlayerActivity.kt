package app.belajaryuk.spike

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout

private const val ORIGIN = "https://app.belajaryuk.android"

/** Only characters that cannot break out of the quoted JavaScript string. */
private val SAFE_ID = Regex("[\\p{L}\\p{N}_.@-]+")

private val KINDS = listOf("video", "playlist", "user")

class PlayerActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var field: EditText

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        check(SAFE_ID.matches("a_.-@9") && !SAFE_ID.matches("a'b") && !SAFE_ID.matches("a b"))
        field = EditText(this).apply {
            hint = "video ID, playlist ID, or channel name"
            isSingleLine = true
        }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setSupportMultipleWindows(true)
            webViewClient = LeaveClient()
            webChromeClient = NewWindowClient()
            addJavascriptInterface(Bridge(), "Spike")
        }
        val buttons = LinearLayout(this)
        KINDS.forEach { kind ->
            buttons.addView(Button(this).apply {
                text = kind
                isAllCaps = false
                setOnClickListener { load(kind, field.text.toString().trim()) }
            })
        }
        // The fields sit above the player; nothing is drawn over it.
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            addView(field)
            addView(buttons)
            addView(web, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        })
        // Diagnostic only, off by default: old WebViews may lose the tap before the embed calls play().
        if (intent.getBooleanExtra("nogesture", false)) {
            web.settings.mediaPlaybackRequiresUserGesture = false
            Log.i(SpikeConfig.TAG, "SPIKE player mediaPlaybackRequiresUserGesture=false")
        }
        loadFrom(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        loadFrom(intent)
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }

    private fun loadFrom(intent: Intent) {
        val kind = KINDS.firstOrNull { intent.hasExtra(it) } ?: return
        load(kind, intent.getStringExtra(kind).orEmpty())
    }

    private fun load(kind: String, id: String) {
        if (!SAFE_ID.matches(id)) {
            Log.w(SpikeConfig.TAG, "SPIKE player rejected $kind value")
            return
        }
        Log.i(SpikeConfig.TAG, "SPIKE player load $kind=$id")
        val video = if (kind == "video") "videoId: '$id'," else ""
        val list = when (kind) {
            "playlist" -> ", listType: 'playlist', list: '$id'"
            "user" -> ", listType: 'user_uploads', list: '$id'"
            else -> ""
        }
        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>html, body { margin: 0; height: 100%; background: #000; }</style>
            </head><body><div id="player"></div>
            <script src="https://www.youtube.com/iframe_api"></script>
            <script>
            function onYouTubeIframeAPIReady() {
              new YT.Player('player', {
                width: '100%', height: '100%', $video
                playerVars: { rel: 0, origin: '$ORIGIN'$list },
                events: {
                  onReady: function () { Spike.ready(); },
                  onStateChange: function (e) { Spike.state(e.data, e.target.getVideoUrl()); },
                  onError: function (e) { Spike.error(e.data); }
                }
              });
            }
            </script></body></html>
        """.trimIndent()
        web.loadDataWithBaseURL(ORIGIN, html, "text/html", "utf-8", null)
    }

    private fun handOff(url: Uri) {
        Log.i(SpikeConfig.TAG, "SPIKE link url=$url")
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, url)
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: ActivityNotFoundException) {
            Log.w(SpikeConfig.TAG, "SPIKE link not opened: $e")
        } catch (e: SecurityException) {
            Log.w(SpikeConfig.TAG, "SPIKE link not opened: $e")
        }
    }

    private inner class LeaveClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            // Subframes over http(s) are the embed itself and must load inside the WebView.
            val stays = !request.isForMainFrame && request.url.scheme in listOf("http", "https", "about", "data", "blob")
            if (!stays) handOff(request.url)
            return !stays
        }
    }

    /** A new window is caught in a throwaway WebView only to learn its address. */
    private inner class NewWindowClient : WebChromeClient() {
        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
            val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
            val popup = WebView(view.context)
            popup.webViewClient = object : WebViewClient() {
                private var done = false

                private fun leave(url: Uri) {
                    if (done || url.toString() == "about:blank") return
                    done = true
                    popup.stopLoading()
                    handOff(url)
                    popup.post { popup.destroy() }
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    leave(request.url)
                    return true
                }

                // Some window.open loads never reach shouldOverrideUrlLoading.
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    leave(Uri.parse(url))
                }
            }
            transport.webView = popup
            resultMsg.sendToTarget()
            return true
        }
    }

    private class Bridge {
        @JavascriptInterface
        fun ready() {
            Log.i(SpikeConfig.TAG, "SPIKE player ready")
        }

        @JavascriptInterface
        fun state(state: Int, url: String) {
            Log.i(SpikeConfig.TAG, "SPIKE player state=$state url=$url")
        }

        @JavascriptInterface
        fun error(code: Int) {
            Log.i(SpikeConfig.TAG, "SPIKE player error=$code")
        }
    }
}
