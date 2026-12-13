package dev.hanenashi.opule.nativeapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.IOException
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoEditor(photo: QueuedPhoto, close: () -> Unit, apply: (ImageEdit?) -> Unit) {
    val initial = photo.edit ?: ImageEdit(format = requireNotNull(photo.media.format))
    var crop by remember(photo) { mutableStateOf(initial.crop) }
    var format by remember(photo) { mutableStateOf(initial.format) }
    var quality by remember(photo) { mutableIntStateOf(initial.quality) }
    var custom by remember(photo) { mutableStateOf(initial.maxEdge.toString()) }
    var preview by remember(photo) { mutableStateOf<ImagePreview?>(null) }
    var previewFailed by remember(photo) { mutableStateOf(false) }
    LaunchedEffect(photo.original) {
        preview = withContext(Dispatchers.IO) {
            try {
                loadImagePreview(photo.original)
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        previewFailed = preview == null
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = { TopAppBar(title = { Text(photo.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }) },
            bottomBar = {
                Surface {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = close) { Text("Zrušit") }
                        val edge = custom.toIntOrNull()?.takeIf { it in resizeRange }
                        Button(onClick = { edge?.let { apply(ImageEdit(it, quality, crop, format)) } },
                            enabled = edge != null && preview != null) { Text("Použít") }
                    }
                }
            },
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
                val previewHeight = (maxHeight * 0.53f).coerceIn(110.dp, 390.dp)
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val source = preview
                    if (source == null) {
                        Box(Modifier.fillMaxWidth().height(previewHeight), contentAlignment = Alignment.Center) {
                            if (previewFailed) Text("Náhled se nepodařilo načíst.")
                            else CircularProgressIndicator()
                        }
                    } else {
                        CropPreview(source, crop, { crop = it }, Modifier.fillMaxWidth().height(previewHeight))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { crop = CropFrame.Full }) { Text("Celá fotka") }
                            for ((label, ratio) in listOf("1:1" to 1f, "4:3" to 4f / 3f, "16:9" to 16f / 9f)) {
                                OutlinedButton(onClick = {
                                    crop = centeredCrop(source.aspect, ratio)
                                }) { Text(label) }
                            }
                        }
                    }
                    Text("Maximum delší strany")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (preset in resizePresets) {
                            FilterChip(selected = custom.toIntOrNull() == preset, onClick = { custom = preset.toString() },
                                label = { Text(preset.toString()) })
                        }
                    }
                    OutlinedTextField(value = custom, onValueChange = {
                        if (it.length <= 4 && it.all(Char::isDigit)) custom = it
                    }, label = { Text("256 až 4096 px") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (output in ImageOutput.entries) {
                            FilterChip(selected = format == output, onClick = { format = output },
                                label = { Text(output.label) })
                        }
                    }
                    if (format == ImageOutput.JPEG && photo.media != ImageSource.JPEG) {
                        Text("Průhledné části budou bílé.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (format != ImageOutput.PNG) {
                        Text("Kvalita ${format.label} · $quality %")
                        Slider(value = quality.toFloat(), onValueChange = { quality = it.roundToInt() },
                            valueRange = 40f..100f, steps = 11,
                            modifier = Modifier.semantics { contentDescription = "Kvalita ${format.label}" })
                    }
                    if (photo.edit != null) TextButton(onClick = { apply(null) }) { Text("Obnovit originál") }
                }
            }
        }
    }
}

private fun centeredCrop(imageRatio: Float, targetRatio: Float): CropFrame {
    val width = minOf(1f, targetRatio / imageRatio)
    val height = minOf(1f, imageRatio / targetRatio)
    return CropFrame((1f - width) / 2f, (1f - height) / 2f, (1f + width) / 2f, (1f + height) / 2f)
}

private data class CropDrag(val x: Int, val y: Int)

