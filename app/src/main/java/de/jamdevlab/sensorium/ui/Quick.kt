package de.jamdevlab.sensorium.ui

import android.app.PendingIntent
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import de.jamdevlab.sensorium.R

private const val ACTION_OPEN_TOOL = "de.jamdevlab.sensorium.OPEN_TOOL"

// Launchers show four shortcuts, the widget has room for four tiles.
private const val QUICK_COUNT = 4

const val DEFAULT_FAVORITES = "level compass flashlight"

/** Opens one tool from a tile, shortcut or widget. The address makes intents differ, extras alone would not. */
private fun Context.openTool(key: String): Intent = Intent(this, MainActivity::class.java).setAction(ACTION_OPEN_TOOL)
    .setData("sensorium://tool/$key".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

private fun Context.pendingTool(key: String) =
    PendingIntent.getActivity(this, 0, openTool(key), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

fun requestedTool(intent: Intent): String? =
    intent.takeIf { it.action == ACTION_OPEN_TOOL }?.data?.lastPathSegment?.takeIf { key -> TOOLS.any { it.key == key } }

private fun Context.quickTools(): List<Tool> = prefs().getString("favorites", DEFAULT_FAVORITES).orEmpty().split(' ')
    .mapNotNull { key -> TOOLS.firstOrNull { it.key == key } }.take(QUICK_COUNT)

/** Brings app shortcuts and widgets in line with the favorites. */
fun Context.publishFavorites() {
    ShortcutManagerCompat.setDynamicShortcuts(this, quickTools().mapIndexed { i, tool ->
        ShortcutInfoCompat.Builder(this, tool.key).setShortLabel(getString(tool.title)).setRank(i).setIntent(openTool(tool.key))
            .setIcon(IconCompat.createWithAdaptiveBitmap(tool.icon.toBitmap(this, 108, 44, getColor(R.color.widget_icon), getColor(R.color.widget_background)))).build()
    })
    val manager = AppWidgetManager.getInstance(this) ?: return
    val ids = manager.getAppWidgetIds(ComponentName(this, FavoritesWidget::class.java))
    if (ids.isNotEmpty()) manager.updateAppWidget(ids, widgetViews())
}

/** Opens tools only. It has no update period, the app redraws it when the favorites change. */
class FavoritesWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = manager.updateAppWidget(ids, context.widgetViews())
}

private fun Context.widgetViews() = RemoteViews(packageName, R.layout.widget_favorites).apply {
    val tools = quickTools()
    if (tools.isEmpty()) return@apply setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(this@widgetViews, 1, Intent(this@widgetViews, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
    removeAllViews(R.id.widget_root)
    for (tool in tools) addView(R.id.widget_root, RemoteViews(packageName, R.layout.widget_cell).apply {
        setImageViewBitmap(R.id.icon, tool.icon.toBitmap(this@widgetViews, 24, 24, android.graphics.Color.WHITE))
        setTextViewText(R.id.label, getString(tool.title))
        setOnClickPendingIntent(R.id.cell, pendingTool(tool.key))
    })
}

/** The outline icons exist only as Compose vectors, but launchers need a bitmap. */
private fun ImageVector.toBitmap(context: Context, sizeDp: Int, iconDp: Int, ink: Int, background: Int = 0): Bitmap {
    val density = context.resources.displayMetrics.density
    val bitmap = createBitmap((sizeDp * density).toInt(), (sizeDp * density).toInt())
    val canvas = Canvas(bitmap)
    canvas.drawColor(background)
    canvas.scale(iconDp * density / viewportWidth, iconDp * density / viewportHeight)
    val margin = (sizeDp - iconDp) / 2f / iconDp * viewportWidth
    canvas.translate(margin, margin)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.8f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = ink
    }
    for (node in root) if (node is VectorPath) canvas.drawPath(node.pathData.toPath().asAndroidPath(), paint)
    return bitmap
}

/** A quick settings tile that opens a tool. */
abstract class ToolTile(private val key: String) : TileService() {
    override fun onStartListening() {
        qsTile?.run { state = Tile.STATE_INACTIVE; updateTile() }
    }

    override fun onClick() = if (isLocked) unlockAndRun { open() } else open()

    private fun open() {
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(pendingTool(key))
        else @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated") startActivityAndCollapse(openTool(key))
    }
}

class LevelTile : ToolTile("level")
class LightTile : ToolTile("screenlight")
class ScannerTile : ToolTile("scanner")

private val TILES = listOf(
    Triple(LevelTile::class.java, R.string.tool_level, R.drawable.ic_tile_level),
    Triple(LightTile::class.java, R.string.tool_screenlight, R.drawable.ic_tile_light),
    Triple(ScannerTile::class.java, R.string.tool_scanner, R.drawable.ic_tile_scan),
)

@Composable
fun QuickAccess() {
    val context = LocalContext.current
    val widgets = AppWidgetManager.getInstance(context)
    Section(R.string.quick_access) {
        Hint(R.string.quick_hint)
        if (Build.VERSION.SDK_INT >= 33) Choice(TILES, null, { "+ " + stringResource(it.second) }) { (tile, label, icon) ->
            context.getSystemService(StatusBarManager::class.java).requestAddTileService(ComponentName(context, tile), context.getString(label), Icon.createWithResource(context, icon), context.mainExecutor) {}
        }
        if (widgets?.isRequestPinAppWidgetSupported == true) FilledTonalButton({ widgets.requestPinAppWidget(ComponentName(context, FavoritesWidget::class.java), null, null) }) { Text(stringResource(R.string.widget_add)) }
    }
}
