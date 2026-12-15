package dev.hanenashi.opule.nativeapp

import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class UploadWorkspace(private val context: Context, private val onConfirmed: () -> Unit) {
    private val directory = File(context.cacheDir, "upload-queue").apply { mkdirs() }
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val importer = Mutex()
    private val uploader = NativeUploader(context)
    private val preferences = context.getSharedPreferences("upload", Context.MODE_PRIVATE)
    var importEdge by mutableStateOf(preferences.getInt("jpegMaxEdge", 0))
        private set
    var photos by mutableStateOf<List<QueuedPhoto>>(emptyList())
        private set
    var imports by mutableIntStateOf(0)
        private set
    var busy by mutableStateOf(false)
        private set
    var outcome by mutableStateOf<UploadOutcome?>(null)
        private set
    var notice by mutableStateOf("")
        private set

    init {
        // The queue is session-scoped. Stale private files can survive a process kill.
        directory.listFiles()?.forEach { it.delete() }
    }

    val editable get() = !busy && imports == 0 && outcome?.uncertain != true

    fun setImportEdge(edge: Int?) {
        if (!editable) return
        importEdge = edge ?: 0
        preferences.edit().putInt("jpegMaxEdge", importEdge).apply()
    }

    fun add(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (busy || outcome?.uncertain == true) {
            notice = "Nové fotky zatím nelze přidat. Nejdřív uzavřete aktuální dávku."
            return
        }
        val edge = importEdge.takeIf { jpegResizeAvailable && it in resizeRange }
        imports++
        scope.launch {
            try {
                importer.withLock {
                    val originalCount = photos.size
                    for (uri in uris.take(MAX_UPLOAD_FILES - photos.size)) {
                        val available = MAX_UPLOAD_BYTES - photos.sumOf { it.bytes }
                        val originalSpace = MAX_ORIGINAL_BYTES - photos.sumOf { it.originalBytes }
                        val photo = withContext(Dispatchers.IO) { importPhoto(uri, edge, available, originalSpace) }
                        if (photo != null) photos = photos + photo
                    }
                    val skipped = uris.size - (photos.size - originalCount)
                    notice = if (skipped > 0) "Přeskočené soubory: $skipped. Ověřte formát, velikost a limit dávky." else ""
                }
            } finally {
                imports--
            }
        }
    }

    private suspend fun importPhoto(uri: Uri, edge: Int?, available: Long, originalSpace: Long): QueuedPhoto? {
        return try {
            val copyLimit = if (edge == null) minOf(available, originalSpace) else originalSpace
            val original = stagePhoto(context.contentResolver, uri, directory, copyLimit) ?: return null
            var kept = false
            var candidate = original
            try {
                if (edge != null && original.canEdit && original.media == ImageSource.JPEG) {
                    val edit = ImageEdit(maxEdge = edge)
                    candidate = original.copy(prepared = prepareImage(original.original, edit), edit = edit)
                }
                if (candidate.bytes > available) return null
                kept = true
                candidate
            } finally {
                if (!kept) candidate.delete()
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun edit(photo: QueuedPhoto, edit: ImageEdit?) {
        if (!editable || !photo.canEdit || photo !in photos || edit == photo.edit) return
        imports++
        val available = MAX_UPLOAD_BYTES - photos.sumOf { it.bytes } + photo.bytes
        scope.launch {
            try {
                importer.withLock {
                    val replacement = withContext(Dispatchers.IO) {
                        try {
                            val prepared = edit?.let { prepareImage(photo.original, it) }
                            val result = photo.copy(prepared = prepared, edit = edit)
                            if (result.bytes <= available) result else {
                                prepared?.file?.delete()
                                null
                            }
                        } catch (_: IOException) {
                            null
                        } catch (_: IllegalArgumentException) {
                            null
                        }
                    }
                    if (replacement != null) {
                        photos = photos.map { if (it == photo) replacement else it }
                        photo.prepared?.file?.delete()
                        notice = ""
                    } else {
                        notice = "Změna se nepodařila. Soubor může být poškozený nebo se nevejde do dávky."
                    }
                }
            } finally {
                imports--
            }
        }
    }

    fun move(photo: QueuedPhoto, offset: Int) {
        if (!editable) return
        val index = photos.indexOf(photo)
        if (index < 0 || index + offset !in photos.indices) return
        photos = photos.toMutableList().apply { add(index + offset, removeAt(index)) }
    }

    fun remove(photo: QueuedPhoto) {
        if (!editable) return
        photos = photos - photo
        photo.delete()
    }

    fun clear() {
        if (busy || imports > 0) return
        discardFiles()
        // Keep confirmed links available after resolving an incomplete batch.
        outcome = outcome?.takeIf { it.urls.isNotEmpty() }?.copy(uncertain = false, alert = "")
        notice = ""
    }

    fun upload() {
        if (!editable || photos.isEmpty()) return
        busy = true
        outcome = null
        notice = ""
        uploader.send(photos) { result ->
            outcome = result
            busy = false
            if (!result.uncertain && result.urls.isNotEmpty()) discardFiles()
            if (result.urls.isNotEmpty()) onConfirmed()
        }
    }

    fun stop() {
        scope.cancel()
        uploader.stop()
        discardFiles()
    }

    private fun discardFiles() {
        photos.forEach(QueuedPhoto::delete)
        photos = emptyList()
    }
}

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
    val result = workspace.outcome
    val galleryByUrl = remember(galleryFiles) { galleryFiles.associateBy { it.url } }
    var importDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<QueuedPhoto?>(null) }
    if (importDialog) ResizeDialog("Zmenšit JPEG při přidání", workspace.importEdge.takeIf { it > 0 },
        "Vypnuto", { importDialog = false }, workspace::setImportEdge)
    editing?.let { photo ->
        PhotoEditor(photo, { editing = null }) { edit ->
            editing = null
            workspace.edit(photo, edit)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = pick, enabled = workspace.editable) { Text("Přidat fotky") }
                if (workspace.photos.isNotEmpty()) {
                    TextButton(onClick = workspace::clear, enabled = workspace.editable) { Text("Vyprázdnit") }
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
        itemsIndexed(workspace.photos, key = { _, photo -> photo.original.name }) { index, photo ->
            QueuedPhotoRow(photo, index, workspace) { editing = photo }
        }
        if (workspace.photos.isNotEmpty() && result?.uncertain != true) item {
            Button(onClick = workspace::upload, enabled = workspace.editable) {
                Text(if (workspace.busy) "Nahrávám…" else "Nahrát (${workspace.photos.size})")
            }
        }
        if (workspace.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (result != null) {
            if (result.alert.isNotEmpty()) item { Text(result.alert) }
            if (result.needsSignIn) item { Button(onClick = signIn) { Text("Přihlásit se") } }
            if (result.uncertain) item {
                Column {
                    Text("OPU nepotvrdilo celou dávku. Zkontrolujte galerii před dalším nahráváním.")
                    TextButton(onClick = showGallery) { Text("Zkontrolovat galerii") }
                    TextButton(onClick = workspace::clear) { Text("Zahodit tuto dávku") }
                }
            }
            if (result.urls.isNotEmpty()) {
                item {
                    Text("Potvrzené odkazy (${result.urls.size})", style = MaterialTheme.typography.titleMedium)
                    val links = result.urls.joinToString("\n")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { copyLinks(links) }) { Text("Kopírovat") }
                        TextButton(onClick = { shareLinks(links) }) { Text("Sdílet") }
                    }
                }
                items(result.urls) { url ->
                    ReceiptRow(url, galleryByUrl[url]?.thumbnail) { openInBrowser(url) }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(url: String, thumbnail: String?, open: () -> Unit) {
    val context = LocalContext.current
    var thumbnailLoaded by remember(thumbnail) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = open),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(52.dp).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(url.substringAfterLast('.').uppercase(), style = MaterialTheme.typography.labelSmall)
            if (thumbnail != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(thumbnail)
                        .diskCachePolicy(CachePolicy.DISABLED).build(),
                    contentDescription = if (thumbnailLoaded) "Náhled potvrzeného souboru" else null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { thumbnailLoaded = true },
                )
            }
        }
        Text(url, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun QueuedPhotoRow(photo: QueuedPhoto, index: Int, workspace: UploadWorkspace, edit: () -> Unit) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = photo.file, contentDescription = null, modifier = Modifier.size(48.dp))
        Column(Modifier.padding(start = 8.dp).weight(1f)) {
            Text(photo.uploadName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val size = Formatter.formatShortFileSize(context, photo.bytes)
            val dimensions = photo.prepared?.let { "${it.width} × ${it.height} px · " }.orEmpty()
            val info = when (photo.media) {
                ImageSource.ANIMATED -> "Animace · originál · "
                ImageSource.GIF -> "GIF · originál · "
                else -> dimensions
            }
            Text(info + size, style = MaterialTheme.typography.bodySmall)
        }
        if (workspace.photos.size > 1) {
            IconButton(onClick = { workspace.move(photo, -1) }, enabled = workspace.editable && index > 0,
                modifier = Modifier.semantics { contentDescription = "Posunout nahoru" }) { Text("↑") }
            IconButton(onClick = { workspace.move(photo, 1) },
                enabled = workspace.editable && index < workspace.photos.lastIndex,
                modifier = Modifier.semantics { contentDescription = "Posunout dolů" }) { Text("↓") }
        }
        Box {
            IconButton(onClick = { menu = true }, enabled = workspace.editable,
                modifier = Modifier.semantics { contentDescription = "Možnosti fotky" }) { Text("⋮") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (photo.canEdit) DropdownMenuItem(text = { Text("Upravit fotku") }, onClick = {
                    menu = false
                    edit()
                })
                DropdownMenuItem(text = { Text("Odebrat") }, onClick = {
                    menu = false
                    workspace.remove(photo)
                })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResizeDialog(
    title: String,
    current: Int?,
    originalLabel: String,
    close: () -> Unit,
    choose: (Int?) -> Unit,
) {
    var custom by remember { mutableStateOf(current?.toString().orEmpty()) }
    val edge = custom.toIntOrNull()?.takeIf { it in resizeRange }
    fun apply(value: Int?) {
        close()
        choose(value)
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Maximum pro delší stranu. Menší fotky zůstanou stejné.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (preset in resizePresets) {
                        FilterChip(selected = edge == preset, onClick = { custom = preset.toString() },
                            label = { Text(preset.toString()) })
                    }
                }
                OutlinedTextField(value = custom, onValueChange = {
                    if (it.length <= 4 && it.all(Char::isDigit)) custom = it
                }, label = { Text("256 až 4096 px") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                TextButton(onClick = { apply(null) }) { Text(originalLabel) }
            }
        },
        confirmButton = { Button(onClick = { apply(edge) }, enabled = edge != null) { Text("Použít") } },
        dismissButton = { TextButton(onClick = close) { Text("Zrušit") } },
    )
}
