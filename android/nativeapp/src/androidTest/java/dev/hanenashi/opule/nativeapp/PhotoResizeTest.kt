package dev.hanenashi.opule.nativeapp

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class PhotoResizeTest {
    @Test
    fun resizesAnExifRotatedJpegAndRegeneratesFromItsOriginal() = inScratch { directory ->
        val original = jpeg(directory, 1200, 720)
        val jpeg = original.readBytes()
        val tiff = ByteBuffer.allocate(26).order(ByteOrder.LITTLE_ENDIAN)
            .putShort(0x4949).putShort(42).putInt(8)
            .putShort(1).putShort(0x0112).putShort(3).putInt(1).putShort(6).putShort(0)
            .putInt(0).array()
        val applicationMarker = byteArrayOf(0xff.toByte(), 0xe1.toByte(), 0, 34)
        val exif = byteArrayOf(69, 120, 105, 102, 0, 0)
        original.writeBytes(jpeg.copyOfRange(0, 2) + applicationMarker + exif + tiff + jpeg.copyOfRange(2, jpeg.size))
        val originalBytes = original.readBytes()

        val small = requireNotNull(prepareImage(original, ImageEdit(maxEdge = 640)))
        assertEquals(384 to 640, small.width to small.height)
        val medium = requireNotNull(prepareImage(original, ImageEdit(maxEdge = 1024)))
        assertEquals(614 to 1024, medium.width to medium.height)
        assertArrayEquals(originalBytes, original.readBytes())
        assertArrayEquals(small.file.readBytes(), requireNotNull(prepareImage(original, ImageEdit(maxEdge = 640))).file.readBytes())
    }

    @Test
    fun leavesSmallJpegsUntouchedAndRejectsNonJpegContent() = inScratch { directory ->
        val original = jpeg(directory, 120, 80)
        val originalBytes = original.readBytes()
        assertNull(prepareImage(original, ImageEdit(maxEdge = 640)))
        assertArrayEquals(originalBytes, original.readBytes())
        val renamed = File(directory, "other.jpg").apply { writeText("not a JPEG") }
        assertThrows(IOException::class.java) { prepareImage(renamed, ImageEdit(maxEdge = 640)) }
    }

    @Test
    fun cropsInDisplayedCoordinatesAfterExifRotationOrReflection() = inScratch { directory ->
        val bitmap = Bitmap.createBitmap(720, 480, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLUE)
        canvas.drawRect(0f, 0f, 360f, 480f, Paint().apply { color = Color.RED })
        val source = File(directory, "regions.jpg")
        try {
            source.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        } finally {
            bitmap.recycle()
        }

        fun edit(orientation: Int, selection: CropFrame, expected: Pair<Int, Int>, red: Boolean) {
            ExifInterface(source).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
            val original = source.readBytes()
            val preview = loadImagePreview(source)
            try {
                val shown = selection.pixelBounds(preview.sourceWidth, preview.sourceHeight)
                assertEquals(expected, scaledSize(shown.width(), shown.height(), 256))
            } finally {
                preview.bitmap.recycle()
            }
            val result = requireNotNull(prepareImage(source, ImageEdit(256, 75, selection)))
            assertEquals(expected, result.width to result.height)
            val decoded = BitmapFactory.decodeFile(result.file.path)
            try {
                val center = decoded.getPixel(decoded.width / 2, decoded.height / 2)
                assertEquals(red, Color.red(center) > Color.blue(center))
                assertArrayEquals(original, source.readBytes())
            } finally {
                decoded.recycle()
            }
        }
        edit(ExifInterface.ORIENTATION_ROTATE_90, CropFrame(0f, 0f, 1f, 0.5f), 256 to 192, true)
        edit(ExifInterface.ORIENTATION_FLIP_HORIZONTAL, CropFrame(0f, 0f, 0.5f, 1f), 192 to 256, false)
    }

    @Test
    fun jpegQualityRegeneratesAtTheSelectedSize() = inScratch { directory ->
        val original = File(directory, "detail.jpg")
        val random = kotlin.random.Random(17)
        val bitmap = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(300 * 200) { Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)) }
        bitmap.setPixels(pixels, 0, 300, 0, 0, 300, 200)
        try {
            original.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) }
        } finally {
            bitmap.recycle()
        }

        val high = requireNotNull(prepareImage(original, ImageEdit(quality = 95)))
        val low = requireNotNull(prepareImage(original, ImageEdit(quality = 45)))
        assertTrue(low.bytes < high.bytes)
        assertEquals(300 to 200, low.width to low.height)
        assertArrayEquals(high.file.readBytes(),
            requireNotNull(prepareImage(original, ImageEdit(quality = 95))).file.readBytes())
    }

    @Test
    fun exportsPngAndWebpWithMatchingUploadMetadata() = inScratch { directory ->
        val source = jpeg(directory, 120, 80)
        val original = source.readBytes()
        val photo = QueuedPhoto(source, "synthetic.jpeg", "image/jpeg", source.length())
        for (format in listOf(ImageOutput.PNG, ImageOutput.WEBP)) {
            val prepared = requireNotNull(prepareImage(source, ImageEdit(format = format)))
            val result = photo.copy(prepared = prepared)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(result.file.path, bounds)
            assertEquals(120 to 80, bounds.outWidth to bounds.outHeight)
            assertEquals(format.mime, bounds.outMimeType)
            assertEquals(format.mime, result.uploadMime)
            assertEquals("synthetic.${format.extension}", result.uploadName)
            assertArrayEquals(original, source.readBytes())
        }
    }

    @Test
    fun transparentPngAndWebpKeepAlphaAndJpegUsesWhite() = inScratch { directory ->
        val bitmap = Bitmap.createBitmap(400, 160, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawRect(200f, 0f, 400f, 160f, Paint().apply { color = Color.argb(128, 0, 0, 255) })
        val source = File(directory, "alpha.png")
        try {
            source.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
        val original = source.readBytes()
        assertEquals(ImageSource.PNG, inspectImage(source))
        val cropped = CropFrame(0.25f, 0f, 0.75f, 1f)
        val png = requireNotNull(prepareImage(source, ImageEdit(crop = cropped, format = ImageOutput.PNG)))
        val webp = requireNotNull(prepareImage(source, ImageEdit(crop = cropped, format = ImageOutput.WEBP)))
        assertEquals(ImageSource.WEBP, inspectImage(webp.file))
        val fromWebp = requireNotNull(prepareImage(webp.file, ImageEdit(format = ImageOutput.PNG)))
        for (result in listOf(png, webp, fromWebp)) {
            val decoded = BitmapFactory.decodeFile(result.file.path)
            try {
                assertEquals(200 to 160, decoded.width to decoded.height)
                assertEquals(0, Color.alpha(decoded.getPixel(20, 80)))
                assertEquals(128, Color.alpha(decoded.getPixel(180, 80)))
            } finally {
                decoded.recycle()
            }
        }

        val jpeg = requireNotNull(prepareImage(source, ImageEdit(crop = cropped, format = ImageOutput.JPEG)))
        val opaque = BitmapFactory.decodeFile(jpeg.file.path)
        try {
            val matte = opaque.getPixel(20, 80)
            assertTrue(Color.red(matte) > 245 && Color.green(matte) > 245 && Color.blue(matte) > 245)
        } finally {
            opaque.recycle()
        }
        assertArrayEquals(original, source.readBytes())
    }

    @Test
    fun animatedPngAndWebpBypassEditingAndRemainUntouched() = inScratch { directory ->
        val fixtures = InstrumentationRegistry.getInstrumentation().context.assets
        for (suffix in listOf("png", "webp")) {
            val name = "two-frames.$suffix"
            val source = File(directory, name)
            fixtures.open(name).use { input -> source.outputStream().use { input.copyTo(it) } }
            val original = source.readBytes()
            assertEquals(ImageSource.ANIMATED, inspectImage(source))
            assertThrows(IOException::class.java) { loadImagePreview(source) }
            assertThrows(IOException::class.java) { prepareImage(source, ImageEdit(maxEdge = 256)) }
            assertArrayEquals(original, source.readBytes())
        }
        val invalid = File(directory, "broken.webp")
        invalid.writeBytes("RIFF\u0010\u0000\u0000\u0000WEBP".encodeToByteArray())
        assertEquals(ImageSource.OTHER, inspectImage(invalid))
    }

    private fun jpeg(directory: File, width: Int, height: Int): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(172, 76, 25))
        val output = File(directory, "original.jpg")
        try {
            output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        } finally {
            bitmap.recycle()
        }
        return output
    }

    private fun inScratch(test: (File) -> Unit) {
        assumeTrue(jpegResizeAvailable)
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val scratch = File.createTempFile("resize-test-", null, cache)
        check(scratch.delete() && scratch.mkdir())
        try {
            test(scratch)
        } finally {
            scratch.deleteRecursively()
        }
    }
}
