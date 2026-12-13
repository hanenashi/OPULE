package dev.hanenashi.opule.nativeapp

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest

class MainActivity : ComponentActivity() {
    private lateinit var session: OpuSession
    private lateinit var workspace: UploadWorkspace
    private var uploadTab by mutableStateOf(false)
    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        workspace.add(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        session = OpuSession(this)
        workspace = UploadWorkspace(this) {
            if (session.state != GalleryState.SigningIn) session.refresh()
        }
        receiveShare(intent)
        setContent {
            val dark = isSystemInDarkTheme()
            val colors = if (dark) darkColorScheme(
                primary = Color(0xFFFF9B4A),
                background = Color(0xFF100E0C),
                surface = Color(0xFF100E0C),
                surfaceVariant = Color(0xFF2B211A),
            ) else lightColorScheme(
                primary = Color(0xFF9C4100),
                background = Color(0xFFFFFBF7),
                surface = Color(0xFFFFFBF7),
                surfaceVariant = Color(0xFFF3E5D9),
            )
            MaterialTheme(colorScheme = colors) {
                GalleryScreen(
                    session, workspace, uploadTab, { uploadTab = it },
                    ::openInBrowser, { picker.launch(arrayOf("image/*")) },
                    { links -> getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("OPU", links)) },
                    { links -> startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND)
                        .setType("text/plain").putExtra(Intent.EXTRA_TEXT, links), null)) },
                )
            }
        }
        session.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveShare(intent)
    }

    private fun receiveShare(intent: Intent) {
        val uris = intent.sharedImages()
        if (uris.isNotEmpty()) {
            uploadTab = true
            workspace.add(uris)
            setIntent(Intent(this, MainActivity::class.java))
        }
    }

    override fun onDestroy() {
        workspace.stop()
        session.stop()
        super.onDestroy()
    }

    private fun openInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Webový prohlížeč není dostupný.", Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryScreen(
    session: OpuSession,
    workspace: UploadWorkspace,
    uploadTab: Boolean,
    selectUpload: (Boolean) -> Unit,
    openInBrowser: (String) -> Unit,
    pick: () -> Unit,
    copyLinks: (String) -> Unit,
    shareLinks: (String) -> Unit,
) {
    val state = session.state
    val signingIn = state == GalleryState.SigningIn
    fun gallery() {
        selectUpload(false)
        session.refresh()
    }
    BackHandler(signingIn || uploadTab, ::gallery)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uploadTab && !signingIn) "Nahrávání" else "OPULEApp", maxLines = 1) },
                actions = {
                    if (signingIn || (!uploadTab && state is GalleryState.Ready)) {
                        TextButton(onClick = session::refresh) {
                            Text(if (signingIn) "Galerie" else "Obnovit")
                        }
                    }
                    if (!signingIn) {
                        TextButton(onClick = { if (uploadTab) gallery() else selectUpload(true) }) {
                            Text(if (uploadTab) "Galerie" else "Nahrávání")
                        }
                        TextButton(onClick = { openInBrowser(GALLERY_URL) }) { Text("OPU") }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().imePadding()) {
            AndroidView(
                factory = { FrameLayout(it).apply { addView(session.webView, -1, -1) } },
                modifier = Modifier.matchParentSize(),
                update = { session.webView.visibility = if (signingIn) View.VISIBLE else View.INVISIBLE },
            )
            if (uploadTab && !signingIn) {
                UploadScreen(
                    workspace, pick, session::signIn, ::gallery, copyLinks, shareLinks,
                    (state as? GalleryState.Ready)?.files.orEmpty(), openInBrowser,
                )
                return@Box
            }
            when (state) {
                GalleryState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
                GalleryState.SignInRequired -> GalleryMessage(
                    "Přihlaste se na OPU a otevřete svou galerii.",
                    "Přihlásit se",
                    session::signIn,
                )
                GalleryState.SigningIn -> Unit
                is GalleryState.Failed -> GalleryMessage(state.message, "Zkusit znovu", session::refresh)
                is GalleryState.Ready -> {
                    if (state.files.isEmpty()) GalleryMessage("Galerie je prázdná.")
                    else GalleryGrid(state.files, openInBrowser)
                }
            }
        }
    }
}

@Composable
private fun GalleryMessage(message: String, action: String? = null, onAction: () -> Unit = {}) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message)
            if (action != null) Button(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun GalleryGrid(files: List<GalleryFile>, openInBrowser: (String) -> Unit) {
    val context = LocalContext.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(128.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(files, key = { it.id }) { file ->
            Column(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable { openInBrowser(file.url) },
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(1f)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(file.extension.uppercase())
                    if (file.thumbnail != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(file.thumbnail)
                                .diskCachePolicy(CachePolicy.DISABLED).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                Text(
                    file.name,
                    Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            }
        }
    }
}
