package dev.hanenashi.opule.nativeapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
    var expanded by remember(photo) { mutableStateOf(false) }
    val edge = custom.toIntOrNull()?.takeIf { it in resizeRange }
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
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = close, shape = MaterialTheme.shapes.small) { Text("Zrušit") }
                        Button(onClick = { edge?.let { apply(ImageEdit(it, quality, crop, format)) } },
                            enabled = edge != null && preview != null, shape = MaterialTheme.shapes.small) { Text("Použít") }
                    }
                }
            },
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
                val previewPane: @Composable (Modifier) -> Unit = { modifier ->
                    val source = preview
                    if (source == null) {
                        Box(modifier, contentAlignment = Alignment.Center) {
                            if (previewFailed) Text("Náhled se nepodařilo načíst.")
                            else CircularProgressIndicator()
                        }
                    } else {
                        CropPreview(source, crop, { crop = it }, modifier)
                    }
                }
                val controls: @Composable (Modifier) -> Unit = { modifier ->
                    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            preview?.let { source -> CropControls(source, crop, edge) { crop = it } }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val qualityLabel = if (format == ImageOutput.PNG) "" else "$quality % · "
                            val edgeLabel = edge?.let { "$it px" } ?: "Rozměr"
                            TextButton(
                                onClick = { expanded = !expanded },
                                modifier = Modifier.fillMaxWidth().semantics {
                                    stateDescription = if (expanded) "Rozbaleno" else "Sbaleno"
                                },
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text("Výstup", Modifier.weight(1f))
                                Text("${format.label} · $qualityLabel$edgeLabel", maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.width(8.dp))
                                Text(if (expanded) "▴" else "▾")
                            }
                            if (expanded) {
                                OutputControls(
                                    custom, { custom = it }, format, { format = it }, quality, { quality = it },
                                    photo.media != ImageSource.JPEG,
                                    if (photo.edit != null) ({ apply(null) }) else null,
                                )
                            }
                        }
                    }
                }
                val sidePanelWidth = maxWidth * 0.42f
                val bottomPanelHeight = maxHeight * 0.48f
                if (maxWidth > maxHeight * 1.25f && maxWidth >= 560.dp) {
                    Row(Modifier.fillMaxSize()) {
                        previewPane(Modifier.weight(1f).fillMaxHeight())
                        controls(Modifier.widthIn(max = 330.dp).width(sidePanelWidth).fillMaxHeight())
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        previewPane(Modifier.weight(1f).fillMaxWidth())
                        controls(Modifier.fillMaxWidth().heightIn(max = bottomPanelHeight))
                    }
                }
            }
        }
    }
}

@Composable
private fun CropControls(source: ImagePreview, crop: CropFrame, edge: Int?, change: (CropFrame) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((label, ratio) in listOf("Celá" to null, "1:1" to 1f, "4:3" to 4f / 3f, "16:9" to 16f / 9f)) {
            OutlinedButton(
                onClick = { change(ratio?.let { centeredCrop(source.aspect, it) } ?: CropFrame.Full) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 8.dp),
            ) {
                Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val bounds = crop.pixelBounds(source.sourceWidth, source.sourceHeight)
    val width = bounds.width()
    val height = bounds.height()
    Text("Ořez $width × $height px", style = MaterialTheme.typography.bodySmall)
    val output = edge?.let { scaledSize(width, height, it) }
    if (output != null && (output.first != width || output.second != height)) {
        Text("Výstup ${output.first} × ${output.second} px", style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(6.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutputControls(
    custom: String,
    changeSize: (String) -> Unit,
    format: ImageOutput,
    changeFormat: (ImageOutput) -> Unit,
    quality: Int,
    changeQuality: (Int) -> Unit,
    canHaveAlpha: Boolean,
    restore: (() -> Unit)?,
) {
    Text("Maximum delší strany", style = MaterialTheme.typography.labelMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (preset in resizePresets) {
            FilterChip(selected = custom.toIntOrNull() == preset, onClick = { changeSize(preset.toString()) },
                label = { Text(preset.toString()) }, shape = MaterialTheme.shapes.small)
        }
    }
    OutlinedTextField(value = custom, onValueChange = {
        if (it.length <= 4 && it.all(Char::isDigit)) changeSize(it)
    }, label = { Text("256 až 4096 px") }, singleLine = true, shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (output in ImageOutput.entries) {
            FilterChip(selected = format == output, onClick = { changeFormat(output) },
                label = { Text(output.label) }, shape = MaterialTheme.shapes.small)
        }
    }
    if (format == ImageOutput.JPEG && canHaveAlpha) {
        Text("Průhledné části budou bílé.", style = MaterialTheme.typography.bodySmall)
    }
    if (format != ImageOutput.PNG) {
        Text("Kvalita ${format.label} · $quality %", style = MaterialTheme.typography.labelMedium)
        Slider(value = quality.toFloat(), onValueChange = { changeQuality(it.roundToInt()) },
            valueRange = 40f..100f, steps = 11,
            modifier = Modifier.semantics { contentDescription = "Kvalita ${format.label}" })
    }
    if (restore != null) TextButton(onClick = restore) { Text("Obnovit originál") }
}

private fun centeredCrop(imageRatio: Float, targetRatio: Float): CropFrame {
    val width = minOf(1f, targetRatio / imageRatio)
    val height = minOf(1f, imageRatio / targetRatio)
    return CropFrame((1f - width) / 2f, (1f - height) / 2f, (1f + width) / 2f, (1f + height) / 2f)
}
