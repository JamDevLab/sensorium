package de.jamdevlab.sensorium.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentTest {
    /** 4.5:1 is the WCAG AA limit for normal text. */
    @Test
    fun textIsReadableInEveryAccent() {
        for (accent in Accent.entries) for ((c, warning, good) in listOf(Triple(accent.light, LightWarning, LightGood), Triple(accent.dark, DarkWarning, DarkGood))) {
            val pairs = listOf(c.primary, c.onSurface, c.onSurfaceVariant, c.error, warning, good).flatMap { listOf(it to c.surface, it to c.surfaceContainer) } +
                listOf(c.onPrimary to c.primary, c.onPrimaryContainer to c.primaryContainer, c.onSecondaryContainer to c.secondaryContainer, c.onTertiaryContainer to c.tertiaryContainer)
            for ((text, ground) in pairs) assertTrue("$accent $text on $ground: ${contrast(text, ground)}", contrast(text, ground) >= 4.5f)
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
