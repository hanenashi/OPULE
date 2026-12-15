package dev.hanenashi.opule.nativeapp

import android.content.Context
import android.net.Uri
import android.webkit.WebView
import org.json.JSONObject
import org.json.JSONTokener

internal const val OPU = "https://opu.peklo.biz/"
internal const val GALLERY_URL = "${OPU}?page=userpanel"
internal const val LOGIN_URL = "${OPU}?page=prihlaseni"

internal fun isOpu(uri: Uri): Boolean =
    uri.scheme == "https" && uri.encodedAuthority == "opu.peklo.biz"

internal fun opuFile(raw: String): String? = raw.takeIf {
    val uri = Uri.parse(it)
    isOpu(uri) && uri.encodedPath?.startsWith("/p/") == true
}

internal fun galleryUrl(page: Int, category: Int? = null): String = buildString {
    append(GALLERY_URL)
    if (category != null) append("&kategorie=$category")
    if (page > 1) append("&recordStart=$page")
}

internal data class GalleryRoute(val page: Int, val category: Int?) {
    val url: String get() = galleryUrl(page, category)

    fun matches(uri: Uri): Boolean {
        if (!isOpu(uri) || uri.path != "/" || uri.getQueryParameters("page") != listOf("userpanel") ||
            uri.queryParameterNames.any { it !in setOf("page", "kategorie", "recordStart") }) return false
        val filter = uri.getQueryParameters("kategorie")
        val cursor = uri.getQueryParameters("recordStart")
        if (filter.size > 1 || cursor.size > 1) return false
        return (filter.firstOrNull().orEmpty() == (category?.toString() ?: "")) &&
            (cursor.firstOrNull() ?: "1") == page.toString()
    }
}

internal data class GalleryCategory(val id: Int, val name: String)

internal data class GalleryFile(
    val id: String,
    val url: String,
    val thumbnail: String?,
    val name: String,
    val extension: String,
    val outputs: Map<GalleryFormat, String> = emptyMap(),
)

internal sealed interface GalleryState {
    data object Loading : GalleryState
    data object SignInRequired : GalleryState
    data object SigningIn : GalleryState
    data class Failed(val message: String) : GalleryState
    data class Ready(
        val files: List<GalleryFile>,
        val page: Int = 1,
        val nextPage: Int? = null,
        val loadingMore: Boolean = false,
        val pageError: String? = null,
        val category: Int? = null,
        val categories: List<GalleryCategory> = emptyList(),
    ) : GalleryState {
        fun append(next: Ready): Ready = next.copy(files = (files + next.files).distinctBy { it.id })
    }
}

internal class GalleryParser(context: Context) {
    private val script = listOf("native.js", "gallery-page.js").joinToString("\n") { file ->
        context.assets.open(file).bufferedReader().use { it.readText() }
    }

    fun read(webView: WebView, callback: (GalleryState) -> Unit) {
        webView.evaluateJavascript(script) { result ->
            callback(runCatching { decode(result) }.getOrElse { unrecognized() })
        }
    }

    private fun decode(result: String): GalleryState {
        val page = JSONObject(JSONTokener(result).nextValue() as String)
        if (page.getString("state") == "auth") return GalleryState.SignInRequired
        if (page.getString("state") != "gallery") return unrecognized()
        val items = page.getJSONArray("items")
        val files = List(items.length()) { index ->
            val item = items.getJSONObject(index)
            GalleryFile(
                id = item.getString("id"),
                url = requireNotNull(opuFile(item.getString("url"))),
                thumbnail = opuFile(item.optString("thumb")),
                name = item.getString("name"),
                extension = item.getString("extension"),
                outputs = GalleryFormat.entries.mapNotNull { format ->
                    item.optJSONObject("outputs")?.optString(format.field)?.takeIf(String::isNotBlank)
                        ?.let { format to it }
                }.toMap(),
            )
        }
        val pageNumber = page.getInt("page")
        require(pageNumber > 0)
        val nextPage = page.optLong("nextPage").takeIf { it > pageNumber && it <= Int.MAX_VALUE }?.toInt()
        val rawCategory = page.optString("category")
        val category = rawCategory.takeIf(String::isNotEmpty)?.let { requireNotNull(it.toIntOrNull()).also { id -> require(id >= 0) } }
        val values = page.getJSONArray("categories")
        val categories = (0 until values.length()).mapNotNull { index ->
            val entry = values.getJSONObject(index)
            val id = entry.optString("id").toIntOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
            entry.optString("name").takeIf(String::isNotBlank)?.let { GalleryCategory(id, it) }
        }.distinctBy { it.id }
        return GalleryState.Ready(files.distinctBy { it.id }, pageNumber, nextPage,
            category = category, categories = categories)
    }
}

private fun unrecognized() = GalleryState.Failed("Galerii OPU se nepodařilo rozpoznat.")
