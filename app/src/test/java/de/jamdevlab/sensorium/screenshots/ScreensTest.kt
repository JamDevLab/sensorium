package de.jamdevlab.sensorium.screenshots

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.location.Location
import android.location.LocationManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Looper
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.Sample
import de.jamdevlab.sensorium.core.csvHeader
import de.jamdevlab.sensorium.core.csvLine
import de.jamdevlab.sensorium.device.locations
import de.jamdevlab.sensorium.device.sensors
import de.jamdevlab.sensorium.ui.App
import de.jamdevlab.sensorium.ui.SettingsScreen
import de.jamdevlab.sensorium.ui.TOOLS
import de.jamdevlab.sensorium.ui.ToolHost
import de.jamdevlab.sensorium.ui.prefs
import de.jamdevlab.sensorium.ui.theme.Accent
import de.jamdevlab.sensorium.ui.theme.SensoriumTheme
import de.jamdevlab.sensorium.ui.theme.ThemeMode
import java.io.File
import java.time.ZoneOffset
import kotlin.math.sin
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor
import org.robolectric.util.ReflectionHelpers

/** Shown in the README, so they are captured in phone size. */
private val DOC_KEYS = setOf("level", "compass", "sun")

/** Every screen as PNG, with made-up sensor values. Run with -Pscreenshots. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-w360dp-h780dp-xhdpi")
class ScreensTest : Screens("de")

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w360dp-h780dp-xhdpi")
class ScreensEnglishTest : Screens("en")

abstract class Screens(private val language: String) {
    private val out = "build/screenshots/$language"

    @get:Rule
    val rule = createComposeRule()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val values = mutableMapOf(
        Sensor.TYPE_GRAVITY to floatArrayOf(0.35f, 0.2f, 9.79f), Sensor.TYPE_ROTATION_VECTOR to floatArrayOf(0f, 0f, 0.38f, 0.92f, 0f),
        Sensor.TYPE_PRESSURE to floatArrayOf(1007.4f), Sensor.TYPE_LIGHT to floatArrayOf(412f), Sensor.TYPE_MAGNETIC_FIELD to floatArrayOf(18f, -5f, -42f),
        Sensor.TYPE_LINEAR_ACCELERATION to floatArrayOf(0.1f, 0.2f, 0.4f), Sensor.TYPE_GYROSCOPE to floatArrayOf(0f, 0.3f, 0f), Sensor.TYPE_STEP_COUNTER to floatArrayOf(5230f),
    )

    @Before
    fun phone() {
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO, Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.ACCESS_FINE_LOCATION)
        listOf(PackageManager.FEATURE_MICROPHONE, PackageManager.FEATURE_LOCATION_GPS, PackageManager.FEATURE_NFC).forEach { shadowOf(app.packageManager).setSystemFeature(it, true) }
        shadowOf(NfcAdapter.getDefaultAdapter(app)).setEnabled(true)
        app.prefs().edit().putLong("steps_zero", 1000).putLong("steps_since", System.currentTimeMillis() - 9_000_000).putString("bmi_height", "180").putString("bmi_weight", "75")
            .putString("sun_lat", if (language == "de") "52,52" else "52.52").putString("sun_lon", if (language == "de") "13,4" else "13.4").putString("notes", """["Schrauben M4 x 20\nHolzleim","Zählerstand 4711"]""")
            .putString("places", """[{"name":"Auto","lat":52.5191,"lon":13.4042},{"name":"Fundstelle","lat":52.4731,"lon":13.4039}]""")
            .putString("checklists", """[{"name":"Camping","items":[{"text":"Zelt","done":true},{"text":"Schlafsack","done":false},{"text":"Kocher","done":false}]}]""")
            .putString("area_points", "52.52 13.4;52.5204 13.4;52.52045 13.4007;52.52 13.4008").commit()
        File(app.filesDir, "recordings").mkdirs()
        File(app.filesDir, "recordings/barometer.csv").writeText((0 until 120).joinToString("\n", csvHeader("hPa") + "\n") { i ->
            val v = 1007.4 + sin(i / 15.0)
            csvLine(Sample(1_767_000_000_000 + i * 1000L, v, v - 0.1, v + 0.1), ZoneOffset.UTC)
        })
        @Suppress("DEPRECATION")
        app.sendStickyBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED).putExtra(BatteryManager.EXTRA_LEVEL, 71).putExtra(BatteryManager.EXTRA_SCALE, 100).putExtra(BatteryManager.EXTRA_TEMPERATURE, 291).putExtra(BatteryManager.EXTRA_VOLTAGE, 4021).putExtra(BatteryManager.EXTRA_HEALTH, 2))
    }

    private fun feed() = values.forEach { (type, v) ->
        repeat(3) {
            val event = SensorEventBuilder.newBuilder().setSensor(app.sensors.getDefaultSensor(type)!!).setValues(v).setTimestamp(System.nanoTime()).build()
            shadowOf(app.sensors).sendSensorEventToListeners(event, app.sensors.getDefaultSensor(type)!!)
        }
    }

    /** One test for all tools: Robolectric keeps sensors between tests, a second one would get no values. */
    @Test
    @Config(qualifiers = "+h1100dp")
    fun tools() {
        values.keys.forEach { type ->
            val sensor = ShadowSensor.newInstance(type)
            for ((field, text) in mapOf("mName" to "Test sensor $type", "mVendor" to "Test", "mStringType" to "android.sensor.test")) ReflectionHelpers.setField(sensor, field, text)
            shadowOf(app.sensors).addSensor(sensor)
        }
        var current by mutableStateOf(TOOLS.first())
        rule.setContent {
            SensoriumTheme(if (current.fullWidth) ThemeMode.DARK else ThemeMode.LIGHT) {
                Surface(Modifier.width(360.dp).height(if (current.fullWidth || current.key in DOC_KEYS) 780.dp else 1100.dp).testTag("page"), color = MaterialTheme.colorScheme.background) {
                    CompositionLocalProvider(LocalInspectionMode provides true) { key(current.key) { ToolHost(current, false, {}) {} } }
                }
            }
        }
        for (tool in TOOLS) {
            current = tool
            // Held upright facing south, so that the path of the sun is in view.
            values[Sensor.TYPE_ROTATION_VECTOR] = if (tool.key == "sunfinder") floatArrayOf(0f, 0.7071f, 0.7071f, 0f, 0f) else floatArrayOf(0f, 0f, 0.38f, 0.92f, 0f)
            rule.waitForIdle(); feed(); rule.waitForIdle()
            if (tool.key == "location") {
                shadowOf(app.locations).simulateLocation(Location(LocationManager.GPS_PROVIDER).apply { latitude = 52.5163; longitude = 13.3777; accuracy = 4f; altitude = 71.0; time = System.currentTimeMillis(); elapsedRealtimeNanos = 1 })
                shadowOf(Looper.getMainLooper()).idle(); rule.waitForIdle()
            }
            rule.onNodeWithTag("page").captureRoboImage("$out/${tool.key}.png")
            if (tool.key == "nfc") {
                rule.onNodeWithText(app.getString(R.string.nfc_write)).performClick()
                rule.onNodeWithText(app.getString(R.string.nfc_contact)).performClick()
                rule.onNodeWithTag("page").captureRoboImage("$out/nfc-write.png")
            }
            if (tool.key == "checklist") {
                rule.onNodeWithText("Camping").performClick()
                rule.onNodeWithTag("page").captureRoboImage("$out/checklist-open.png")
            }
            if (tool.key == "material") for (job in listOf(R.string.mat_tiles, R.string.mat_floor, R.string.mat_concrete)) {
                rule.onNodeWithText(app.getString(job)).performClick()
                rule.onNodeWithTag("page").captureRoboImage("$out/material-${app.resources.getResourceEntryName(job)}.png")
            }
            if (tool.key == "network") {
                rule.onNodeWithText("192.168.1.10/24").performTextReplacement("2001:db8:0:1::5/48")
                rule.onNodeWithTag("page").captureRoboImage("$out/network-v6.png")
            }
            if (tool.key == "reference") {
                rule.onNodeWithText(app.getString(R.string.ref_search)).performTextInput("A4")
                rule.onNodeWithTag("page").captureRoboImage("$out/reference-search.png")
            }
            if (tool.key == "location") {
                rule.onNodeWithText("Auto").performScrollTo().performClick()
                rule.waitForIdle(); feed(); rule.waitForIdle()
                rule.onNodeWithTag("page").captureRoboImage("$out/location-place.png")
            }
        }
    }

    @Test
    @Config(qualifiers = "+h1900dp")
    fun homeLong() {
        rule.setContent { App() }
        rule.onRoot().captureRoboImage("$out/home-long.png")
    }

    @Test
    fun home() {
        rule.setContent { App() }
        rule.onRoot().captureRoboImage("$out/home.png")
    }

    @Test
    @Config(qualifiers = "+h1300dp")
    fun settings() {
        rule.setContent { SensoriumTheme(ThemeMode.DARK) { SettingsScreen(ThemeMode.DARK, {}, Accent.BLUE, {}, false, {}) {} } }
        rule.onRoot().captureRoboImage("$out/settings.png")
    }
}
