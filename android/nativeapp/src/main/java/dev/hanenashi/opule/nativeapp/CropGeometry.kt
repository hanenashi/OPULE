package dev.hanenashi.opule.nativeapp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

internal enum class CropHandle(val x: Int, val y: Int) {
    TOP_LEFT(-1, -1), TOP_RIGHT(1, -1), BOTTOM_LEFT(-1, 1), BOTTOM_RIGHT(1, 1),
    LEFT(-1, 0), RIGHT(1, 0), TOP(0, -1), BOTTOM(0, 1), MOVE(0, 0);

    fun center(frame: Rect) = Offset(
        when (x) { -1 -> frame.left; 1 -> frame.right; else -> frame.center.x },
        when (y) { -1 -> frame.top; 1 -> frame.bottom; else -> frame.center.y },
    )
}

internal fun CropFrame.inImage(image: Rect) = Rect(
    image.left + left * image.width,
    image.top + top * image.height,
    image.left + right * image.width,
    image.top + bottom * image.height,
)

internal fun cropHandleAt(frame: Rect, point: Offset, radius: Float): CropHandle? {
    var nearest: CropHandle? = null
    var best = radius * radius
    for (handle in CropHandle.entries) {
        if (handle == CropHandle.MOVE) continue
        val distance = (handle.center(frame) - point).getDistanceSquared()
        if (distance <= best && (nearest == null || distance < best)) {
            nearest = handle
            best = distance
        }
    }
    return nearest ?: CropHandle.MOVE.takeIf { frame.contains(point) }
}

internal fun moveCrop(frame: CropFrame, handle: CropHandle, dx: Float, dy: Float): CropFrame {
    if (handle == CropHandle.MOVE) {
        val horizontal = dx.coerceIn(-frame.left, 1f - frame.right)
        val vertical = dy.coerceIn(-frame.top, 1f - frame.bottom)
        return CropFrame((frame.left + horizontal).coerceAtLeast(0f), (frame.top + vertical).coerceAtLeast(0f),
            (frame.right + horizontal).coerceAtMost(1f), (frame.bottom + vertical).coerceAtMost(1f))
    }
    val minWidth = minOf(0.06f, frame.right - frame.left)
    val minHeight = minOf(0.06f, frame.bottom - frame.top)
    return CropFrame(
        if (handle.x < 0) (frame.left + dx).coerceIn(0f, frame.right - minWidth) else frame.left,
        if (handle.y < 0) (frame.top + dy).coerceIn(0f, frame.bottom - minHeight) else frame.top,
        if (handle.x > 0) (frame.right + dx).coerceIn(frame.left + minWidth, 1f) else frame.right,
        if (handle.y > 0) (frame.bottom + dy).coerceIn(frame.top + minHeight, 1f) else frame.bottom,
    )
}
