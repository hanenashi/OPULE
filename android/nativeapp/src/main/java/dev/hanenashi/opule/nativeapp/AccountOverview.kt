package dev.hanenashi.opule.nativeapp

import android.webkit.WebView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.json.JSONTokener
import java.util.UUID

internal const val ACCOUNT_URL = "${OPU}?page=settings"

internal data class AccountTemplate(val label: String, val value: String)

internal sealed interface AccountOverview {
    data object Loading : AccountOverview
    data object SignedOut : AccountOverview
    data object Failed : AccountOverview
    data class Ready(val pageSize: Int, val templates: List<AccountTemplate>) : AccountOverview
}

private val templateLabels = mapOf(
    "tag_html" to "Obrázky (HTML)",
    "tag_mrd" to "Markdown",
    "tag_mrd_link" to "Odkazy (Markdown)",
    "tag_url" to "URL",
    "tag_href" to "Odkazy (HTML)",
)

internal suspend fun readAccountOverview(webView: WebView, active: () -> Boolean): AccountOverview {
    val token = JSONObject.quote(UUID.randomUUID().toString())
    val slot = "__opuleAccountOverview"
    val start = """
        (() => {
          if (location.origin !== "https://opu.peklo.biz" || location.pathname !== "/" ||
              new URLSearchParams(location.search).get("page") !== "userpanel" ||
              !globalThis.Opule?.native) return false;
          const read = { token: $token, result: null };
          globalThis.$slot = read;
          const native = globalThis.Opule.native;
          native.readAccountSettings().then(({ pageSize, templates }) => {
            read.result = JSON.stringify({
              state: "ready",
              count: pageSize.options.find(option => option.value === pageSize.value)?.count,
              templates: templates.map(({ name, value }) => ({ name, value }))
            });
          }).catch(error => {
            read.result = JSON.stringify({ state: error instanceof native.AuthError ? "auth" : "failed" });
          });
          return true;
        })()
    """.trimIndent()
    val take = """
        (() => {
          const read = globalThis.$slot;
          return read?.token === $token ? read.result : null;
        })()
    """.trimIndent()
    return try {
        withTimeoutOrNull(14_000) {
            if (!active() || webView.evaluate(start) != "true") return@withTimeoutOrNull AccountOverview.Failed
            while (active()) {
                val result = webView.evaluate(take)
                if (!active()) break
                if (result != "null") return@withTimeoutOrNull decodeAccountOverview(result)
                delay(200)
            }
            AccountOverview.Failed
        } ?: AccountOverview.Failed
    } finally {
        if (active()) {
            webView.evaluateJavascript(
                "if (globalThis.$slot?.token === $token) delete globalThis.$slot;",
                null,
            )
        }
    }
}

private suspend fun WebView.evaluate(script: String): String = suspendCancellableCoroutine { continuation ->
    evaluateJavascript(script) { value ->
        if (continuation.isActive) continuation.resume(value ?: "null")
    }
}

private fun decodeAccountOverview(raw: String): AccountOverview = runCatching {
    val result = JSONObject(JSONTokener(raw).nextValue() as String)
    when (result.getString("state")) {
        "auth" -> AccountOverview.SignedOut
        "ready" -> {
            val count = result.getInt("count")
            require(count in setOf(10, 20, 50))
            val entries = result.getJSONArray("templates")
            val values = (0 until entries.length()).mapNotNull { index ->
                val entry = entries.getJSONObject(index)
                val label = templateLabels[entry.getString("name")] ?: return@mapNotNull null
                AccountTemplate(label, entry.getString("value"))
            }
            AccountOverview.Ready(count, values)
        }
        else -> AccountOverview.Failed
    }
}.getOrDefault(AccountOverview.Failed)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountOverviewDialog(session: OpuSession, close: () -> Unit, openOriginal: () -> Unit) {
    val gallery = session.state
    var retry by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<AccountOverview>(AccountOverview.Loading) }
    LaunchedEffect(gallery, retry) {
        snapshot = AccountOverview.Loading
        if (gallery != GalleryState.Loading && (gallery as? GalleryState.Ready)?.loadingMore != true) {
            snapshot = session.readAccount()
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = { Text("Účet OPU") },
                    actions = { TextButton(onClick = close) { Text("Zavřít") } },
                )
            },
            bottomBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = openOriginal) { Text("Původní nastavení OPU") }
                    }
                }
            },
        ) { padding ->
            when (val current = snapshot) {
                AccountOverview.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                AccountOverview.SignedOut, AccountOverview.Failed -> Column(
                    Modifier.padding(padding).fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (current == AccountOverview.SignedOut) {
                        Text("Přihlaste se k účtu OPU.")
                        Button(onClick = { close(); session.signIn() }) { Text("Přihlásit se") }
                    } else {
                        Text("Nastavení účtu se nepodařilo načíst.")
                        Button(onClick = {
                            if (session.state is GalleryState.Failed) session.refresh()
                            retry++
                        }) { Text("Zkusit znovu") }
                    }
                }
                is AccountOverview.Ready -> LazyColumn(
                    Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Souborů na stránku")
                                Text(current.pageSize.toString(), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (current.templates.isNotEmpty()) item { Text("Šablony odkazů", style = MaterialTheme.typography.titleMedium) }
                    items(current.templates, key = { it.label }) { template ->
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(template.label, style = MaterialTheme.typography.labelLarge)
                                if (template.value.isBlank()) {
                                    Text("Prázdná šablona", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    SelectionContainer { Text(template.value, style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
