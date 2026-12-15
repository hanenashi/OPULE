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
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private enum class Destination(val label: String) {
    GALLERY("Galerie"), UPLOAD("Nahrávání"), SETTINGS("Nastavení"),
}

class MainActivity : ComponentActivity() {
    private lateinit var session: OpuSession
    private lateinit var workspace: UploadWorkspace
    private lateinit var preferences: NativePreferences
    private var destination by mutableStateOf(Destination.GALLERY)
    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        workspace.add(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        session = OpuSession(this)
        workspace = UploadWorkspace(this) {
            if (session.state != GalleryState.SigningIn) session.refreshAll()
        }
        preferences = NativePreferences(this)
        receiveShare(intent)
        setContent {
            OpuleTheme(preferences.appearance) {
                OpuleScreen(
                    session, workspace, preferences, destination, { destination = it },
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
            destination = Destination.UPLOAD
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
private fun OpuleScreen(
    session: OpuSession,
    workspace: UploadWorkspace,
    preferences: NativePreferences,
    destination: Destination,
    navigate: (Destination) -> Unit,
    openInBrowser: (String) -> Unit,
    pick: () -> Unit,
    copyLinks: (String) -> Unit,
    shareLinks: (String) -> Unit,
) {
    val state = session.state
    val signingIn = state == GalleryState.SigningIn
    val savedGallery = rememberSaveableStateHolder()
    var about by remember { mutableStateOf(false) }
    LaunchedEffect(state is GalleryState.Ready) {
        if (state !is GalleryState.Ready) savedGallery.removeState("gallery")
    }

    BackHandler(signingIn || destination != Destination.GALLERY) {
        if (signingIn) session.refresh() else navigate(Destination.GALLERY)
    }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = {
                        Text(if (signingIn) "Přihlášení k OPU" else "OPULEApp",
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        if (!signingIn) {
                            IconButton(onClick = { about = true }) {
                                Image(painterResource(R.drawable.opule), "O aplikaci", Modifier.size(28.dp))
                            }
                        }
                    },
                    actions = {
                        if (signingIn || (destination == Destination.GALLERY && state is GalleryState.Ready)) {
                            TextButton(onClick = session::refresh) {
                                Text(if (signingIn) "Zpět" else "Obnovit")
                            }
                        }
                        if (!signingIn) TextButton(onClick = { openInBrowser(GALLERY_URL) }) { Text("OPU") }
                    },
                )
                if (!signingIn) NavigationTabs(destination, navigate)
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().imePadding()) {
            AndroidView(
                factory = { FrameLayout(it).apply { addView(session.webView, -1, -1) } },
                modifier = Modifier.matchParentSize(),
                update = { session.webView.visibility = if (signingIn) View.VISIBLE else View.INVISIBLE },
            )
            if (signingIn) return@Box
            when (destination) {
                Destination.UPLOAD -> UploadScreen(
                    workspace, pick, session::signIn, {
                        navigate(Destination.GALLERY)
                        session.refreshAll()
                    }, copyLinks, shareLinks, (state as? GalleryState.Ready)?.files.orEmpty(), openInBrowser,
                )
                Destination.SETTINGS -> SettingsScreen(preferences, workspace, session, openInBrowser)
                Destination.GALLERY -> Column(Modifier.fillMaxSize()) {
                    if (session.categories.isNotEmpty() || session.category != null) {
                        GalleryFilter(
                            session.categories, session.category,
                            enabled = state != GalleryState.Loading && (state as? GalleryState.Ready)?.loadingMore != true,
                            select = session::filter,
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (state) {
                            GalleryState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                            GalleryState.SignInRequired -> GalleryMessage(
                                "Přihlaste se na OPU a otevřete svou galerii.", "Přihlásit se", session::signIn,
                            )
                            GalleryState.SigningIn -> Unit
                            is GalleryState.Failed -> GalleryMessage(state.message, "Zkusit znovu", session::refresh)
                            is GalleryState.Ready -> if (state.files.isEmpty()) {
                                GalleryMessage(if (state.category == null) "Galerie je prázdná." else "V této kategorii nejsou soubory.")
                            } else {
                                savedGallery.SaveableStateProvider("gallery") {
                                    NativeGallery(state, preferences, session::loadMore, openInBrowser, copyLinks, shareLinks)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (about) {
        val context = LocalContext.current
        val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        AlertDialog(
            onDismissRequest = { about = false },
            title = { Text("OPULEApp") },
            text = { Text("Verze $version · Galerie a nahrávání pro OPU") },
            confirmButton = { TextButton(onClick = { about = false }) { Text("Zavřít") } },
            dismissButton = {
                TextButton(onClick = { openInBrowser("https://github.com/hanenashi/OPULE") }) { Text("GitHub") }
            },
        )
    }
}

@Composable
private fun NavigationTabs(selected: Destination, navigate: (Destination) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        for (tab in Destination.entries) {
            val active = tab == selected
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .selectable(selected = active, role = Role.Tab, onClick = { navigate(tab) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(tab.label, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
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
