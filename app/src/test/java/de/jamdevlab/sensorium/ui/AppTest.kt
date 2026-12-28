package de.jamdevlab.sensorium.ui

import android.app.Application
import android.content.Intent
import android.location.Location
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import de.jamdevlab.sensorium.core.Sample
import de.jamdevlab.sensorium.core.csvHeader
import de.jamdevlab.sensorium.core.csvLine
import de.jamdevlab.sensorium.core.parseCsvLine
import de.jamdevlab.sensorium.ui.tools.ChecklistTool
import de.jamdevlab.sensorium.ui.tools.Places
import de.jamdevlab.sensorium.ui.tools.codeBitmap
import de.jamdevlab.sensorium.ui.tools.readChecklists
import org.junit.Assert.assertEquals
import java.io.File
import java.time.ZoneOffset
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "en-w360dp-h780dp-mdpi")
class AppTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun accentIsBlueUntilChosenAndIsKept() {
        rule.setContent { App() }
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Blue").assertIsSelected()
        rule.onNodeWithText("Gray").performClick()
        rule.onNodeWithText("Gray").assertIsSelected()
        assertEquals("GRAY", ApplicationProvider.getApplicationContext<Application>().prefs().getString("accent", null))
    }

    @Test
    fun searchOpenCountAndGoBack() {
        rule.setContent { App() }
        rule.onNodeWithContentDescription("Search tools").performTextInput("counter")
        rule.onAllNodesWithText("Compass").assertCountEquals(0)
        rule.onNodeWithText("Counter").performClick()
        rule.onNodeWithText("0").assertIsDisplayed()
        repeat(2) { rule.onNodeWithText("+").performClick() }
        rule.onNodeWithText("2").assertIsDisplayed()
        rule.onAllNodesWithText("1").assertCountEquals(0)
        rule.onNodeWithContentDescription("Back").performClick()
        // The search is still there, so "back" leads to where the user came from.
        rule.onNodeWithText("Step counter").assertIsDisplayed()
        rule.onNodeWithContentDescription("Clear").performClick()
        rule.onNodeWithText("Favorites").assertIsDisplayed()
    }

    @Test
    fun shortcutOpensItsToolAndIgnoresUnknownOnes() {
        val open = Intent("de.jamdevlab.sensorium.OPEN_TOOL", "sensorium://tool/counter".toUri())
        assertEquals("counter", requestedTool(open))
        assertNull(requestedTool(Intent(open).setData("sensorium://tool/nothing".toUri())))
        assertNull(requestedTool(Intent(Intent.ACTION_MAIN)))
        var request by mutableStateOf(requestedTool(open))
        rule.setContent { App(request) { request = null } }
        rule.onNodeWithText("+").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Favorites").assertIsDisplayed()
    }

    @Test
    fun createdCodesCanBeRead() {
        val samples = mapOf(
            BarcodeFormat.QR_CODE to "Grüße", BarcodeFormat.CODE_128 to "Box 12", BarcodeFormat.EAN_13 to "4006381333931", BarcodeFormat.EAN_8 to "96385074",
            BarcodeFormat.CODE_39 to "ABC-1", BarcodeFormat.ITF to "12345670", BarcodeFormat.DATA_MATRIX to "Schraube", BarcodeFormat.PDF_417 to "Ticket 7", BarcodeFormat.AZTEC to "Gleis 4",
        )
        for ((format, text) in samples) {
            val b = codeBitmap(text, format)!!
            val pixels = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
            val picture = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(b.width, b.height, pixels)))
            assertEquals("$format", text, MultiFormatReader().decode(picture, mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(format), DecodeHintType.TRY_HARDER to true)).text)
        }
        assertNull(codeBitmap("4006381333932", BarcodeFormat.EAN_13))
        assertNull(codeBitmap("123", BarcodeFormat.ITF))
        assertNull(codeBitmap("abc", BarcodeFormat.EAN_8))
    }

    @Test
    fun recordingContinuesAnExistingFile() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val file = File(app.filesDir, "recordings/test.csv")
        file.parentFile!!.mkdirs()
        file.writeText(csvHeader("hPa") + "\n" + csvLine(Sample(0, 1000.0, 999.0, 1001.0), ZoneOffset.UTC) + "\n")
        rule.setContent { Column { RecordSection("test", "hPa", 1010.0, 1) } }
        rule.waitUntil(5000) { rule.onAllNodesWithText("Resume").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Resume").performClick()
        // Sampling follows the wall clock, the delays in between the test clock.
        val end = System.currentTimeMillis() + 8000
        while (file.readLines().size < 3 && System.currentTimeMillis() < end) { rule.mainClock.advanceTimeBy(100); Thread.sleep(50) }
        rule.onNodeWithText("Stop").performClick()
        val lines = file.readLines()
        assertTrue("$lines", lines.size >= 3)
        assertEquals(csvHeader("hPa"), lines[0])
        assertEquals(1000.0, parseCsvLine(lines[1])!!.average, 1e-9)
        assertEquals(1010.0, parseCsvLine(lines[2])!!.average, 1e-9)
    }

    @Test
    @Config(qualifiers = "+de")
    fun searchIgnoresSoftHyphens() {
        rule.setContent { App() }
        rule.onNodeWithContentDescription("Werkzeuge suchen").performTextInput("metalldetektor")
        rule.onNodeWithText("Metall\u00ADdetektor").assertIsDisplayed()
    }

    @Test
    fun oldPlaceMovesToTheListAndNewOnesOpen() {
        val prefs = ApplicationProvider.getApplicationContext<Application>().prefs()
        prefs.edit().putString("saved_place", "52.5 13.4").commit()
        val here = Location("test").apply { latitude = 52.5163; longitude = 13.3777; accuracy = 4f }
        rule.setContent { Column { Places(here) {} } }
        rule.onNodeWithText("52.500000, 13.400000").assertIsDisplayed()
        assertEquals("", prefs.getString("saved_place", null))
        rule.onNodeWithText("Enter").performClick()
        rule.onNodeWithText("Name").performTextInput("Car")
        rule.onNodeWithText("Save").assertIsNotEnabled()
        rule.onNodeWithText("Coordinates").performTextInput("52.5163, 13.3787")
        rule.onNodeWithText("Save").performClick()
        rule.onNodeWithText("Car").performClick()
        rule.onNodeWithText("68").assertIsDisplayed()
        rule.onNodeWithText("Delete").performClick()
        rule.onAllNodesWithText("Delete")[1].performClick()
        rule.onAllNodesWithText("Car").assertCountEquals(0)
        rule.onNodeWithText("52.500000, 13.400000").assertIsDisplayed()
    }

    @Test
    fun checklistKeepsItsEntries() {
        val prefs = ApplicationProvider.getApplicationContext<Application>().prefs()
        rule.setContent { Column { ChecklistTool() } }
        rule.onNodeWithText("New list").performClick()
        rule.onNodeWithText("Name of the list").performTextInput("Trip")
        for (item in listOf("Tent", "Rope")) { rule.onNodeWithText("New entry").performTextInput(item); rule.onNodeWithText("Add").performClick() }
        rule.onNodeWithText("Tent").performClick()
        assertEquals(listOf(true, false), readChecklists(prefs.getString("checklists", "")!!).single().items.map { it.done })
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithText("1 / 2").assertIsDisplayed()
        rule.onNodeWithText("Trip").performClick()
        rule.onNodeWithText("Clear ticks").performClick()
        assertTrue(readChecklists(prefs.getString("checklists", "")!!).single().items.none { it.done })
    }

    @Test
    fun backupBringsEverythingBack() {
        val prefs = ApplicationProvider.getApplicationContext<Application>().prefs()
        val notes = """["a \"quoted\" note\nÄ"]"""
        prefs.edit().putString("notes", notes).putInt("reaction_best", 210).putFloat("ruler_scale", 1.037f).putBoolean("speed_mph", true).putLong("steps_zero", 99).commit()
        val text = backupText(prefs)
        prefs.edit().clear().putString("notes", "[]").putLong("steps_zero", 5).commit()
        restore(prefs, readBackup(text, prefs.all)!!)
        assertEquals(mapOf("notes" to notes, "reaction_best" to 210, "ruler_scale" to 1.037f, "speed_mph" to true, "steps_zero" to 5L), prefs.all)
        // The ruler scale of one phone is wrong on another.
        val other = readBackup(text.replace("\"phone\": \"${Build.MODEL}\"", "\"phone\": \"Other\""), prefs.all)!!
        assertEquals(setOf("notes", "reaction_best", "speed_mph"), other.keys)
        val broken = listOf("", "[]", "{}", text.dropLast(20), text.replace("sensorium", "else"), text.replace("\"Int\"", "\"String\""), backupText(prefs.also { it.edit().putString("places", "[{}]").commit() }))
        for (b in broken) assertNull(b, readBackup(b, mapOf("reaction_best" to 1)))
    }
}
