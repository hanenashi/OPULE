package dev.hanenashi.opule.nativeapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest

private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "avif", "gif", "bmp")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GalleryDetails(file: GalleryFile, close: () -> Unit, open: (String) -> Unit, copy: (String) -> Unit) {
    val context = LocalContext.current
    var failed by remember(file.id) { mutableStateOf(false) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    actions = { TextButton(onClick = close) { Text("Zavřít") } },
                )
            },
            bottomBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp)) {
                        SelectionContainer {
                            Text(file.url, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { copy(file.url) }) { Text("Kopírovat URL") }
                            TextButton(onClick = { open(file.url) }) { Text("Otevřít v prohlížeči") }
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                if (file.extension in imageExtensions && !failed) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(file.url)
                            .diskCachePolicy(CachePolicy.DISABLED).build(),
                        contentDescription = file.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                        onError = { failed = true },
                    )
                } else {
                    Text(file.extension.uppercase(), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
