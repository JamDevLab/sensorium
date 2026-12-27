package de.jamdevlab.sensorium.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val CIRCLE = "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0"

/** Outline icons (24 dp grid, 1.8 stroke) from SVG path data. */
object Icons {
    private fun outline(path: String, mirror: Boolean = false): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = mirror).addPath(
            addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()

    private const val STAR = "M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9-5.2-2.8-5.2 2.8 1-5.9-4.3-4.1 5.9-.8z"
    val Star = outline(STAR)
    val StarFilled = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(STAR), fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round).build()
    val Back = outline("M15 5l-7 7 7 7", mirror = true)
    val Forward = outline("M9 5l7 7-7 7", mirror = true)
    val Close = outline("M6 6l12 12M18 6L6 18")
    val Search = outline("M4 11a7 7 0 1 0 14 0a7 7 0 1 0-14 0M16 16l5 5")
    val Settings = outline("M4 7h9M17 7h3M4 17h3M11 17h9M13 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0M7 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0")
    val Share = outline("M12 3v12M8 7l4-4 4 4M6 11H4.500v10h15V11H18")
    val Trash = outline("M4 6.500h16M9 6.500V4h6v2.500M6 6.500L7 21h10l1-14.500M10 10.500v6.500M14 10.500v6.500")

    val Level = outline("M2.5 8.5h19v7h-19zM9.5 8.5v7M14.5 8.5v7M12 12h.01")
    val Ruler = outline("M7 2.5h10v19H7zM7 6.5h4M7 10.2h3M7 13.8h4M7 17.5h3")
    val Protractor = outline("M3 17a9 9 0 0 1 18 0zM12 17L16.5 9.5M9.5 17a2.5 2.5 0 0 1 3.8-2.1")
    val Distance = outline("M3 20h18M5 20V8M5 8l14 12M3.5 8h3M19 15v5")
    val Sight = outline("M5 4H3v4M19 4h2v4M5 20H3v-4M19 20h2v-4M3 12h5M16 12h5M9.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0")
    val SpeedGun = outline("M3 8h12l5 3v3H9l-1 6H4zM12 14v2.5h-3")
    val Compass = outline("${CIRCLE}M15.5 8.5l-2 5-5 2 2-5z")
    val Barometer = outline("${CIRCLE}M12 12l3.5-4M7 15h.01M7 9.5h.01M17 15h.01M12 6.5h.01")
    val Sun = outline("M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M18.4 5.6L17 7M7 17l-1.4 1.4")
    val Magnet = outline("M5 4h4v8a3 3 0 0 0 6 0V4h4v8a7 7 0 0 1-14 0zM5 8h4M15 8h4")
    val Vibration = outline("M8 4h8v16H8zM4.5 8v8M19.5 8v8M2 10v4M22 10v4")
    val Steps = outline("M8 3c2 0 3 2.5 3 5s-1 4-2.500 4S5 10.500 5 7.500 6.500 3 8 3zM6 14.500l4-.5c.5 2-.2 3.500-1.500 3.500S6 16.500 6 14.500M16 7c1.500 0 3 1.500 3 4.500S17.500 16 15.500 16 13 14.500 13 12s1-5 3-5zM14 18l4 .5c0 2-1 3-2.300 3S13.700 20 14 18")
    val Place = outline("M12 21c-4-4.500-6.500-8-6.500-11a6.500 6.500 0 0 1 13 0c0 3-2.500 6.500-6.500 11zM9.700 10a2.300 2.300 0 1 0 4.600 0a2.300 2.300 0 1 0-4.600 0")
    val Speed = outline("M5 18a9 9 0 1 1 14 0M12 13l4-5M12 13h.01M6.500 13H7M17 13h.5M12 6.500V7")
    val Microphone = outline("M9 6a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21M9 21h6")
    val Spectrum = outline("M4 20v-5M8 20V9M12 20V4M16 20v-9M20 20v-4")
    val Tuner = outline("M8 3v7a4 4 0 0 0 8 0V3M12 14v7")
    val Tone = outline("M2.500 12c2-8 4.500-8 6.300 0s4.300 8 6.400 0 4.300-8 6.300 0")
    val Noise = outline("M3 12h2l1-4 1.500 9L9 6l1.500 11L12 8l1.500 8L15 5l1.500 12L18 9l1 3h2")
    val Metronome = outline("M9 3h6l4 18H5zM12 15l6-10M6.300 15h11.400")
    val Torch = outline("M7 3h10v4l-2.500 3.500V21h-5V10.500L7 7zM7 7h10M12 13v2.500")
    val Morse = outline("M4 8h.01M8 8h8M20 8h.01M4 16h6M14 16h.01M18 16h2")
    val Screen = outline("M7 2.500h10v19H7zM12 8v1.500M12 14.500V16M8.800 12h1M14.200 12h1M12 12h.01")
    val Magnifier = outline("M4 10.500a6.500 6.500 0 1 0 13 0a6.500 6.500 0 1 0-13 0M15.500 15.500L21 21M8 10.500h5M10.500 8v5")
    val Mirror = outline("M6 10a6 7.500 0 1 0 12 0a6 7.500 0 1 0-12 0M12 17.500V21M8.500 21h7M9.500 10l3.500-4")
    val Scan = outline("M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4M8 8v8M11 8v8M13.500 8v8M16 8v8")
    val Qr = outline("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM20 14v2M18 18h2v2M14 20h1M7 7h.01M17 7h.01M7 17h.01")
    val ColorPicker = outline("M14 6l4 4M12.500 7.500L5 15v4h4l7.500-7.500M15 5l1.500-1.500a2 2 0 0 1 4 4L19 9")
    val Pulse = outline("M12 20C6 15.500 3 12.500 3 8.800A4.600 4.600 0 0 1 12 7a4.600 4.600 0 0 1 9 1.800C21 12.500 18 15.500 12 20zM6.500 12H9l1.500-2.500 2.500 4.500 1.300-2h3")
    val Stopwatch = outline("M4.500 13.500a7.500 7.500 0 1 0 15 0a7.500 7.500 0 1 0-15 0M12 13.500V9.500M10 3h4M12 3v3M18 6.500l1.500 1.500")
    val Timer = outline("M6 3h12M6 21h12M7.500 3v3.500L12 12l4.500-5.500V3M7.500 21v-3.500L12 12l4.500 5.500V21")
    val Globe = outline("${CIRCLE}M3 12h18M12 3c3.500 3.500 3.500 14.500 0 18M12 3c-3.500 3.500-3.500 14.500 0 18")
    val Moon = outline("M20 14.500A8.500 8.500 0 0 1 9.500 4 8.500 8.500 0 1 0 20 14.500z")
    val Calculator = outline("M5 3h14v18H5zM8.500 7h7M8.500 11.500h.01M12 11.500h.01M15.500 11.500h.01M8.500 16.500h.01M12 16.500h.01M15.500 14.500v2.500")
    val Converter = outline("M4 8h15M15 4l4 4-4 4M20 16H5M9 12l-4 4 4 4")
    val Dice = outline("M4 4h16v16H4zM8.500 8.500h.01M15.500 8.500h.01M12 12h.01M8.500 15.500h.01M15.500 15.500h.01")
    val Key = outline("M3.500 15.500a4 4 0 1 0 8 0a4 4 0 1 0-8 0M10.500 12.500L19 4M16 7l3 3M13.500 9.500l2 2")
    val Counter = outline("M3 6h18v12H3zM9 6v12M15 6v12M6 10.500v3M12 10.500v3M18 10.500v3")
    val Scale = outline("M4 5h16v15H4zM8 9a5.500 5.500 0 0 1 8 0l-2 2.500h-4zM12 11.500l1-2")
    val Note = outline("M5 3h10l4 4v14H5zM15 3v4h4M8.500 11.500h7M8.500 15.500h7")
    val Battery = outline("M3 7h15v10H3zM21 10.500v3M11.500 9l-2.500 3.500h3L9.500 15")
    val Chip = outline("M7 7h10v10H7zM10 7V3.500M14 7V3.500M10 20.500V17M14 20.500V17M7 10H3.500M7 14H3.500M20.500 10H17M20.500 14H17")
    val Phone = outline("M7 2.500h10v19H7zM10.500 5h3M12 18.500h.01")
    val Palette = outline("M4 4h16v13H4zM9.300 4v13M14.700 4v13M9 21h6")
    val Touch = outline("M9 12V5.500a1.500 1.500 0 0 1 3 0V11l5 1.200c1 .3 1.500 1 1.500 2L17.500 21H11l-4.500-5c-.8-1.200.8-2.500 1.800-1.700L9 15M6 8a5 5 0 1 1 9-2.500")
    val Nfc = outline("M6 8.500a6 6 0 0 1 0 7M10 6a10 10 0 0 1 0 12M14 3.500a14 14 0 0 1 0 17M18 2a18 18 0 0 1 0 20")
    val Resistor = outline("M1.500 12H5M19 12h3.500M5 8.500h14v7H5zM8.500 8.500v7M12 8.500v7M15.500 8.500v7")
    val Bolt = outline("M13 2.500L5 13.500h6l-1 8 8-11h-6z")
    val Screw = outline("M7 3h10v4H7zM9.500 7v11l2.500 3.500 2.500-3.500V7M9.500 11l5-1.500M9.500 14.500l5-1.500M9.500 18l5-1.500")
    val Cable = outline("M6 3v4M10 3v4M4 7h8v3a4 4 0 0 1-8 0zM8 14v2.500a4 4 0 0 0 8 0V10a3.500 3.500 0 0 1 5-3")
    val Area = outline("M5 6l13-2 2 11-9 5-7-5zM5 6h.01M18 4h.01M20 15h.01M11 20h.01M4 15h.01")
    val Percent = outline("M18.500 5.500l-13 13M4.500 7a2.500 2.500 0 1 0 5 0a2.500 2.500 0 1 0-5 0M14.500 17a2.500 2.500 0 1 0 5 0a2.500 2.500 0 1 0-5 0")
    val Calendar = outline("M4 5.500h16V20H4zM4 10h16M8 3v4M16 3v4M8 14h.01M12 14h.01M16 14h.01M8 17h.01M12 17h.01")
    val Fuel = outline("M4 21V4h9v17M3 21h11M4 10h9M13 13h2.500v4.500a1.800 1.800 0 0 0 3.600 0V8L16 5")
    val Interval = outline("M20 12a8 8 0 1 1-2.500-5.800M18 2.500v4h-4M12 8v4.500l3 2")
    val SunPath = outline("M2.500 19h19M4 15c2.500-12 13.500-12 16 0M9 9.500a3 3 0 1 0 6 0a3 3 0 1 0-6 0")
    val MorseRead = outline("M4 7V4h3M17 4h3v3M20 17v3h-3M7 20H4v-3M7 10h.01M10.500 10H17M7 14h6M17 14h.01")
    val TextScan = outline("M4 7V4h3M17 4h3v3M20 17v3h-3M7 20H4v-3M8 8.500h8M12 8.500V16")
    val Drill = outline("M3 5h11v6H3zM14 6.500h3v3h-3M17 8h5M5 11l-1 8h5l1-8M10 14h2")
    val Bucket = outline("M5 9h14l-1.500 12h-11zM5 9a7 6 0 0 1 14 0M8 13.500h8")
    val Book = outline("M12 6.500C10 5 7 4.500 3.500 4.500V18c3.500 0 6.500.5 8.500 2 2-1.500 5-2 8.500-2V4.500C17 4.500 14 5 12 6.500zM12 6.500V20")
    val Binary = outline("M5 5.500L7.500 4v7M5.500 11h4M14 7.500a2.500 3.500 0 1 0 5 0a2.500 3.500 0 1 0-5 0M5 17a2.500 3.500 0 1 0 5 0a2.500 3.500 0 1 0-5 0M14.500 15l2.500-1.500v7M15 20.500h4")
    val Network = outline("M9 3h6v5H9zM3 16h6v5H3zM15 16h6v5h-6zM12 8v4M6 16v-4h12v4")
    val Checklist = outline("M4 6l1.500 1.500L8 4.500M4 12l1.500 1.500L8 10.500M4 18l1.500 1.500L8 16.500M11.500 6H20M11.500 12H20M11.500 18H20")
    val Reaction = outline("M12 11V6.500a1.500 1.500 0 0 1 3 0V13l3.500 1c1 .3 1.300 1 1.200 2l-.7 5h-6L9.500 17c-.8-1.200.8-2.500 1.800-1.500l.7.7V11M4 4l2 2M3 9.500h2.500M9 2.500V5")
    val Ear = outline("M7 9.500a5.500 5.500 0 0 1 11 0c0 4-3.500 4.500-3.500 8a3.500 3.500 0 0 1-6.500 1.500M10 9.500a2.500 2.500 0 0 1 5 0c0 2-2.500 2-2.500 4.500")
    val Theremin = outline("M4 15h16v5H4zM17 15V3M7 15v-3a2 2 0 0 0-4 0M9 6c1-2 2-2 3 0s2 2 3 0M8 17.500h.01M11 17.500h.01")
}
