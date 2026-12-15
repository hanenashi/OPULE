package dev.hanenashi.opule.nativeapp

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    var confirmed by mutableStateOf<List<UploadReceipt>>(emptyList())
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

    fun move(photo: QueuedPhoto, target: Int) {
        if (!editable) return
        val index = photos.indexOf(photo)
        if (index < 0 || target !in photos.indices || index == target) return
        photos = photos.toMutableList().apply { add(target, removeAt(index)) }
    }

    fun remove(photo: QueuedPhoto) {
        if (!editable) return
        photos = photos - photo
        photo.delete()
    }

    fun clear() {
        if (busy || imports > 0) return
        discardFiles()
        outcome = null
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
            if (result.receipts.isNotEmpty()) {
                confirmed = result.receipts
                if (!result.uncertain) discardFiles()
                onConfirmed()
            }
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
