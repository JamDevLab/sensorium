package de.jamdevlab.sensorium.ui.tools

import android.content.Intent
import android.hardware.Sensor
import android.location.Location
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.bearing
import de.jamdevlab.sensorium.core.compassPoint
import de.jamdevlab.sensorium.core.distanceMeters
import de.jamdevlab.sensorium.core.parseCoordinates
import de.jamdevlab.sensorium.device.hasSensor
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.shareText
import de.jamdevlab.sensorium.ui.startOther
import de.jamdevlab.sensorium.ui.theme.Spacing
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

private class Place(val name: String, val lat: Double, val lon: Double)

private fun readPlaces(s: String): List<Place> = JSONArray(s).let { a -> List(a.length()) { a.getJSONObject(it).run { Place(getString("name"), getDouble("lat"), getDouble("lon")) } } }
private fun writePlaces(list: List<Place>) = JSONArray(list.map { JSONObject().put("name", it.name).put("lat", it.lat).put("lon", it.lon) }).toString()

fun coordinates(lat: Double, lon: Double): String = String.format(Locale.ROOT, "%.6f, %.6f", lat, lon)

@Composable
fun PositionButtons(coordinates: String) {
    val context = LocalContext.current
    val plain = coordinates.replace(" ", "")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton({ context.copyText(coordinates) }) { Text(stringResource(R.string.copy)) }
        FilledTonalButton({ context.shareText("geo:$plain") }) { Text(stringResource(R.string.share)) }
        FilledTonalButton({ context.startOther(Intent(Intent.ACTION_VIEW, "geo:$plain?q=$plain".toUri())) }) { Text(stringResource(R.string.map)) }
    }
}

private fun distanceText(meters: Double) = if (meters < 1000) "${num(meters, 0)} m" else "${num(meters / 1000, if (meters < 100_000) 2 else 0)} km"

/** The place at [index] is changed, or a new one is added when it is null. */
private class Form(val index: Int?, val start: Place?)

/** Saved places. Shows [here] above the list, or only the way to one place when it is open. */
@Composable
fun Places(p: Location?, here: @Composable () -> Unit) {
    val points = stringArrayResource(R.array.compass_points)
    var stored by rememberPref("places", "[]")
    // The first version kept a single place under this key.
    var single by rememberPref("saved_place", "")
    val oldName = stringResource(R.string.place_title)
    LaunchedEffect(Unit) {
        val old = single.split(' ').mapNotNull { it.toDoubleOrNull() }
        if (old.size == 2) stored = writePlaces(readPlaces(stored) + Place(oldName, old[0], old[1]))
        single = ""
    }
    val places = remember(stored) { readPlaces(stored) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var form by remember { mutableStateOf<Form?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val i = open?.takeIf { it < places.size }
    val f = form
    if (f != null) PlaceForm(f.start, { form = null }) { new -> stored = writePlaces(if (f.index == null) places + new else places.toMutableList().also { it[f.index] = new }) }
    else if (i != null) {
        BackHandler { open = null }
        PlacePage(places[i], p)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ open = null }) { Text(stringResource(R.string.done)) }
            FilledTonalButton({ form = Form(i, places[i]) }) { Text(stringResource(R.string.edit)) }
            TextButton({ deleting = true }) { Text(stringResource(R.string.delete)) }
        }
    } else {
        here()
        Section(R.string.place_list) {
            if (places.isEmpty()) Hint(R.string.place_hint)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ if (p != null) form = Form(null, Place("", p.latitude, p.longitude)) }, enabled = p != null) { Text(stringResource(R.string.place_save)) }
                FilledTonalButton({ form = Form(null, null) }) { Text(stringResource(R.string.place_type)) }
            }
        }
        // Nearest first once the position is known.
        val order = places.indices.sortedBy { n -> if (p == null) 0.0 else distanceMeters(p.latitude, p.longitude, places[n].lat, places[n].lon) }
        for (n in order) {
            val place = places[n]
            Card({ open = n }, Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.padding(Spacing.Card), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(place.name, style = MaterialTheme.typography.titleMedium)
                        Text(coordinates(place.lat, place.lon), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (p != null) Text("${distanceText(distanceMeters(p.latitude, p.longitude, place.lat, place.lon))} ${points[compassPoint(bearing(p.latitude, p.longitude, place.lat, place.lon))]}")
                }
            }
        }
    }
    if (deleting && i != null) ConfirmDelete({ deleting = false }) { stored = writePlaces(places.filterIndexed { n, _ -> n != i }); open = null }
}

@Composable
private fun PlacePage(place: Place, p: Location?) {
    val context = LocalContext.current
    Section {
        Text(place.name, style = MaterialTheme.typography.titleLarge)
        if (p == null) { LinearProgressIndicator(Modifier.fillMaxWidth()); Hint(R.string.gps_wait) }
        else {
            val meters = distanceMeters(p.latitude, p.longitude, place.lat, place.lon)
            val direction = bearing(p.latitude, p.longitude, place.lat, place.lon)
            val (value, unit) = distanceText(meters).split(' ')
            BigValue(value, unit, "${direction.roundToInt() % 360}° ${stringArrayResource(R.array.compass_points)[compassPoint(direction)]}")
            // Closer than the position is accurate, the direction means nothing.
            if (meters <= p.accuracy) Hint(R.string.place_reached)
            else if (context.hasSensor(Sensor.TYPE_ROTATION_VECTOR)) DirectionArrow(direction, p)
            KeyValue(stringResource(R.string.accuracy), "± ${num(p.accuracy, 0)} m")
        }
    }
    Section {
        SelectionContainer { Text(coordinates(place.lat, place.lon)) }
        PositionButtons(coordinates(place.lat, place.lon))
    }
}

@Composable
private fun PlaceForm(start: Place?, close: () -> Unit, save: (Place) -> Unit) {
    val fallback = remember { LocalDateTime.now().format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)) }
    var name by rememberSaveable { mutableStateOf(start?.name.orEmpty()) }
    var text by rememberSaveable { mutableStateOf(start?.let { coordinates(it.lat, it.lon) }.orEmpty()) }
    val point = parseCoordinates(text)
    BackHandler(onBack = close)
    Section(R.string.place_title) {
        OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.name)) }, placeholder = { Text(fallback) }, singleLine = true)
        OutlinedTextField(text, { text = it.take(500) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.coordinates)) }, isError = text.isNotEmpty() && point == null)
        Hint(R.string.place_type_hint)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ if (point != null) { save(Place(name.trim().ifEmpty { fallback }, point.lat, point.lon)); close() } }, enabled = point != null) { Text(stringResource(R.string.save)) }
            TextButton(close) { Text(stringResource(R.string.cancel)) }
        }
    }
}
