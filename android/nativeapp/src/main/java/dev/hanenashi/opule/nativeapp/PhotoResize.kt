package dev.hanenashi.opule.nativeapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal val jpegResizeAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
internal val resizePresets = listOf(2048, 1600, 1280, 1024, 640)
internal val resizeRange = 256..4096

internal data class PreparedJpeg(val file: File, val bytes: Long, val width: Int, val height: Int)

internal fun prepareJpeg(original: File, maxEdge: Int): PreparedJpeg? {
    require(maxEdge in resizeRange)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) throw IOException("JPEG resize requires Android 9")
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(original.path, bounds)
    if (bounds.outMimeType != "image/jpeg" || bounds.outWidth < 1 || bounds.outHeight < 1) {
        throw IOException("Unsupported JPEG")
    }
    if (maxOf(bounds.outWidth, bounds.outHeight) <= maxEdge) return null
    if (bounds.outWidth.toLong() * bounds.outHeight > 150_000_000) throw IOException("JPEG exceeds the pixel limit")
    return decodeJpeg(original, maxEdge)
}

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeJpeg(original: File, maxEdge: Int): PreparedJpeg {
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(original)) { decoder, info, _ ->
        val size = info.size
        val ratio = maxEdge.toDouble() / maxOf(size.width, size.height)
        decoder.setTargetSize(
            (size.width * ratio).roundToInt().coerceAtLeast(1),
            (size.height * ratio).roundToInt().coerceAtLeast(1),
        )
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
    }
    try {
        val output = File.createTempFile("prepared-", ".jpg", original.parentFile)
        var completed = false
        try {
            output.outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) throw IOException("JPEG encode failed")
            }
            completed = true
            return PreparedJpeg(output, output.length(), bitmap.width, bitmap.height)
        } finally {
            if (!completed) output.delete()
        }
    } finally {
        bitmap.recycle()
    }
}
