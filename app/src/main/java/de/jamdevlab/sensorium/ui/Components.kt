package de.jamdevlab.sensorium.ui

import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.ui.theme.LocalWarning
import de.jamdevlab.sensorium.ui.theme.Spacing
import kotlinx.coroutines.CoroutineScope
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

/** Number in the user's locale, without "-0.0". */
fun num(v: Double, decimals: Int = 1): String =
    String.format(Locale.getDefault(), "%.${decimals}f", if (abs(v) < 0.5 * 10.0.pow(-decimals)) 0.0 else v)

fun num(v: Float, decimals: Int = 1) = num(v.toDouble(), decimals)

@Composable
fun Section(@StringRes title: Int? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.animateContentSize().padding(Spacing.Card), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
            if (title != null) Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

/** The main reading of a tool. With [turn], the value rolls whenever the turn changes. */
@Composable
fun BigValue(value: String, unit: String = "", caption: String? = null, color: Color = MaterialTheme.colorScheme.onSurface, turn: Int? = null) {
    val ink by animateColorAsState(color, label = "value color")
    val style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            if (turn == null) Text(value, Modifier.alignByBaseline(), style = style, color = ink, maxLines = 1)
            else AnimatedContent(turn to value, Modifier.alignByBaseline(), { rollTransition() }, label = "roll", contentKey = { it.first }) { Text(it.second, style = style, color = ink, maxLines = 1) }
            if (unit.isNotEmpty()) Text(" $unit", Modifier.alignByBaseline(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (caption != null) Text(caption, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun KeyValue(key: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
        Text(key, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), textAlign = TextAlign.End)
    }
}

/** Up to four small readings side by side. */
@Composable
fun Stats(vararg stats: Pair<Int, String>) {
    Row(Modifier.fillMaxWidth()) {
        stats.forEach { (label, value) ->
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), textAlign = TextAlign.Center)
                Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun Hint(@StringRes text: Int) = Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun WarningText(@StringRes text: Int) = Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = LocalWarning.current)

/** Text that stands for a whole tool when the phone lacks the hardware. */
@Composable
fun Missing(@StringRes text: Int = R.string.missing_sensor) = Inset { Section { Hint(text) } }

/** True inside tools that use the whole width, where messages need their own margin. */
val LocalFullWidth = staticCompositionLocalOf { false }

@Composable
fun Inset(content: @Composable () -> Unit) = Box(Modifier.padding(if (LocalFullWidth.current) Spacing.Edge else 0.dp)) { content() }

fun SnapshotStateList<Float>.push(v: Float, max: Int = 200) {
    add(v)
    if (size > max) removeAt(0)
}

/** Line over the last values. The range adapts, but spans at least [minSpan]. */
@Composable
fun HistoryChart(values: List<Float>, minSpan: Float, description: String, decimals: Int = 0) {
    if (values.size < 2) return
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val lo0 = values.min(); val hi0 = values.max()
    val pad = ((minSpan - (hi0 - lo0)) / 2).coerceAtLeast(0f)
    val lo = lo0 - pad; val hi = hi0 + pad
    val summary = "$description: ${num(lo0, decimals)} – ${num(hi0, decimals)}"
    Column {
        Text(num(hi, decimals), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(Modifier.fillMaxWidth().height(96.dp).semantics { contentDescription = summary }) {
            for (i in 0..2) drawLine(grid, Offset(0f, size.height * i / 2), Offset(size.width, size.height * i / 2), 1f)
            val path = Path()
            values.forEachIndexed { i, v ->
                val x = size.width * i / (values.size - 1)
                val y = size.height * (1 - (v - lo) / (hi - lo).coerceAtLeast(1e-6f))
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, line, style = Stroke(2.dp.toPx()))
        }
        Text(num(lo, decimals), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Choice(options: List<T>, selected: T?, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 40.dp) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o -> FilterChip(o == selected, { onSelect(o) }, { Text(label(o)) }) }
        }
    }
}

@Composable
fun SwitchRow(@StringRes label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Gap),
    ) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked, null)
    }
}

@Composable
fun LabeledSlider(@StringRes label: Int, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int = 0, onChange: (Float) -> Unit) {
    val name = stringResource(label)
    Column {
        KeyValue(name, valueText)
        Slider(value.coerceIn(range), onChange, Modifier.semantics { contentDescription = "$name $valueText" }, valueRange = range, steps = steps)
    }
}

@Composable
fun NumberField(@StringRes label: Int, value: String, modifier: Modifier = Modifier.fillMaxWidth(), suffix: String = "", error: Boolean = false, signed: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, { onChange(it.take(20)) }, modifier, label = { Text(stringResource(label)) }, singleLine = true, isError = error,
        suffix = { if (suffix.isNotEmpty()) Text(suffix) },
        // The decimal keyboard of some phones has no minus key.
        keyboardOptions = KeyboardOptions(keyboardType = if (signed) KeyboardType.Text else KeyboardType.Decimal),
    )
}

/** Runs only while the app is visible: no microphone, camera light or sound in the background. */
@Composable
fun WhileVisible(vararg keys: Any?, block: suspend CoroutineScope.() -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, *keys) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED, block) }
}

fun Context.copyText(text: String, secret: Boolean = false) {
    val clip = ClipData.newPlainText("Sensorium", text)
    if (secret) clip.description.extras = PersistableBundle().apply {
        // The constant exists since Android 13, older versions ignore the key.
        putBoolean(if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE", true)
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    // Android 13 and later confirm copying on their own.
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
}

fun Context.shareText(text: String) =
    startOther(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

/** Starts another app, with a message when there is none for it. */
fun Context.startOther(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app, Toast.LENGTH_LONG).show()
    }
}
