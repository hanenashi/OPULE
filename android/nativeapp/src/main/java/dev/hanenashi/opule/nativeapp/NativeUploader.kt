package dev.hanenashi.opule.nativeapp

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.UUID

internal data class UploadReceipt(val url: String, val templates: Map<GalleryFormat, String>)

internal data class UploadOutcome(
    val receipts: List<UploadReceipt> = emptyList(),
    val alert: String = "",
    val uncertain: Boolean = false,
    val needsSignIn: Boolean = false,
)

internal class NativeUploader(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private val collector = "globalThis.opuleUploadResult ?? null"

    @Suppress("SetJavaScriptEnabled")
    fun send(photos: List<QueuedPhoto>, onResult: (UploadOutcome) -> Unit) {
        check(webView == null)
        val root = "/.opule-local/${UUID.randomUUID()}/"
        val page = OPU.trimEnd('/') + root
        val files = photos.mapIndexed { index, photo -> (root + index) to photo }.toMap()
        val arguments = JSONArray(files.map { (path, photo) ->
            JSONObject().put("path", path).put("name", photo.uploadName)
                .put("mime", photo.uploadMime).put("bytes", photo.bytes)
        })
        val scripts = listOf("native.js", "native-upload.js", "upload-page.js").joinToString("\n") { file ->
            context.assets.open(file).bufferedReader().use { it.readText() }
        }
        val view = WebView(context)
        webView = view
        fun finish(result: UploadOutcome) {
            stop()
            onResult(result)
        }
        fun poll() {
            view.evaluateJavascript(collector) { value ->
                if (webView === view) {
                    if (value == "null") handler.postDelayed(::poll, 300)
                    else finish(runCatching { decode(value) }.getOrElse { UploadOutcome(uncertain = true) })
                }
            }
        }
        view.settings.javaScriptEnabled = true
        view.settings.allowFileAccess = false
        view.settings.allowContentAccess = false
        view.webViewClient = object : WebViewClient() {
            private var started = false

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val uri = request.url
                if (!isOpu(uri)) return blocked()
                val path = uri.encodedPath.orEmpty()
                if (!path.startsWith(root)) return null
                if (request.method == "GET" && path == root && request.isForMainFrame) {
                    return WebResourceResponse("text/html", "UTF-8", 200, "OK", mapOf(
                        "Content-Security-Policy" to "default-src 'none'; connect-src 'self'",
                        "Cache-Control" to "no-store",
                    ), ByteArrayInputStream("<!doctype html><title>OPULEApp</title>".toByteArray()))
                }
                val photo = files[path]
                if (request.method != "GET" || request.isForMainFrame || photo == null) return blocked()
                return try {
                    WebResourceResponse(photo.uploadMime, null, 200, "OK",
                        mapOf("Cache-Control" to "no-store", "Content-Length" to photo.bytes.toString()),
                        photo.file.inputStream())
                } catch (_: IOException) {
                    blocked()
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (started || url != page || webView !== view) return
                started = true
                view.evaluateJavascript(scripts + "(" + arguments + ")") { value ->
                    if (webView === view) {
                        if (value == "true") poll()
                        else finish(UploadOutcome(alert = "Nahrávání se nepodařilo spustit."))
                    }
                }
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (webView === view) finish(UploadOutcome(uncertain = true))
                return true
            }
        }
        handler.postDelayed({ finish(UploadOutcome(uncertain = true)) }, 340_000)
        view.loadUrl(page)
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        val view = webView
        webView = null
        view?.destroy()
    }

    private fun decode(raw: String): UploadOutcome {
        val result = JSONObject(JSONTokener(raw).nextValue() as String)
        val receipts = result.optJSONArray("receipts") ?: JSONArray()
        val confirmed = List(receipts.length()) { index ->
            val receipt = receipts.getJSONObject(index)
            val outputs = receipt.getJSONObject("outputs")
            val templates = GalleryFormat.entries.mapNotNull { format ->
                outputs.optString(format.field).takeIf(String::isNotBlank)?.let { format to it }
            }.toMap()
            UploadReceipt(requireNotNull(opuFile(receipt.getString("url"))), templates)
        }
        return UploadOutcome(confirmed, result.optString("alert"), result.optBoolean("uncertain"),
            result.getString("state") == "auth")
    }

    private fun blocked() = WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(),
        ByteArrayInputStream(byteArrayOf()))
}
