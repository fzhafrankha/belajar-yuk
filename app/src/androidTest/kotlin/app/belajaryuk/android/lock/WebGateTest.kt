package app.belajaryuk.android.lock

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.YouTubeDecision
import app.belajaryuk.core.YouTubeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebGateTest {
    private val v = "jNQXAC9IVRw"
    private val played = mutableListOf<YouTubeDecision>()
    private val blocked = mutableListOf<String>()
    private val loaded = mutableListOf<String>()
    private val gate = WebGate(
        WebAllow(sites = setOf("allowed.test"), google = true, youtube = listOf(YouTubeItem(v, false))),
        { played += it },
        { blocked += it },
    )

    private fun request(url: String, mainFrame: Boolean, accept: String? = null, redirect: Boolean = false) =
        object : WebResourceRequest {
            override fun getUrl(): Uri = Uri.parse(url)
            override fun isForMainFrame() = mainFrame
            override fun isRedirect() = redirect
            override fun hasGesture() = true
            override fun getMethod() = "GET"
            override fun getRequestHeaders(): Map<String, String> = accept?.let { mapOf("Accept" to it) } ?: emptyMap()
        }

    private fun page(url: String) = request(url, mainFrame = true, accept = "text/html,*/*")
    private fun frame(url: String) = request(url, mainFrame = false, accept = "text/html,application/xhtml+xml,*/*")

    /** WebView lives on the main thread; a failed assertion there is carried back to the test thread. */
    private fun onMain(test: (WebView) -> Unit) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var failure: Throwable? = null
        instrumentation.runOnMainSync {
            // Records what the gate loads instead of loading it.
            val view = object : WebView(instrumentation.targetContext) {
                override fun loadUrl(url: String) {
                    loaded += url
                }
            }
            try {
                test(view)
            } catch (e: Throwable) {
                failure = e
            } finally {
                view.destroy()
            }
        }
        failure?.let { throw it }
    }

    @Test fun documentsOutsideTheListAreBlocked() = onMain { view ->
        assertNotNull(gate.shouldInterceptRequest(view, page("https://blocked.test/")))
        assertNull(gate.shouldInterceptRequest(view, page("https://allowed.test/")))
        assertNotNull(gate.shouldInterceptRequest(view, frame("https://blocked.test/")))
        assertNull(gate.shouldInterceptRequest(view, frame("https://a.allowed.test/")))
        assertNull(gate.shouldInterceptRequest(view, request("https://blocked.test/a.png", false, "image/*")))
    }

    @Test fun onlyRegisteredEmbedsLoadInFrames() = onMain { view ->
        assertNotNull(gate.shouldInterceptRequest(view, frame("https://www.youtube.com/embed/dQw4w9WgXcQ")))
        assertNull(gate.shouldInterceptRequest(view, frame("https://www.youtube.com/embed/$v")))
        // Google pages load only as the page itself.
        assertNotNull(gate.shouldInterceptRequest(view, frame("https://www.google.com/search?q=a")))
        assertTrue(gate.shouldOverrideUrlLoading(view, frame("https://consent.google.com/")))
        assertFalse(gate.shouldOverrideUrlLoading(view, page("https://www.google.com/search?q=a")))
        assertNotNull(gate.shouldInterceptRequest(view, frame("https://www.youtube.com/watch?v=$v")))
        assertTrue(gate.shouldOverrideUrlLoading(view, frame("https://www.youtube.com/watch?v=$v")))
        assertTrue(played.isEmpty())
    }

    @Test fun mainFrameNavigationsGoThroughTheGate() = onMain { view ->
        assertTrue(gate.shouldOverrideUrlLoading(view, page("https://blocked.test/")))
        assertEquals(listOf("blocked.test"), blocked)
        assertFalse(gate.shouldOverrideUrlLoading(view, page("https://allowed.test/a")))
        assertTrue(gate.shouldOverrideUrlLoading(view, page("https://www.youtube.com/watch?v=$v")))
        assertEquals(listOf<YouTubeDecision>(YouTubeDecision.PlayVideo(v)), played)
        assertTrue(gate.shouldOverrideUrlLoading(view, page("intent://scan/#Intent;scheme=zxing;end")))
        assertTrue(gate.shouldOverrideUrlLoading(view, request("intent://scan/#Intent;scheme=zxing;end", false)))
        // Nothing was loaded instead.
        assertNull(view.url)
        assertTrue(loaded.isEmpty())
    }

    @Test fun aRedirectBackToHttpIsBlockedNotReloaded() = onMain { view ->
        val redirect = request("http://allowed.test/a", mainFrame = true, accept = "text/html", redirect = true)
        assertTrue(gate.shouldOverrideUrlLoading(view, redirect))
        assertEquals(listOf("allowed.test"), blocked)
        assertTrue(loaded.isEmpty())
        // A linked http address is still upgraded and loaded.
        assertTrue(gate.shouldOverrideUrlLoading(view, page("http://allowed.test/a")))
        assertEquals(listOf("https://allowed.test/a"), loaded)
        assertEquals(listOf("allowed.test"), blocked)
    }
}
