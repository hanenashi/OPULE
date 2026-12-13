package dev.hanenashi.opule.nativeapp

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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

        val small = requireNotNull(prepareJpeg(original, 640))
        assertEquals(384 to 640, small.width to small.height)
        val medium = requireNotNull(prepareJpeg(original, 1024))
        assertEquals(614 to 1024, medium.width to medium.height)
        assertArrayEquals(originalBytes, original.readBytes())
        assertArrayEquals(small.file.readBytes(), requireNotNull(prepareJpeg(original, 640)).file.readBytes())
    }

    @Test
    fun leavesSmallJpegsUntouchedAndRejectsNonJpegContent() = inScratch { directory ->
        val original = jpeg(directory, 120, 80)
        val originalBytes = original.readBytes()
        assertNull(prepareJpeg(original, 640))
        assertArrayEquals(originalBytes, original.readBytes())
        val renamed = File(directory, "other.jpg").apply { writeText("not a JPEG") }
        assertThrows(IOException::class.java) { prepareJpeg(renamed, 640) }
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
