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

    @Test
    fun readsTrustedPaginationAndNativeTemplates() {
        val html = """
            <div class="box-wrap"><div class="box">
              <a class="inbox-wrap" href="/p/test.png"></a><input name="item[]" value="44">
              <input id="mrd_44" value="[custom markdown]">
              <input id="htmlcode_44" value="&lt;img custom&gt;">
              <input id="link_44" value="&lt;a custom&gt;">
              <input id="delete_44" value="fixture-private">
            </div></div>
            <a href="https://other.invalid/?page=userpanel&amp;recordStart=3">Other origin</a>
            <a href="/?page=userpanel&amp;recordStart=4">Next</a>
            <a href="/?page=userpanel&amp;recordStart=1">Previous</a>
        """.trimIndent()
        val result = parse(html, galleryUrl(2))
        assertEquals(GalleryState.Ready(listOf(GalleryFile(
            "44", OPU + "p/test.png", null, "test.png", "png",
            mapOf(
                GalleryFormat.MARKDOWN to "[custom markdown]",
                GalleryFormat.IMAGE to "<img custom>",
                GalleryFormat.LINK to "<a custom>",
            ),
        )), page = 2, nextPage = 4), result)
    }

    @Test
    fun keepsCategoryOnPaginationAndIgnoresOtherFilters() {
        val html = """
            <div class="box-wrap"></div>
            <select name="presun_kategorie_top"><option value="0">Bez kategorie</option>
                <option value="3">Výlet</option><option value="4">Další kategorie</option></select>
            <a href="/?page=userpanel&amp;kategorie=4&amp;recordStart=3">Other category</a>
            <a href="/?page=userpanel&amp;kategorie=3&amp;typ=1&amp;recordStart=3">Videos</a>
            <a href="/?page=userpanel&amp;recordStart=3">Unfiltered</a>
            <a href="/?page=userpanel&amp;kategorie=3&amp;recordStart=4">Same category</a>
        """.trimIndent()
        assertEquals(GalleryState.Ready(emptyList(), page = 2, nextPage = 4,
            category = 3, categories = listOf(
                GalleryCategory(0, "Bez kategorie"), GalleryCategory(3, "Výlet"), GalleryCategory(4, "Další kategorie"),
            )), parse(html, galleryUrl(2, 3)))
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
