package dev.hanenashi.opule.nativeapp

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class GalleryParserTest {
    @Test
    fun returnsOnlyGalleryFilesAndOpuThumbnails() {
        val html = """
            <form><input type="hidden" name="secret" value="fixture">
            <div class="box-wrap">
              <div class="boxtop"><a class="inbox-wrap" href="/p/photo%20one.jpg">
                <img class="inbox" src="/p/thumb.jpg"></a><input name="item[]" value="42">
              </div>
              <div class="box"><a class="inbox-wrap" href="/p/movie.mp4">
                <video poster="https://other.invalid/p/poster.jpg"></video></a><input name="item[]" value="43">
              </div>
              <div class="box"><a class="inbox-wrap" href="https://other.invalid/p/photo.jpg"></a>
                <input name="item[]" value="44"></div>
            </div></form>
        """.trimIndent()
        assertEquals(GalleryState.Ready(listOf(
            GalleryFile("42", OPU + "p/photo%20one.jpg", OPU + "p/thumb.jpg", "photo one.jpg", "jpg"),
            GalleryFile("43", OPU + "p/movie.mp4", null, "movie.mp4", "mp4"),
        )), parse(html))
    }

    @Test
    fun distinguishesAnEmptyGalleryFromChangedMarkup() {
        assertEquals(GalleryState.Ready(emptyList()), parse("<div class='box-wrap'></div>"))
        assertEquals(GalleryState.Failed("Galerii OPU se nepodařilo rozpoznat."), parse("<h1>OPU</h1>"))
        assertEquals(GalleryState.Failed("Galerii OPU se nepodařilo rozpoznat."),
            parse("<div class='box-wrap'><div class='box'>Unexpected markup</div></div>"))
    }

    @Test
    fun recognizesAnExpiredSession() {
        val form = "<form><input name='email'><input name='heslo' type='password'></form>"
        assertEquals(GalleryState.SignInRequired, parse(form))
        assertEquals(GalleryState.SignInRequired, parse(form, LOGIN_URL))
    }

    private fun parse(html: String, base: String = GALLERY_URL): GalleryState? {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val results = ArrayBlockingQueue<GalleryState>(1)
        lateinit var webView: WebView
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val parser = GalleryParser(context)
            webView = WebView(context)
            @Suppress("SetJavaScriptEnabled")
            webView.settings.javaScriptEnabled = true
            webView.settings.blockNetworkLoads = true
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    parser.read(view) { results.offer(it) }
                }
            }
            webView.loadDataWithBaseURL(base, html, "text/html", "UTF-8", null)
        }
        return try {
            results.poll(12, TimeUnit.SECONDS)
        } finally {
            instrumentation.runOnMainSync { webView.destroy() }
        }
    }
}
