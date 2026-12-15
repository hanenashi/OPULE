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
    private var requestedPage: GalleryRoute? = null
    var category by mutableStateOf<Int?>(null)
        private set
    var categories by mutableStateOf<List<GalleryCategory>>(emptyList())
        private set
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
                if (requestedPage != null || state == GalleryState.SigningIn) armTimeout()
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
                } else {
                    val requested = requestedPage ?: return
                    when (page) {
                        "prihlaseni" -> finish(GalleryState.SignInRequired)
                        "userpanel" -> {
                            if (!requested.matches(uri)) return
                            val activeRequest = request
                            parser.read(view) {
                                if (activeRequest == request && requestedPage == requested) acceptPage(it, requested)
                            }
                        }
                        else -> fail("OPU vrátilo neočekávanou stránku.")
                    }
                }
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (isPending(request)) fail("OPU se nepodařilo načíst.")
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, error: WebResourceResponse) {
                if (isPending(request)) fail("OPU není dostupné (HTTP ${error.statusCode}).")
            }
        }
    }

    fun refresh() {
        val route = GalleryRoute(page = 1, category = category)
        load(route.url, GalleryState.Loading, route)
    }

    fun refreshAll() {
        category = null
        refresh()
    }

    fun filter(categoryId: Int?) {
        if (categoryId == category || (categoryId != null && categories.none { it.id == categoryId })) return
        category = categoryId
        refresh()
    }

    fun loadMore() {
        val current = state as? GalleryState.Ready ?: return
        val next = current.nextPage ?: return
        if (current.loadingMore) return
        val route = GalleryRoute(next, current.category)
        load(route.url, current.copy(loadingMore = true, pageError = null), route)
    }

    suspend fun readAccount(): AccountOverview {
        if (state == GalleryState.SignInRequired) return AccountOverview.SignedOut
        if (state !is GalleryState.Ready || requestedPage != null) return AccountOverview.Failed
        val generation = request
        return readAccountOverview(webView) { request == generation }
    }

    fun signIn() = load(LOGIN_URL, GalleryState.SigningIn)

    fun stop() {
        request++
        handler.removeCallbacks(timeout)
        webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun load(url: String, nextState: GalleryState, galleryPage: GalleryRoute? = null) {
        request++
        requestedPage = galleryPage
        state = nextState
        armTimeout()
        webView.loadUrl(url)
    }

    private fun isPending(request: WebResourceRequest): Boolean =
        request.isForMainFrame && (state == GalleryState.SigningIn || requestedPage?.matches(request.url) == true)

    private fun armTimeout() {
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, 18_000)
    }

    private fun acceptPage(result: GalleryState, requested: GalleryRoute) {
        val current = state as? GalleryState.Ready
        when (result) {
            is GalleryState.Ready -> if (result.page != requested.page || result.category != requested.category) {
                fail("OPU vrátilo neočekávanou stránku.")
            } else {
                if (result.categories.isNotEmpty() || (result.page == 1 && result.category == null)) {
                    categories = result.categories
                }
                finish(current?.append(result) ?: result)
            }
            is GalleryState.Failed -> fail(result.message)
            else -> finish(result)
        }
    }

    private fun fail(message: String) {
        if (requestedPage == null && state != GalleryState.SigningIn) return
        val current = state as? GalleryState.Ready
        finish(current?.copy(loadingMore = false, pageError = message) ?: GalleryState.Failed(message))
        webView.stopLoading()
    }

    private fun finish(nextState: GalleryState) {
        handler.removeCallbacks(timeout)
        requestedPage = null
        if (nextState == GalleryState.SignInRequired) {
            category = null
            categories = emptyList()
        }
        state = nextState
    }
}
