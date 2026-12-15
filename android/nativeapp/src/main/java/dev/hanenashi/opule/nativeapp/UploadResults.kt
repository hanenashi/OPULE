package dev.hanenashi.opule.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest

private fun GalleryFormat.value(receipt: UploadReceipt): String? =
    if (this == GalleryFormat.URL) receipt.url else receipt.templates[this]

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun UploadResults(
    receipts: List<UploadReceipt>,
    galleryFiles: List<GalleryFile>,
    close: () -> Unit,
    copy: (String) -> Unit,
    share: (String) -> Unit,
    open: (String) -> Unit,
) {
    val galleryByUrl = remember(galleryFiles) { galleryFiles.associateBy { it.url } }
    var order by remember(receipts) { mutableStateOf(receipts.indices.toList()) }
    var format by remember(receipts) { mutableStateOf(GalleryFormat.URL) }
    val ordered = order.map(receipts::get)
    val batch = ordered.map(format::value).let { links ->
        if (links.any { it == null }) null else links.filterNotNull().joinToString(format.separator)
    }
    fun move(index: Int, target: Int) {
        if (target in order.indices) order = order.toMutableList().apply { add(target, removeAt(index)) }
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = { Text("Potvrzené odkazy (${receipts.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    actions = { TextButton(onClick = close) { Text("Zavřít") } },
                )
            },
            bottomBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    FlowRow(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { batch?.let(share) }, enabled = batch != null) { Text("Sdílet vše") }
                        Button(onClick = { batch?.let(copy) }, enabled = batch != null,
                            shape = MaterialTheme.shapes.small) { Text("Kopírovat vše") }
                    }
                }
            },
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "format") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GalleryFormat.entries.forEach { option ->
                            FilterChip(selected = format == option, onClick = { format = option },
                                enabled = receipts.any { option.value(it) != null },
                                label = { Text(option.label) }, shape = MaterialTheme.shapes.small)
                        }
                    }
                    if (batch == null) Text("Některé soubory tento formát nemají.", style = MaterialTheme.typography.bodySmall)
                }
                itemsIndexed(order, key = { _, id -> id }) { index, id ->
                    val receipt = receipts[id]
                    val value = format.value(receipt)
                    ReceiptCard(
                        receipt, galleryByUrl[receipt.url]?.thumbnail,
                        open = { open(receipt.url) },
                        copy = if (value != null) ({ copy(value) }) else null,
                        share = if (value != null) ({ share(value) }) else null,
                        up = if (index > 0) ({ move(index, index - 1) }) else null,
                        down = if (index < order.lastIndex) ({ move(index, index + 1) }) else null,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptCard(
    receipt: UploadReceipt,
    thumbnail: String?,
    open: () -> Unit,
    copy: (() -> Unit)?,
    share: (() -> Unit)?,
    up: (() -> Unit)?,
    down: (() -> Unit)?,
) {
    val context = LocalContext.current
    var thumbnailLoaded by remember(thumbnail) { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = open),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(52.dp).clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                    if (!thumbnailLoaded) {
                        Text(receipt.url.substringAfterLast('.').uppercase(), style = MaterialTheme.typography.labelSmall)
                    }
                    if (thumbnail != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(thumbnail)
                                .diskCachePolicy(CachePolicy.DISABLED).build(),
                            contentDescription = if (thumbnailLoaded) "Náhled potvrzeného souboru" else null,
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop,
                            onSuccess = { thumbnailLoaded = true },
                            onError = { thumbnailLoaded = false },
                        )
                    }
                }
                Text(receipt.url, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (up != null || down != null) {
                    IconButton(onClick = { up?.invoke() }, enabled = up != null,
                        modifier = Modifier.semantics { contentDescription = "Posunout odkaz nahoru" }) { Text("↑") }
                    IconButton(onClick = { down?.invoke() }, enabled = down != null,
                        modifier = Modifier.semantics { contentDescription = "Posunout odkaz dolů" }) { Text("↓") }
                }
                TextButton(onClick = { copy?.invoke() }, enabled = copy != null) { Text("Kopírovat") }
                TextButton(onClick = { share?.invoke() }, enabled = share != null) { Text("Sdílet") }
            }
        }
    }
}
