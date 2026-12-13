package dev.hanenashi.opule.nativeapp

import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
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

internal class UploadWorkspace(private val context: Context) {
    private val directory = File(context.cacheDir, "upload-queue").apply { mkdirs() }
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val importer = Mutex()
    private val uploader = NativeUploader(context)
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

    fun add(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (busy || outcome?.uncertain == true) {
            notice = "Nové fotky zatím nelze přidat. Nejdřív uzavřete aktuální dávku."
            return
        }
        imports++
        scope.launch {
            try {
                importer.withLock {
                    val originalCount = photos.size
                    for (uri in uris.take(MAX_UPLOAD_FILES - photos.size)) {
                        val available = MAX_UPLOAD_BYTES - photos.sumOf { it.bytes }
                        val photo = withContext(Dispatchers.IO) {
                            try {
                                stagePhoto(context.contentResolver, uri, directory, available)
                            } catch (_: IOException) {
                                null
                            } catch (_: SecurityException) {
                                null
                            } catch (_: IllegalArgumentException) {
                                null
                            }
                        }
                        if (photo != null) photos = photos + photo
                    }
                    val skipped = uris.size - (photos.size - originalCount)
                    notice = if (skipped > 0) "Některé soubory nelze přidat. Limit je 12 obrázků a celkem 48 MiB." else ""
                }
            } finally {
                imports--
            }
        }
    }

    fun remove(photo: QueuedPhoto) {
        if (!editable) return
        photos = photos - photo
        photo.file.delete()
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
        }
    }

    fun stop() {
        scope.cancel()
        uploader.stop()
        discardFiles()
    }

    private fun discardFiles() {
        photos.forEach { it.file.delete() }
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
) {
    val context = LocalContext.current
    val result = workspace.outcome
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
        if (workspace.notice.isNotEmpty()) item { Text(workspace.notice) }
        if (workspace.imports > 0) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        items(workspace.photos, key = { it.file.name }) { photo ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AsyncImage(model = photo.file, contentDescription = null, modifier = Modifier.size(48.dp))
                Column(Modifier.weight(1f)) {
                    Text(photo.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Formatter.formatShortFileSize(context, photo.bytes), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { workspace.remove(photo) }, enabled = workspace.editable) { Text("Odebrat") }
            }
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
                items(result.urls) { url -> Text(url, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
