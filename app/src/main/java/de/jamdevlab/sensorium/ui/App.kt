package de.jamdevlab.sensorium.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.jamdevlab.sensorium.BuildConfig
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.ui.theme.Accent
import de.jamdevlab.sensorium.ui.theme.SensoriumTheme
import de.jamdevlab.sensorium.ui.theme.Spacing
import de.jamdevlab.sensorium.ui.theme.ThemeMode

private const val SETTINGS = "settings"
private const val SOURCE_URL = "https://github.com/JamDevLab/sensorium"

@Composable
fun App(requested: String? = null, onRequestDone: () -> Unit = {}) {
    var mode by rememberPref("theme", ThemeMode.SYSTEM.name)
    var accentName by rememberPref("accent", Accent.BLUE.name)
    val accent = Accent.entries.firstOrNull { it.name == accentName } ?: Accent.BLUE
    var dynamic by rememberPref("dynamic_color", false)
    var favorites by rememberPref("favorites", DEFAULT_FAVORITES)
    var open by rememberSaveable { mutableStateOf(requested) }
    var search by rememberSaveable { mutableStateOf("") }
    val grid = rememberLazyGridState()
    val context = LocalContext.current
    LaunchedEffect(requested) { if (requested != null) { open = requested; onRequestDone() } }
    LaunchedEffect(favorites) { context.publishFavorites() }
    SensoriumTheme(ThemeMode.entries.firstOrNull { it.name == mode } ?: ThemeMode.SYSTEM, accent, dynamic) {
        val starred = favorites.split(' ').filter { it.isNotEmpty() }
        // Declared before the tool, so that a tool's own BackHandler wins.
        BackHandler(open != null || search.isNotEmpty()) { if (open != null) open = null else search = "" }
        Surface(color = MaterialTheme.colorScheme.background) {
            AnimatedContent(open, transitionSpec = { pageTransition(targetState != null) }, label = "page") { page ->
                val tool = TOOLS.firstOrNull { it.key == page }
                when {
                    page == SETTINGS -> SettingsScreen(ThemeMode.valueOf(mode), { mode = it.name }, accent, { accentName = it.name }, dynamic, { dynamic = it }) { open = null }
                    tool != null -> ToolHost(tool, tool.key in starred, { favorites = (if (tool.key in starred) starred - tool.key else starred + tool.key).joinToString(" ") }) { open = null }
                    else -> Home(starred, search, { search = it }, grid, { open = SETTINGS }) { open = it.key }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Frame(title: @Composable () -> Unit, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, content: @Composable (PaddingValues) -> Unit) = Scaffold(
    topBar = {
        TopAppBar(
            title, expandedHeight = 56.dp,
            navigationIcon = { if (onBack != null) IconButton(onBack) { Icon(Icons.Back, stringResource(R.string.back)) } },
            actions = actions,
        )
    },
    contentWindowInsets = WindowInsets.safeDrawing,
    content = content,
)

@Composable
private fun Title(title: Int) = Text(stringResource(title), maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
fun ToolHost(tool: Tool, starred: Boolean, onStar: () -> Unit, onBack: () -> Unit) = Frame({ Title(tool.title) }, onBack, {
    IconButton(onStar) {
        AnimatedContent(starred, transitionSpec = { scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), 0.3f) togetherWith fadeOut(tween(80)) }, label = "star") {
            Icon(if (it) Icons.StarFilled else Icons.Star, stringResource(if (it) R.string.favorite_remove else R.string.favorite_add), tint = if (it) MaterialTheme.colorScheme.primary else LocalContentColor.current)
        }
    }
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

/** Marks where long tool names may break on a tile. */
private const val SOFT_HYPHEN = "\u00AD"

@Composable
private fun Home(starred: List<String>, search: String, onSearch: (String) -> Unit, grid: androidx.compose.foundation.lazy.grid.LazyGridState, settings: () -> Unit, open: (Tool) -> Unit) = Frame({ SearchField(search, onSearch) }, null, {
    IconButton(settings) { Icon(Icons.Settings, stringResource(R.string.settings)) }
}) { padding ->
    val context = LocalContext.current
    val hits = TOOLS.filter { context.getString(it.title).replace(SOFT_HYPHEN, "").contains(search.trim(), true) || context.getString(it.summary).contains(search.trim(), true) }
    // Four columns on a phone 360 dp wide, fewer when the user has set clearly larger text.
    val tile = 74.dp * (LocalDensity.current.fontScale / 1.15f).coerceAtLeast(1f)
    LazyVerticalGrid(
        GridCells.Adaptive(tile), Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()), grid,
        contentPadding = PaddingValues(Spacing.Edge, 0.dp, Spacing.Edge, padding.calculateBottomPadding() + Spacing.Edge),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (search.isNotBlank()) {
            items(hits, { it.key }) { Tile(it, Modifier.animateItem(), open) }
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
        Text(stringResource(title), Modifier.animateItem().padding(top = 6.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }
    items(tools, { "$id/${it.key}" }) { Tile(it, Modifier.animateItem(), open) }
}

/** Material's own search field is 56 dp high and would need a row of its own. */
@Composable
private fun SearchField(text: String, onText: (String) -> Unit) = Surface(Modifier.fillMaxWidth().height(44.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
    val hint = stringResource(R.string.search)
    BasicTextField(
        text, onText, Modifier.semantics { contentDescription = hint }, singleLine = true, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
    ) { field ->
        Row(Modifier.padding(start = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Icon(Icons.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                field()
            }
            if (text.isNotEmpty()) IconButton({ onText("") }) { Icon(Icons.Close, stringResource(R.string.clear)) }
        }
    }
}

@Composable
private fun Tile(tool: Tool, modifier: Modifier, open: (Tool) -> Unit) {
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "press")
    Surface({ open(tool) }, modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, interactionSource = touches) {
        Column(Modifier.heightIn(min = 80.dp).padding(horizontal = 2.dp, vertical = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            Icon(tool.icon, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(tool.title), Modifier.heightIn(min = 32.dp).wrapContentHeight(), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp, lineHeight = 15.sp, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
            )
        }
    }
}

@Composable
fun SettingsScreen(mode: ThemeMode, onMode: (ThemeMode) -> Unit, accent: Accent, onAccent: (Accent) -> Unit, dynamic: Boolean, onDynamic: (Boolean) -> Unit, onBack: () -> Unit) = Frame({ Title(R.string.settings) }, onBack) { padding ->
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Edge), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
        Section(R.string.appearance) {
            Choice(ThemeMode.entries, mode, { stringResource(when (it) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark }) }, onMode)
            if (!dynamic || Build.VERSION.SDK_INT < 31) Choice(Accent.entries, accent, { stringResource(when (it) { Accent.BLUE -> R.string.accent_blue; Accent.GREEN -> R.string.accent_green; Accent.GRAY -> R.string.accent_gray; Accent.RED -> R.string.accent_red }) }, onAccent)
            if (Build.VERSION.SDK_INT >= 31) SwitchRow(R.string.dynamic_color, dynamic, onDynamic)
            if (Build.VERSION.SDK_INT >= 33) TextButton({ context.startOther(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))) }) { Text(stringResource(R.string.language)) }
        }
        QuickAccess()
        BackupSection()
        Section(R.string.about) {
            KeyValue(stringResource(R.string.version), BuildConfig.VERSION_NAME)
            KeyValue(stringResource(R.string.license), "Apache-2.0")
            KeyValue("Copyright", "(C) 2026 JamDevLab")
            Hint(R.string.privacy)
            TextButton({ context.startOther(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) }) { Text(stringResource(R.string.source_code)) }
        }
        Section(R.string.libraries) { Hint(R.string.libraries_text) }
    }
}
