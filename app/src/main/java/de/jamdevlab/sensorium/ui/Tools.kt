package de.jamdevlab.sensorium.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.ui.tools.*

enum class Category(@param:StringRes val title: Int) {
    MEASURE(R.string.cat_measure), SENSE(R.string.cat_sense), SOUND(R.string.cat_sound), LIGHT(R.string.cat_light),
    TIME(R.string.cat_time), WORKSHOP(R.string.cat_workshop), EVERYDAY(R.string.cat_everyday), DEVICE(R.string.cat_device), PLAY(R.string.cat_play),
}

/**
 * One entry on the home screen. [key] is stored as favorite and must not change.
 * [fullWidth] tools fill the screen and do not scroll.
 */
class Tool(
    val key: String, val category: Category, @param:StringRes val title: Int, @param:StringRes val summary: Int, val icon: ImageVector,
    val fullWidth: Boolean = false, val screen: @Composable () -> Unit,
)

val TOOLS: List<Tool> = listOf(
    Tool("level", Category.MEASURE, R.string.tool_level, R.string.sum_level, Icons.Level) { LevelTool() },
    Tool("ruler", Category.MEASURE, R.string.tool_ruler, R.string.sum_ruler, Icons.Ruler, true) { RulerTool() },
    Tool("protractor", Category.MEASURE, R.string.tool_protractor, R.string.sum_protractor, Icons.Protractor, true) { ProtractorTool() },
    Tool("distance", Category.MEASURE, R.string.tool_distance, R.string.sum_distance, Icons.Distance, true) { DistanceTool() },
    Tool("sight", Category.MEASURE, R.string.tool_sight, R.string.sum_sight, Icons.Sight, true) { SightTool() },
    Tool("speedometer", Category.MEASURE, R.string.tool_speedometer, R.string.sum_speedometer, Icons.Speed) { SpeedometerTool() },
    Tool("speedgun", Category.MEASURE, R.string.tool_speedgun, R.string.sum_speedgun, Icons.SpeedGun, true) { SpeedGunTool() },
    Tool("area", Category.MEASURE, R.string.tool_area, R.string.sum_area, Icons.Area) { AreaTool() },

    Tool("compass", Category.SENSE, R.string.tool_compass, R.string.sum_compass, Icons.Compass) { CompassTool() },
    Tool("location", Category.SENSE, R.string.tool_location, R.string.sum_location, Icons.Place) { LocationTool() },
    Tool("barometer", Category.SENSE, R.string.tool_barometer, R.string.sum_barometer, Icons.Barometer) { BarometerTool() },
    Tool("lux", Category.SENSE, R.string.tool_lux, R.string.sum_lux, Icons.Sun) { LightMeterTool() },
    Tool("magnet", Category.SENSE, R.string.tool_magnet, R.string.sum_magnet, Icons.Magnet) { MagnetTool() },
    Tool("vibration", Category.SENSE, R.string.tool_vibration, R.string.sum_vibration, Icons.Vibration) { VibrationTool() },
    Tool("steps", Category.SENSE, R.string.tool_steps, R.string.sum_steps, Icons.Steps) { StepsTool() },
    Tool("pulse", Category.SENSE, R.string.tool_pulse, R.string.sum_pulse, Icons.Pulse) { PulseTool() },

    Tool("sound", Category.SOUND, R.string.tool_sound, R.string.sum_sound, Icons.Microphone) { SoundLevelTool() },
    Tool("spectrum", Category.SOUND, R.string.tool_spectrum, R.string.sum_spectrum, Icons.Spectrum) { SpectrumTool() },
    Tool("tuner", Category.SOUND, R.string.tool_tuner, R.string.sum_tuner, Icons.Tuner) { TunerTool() },
    Tool("tone", Category.SOUND, R.string.tool_tone, R.string.sum_tone, Icons.Tone) { ToneTool() },
    Tool("noise", Category.SOUND, R.string.tool_noise, R.string.sum_noise, Icons.Noise) { NoiseTool() },
    Tool("metronome", Category.SOUND, R.string.tool_metronome, R.string.sum_metronome, Icons.Metronome) { MetronomeTool() },

    Tool("flashlight", Category.LIGHT, R.string.tool_flashlight, R.string.sum_flashlight, Icons.Torch) { FlashlightTool() },
    Tool("screenlight", Category.LIGHT, R.string.tool_screenlight, R.string.sum_screenlight, Icons.Screen) { ScreenLightTool() },
    Tool("morse", Category.LIGHT, R.string.tool_morse, R.string.sum_morse, Icons.Morse) { MorseTool() },
    Tool("morseread", Category.LIGHT, R.string.tool_morseread, R.string.sum_morseread, Icons.MorseRead) { MorseReadTool() },
    Tool("magnifier", Category.LIGHT, R.string.tool_magnifier, R.string.sum_magnifier, Icons.Magnifier, true) { MagnifierTool() },
    Tool("mirror", Category.LIGHT, R.string.tool_mirror, R.string.sum_mirror, Icons.Mirror, true) { MirrorTool() },
    Tool("color", Category.LIGHT, R.string.tool_color, R.string.sum_color, Icons.ColorPicker, true) { ColorTool() },
    Tool("scanner", Category.LIGHT, R.string.tool_scanner, R.string.sum_scanner, Icons.Scan, true) { ScannerTool() },
    Tool("textscan", Category.LIGHT, R.string.tool_textscan, R.string.sum_textscan, Icons.TextScan, true) { TextScanTool() },
    Tool("qr", Category.LIGHT, R.string.tool_qr, R.string.sum_qr, Icons.Qr) { QrCreateTool() },

    Tool("stopwatch", Category.TIME, R.string.tool_stopwatch, R.string.sum_stopwatch, Icons.Stopwatch) { StopwatchTool() },
    Tool("timer", Category.TIME, R.string.tool_timer, R.string.sum_timer, Icons.Timer) { TimerTool() },
    Tool("interval", Category.TIME, R.string.tool_interval, R.string.sum_interval, Icons.Interval) { IntervalTool() },
    Tool("worldclock", Category.TIME, R.string.tool_worldclock, R.string.sum_worldclock, Icons.Globe) { WorldClockTool() },
    Tool("sun", Category.TIME, R.string.tool_sun, R.string.sum_sun, Icons.Moon) { SunTool() },
    Tool("sunfinder", Category.TIME, R.string.tool_sunfinder, R.string.sum_sunfinder, Icons.SunPath, true) { SunFinderTool() },

    Tool("resistor", Category.WORKSHOP, R.string.tool_resistor, R.string.sum_resistor, Icons.Resistor) { ResistorTool() },
    Tool("electronics", Category.WORKSHOP, R.string.tool_electronics, R.string.sum_electronics, Icons.Bolt) { ElectronicsTool() },
    Tool("cable", Category.WORKSHOP, R.string.tool_cable, R.string.sum_cable, Icons.Cable) { CableTool() },
    Tool("thread", Category.WORKSHOP, R.string.tool_thread, R.string.sum_thread, Icons.Screw) { ThreadTool() },
    Tool("drill", Category.WORKSHOP, R.string.tool_drill, R.string.sum_drill, Icons.Drill) { DrillTool() },
    Tool("material", Category.WORKSHOP, R.string.tool_material, R.string.sum_material, Icons.Bucket) { MaterialTool() },
    Tool("reference", Category.WORKSHOP, R.string.tool_reference, R.string.sum_reference, Icons.Book) { ReferenceTool() },

    Tool("calculator", Category.EVERYDAY, R.string.tool_calculator, R.string.sum_calculator, Icons.Calculator, true) { CalculatorTool() },
    Tool("converter", Category.EVERYDAY, R.string.tool_converter, R.string.sum_converter, Icons.Converter) { ConverterTool() },
    Tool("numbers", Category.EVERYDAY, R.string.tool_numbers, R.string.sum_numbers, Icons.Binary) { NumberSystemTool() },
    Tool("network", Category.EVERYDAY, R.string.tool_network, R.string.sum_network, Icons.Network) { NetworkTool() },
    Tool("percent", Category.EVERYDAY, R.string.tool_percent, R.string.sum_percent, Icons.Percent) { PercentTool() },
    Tool("dates", Category.EVERYDAY, R.string.tool_dates, R.string.sum_dates, Icons.Calendar) { DateTool() },
    Tool("fuel", Category.EVERYDAY, R.string.tool_fuel, R.string.sum_fuel, Icons.Fuel) { FuelTool() },
    Tool("random", Category.EVERYDAY, R.string.tool_random, R.string.sum_random, Icons.Dice) { RandomTool() },
    Tool("password", Category.EVERYDAY, R.string.tool_password, R.string.sum_password, Icons.Key) { PasswordTool() },
    Tool("counter", Category.EVERYDAY, R.string.tool_counter, R.string.sum_counter, Icons.Counter) { CounterTool() },
    Tool("notes", Category.EVERYDAY, R.string.tool_notes, R.string.sum_notes, Icons.Note) { NotesTool() },
    Tool("checklist", Category.EVERYDAY, R.string.tool_checklist, R.string.sum_checklist, Icons.Checklist) { ChecklistTool() },
    Tool("bmi", Category.EVERYDAY, R.string.tool_bmi, R.string.sum_bmi, Icons.Scale) { BmiTool() },

    Tool("battery", Category.DEVICE, R.string.tool_battery, R.string.sum_battery, Icons.Battery) { BatteryTool() },
    Tool("sensors", Category.DEVICE, R.string.tool_sensors, R.string.sum_sensors, Icons.Chip) { SensorsTool() },
    Tool("device", Category.DEVICE, R.string.tool_device, R.string.sum_device, Icons.Phone) { DeviceTool() },
    Tool("nfc", Category.DEVICE, R.string.tool_nfc, R.string.sum_nfc, Icons.Nfc) { NfcTool() },
    Tool("display", Category.DEVICE, R.string.tool_display, R.string.sum_display, Icons.Palette) { DisplayTestTool() },
    Tool("touch", Category.DEVICE, R.string.tool_touch, R.string.sum_touch, Icons.Touch) { TouchTestTool() },
    Tool("haptics", Category.DEVICE, R.string.tool_haptics, R.string.sum_haptics, Icons.Vibration) { HapticsTool() },

    Tool("reaction", Category.PLAY, R.string.tool_reaction, R.string.sum_reaction, Icons.Reaction) { ReactionTool() },
    Tool("hearing", Category.PLAY, R.string.tool_hearing, R.string.sum_hearing, Icons.Ear) { HearingTool() },
    Tool("theremin", Category.PLAY, R.string.tool_theremin, R.string.sum_theremin, Icons.Theremin) { ThereminTool() },
)
