package dev.hanenashi.opule.nativeapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val cropAccent = Color(0xFFFF963E)

private fun imageRect(width: Float, height: Float, aspect: Float, hitRadius: Float): Rect {
    val gutter = minOf(hitRadius + 2f, width * 0.2f, height * 0.2f)
    val availableHeight = height - gutter * 2
    val imageWidth = minOf(width - gutter * 2, availableHeight * aspect).coerceAtLeast(0f)
    val w = imageWidth.roundToInt().coerceAtLeast(1)
    val h = (imageWidth / aspect).roundToInt().coerceAtLeast(1)
    val x = ((width - w) / 2f).roundToInt().toFloat()
    val y = ((height - h) / 2f).roundToInt().toFloat()
    return Rect(x, y, x + w, y + h)
}

@Composable
internal fun CropPreview(source: ImagePreview, crop: CropFrame, update: (CropFrame) -> Unit, modifier: Modifier) {
    val image = remember(source) { source.bitmap.asImageBitmap() }
    val current by rememberUpdatedState(crop)
    val apply by rememberUpdatedState(update)
    Canvas(
        modifier.background(Color(0xFF101010))
            .semantics {
                contentDescription = "Rámeček ořezu"
                fun action(label: String, handle: CropHandle, dx: Float, dy: Float) =
                    CustomAccessibilityAction(label) {
                        val changed = moveCrop(crop, handle, dx, dy)
                        if (changed != crop) update(changed)
                        changed != crop
                    }
                customActions = listOf(
                    action("Posunout doleva", CropHandle.MOVE, -0.05f, 0f),
                    action("Posunout doprava", CropHandle.MOVE, 0.05f, 0f),
                    action("Posunout nahoru", CropHandle.MOVE, 0f, -0.05f),
                    action("Posunout dolů", CropHandle.MOVE, 0f, 0.05f),
                    action("Zmenšit ořez", CropHandle.BOTTOM_RIGHT, -0.05f, -0.05f),
                    action("Zvětšit ořez", CropHandle.BOTTOM_RIGHT, 0.05f, 0.05f),
                )
            }
            .pointerInput(source) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    val fitted = imageRect(size.width.toFloat(), size.height.toFloat(), source.aspect, 24.dp.toPx())
                    val original = current
                    val handle = cropHandleAt(original.inImage(fitted), first.position, 24.dp.toPx())
                        ?: return@awaitEachGesture
                    var movement = Offset.Zero
                    fun applyDelta(delta: Offset) {
                        movement += delta
                        apply(moveCrop(original, handle, movement.x / fitted.width, movement.y / fitted.height))
                    }
                    val accepted = awaitTouchSlopOrCancellation(first.id) { change, overSlop ->
                        change.consume()
                        applyDelta(overSlop)
                    } ?: return@awaitEachGesture
                    var last = accepted.position
                    drag(accepted.id) { change ->
                        val position = change.position
                        applyDelta(position - last)
                        last = position
                        change.consume()
                    }
                }
            },
    ) {
        val fitted = imageRect(size.width, size.height, source.aspect, 24.dp.toPx())
        drawImage(image, dstOffset = IntOffset(fitted.left.toInt(), fitted.top.toInt()),
            dstSize = IntSize(fitted.width.toInt(), fitted.height.toInt()), filterQuality = FilterQuality.Medium)
        val frame = crop.inImage(fitted)
        val shade = Color.Black.copy(alpha = 0.64f)
        drawRect(shade, fitted.topLeft, Size(fitted.width, frame.top - fitted.top))
        drawRect(shade, Offset(fitted.left, frame.bottom), Size(fitted.width, fitted.bottom - frame.bottom))
        drawRect(shade, Offset(fitted.left, frame.top), Size(frame.left - fitted.left, frame.height))
        drawRect(shade, Offset(frame.right, frame.top), Size(fitted.right - frame.right, frame.height))
        for (part in listOf(1f / 3f, 2f / 3f)) {
            val x = frame.left + frame.width * part
            val y = frame.top + frame.height * part
            drawLine(Color.White.copy(alpha = 0.48f), Offset(x, frame.top), Offset(x, frame.bottom), 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.48f), Offset(frame.left, y), Offset(frame.right, y), 1.dp.toPx())
        }
        drawRect(cropAccent, frame.topLeft, frame.size, style = Stroke(1.5.dp.toPx()))
        drawHandles(frame)
    }
}

private fun DrawScope.drawHandles(frame: Rect) {
    val horizontal = minOf(19.dp.toPx(), frame.width * 0.23f)
    val vertical = minOf(19.dp.toPx(), frame.height * 0.23f)
    fun segment(start: Offset, end: Offset) {
        drawLine(Color.Black.copy(alpha = 0.65f), start, end, 7.dp.toPx(), StrokeCap.Round)
        drawLine(cropAccent, start, end, 4.dp.toPx(), StrokeCap.Round)
    }
    for (handle in CropHandle.entries) {
        if (handle == CropHandle.MOVE) continue
        val center = handle.center(frame)
        when {
            handle.x == 0 -> segment(center - Offset(horizontal / 2, 0f), center + Offset(horizontal / 2, 0f))
            handle.y == 0 -> segment(center - Offset(0f, vertical / 2), center + Offset(0f, vertical / 2))
            else -> {
                segment(center, center - Offset(handle.x * horizontal, 0f))
                segment(center, center - Offset(0f, handle.y * vertical))
            }
        }
    }
}
