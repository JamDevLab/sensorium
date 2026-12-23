package de.jamdevlab.sensorium.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.BuildConfig
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.ui.theme.SensoriumTheme
import de.jamdevlab.sensorium.ui.theme.Spacing
import de.jamdevlab.sensorium.ui.theme.ThemeMode

private const val SETTINGS = "settings"
private const val SOURCE_URL = "https://github.com/JamDevLab/sensorium"

@Composable
fun App() {
    var mode by rememberPref("theme", ThemeMode.SYSTEM.name)
    var dynamic by rememberPref("dynamic_color", false)
    var favorites by rememberPref("favorites", "level compass flashlight")
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    val grid = rememberLazyGridState()
    SensoriumTheme(ThemeMode.entries.firstOrNull { it.name == mode } ?: ThemeMode.SYSTEM, dynamic) {
        val tool = TOOLS.firstOrNull { it.key == open }
        val starred = favorites.split(' ').filter { it.isNotEmpty() }
        // Declared before the tool, so that a tool's own BackHandler wins.
        BackHandler(open != null || search.isNotEmpty()) { if (open != null) open = null else search = "" }
        when {
            open == SETTINGS -> SettingsScreen(ThemeMode.valueOf(mode), { mode = it.name }, dynamic, { dynamic = it }) { open = null }
            tool != null -> ToolHost(tool, tool.key in starred, { favorites = (if (tool.key in starred) starred - tool.key else starred + tool.key).joinToString(" ") }) { open = null }
            else -> Home(starred, search, { search = it }, grid, { open = SETTINGS }) { open = it.key }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Frame(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, content: @Composable (PaddingValues) -> Unit) = Scaffold(
    topBar = {
        TopAppBar(
            { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { if (onBack != null) IconButton(onBack) { Icon(Icons.Back, stringResource(R.string.back)) } },
            actions = actions,
        )
    },
    contentWindowInsets = WindowInsets.safeDrawing,
    content = content,
)

@Composable
fun ToolHost(tool: Tool, starred: Boolean, onStar: () -> Unit, onBack: () -> Unit) = Frame(stringResource(tool.title), onBack, {
    IconButton(onStar) { Icon(if (starred) Icons.StarFilled else Icons.Star, stringResource(if (starred) R.string.favorite_remove else R.string.favorite_add)) }
}) { padding ->
    // Measuring takes longer than the display timeout.
    val view = LocalView.current
    DisposableEffect(view) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    if (tool.fullWidth) Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()).imePadding()) {
        CompositionLocalProvider(LocalFullWidth provides true) { tool.screen() }
    } else Column(
        Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Edge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Gap),
    ) {
        tool.screen()
        Spacer(Modifier.height(Spacing.Edge))
    }
}

@Composable
private fun Home(starred: List<String>, search: String, onSearch: (String) -> Unit, grid: androidx.compose.foundation.lazy.grid.LazyGridState, settings: () -> Unit, open: (Tool) -> Unit) = Frame("Sensorium", null, {
    IconButton(settings) { Icon(Icons.Settings, stringResource(R.string.settings)) }
}) { padding ->
    val context = LocalContext.current
    val hits = TOOLS.filter { context.getString(it.title).contains(search.trim(), true) || context.getString(it.summary).contains(search.trim(), true) }
    LazyVerticalGrid(
        GridCells.Adaptive(100.dp), Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()), grid,
        contentPadding = PaddingValues(Spacing.Edge, 0.dp, Spacing.Edge, padding.calculateBottomPadding() + Spacing.Edge),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item("search", { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                search, onSearch, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.search)) }, singleLine = true, shape = RoundedCornerShape(28.dp),
                leadingIcon = { Icon(Icons.Search, null) },
                trailingIcon = { if (search.isNotEmpty()) IconButton({ onSearch("") }) { Icon(Icons.Close, stringResource(R.string.clear)) } },
            )
        }
        if (search.isNotBlank()) {
            items(hits, { it.key }) { Tile(it, open) }
            if (hits.isEmpty()) item("none", { GridItemSpan(maxLineSpan) }) { Hint(R.string.nothing_found) }
        } else {
            group("fav", R.string.favorites, starred.mapNotNull { key -> TOOLS.firstOrNull { it.key == key } }, open)
            Category.entries.forEach { c -> group(c.name, c.title, TOOLS.filter { it.category == c }, open) }
        }
    }
}

private fun LazyGridScope.group(id: String, title: Int, tools: List<Tool>, open: (Tool) -> Unit) {
    if (tools.isEmpty()) return
    item(id, { GridItemSpan(maxLineSpan) }) {
        Text(stringResource(title), Modifier.padding(top = 12.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
    items(tools, { "$id/${it.key}" }) { Tile(it, open) }
}

@Composable
private fun Tile(tool: Tool, open: (Tool) -> Unit) = Surface({ open(tool) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.heightIn(min = 96.dp).padding(horizontal = 6.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Icon(tool.icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(tool.title), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SettingsScreen(mode: ThemeMode, onMode: (ThemeMode) -> Unit, dynamic: Boolean, onDynamic: (Boolean) -> Unit, onBack: () -> Unit) = Frame(stringResource(R.string.settings), onBack) { padding ->
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Edge), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
        Section(R.string.appearance) {
            Choice(ThemeMode.entries, mode, { stringResource(when (it) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark }) }, onMode)
            if (Build.VERSION.SDK_INT >= 31) SwitchRow(R.string.dynamic_color, dynamic, onDynamic)
            if (Build.VERSION.SDK_INT >= 33) TextButton({ context.startOther(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))) }) { Text(stringResource(R.string.language)) }
        }
        Section(R.string.about) {
            KeyValue(stringResource(R.string.version), BuildConfig.VERSION_NAME)
            KeyValue(stringResource(R.string.license), "Apache-2.0")
            Hint(R.string.privacy)
            TextButton({ context.startOther(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) }) { Text(stringResource(R.string.source_code)) }
        }
        Section(R.string.libraries) { Hint(R.string.libraries_text) }
    }
}
