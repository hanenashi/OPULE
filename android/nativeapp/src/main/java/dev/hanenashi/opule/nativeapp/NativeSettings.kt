package dev.hanenashi.opule.nativeapp

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal enum class Appearance(val label: String) { SYSTEM("Podle systému"), DARK("Tmavý"), LIGHT("Světlý") }
internal enum class ThumbnailFit(val label: String) { CROP("Vyplnit dlaždici"), FIT("Zobrazit celý snímek") }

internal class NativePreferences(context: Context) {
    private val store = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    var appearance by mutableStateOf(Appearance.entries.find { it.name == store.getString("theme", null) } ?: Appearance.SYSTEM)
        private set
    var columns by mutableIntStateOf(store.getInt("columns", 3).coerceIn(2, 5))
        private set
    var fit by mutableStateOf(ThumbnailFit.entries.find { it.name == store.getString("fit", null) } ?: ThumbnailFit.CROP)
        private set

    fun changeAppearance(value: Appearance) {
        appearance = value
        store.edit().putString("theme", value.name).apply()
    }

    fun changeColumns(value: Int) {
        columns = value
        store.edit().putInt("columns", value).apply()
    }

    fun changeFit(value: ThumbnailFit) {
        fit = value
        store.edit().putString("fit", value.name).apply()
    }
}

private enum class SettingPanel { APPEARANCE, COLUMNS, FIT, IMPORT, ACCOUNT }

@Composable
internal fun SettingsScreen(
    preferences: NativePreferences,
    workspace: UploadWorkspace,
    session: OpuSession,
    openInBrowser: (String) -> Unit,
) {
    var panel by remember { mutableStateOf<SettingPanel?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsGroup("Vzhled a galerie") {
                SettingRow("Vzhled", preferences.appearance.label) { panel = SettingPanel.APPEARANCE }
                HorizontalDivider()
                SettingRow("Mřížka v portrétu", preferences.columns.toString()) { panel = SettingPanel.COLUMNS }
                HorizontalDivider()
                SettingRow("Náhledy", preferences.fit.label) { panel = SettingPanel.FIT }
            }
        }
        if (jpegResizeAvailable) item {
            SettingsGroup("Nahrávání") {
                val value = workspace.importEdge.takeIf { it > 0 }?.let { "$it px" } ?: "Vypnuto"
                SettingRow("Zmenšit JPEG při přidání", value, workspace.editable) { panel = SettingPanel.IMPORT }
            }
        }
        item {
            SettingsGroup("Účet") {
                SettingRow("Účet OPU", "Přehled") { panel = SettingPanel.ACCOUNT }
            }
        }
    }
    val close = { panel = null }
    when (panel) {
        SettingPanel.APPEARANCE -> SettingsChoices("Vzhled", Appearance.entries, preferences.appearance, Appearance::label,
            close, preferences::changeAppearance)
        SettingPanel.COLUMNS -> SettingsChoices("Sloupce v portrétu", (2..5).toList(), preferences.columns, { it.toString() },
            close, preferences::changeColumns)
        SettingPanel.FIT -> SettingsChoices("Náhledy", ThumbnailFit.entries, preferences.fit, ThumbnailFit::label,
            close, preferences::changeFit)
        SettingPanel.IMPORT -> ResizeDialog("Zmenšit JPEG při přidání", workspace.importEdge.takeIf { it > 0 },
            "Vypnuto", close, workspace::setImportEdge)
        SettingPanel.ACCOUNT -> AccountOverviewDialog(session, close) { openInBrowser(ACCOUNT_URL) }
        null -> Unit
    }
}

@Composable
private fun SettingsGroup(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String, enabled: Boolean = true, click: () -> Unit) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant.let { if (enabled) it else it.copy(alpha = 0.5f) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(enabled = enabled, role = Role.Button, onClick = click)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = color, style = MaterialTheme.typography.bodyMedium)
        Text(value, modifier = Modifier.widthIn(max = 120.dp), color = color, style = MaterialTheme.typography.bodySmall)
        Text("›", color = color)
    }
}

@Composable
private fun <T> SettingsChoices(
    title: String, values: List<T>, selected: T, label: (T) -> String, close: () -> Unit, change: (T) -> Unit,
) {
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = {
        Column(Modifier.selectableGroup()) {
            for (value in values) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = value == selected, role = Role.RadioButton) {
                            change(value)
                            close()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = value == selected, onClick = null, modifier = Modifier.padding(end = 10.dp))
                    Text(label(value))
                }
            }
        }
    }, confirmButton = { TextButton(onClick = close) { Text("Zavřít") } })
}
