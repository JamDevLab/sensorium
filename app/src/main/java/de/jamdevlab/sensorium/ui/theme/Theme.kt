package de.jamdevlab.sensorium.ui.theme

import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Material 3 has no warning role. */
val LocalWarning = staticCompositionLocalOf { LightWarning }

/** For "on target", because the accent can be red and would look like an error. */
val LocalGood = staticCompositionLocalOf { LightGood }

object Spacing {
    val Edge = 12.dp
    val Gap = 8.dp
    val Card = 12.dp
}

/** Smaller headings and readings than the Material default, so that more fits on one screen. Small print is larger, for reading outdoors. */
private val CompactType = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontSize = 44.sp, lineHeight = 50.sp), headlineSmall = headlineSmall.copy(fontSize = 20.sp, lineHeight = 26.sp),
        titleLarge = titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp), titleMedium = titleMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), labelMedium = labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp), labelSmall = labelSmall.copy(fontSize = 12.sp, letterSpacing = 0.sp),
    )
}

@Composable
fun SensoriumTheme(mode: ThemeMode = ThemeMode.SYSTEM, accent: Accent = Accent.BLUE, dynamicColor: Boolean = false, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> accent.dark
        else -> accent.light
    }
    CompositionLocalProvider(LocalWarning provides if (dark) DarkWarning else LightWarning, LocalGood provides if (dark) DarkGood else LightGood) {
        MaterialTheme(colorScheme = colors, typography = CompactType, content = content)
    }
}
