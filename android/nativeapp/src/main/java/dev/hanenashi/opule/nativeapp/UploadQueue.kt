package dev.hanenashi.opule.nativeapp

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal const val MAX_UPLOAD_BYTES = 48L * 1024 * 1024
internal const val MAX_UPLOAD_FILES = 12
internal const val MAX_ORIGINAL_BYTES = 96L * 1024 * 1024

private val formats = mapOf(
    "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "png" to "image/png",
    "gif" to "image/gif", "webp" to "image/webp", "avif" to "image/avif", "svg" to "image/svg+xml",
)
private val extensions = formats.entries.associate { (extension, type) -> type to extension }

internal data class QueuedPhoto(
    val original: File,
    val name: String,
    val mime: String,
    val originalBytes: Long,
    val prepared: PreparedImage? = null,
    val edit: ImageEdit? = null,
    val media: ImageSource = ImageSource.OTHER,
) {
    val file: File get() = prepared?.file ?: original
    val bytes: Long get() = prepared?.bytes ?: originalBytes
    val uploadMime: String get() = prepared?.format?.mime ?: mime
    val uploadName: String get() = prepared?.format?.takeIf { it.mime != mime }
        ?.let { name.substringBeforeLast('.') + "." + it.extension } ?: name
    val canEdit: Boolean get() = jpegResizeAvailable && media.format?.mime == mime

    fun delete() {
        prepared?.file?.delete()
        original.delete()
    }
}

@Suppress("DEPRECATION")
internal fun Intent.sharedImages(): List<Uri> {
    val streams = when (action) {
        Intent.ACTION_SEND -> listOfNotNull(extras?.get(Intent.EXTRA_STREAM) as? Uri)
        Intent.ACTION_SEND_MULTIPLE -> (extras?.get(Intent.EXTRA_STREAM) as? List<*>).orEmpty()
        else -> return emptyList()
    }.filterIsInstance<Uri>()
    val supplied = streams.ifEmpty {
        val clip = clipData ?: return emptyList()
        (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    }
    return supplied.filter { it.scheme == ContentResolver.SCHEME_CONTENT }
}

internal suspend fun stagePhoto(
    resolver: ContentResolver, uri: Uri, directory: File, available: Long,
): QueuedPhoto? {
    val nameFromProvider = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }
    val name = nameFromProvider.orEmpty().substringAfterLast('/').substringAfterLast('\\')
        .filterNot(Char::isISOControl).trim()
    val suppliedExtension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val declared = resolver.getType(uri)?.lowercase(Locale.ROOT)
    val extension = when {
        suppliedExtension == "apng" || declared == "image/apng" -> "png"
        suppliedExtension in formats -> suppliedExtension
        else -> extensions[declared] ?: return null
    }
    val uploadName = if (suppliedExtension == extension || suppliedExtension == "apng") {
        name.substringBeforeLast('.').take(120) + "." + extension
    } else "obrazek.$extension"
    val local = File.createTempFile("photo-", ".$extension", directory)
    var kept = false
    try {
        val source = resolver.openInputStream(uri) ?: return null
        val job = currentCoroutineContext()
        val bytes = source.use { input ->
            local.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var count = 0L
                while (true) {
                    job.ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    count += read
                    if (count > available) throw IOException("Queue size limit")
                    output.write(buffer, 0, read)
                }
                count
            }
        }
        if (bytes == 0L) return null
        kept = true
        return QueuedPhoto(local, uploadName, formats.getValue(extension), bytes, media = inspectImage(local))
    } finally {
        if (!kept) local.delete()
    }
}
