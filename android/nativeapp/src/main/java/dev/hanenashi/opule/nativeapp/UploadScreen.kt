package dev.hanenashi.opule.nativeapp

import android.text.format.Formatter
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UploadScreen(
    workspace: UploadWorkspace,
    pick: () -> Unit,
    signIn: () -> Unit,
    showGallery: () -> Unit,
    copyLinks: (String) -> Unit,
    shareLinks: (String) -> Unit,
    galleryFiles: List<GalleryFile>,
    openInBrowser: (String) -> Unit,
) {
    val context = LocalContext.current
    val result = workspace.outcome
    val list = rememberLazyListState()
    var importDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<QueuedPhoto?>(null) }
    var resultsOpen by remember { mutableStateOf(false) }
    if (importDialog) ResizeDialog("Zmenšit JPEG při přidání", workspace.importEdge.takeIf { it > 0 },
        "Vypnuto", { importDialog = false }, workspace::setImportEdge)
    editing?.let { photo ->
        PhotoEditor(photo, { editing = null }) { edit ->
            editing = null
            workspace.edit(photo, edit)
        }
    }
    if (resultsOpen && workspace.confirmed.isNotEmpty()) {
        UploadResults(workspace.confirmed, galleryFiles, { resultsOpen = false }, copyLinks, shareLinks, openInBrowser)
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "upload-actions") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = pick, enabled = workspace.editable, shape = MaterialTheme.shapes.small) {
                        Text("+ Přidat fotky")
                    }
                    if (workspace.photos.isNotEmpty()) {
                        TextButton(onClick = workspace::clear, enabled = workspace.editable) { Text("Vyprázdnit") }
                    }
                    if (workspace.confirmed.isNotEmpty()) {
                        TextButton(onClick = { resultsOpen = true }) {
                            Text("Poslední výsledky (${workspace.confirmed.size})")
                        }
                    }
                }
            }
            if (jpegResizeAvailable) item {
                val current = workspace.importEdge.takeIf { it > 0 }?.let { "$it px" } ?: "vypnuto"
                TextButton(onClick = { importDialog = true }, enabled = workspace.editable) {
                    Text("JPEG při přidání · $current")
                }
            }
            if (workspace.notice.isNotEmpty()) item { Text(workspace.notice) }
            if (workspace.imports > 0) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (result != null && (result.alert.isNotEmpty() || result.needsSignIn || result.uncertain)) item {
                Column {
                    if (result.alert.isNotEmpty()) Text(result.alert)
                    if (result.needsSignIn) Button(onClick = signIn) { Text("Přihlásit se") }
                    if (result.uncertain) {
                        Text("OPU nepotvrdilo celou dávku. Zkontrolujte galerii před dalším nahráváním.")
                        FlowRow {
                            TextButton(onClick = showGallery) { Text("Zkontrolovat galerii") }
                            TextButton(onClick = workspace::clear) { Text("Zahodit tuto dávku") }
                        }
                    }
                }
            }
            itemsIndexed(workspace.photos, key = { _, photo -> photo.original.name }) { index, photo ->
                QueuedPhotoCard(
                    photo = photo,
                    enabled = workspace.editable,
                    edit = { editing = photo },
                    restore = { workspace.edit(photo, null) },
                    remove = { workspace.remove(photo) },
                    up = if (index > 0) ({ workspace.move(photo, index - 1) }) else null,
                    down = if (index < workspace.photos.lastIndex) ({ workspace.move(photo, index + 1) }) else null,
                    reorder = { dy ->
                        val origin = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == photo.original.name }
                        if (origin != null) {
                            val drop = origin.offset + origin.size / 2f + dy
                            val candidates = list.layoutInfo.visibleItemsInfo.associateBy { it.key }
                            val nearest = workspace.photos.indices.mapNotNull { target ->
                                val item = candidates[workspace.photos[target].original.name] ?: return@mapNotNull null
                                target to abs(item.offset + item.size / 2f - drop)
                            }.minByOrNull { it.second }
                            nearest?.let { workspace.move(photo, it.first) }
                        }
                    },
                )
            }
        }
        if (workspace.photos.isNotEmpty() && result?.uncertain != true) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth()) {
                    if (workspace.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            Formatter.formatFileSize(context, workspace.photos.sumOf { it.bytes }),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = workspace::upload,
                            enabled = workspace.editable,
                            shape = MaterialTheme.shapes.small,
                        ) { Text(if (workspace.busy) "Nahrávám…" else "Nahrát (${workspace.photos.size})") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueuedPhotoCard(
    photo: QueuedPhoto,
    enabled: Boolean,
    edit: () -> Unit,
    restore: () -> Unit,
    remove: () -> Unit,
    up: (() -> Unit)?,
    down: (() -> Unit)?,
    reorder: (Float) -> Unit,
) {
    val context = LocalContext.current
    var moving by remember { mutableStateOf(false) }
    val commit by rememberUpdatedState(reorder)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (moving) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (up != null || down != null) {
                    var choices by remember { mutableStateOf(false) }
                    Box {
                        TextButton(
                            onClick = { choices = true },
                            enabled = enabled,
                            modifier = Modifier.size(48.dp).semantics {
                                contentDescription = "Změnit pořadí ${photo.uploadName}"
                                if (enabled) customActions = buildList {
                                    if (up != null) add(CustomAccessibilityAction("Posunout nahoru") { up(); true })
                                    if (down != null) add(CustomAccessibilityAction("Posunout dolů") { down(); true })
                                }
                            }.pointerInput(enabled, photo.original.name) {
                                if (!enabled) return@pointerInput
                                var delta = 0f
                                detectDragGestures(
                                    onDragStart = { moving = true; delta = 0f },
                                    onDragEnd = { moving = false; commit(delta) },
                                    onDragCancel = { moving = false },
                                ) { change, amount ->
                                    change.consume()
                                    delta += amount.y
                                }
                            },
                            contentPadding = PaddingValues(0.dp),
                        ) { Text("⇅") }
                        DropdownMenu(expanded = choices && enabled, onDismissRequest = { choices = false }) {
                            DropdownMenuItem(text = { Text("Posunout nahoru") }, enabled = up != null, onClick = {
                                choices = false
                                up?.invoke()
                            })
                            DropdownMenuItem(text = { Text("Posunout dolů") }, enabled = down != null, onClick = {
                                choices = false
                                down?.invoke()
                            })
                        }
                    }
                }
                AsyncImage(model = photo.file, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small))
                Column(Modifier.weight(1f)) {
                    Text(photo.uploadName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val bytes = Formatter.formatShortFileSize(context, photo.bytes)
                    val format = photo.uploadName.substringAfterLast('.').uppercase()
                    val dimensions = photo.prepared?.let { "${it.width} × ${it.height} px" }
                    val kind = when (photo.media) {
                        ImageSource.ANIMATED, ImageSource.GIF -> "$format · originál"
                        else -> format
                    }
                    Text(listOfNotNull(kind, dimensions, bytes).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (photo.canEdit) TextButton(onClick = edit, enabled = enabled) { Text("Upravit") }
                if (photo.edit != null) TextButton(onClick = restore, enabled = enabled) { Text("Originál") }
                TextButton(onClick = remove, enabled = enabled) { Text("Odebrat") }
            }
        }
    }
}
