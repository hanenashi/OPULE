package dev.hanenashi.opule.nativeapp

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class OpuSession(context: Context) {
    var state: GalleryState by mutableStateOf(GalleryState.Loading)
        private set

    private val parser = GalleryParser(context)
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { fail("OPU neodpovědělo včas.") }
    private var request = 0
    val webView = WebView(context).apply {
        // This WebView keeps OPU's own cookies. There is no JS-to-native bridge.
        @Suppress("SetJavaScriptEnabled")
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.cacheMode = WebSettings.LOAD_NO_CACHE
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, target: WebResourceRequest): Boolean {
                if (!target.isForMainFrame) return false
                if (!isOpu(target.url) || target.url.path != "/") return true
                val page = target.url.getQueryParameter("page")
                return page != "userpanel" && page != "prihlaseni" &&
                    !(page == null && state == GalleryState.SigningIn)
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (state == GalleryState.Loading || state == GalleryState.SigningIn) armTimeout()
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (url != view.url) return
                val uri = Uri.parse(url)
                if (!isOpu(uri) || uri.path != "/") return
                val page = uri.getQueryParameter("page")
                if (state == GalleryState.SigningIn) {
                    handler.removeCallbacks(timeout)
                    if (page == null || page == "userpanel") {
                        CookieManager.getInstance().flush()
                        refresh()
                    }
                } else if (state == GalleryState.Loading) {
                    when (page) {
                        "prihlaseni" -> finish(GalleryState.SignInRequired)
                        "userpanel" -> {
                            val activeRequest = request
                            parser.read(view) {
                                if (activeRequest == request && state == GalleryState.Loading) finish(it)
                            }
                        }
                        else -> fail("OPU vrátilo neočekávanou stránku.")
                    }
                }
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) fail("OPU se nepodařilo načíst.")
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, error: WebResourceResponse) {
                if (request.isForMainFrame) fail("OPU není dostupné (HTTP ${error.statusCode}).")
            }
        }
    }

    fun refresh() = load(GALLERY_URL, GalleryState.Loading)
    fun signIn() = load(LOGIN_URL, GalleryState.SigningIn)

    fun stop() {
        request++
        handler.removeCallbacks(timeout)
        webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun load(url: String, nextState: GalleryState) {
        request++
        state = nextState
        armTimeout()
        webView.loadUrl(url)
    }

    private fun armTimeout() {
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, 18_000)
    }

    private fun fail(message: String) {
        if (state == GalleryState.Loading || state == GalleryState.SigningIn) {
            finish(GalleryState.Failed(message))
            webView.stopLoading()
        }
    }

    private fun finish(nextState: GalleryState) {
        handler.removeCallbacks(timeout)
        state = nextState
    }
}