private fun dragHandle(frame: CropFrame, point: Offset, tolerance: Offset): CropDrag? {
    val x = when {
        abs(frame.left - point.x) < tolerance.x -> -1
        abs(frame.right - point.x) < tolerance.x -> 1
        else -> 0
    }
    val y = when {
        abs(frame.top - point.y) < tolerance.y -> -1
        abs(frame.bottom - point.y) < tolerance.y -> 1
        else -> 0
    }
    if (x != 0 && y != 0) return CropDrag(x, y)
    return if (point.x in frame.left..frame.right && point.y in frame.top..frame.bottom) CropDrag(0, 0) else null
}

private fun moveCrop(frame: CropFrame, handle: CropDrag, dx: Float, dy: Float): CropFrame {
    if (handle == CropDrag(0, 0)) {
        val horizontal = dx.coerceIn(-frame.left, 1f - frame.right)
        val vertical = dy.coerceIn(-frame.top, 1f - frame.bottom)
        return CropFrame(frame.left + horizontal, frame.top + vertical,
            frame.right + horizontal, frame.bottom + vertical)
    }
    // Keep a handle usable even when an extreme aspect-ratio preset starts thin.
    val minWidth = minOf(0.06f, frame.right - frame.left)
    val minHeight = minOf(0.06f, frame.bottom - frame.top)
    return CropFrame(
        if (handle.x < 0) (frame.left + dx).coerceIn(0f, frame.right - minWidth) else frame.left,
        if (handle.y < 0) (frame.top + dy).coerceIn(0f, frame.bottom - minHeight) else frame.top,
        if (handle.x > 0) (frame.right + dx).coerceIn(frame.left + minWidth, 1f) else frame.right,
        if (handle.y > 0) (frame.bottom + dy).coerceIn(frame.top + minHeight, 1f) else frame.bottom,
    )
}

@Composable
private fun CropPreview(source: ImagePreview, crop: CropFrame, update: (CropFrame) -> Unit, modifier: Modifier) {
    val bitmap = source.bitmap
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    val current by rememberUpdatedState(crop)
    val apply by rememberUpdatedState(update)
    BoxWithConstraints(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        val ratio = source.aspect
        val width = minOf(maxWidth, maxHeight * ratio)
        val height = width / ratio
        Box(Modifier.size(width, height)) {
            Image(image, contentDescription = null, contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()
                .semantics { contentDescription = "Rámeček ořezu" }
                .pointerInput(bitmap) {
                    var handle: CropDrag? = null
                    var dragged = CropFrame.Full
                    detectDragGestures(
                        onDragStart = { position ->
                            dragged = current
                            handle = dragHandle(dragged, Offset(position.x / size.width, position.y / size.height),
                                Offset(24.dp.toPx() / size.width, 24.dp.toPx() / size.height))
                        },
                        onDrag = { change, amount ->
                            handle?.let {
                                change.consume()
                                dragged = moveCrop(dragged, it, amount.x / size.width, amount.y / size.height)
                                apply(dragged)
                            }
                        },
                    )
                }) {
                val left = crop.left * size.width
                val top = crop.top * size.height
                val right = crop.right * size.width
                val bottom = crop.bottom * size.height
                val shade = Color.Black.copy(alpha = 0.58f)
                drawRect(shade, size = Size(size.width, top))
                drawRect(shade, Offset(0f, bottom), Size(size.width, size.height - bottom))
                drawRect(shade, Offset(0f, top), Size(left, bottom - top))
                drawRect(shade, Offset(right, top), Size(size.width - right, bottom - top))
                drawRect(Color.White, Offset(left, top), Size(right - left, bottom - top), style = Stroke(2.dp.toPx()))
                for (point in listOf(Offset(left, top), Offset(left, bottom), Offset(right, top), Offset(right, bottom))) {
                    drawCircle(Color.Black, 6.dp.toPx(), point)
                    drawCircle(Color.White, 4.dp.toPx(), point)
                }
            }
        }
    }
}
