package dev.hanenashi.opule.nativeapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import android.content.res.Configuration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest

private enum class ExportAction(val label: String) { COPY("Kopírovat"), SHARE("Sdílet") }

@Composable
internal fun GalleryFilter(
    categories: List<GalleryCategory>,
    selected: Int?,
    enabled: Boolean,
    select: (Int?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val all = "Všechny kategorie"
    val active = categories.firstOrNull { it.id == selected }?.name ?: if (selected == null) all else "Kategorie"
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(active, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("▾", Modifier.padding(start = 12.dp))
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(all) }, onClick = {
                expanded = false
                select(null)
            }, leadingIcon = if (selected == null) ({ Text("✓") }) else null)
            categories.forEach { category ->
                DropdownMenuItem(text = { Text(category.name) }, onClick = {
                    expanded = false
                    select(category.id)
                }, leadingIcon = if (selected == category.id) ({ Text("✓") }) else null)
            }
        }
    }
}

@Composable
internal fun NativeGallery(
    page: GalleryState.Ready,
    preferences: NativePreferences,
    loadMore: () -> Unit,
    openInBrowser: (String) -> Unit,
    copy: (String) -> Unit,
    share: (String) -> Unit,
) {
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val selection = remember(selectedIds) { GallerySelection(selectedIds) }
    var viewingId by rememberSaveable { mutableStateOf<String?>(null) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val grid = if (landscape) GridCells.Adaptive((400f / preferences.columns).dp) else GridCells.Fixed(preferences.columns)
    var action by remember { mutableStateOf<ExportAction?>(null) }
    val chosen = remember(selection, page.files) { selection.resolve(page.files) }
    val positions = remember(selection) { selection.ids.withIndex().associate { it.value to it.index + 1 } }

    fun endSelection() {
        selecting = false
        selectedIds = arrayListOf()
        action = null
    }

    BackHandler(selecting, ::endSelection)
    Column(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = grid,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (!selecting) {
                item(key = "select", span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { selecting = true }) { Text("Vybrat") }
                    }
                }
            }
            items(page.files, key = { it.id }) { file ->
                GalleryCard(
                    file, positions[file.id], selecting, preferences.fit,
                    click = {
                        if (selecting) selectedIds = ArrayList(selection.toggle(file.id).ids) else viewingId = file.id
                    },
                    longClick = {
                        val updated = if (selecting) selection.extend(page.files, file.id) else selection.toggle(file.id)
                        selectedIds = ArrayList(updated.ids)
                        selecting = true
                    },
                )
            }
            if (page.nextPage != null) {
                item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        page.pageError?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (page.loadingMore) LinearProgressIndicator(Modifier.fillMaxWidth())
                        else FilledTonalButton(onClick = loadMore) {
                            Text(if (page.pageError == null) "Další stránka" else "Zkusit další stránku znovu")
                        }
                    }
                }
            }
        }
        if (selecting) {
            Surface(tonalElevation = 3.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Vybráno ${chosen.size}", Modifier.padding(start = 6.dp).weight(1f),
                        style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    TextButton(enabled = chosen.isNotEmpty(), onClick = { action = ExportAction.COPY }) {
                        Text(ExportAction.COPY.label)
                    }
                    TextButton(enabled = chosen.isNotEmpty(), onClick = { action = ExportAction.SHARE }) {
                        Text(ExportAction.SHARE.label)
                    }
                    TextButton(onClick = ::endSelection) { Text("Zrušit") }
                }
            }
        }
    }

    page.files.firstOrNull { it.id == viewingId }?.let { file ->
        GalleryDetails(file, { viewingId = null }, openInBrowser, copy)
    }

    action?.let { command ->
        AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(command.label) },
            text = {
                Column {
                    GalleryFormat.entries.forEach { format ->
                        val payload = format.render(chosen)
                        TextButton(enabled = payload != null, onClick = {
                            if (payload != null) {
                                action = null
                                if (command == ExportAction.COPY) copy(payload) else share(payload)
                            }
                        }) { Text(format.label) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { action = null }) { Text("Zavřít") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryCard(
    file: GalleryFile,
    order: Int?,
    selecting: Boolean,
    fit: ThumbnailFit,
    click: () -> Unit,
    longClick: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(6.dp)
    var loaded by remember(file.thumbnail) { mutableStateOf(false) }
    val outline = if (order != null) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
    Column(
        Modifier.clip(shape).then(outline)
            .semantics {
                contentDescription = file.name
                if (selecting) stateDescription = if (order == null) "Nevybráno" else "Vybráno $order"
            }
            .combinedClickable(role = Role.Button, onClick = click, onLongClick = longClick),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (!loaded) Text(file.extension.uppercase(), style = MaterialTheme.typography.labelSmall)
            if (file.thumbnail != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(file.thumbnail)
                        .diskCachePolicy(CachePolicy.DISABLED).build(),
                    contentDescription = null,
                    contentScale = if (fit == ThumbnailFit.FIT) ContentScale.Fit else ContentScale.Crop,
                    onLoading = { loaded = false },
                    onSuccess = { loaded = true },
                    onError = { loaded = false },
                    modifier = Modifier.matchParentSize(),
                )
            }
            if (order != null) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).defaultMinSize(minWidth = 26.dp, minHeight = 26.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(order.toString(), color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
