package dev.hanenashi.opule.nativeapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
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

internal data class ImageEdit(
    val maxEdge: Int = resizeRange.last,
    val quality: Int = DEFAULT_JPEG_QUALITY,
    val crop: CropFrame = CropFrame.Full,
    val format: ImageOutput = ImageOutput.JPEG,
)

internal data class PreparedImage(
    val file: File, val bytes: Long, val width: Int, val height: Int, val format: ImageOutput,
)

internal fun prepareImage(original: File, edit: ImageEdit): PreparedImage? {
    require(edit.maxEdge in resizeRange && edit.quality in 40..100)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) throw IOException("Image editing requires Android 9")
    val sourceFormat = inspectImage(original).format ?: throw IOException("Unsupported edit source")
    val bounds = imageBounds(original, sourceFormat)
    if (edit.crop == CropFrame.Full && edit.format == sourceFormat &&
        (edit.format == ImageOutput.PNG || edit.quality == DEFAULT_JPEG_QUALITY) &&
        maxOf(bounds.outWidth, bounds.outHeight) <= edit.maxEdge) return null

    val bitmap = if (edit.crop == CropFrame.Full && sourceFormat == ImageOutput.JPEG) {
        decodeScaledJpeg(original, edit.maxEdge)
    } else {
        decodeRegion(original, bounds, edit).bitmap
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

internal data class ImagePreview(val bitmap: Bitmap, val sourceWidth: Int, val sourceHeight: Int) {
    val aspect get() = sourceWidth.toFloat() / sourceHeight
}

internal fun CropFrame.pixelBounds(width: Int, height: Int): Rect {
    val x = (left * width).roundToInt().coerceIn(0, width - 1)
    val y = (top * height).roundToInt().coerceIn(0, height - 1)
    return Rect(x, y, (right * width).roundToInt().coerceIn(x + 1, width),
        (bottom * height).roundToInt().coerceIn(y + 1, height))
}

internal fun loadImagePreview(original: File): ImagePreview {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) throw IOException("Image editing requires Android 9")
    val format = inspectImage(original).format ?: throw IOException("Unsupported edit source")
    val bounds = imageBounds(original, format)
    if (format != ImageOutput.JPEG) return decodeRegion(original, bounds, ImageEdit(maxEdge = 1024, format = format))
    var width = 0
    var height = 0
    val bitmap = decodeScaledJpeg(original, 1024) { w, h -> width = w; height = h }
    return ImagePreview(bitmap, width, height)
}

private fun imageBounds(original: File, format: ImageOutput): BitmapFactory.Options {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(original.path, bounds)
    if (bounds.outMimeType != format.mime || bounds.outWidth < 1 || bounds.outHeight < 1 ||
        bounds.outWidth.toLong() * bounds.outHeight > 150_000_000) {
        throw IOException("Unsupported image size or type")
    }
    return bounds
}

internal fun scaledSize(width: Int, height: Int, limit: Int): Pair<Int, Int> {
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
private fun decodeRegion(original: File, bounds: BitmapFactory.Options, edit: ImageEdit): ImagePreview {
    val width = bounds.outWidth
    val height = bounds.outHeight
    val exif = ExifInterface(original)
    val orientation = Matrix().apply {
        setScale(if (exif.isFlipped) -1f else 1f, 1f)
        postRotate(exif.rotationDegrees.toFloat())
    }

    // Map the editor's displayed rectangle back to the encoded image axes.
    val displayed = RectF(0f, 0f, width.toFloat(), height.toFloat())
    orientation.mapRect(displayed)
    val turned = exif.rotationDegrees % 180 != 0
    val displayedWidth = if (turned) height else width
    val displayedHeight = if (turned) width else height
    val crop = edit.crop.pixelBounds(displayedWidth, displayedHeight)
    val selected = RectF(crop).apply { offset(displayed.left, displayed.top) }
    val inverse = Matrix()
    check(orientation.invert(inverse))
    inverse.mapRect(selected)
    val region = Rect().also { selected.round(it) }
    val (outWidth, outHeight) = scaledSize(crop.width(), crop.height(), edit.maxEdge)

    // Decode only the selected region with bounded working memory.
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
    val decoder = BitmapRegionDecoder.newInstance(original.path, false) ?: throw IOException("Image region unavailable")
    val raw = try {
        decoder.decodeRegion(region, options) ?: throw IOException("Image region unavailable")
    } finally {
        decoder.recycle()
    }
    try {
        val bounds = RectF(0f, 0f, raw.width.toFloat(), raw.height.toFloat())
        orientation.mapRect(bounds)
        orientation.postTranslate(-bounds.left, -bounds.top)
        orientation.postScale(outWidth / bounds.width(), outHeight / bounds.height())
        val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        if (edit.format == ImageOutput.JPEG) canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(raw, orientation, Paint(Paint.FILTER_BITMAP_FLAG))
        return ImagePreview(output, displayedWidth, displayedHeight)
    } finally {
        raw.recycle()
    }
}
