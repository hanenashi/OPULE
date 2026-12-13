package dev.hanenashi.opule.nativeapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal val jpegResizeAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
internal val resizePresets = listOf(2048, 1600, 1280, 1024, 640)
internal val resizeRange = 256..4096
internal const val DEFAULT_JPEG_QUALITY = 90

/** Fractions of the original as displayed after EXIF orientation. */
internal data class CropFrame(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    init {
        require(left >= 0f && top >= 0f && right <= 1f && bottom <= 1f && left < right && top < bottom)
    }

    companion object {
        val Full = CropFrame(0f, 0f, 1f, 1f)
    }
}

internal enum class ImageOutput(val label: String, val extension: String, val mime: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp");

    @Suppress("DEPRECATION")
    fun encoder(): Bitmap.CompressFormat = when (this) {
        JPEG -> Bitmap.CompressFormat.JPEG
        PNG -> Bitmap.CompressFormat.PNG
        WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else Bitmap.CompressFormat.WEBP
    }
}

internal data class JpegEdit(
    val maxEdge: Int = resizeRange.last,
    val quality: Int = DEFAULT_JPEG_QUALITY,
    val crop: CropFrame = CropFrame.Full,
    val format: ImageOutput = ImageOutput.JPEG,
)

internal data class PreparedImage(
    val file: File, val bytes: Long, val width: Int, val height: Int, val format: ImageOutput,
)

internal fun prepareJpeg(original: File, edit: JpegEdit): PreparedImage? {
    require(edit.maxEdge in resizeRange && edit.quality in 40..100)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) throw IOException("JPEG editing requires Android 9")
    val bounds = jpegBounds(original)
    if (edit.crop == CropFrame.Full && edit.format == ImageOutput.JPEG && edit.quality == DEFAULT_JPEG_QUALITY &&
        maxOf(bounds.outWidth, bounds.outHeight) <= edit.maxEdge) return null

    val bitmap = if (edit.crop == CropFrame.Full) {
        decodeScaledJpeg(original, edit.maxEdge)
    } else {
        decodeCroppedJpeg(original, bounds.outWidth, bounds.outHeight, edit)
    }
    try {
        val output = File.createTempFile("prepared-", ".${edit.format.extension}", original.parentFile)
        var completed = false
        try {
            output.outputStream().use {
                if (!bitmap.compress(edit.format.encoder(), edit.quality, it)) throw IOException("Image encode failed")
            }
            completed = true
            return PreparedImage(output, output.length(), bitmap.width, bitmap.height, edit.format)
        } finally {
            if (!completed) output.delete()
        }
    } finally {
        bitmap.recycle()
    }
}

internal data class JpegPreview(val bitmap: Bitmap, val aspect: Float)

internal fun loadJpegPreview(original: File): JpegPreview {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) throw IOException("JPEG editing requires Android 9")
    jpegBounds(original)
    var aspect = 1f
    val bitmap = decodeScaledJpeg(original, 1024) { width, height -> aspect = width.toFloat() / height }
    return JpegPreview(bitmap, aspect)
}

private fun jpegBounds(original: File): BitmapFactory.Options {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(original.path, bounds)
    if (bounds.outMimeType != "image/jpeg" || bounds.outWidth < 1 || bounds.outHeight < 1 ||
        bounds.outWidth.toLong() * bounds.outHeight > 150_000_000) {
        throw IOException("Unsupported JPEG size or type")
    }
    return bounds
}

private fun scaledSize(width: Int, height: Int, limit: Int): Pair<Int, Int> {
    val ratio = minOf(1.0, limit.toDouble() / maxOf(width, height))
    return (width * ratio).roundToInt().coerceAtLeast(1) to (height * ratio).roundToInt().coerceAtLeast(1)
}

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeScaledJpeg(
    original: File, maxEdge: Int, onSize: (Int, Int) -> Unit = { _, _ -> },
): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(original)) { decoder, info, _ ->
        onSize(info.size.width, info.size.height)
        val (width, height) = scaledSize(info.size.width, info.size.height, maxEdge)
        decoder.setTargetSize(width, height)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
    }

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeCroppedJpeg(original: File, width: Int, height: Int, edit: JpegEdit): Bitmap {
    val exif = ExifInterface(original)
    val orientation = Matrix().apply {
        setScale(if (exif.isFlipped) -1f else 1f, 1f)
        postRotate(exif.rotationDegrees.toFloat())
    }

    // Map the editor's displayed rectangle back to the encoded JPEG axes.
    val displayed = RectF(0f, 0f, width.toFloat(), height.toFloat())
    orientation.mapRect(displayed)
    val crop = edit.crop
    val selected = RectF(
        displayed.left + crop.left * displayed.width(), displayed.top + crop.top * displayed.height(),
        displayed.left + crop.right * displayed.width(), displayed.top + crop.bottom * displayed.height(),
    )
    val inverse = Matrix()
    check(orientation.invert(inverse))
    inverse.mapRect(selected)
    val left = selected.left.roundToInt().coerceIn(0, width - 1)
    val top = selected.top.roundToInt().coerceIn(0, height - 1)
    val region = Rect(left, top, selected.right.roundToInt().coerceIn(left + 1, width),
        selected.bottom.roundToInt().coerceIn(top + 1, height))
    val turned = exif.rotationDegrees % 180 != 0
    val cropWidth = if (turned) region.height() else region.width()
    val cropHeight = if (turned) region.width() else region.height()
    val (outWidth, outHeight) = scaledSize(cropWidth, cropHeight, edit.maxEdge)

    // Decode only the selected JPEG region with bounded working memory.
    var sample = 1
    while (maxOf(region.width(), region.height()) / (sample * 2) >= edit.maxEdge ||
        (region.width().toLong() / sample) * (region.height() / sample) > 20_000_000) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
    }
    @Suppress("DEPRECATION")
    val decoder = BitmapRegionDecoder.newInstance(original.path, false) ?: throw IOException("JPEG region unavailable")
    val raw = try {
        decoder.decodeRegion(region, options) ?: throw IOException("JPEG region unavailable")
    } finally {
        decoder.recycle()
    }
    try {
        val bounds = RectF(0f, 0f, raw.width.toFloat(), raw.height.toFloat())
        orientation.mapRect(bounds)
        orientation.postTranslate(-bounds.left, -bounds.top)
        orientation.postScale(outWidth / bounds.width(), outHeight / bounds.height())
        val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        Canvas(output).drawBitmap(raw, orientation, Paint(Paint.FILTER_BITMAP_FLAG))
        return output
    } finally {
        raw.recycle()
    }
}
