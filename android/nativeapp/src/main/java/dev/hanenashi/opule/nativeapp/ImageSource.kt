package dev.hanenashi.opule.nativeapp

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

internal enum class ImageSource(val format: ImageOutput? = null) {
    JPEG(ImageOutput.JPEG), PNG(ImageOutput.PNG), WEBP(ImageOutput.WEBP), ANIMATED, GIF, OTHER,
}

private const val MAX_CHUNKS = 65_536
private const val PNG_SIGNATURE = 0x89504E470D0A1A0AuL
private const val RIFF = 0x52494646
private const val WEBP = 0x57454250

internal fun inspectImage(file: File): ImageSource = try {
    RandomAccessFile(file, "r").use { input ->
        when (input.readUnsignedShort()) {
            0xffd8 -> ImageSource.JPEG
            0x8950 -> {
                input.seek(0)
                if (input.readLong().toULong() == PNG_SIGNATURE) inspectPng(input) else ImageSource.OTHER
            }
            0x5249 -> {
                input.seek(0)
                if (input.readInt() == RIFF) inspectWebp(input) else ImageSource.OTHER
            }
            0x4749 -> if (input.readUnsignedByte() == 'F'.code) ImageSource.GIF else ImageSource.OTHER
            else -> ImageSource.OTHER
        }
    }
} catch (_: IOException) {
    ImageSource.OTHER
}

private fun inspectPng(input: RandomAccessFile): ImageSource {
    val length = input.length()
    var imageData = false
    repeat(MAX_CHUNKS) { index ->
        if (length - input.filePointer < 12) return ImageSource.OTHER
        val size = input.readInt().toLong() and 0xffff_ffffL
        val type = input.readInt()
        val next = input.filePointer + size + 4 // CRC
        if (next > length || (index == 0 && (type != 0x49484452 || size != 13L))) return ImageSource.OTHER
        when (type) {
            0x6163544c, 0x6663544c, 0x66644154 -> return ImageSource.ANIMATED // acTL, fcTL, fdAT
            0x49444154 -> imageData = true // IDAT
            0x49454e44 -> return if (imageData && size == 0L && next == length) ImageSource.PNG else ImageSource.OTHER
        }
        input.seek(next)
    }
    return ImageSource.OTHER
}

private fun inspectWebp(input: RandomAccessFile): ImageSource {
    val end = input.readLittleEndianSize() + 8L
    if (end != input.length() || input.readInt() != WEBP) return ImageSource.OTHER
    var stillImage = false
    repeat(MAX_CHUNKS) {
        if (input.filePointer == end) return if (stillImage) ImageSource.WEBP else ImageSource.OTHER
        if (end - input.filePointer < 8) return ImageSource.OTHER
        val type = input.readInt()
        val size = input.readLittleEndianSize()
        val next = input.filePointer + size + (size and 1L)
        if (next > end) return ImageSource.OTHER
        when (type) {
            0x414e494d, 0x414e4d46 -> return ImageSource.ANIMATED // ANIM, ANMF
            0x56503858 -> { // VP8X
                if (size != 10L) return ImageSource.OTHER
                if ((input.readUnsignedByte() and 0x02) != 0) return ImageSource.ANIMATED
            }
            0x56503820, 0x5650384c -> stillImage = true // VP8, VP8L
        }
        input.seek(next)
    }
    return ImageSource.OTHER
}

private fun RandomAccessFile.readLittleEndianSize(): Long =
    Integer.reverseBytes(readInt()).toLong() and 0xffff_ffffL
