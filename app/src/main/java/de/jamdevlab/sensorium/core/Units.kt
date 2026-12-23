package de.jamdevlab.sensorium.core

/** [factor] converts to the base unit of the quantity: base = value * factor + offset. */
class MeasureUnit(val symbol: String, val factor: Double, val offset: Double = 0.0, val inverse: Boolean = false)

enum class Quantity(val units: List<MeasureUnit>) {
    LENGTH(units("m" to 1.0, "km" to 1000.0, "cm" to 0.01, "mm" to 0.001, "µm" to 1e-6, "in" to 0.0254, "ft" to 0.3048, "yd" to 0.9144, "mi" to 1609.344, "nmi" to 1852.0)),
    AREA(units("m²" to 1.0, "km²" to 1e6, "ha" to 1e4, "a" to 100.0, "cm²" to 1e-4, "ft²" to 0.09290304, "ac" to 4046.8564224, "mi²" to 2589988.110336)),
    VOLUME(units("l" to 1.0, "ml" to 0.001, "m³" to 1000.0, "cm³" to 0.001, "gal (US)" to 3.785411784, "gal (UK)" to 4.54609, "pt (US)" to 0.473176473, "cup (US)" to 0.2365882365, "fl oz (US)" to 0.0295735295625, "ft³" to 28.316846592)),
    MASS(units("kg" to 1.0, "g" to 0.001, "mg" to 1e-6, "t" to 1000.0, "lb" to 0.45359237, "oz" to 0.028349523125, "st" to 6.35029318, "ct" to 0.0002)),
    TEMPERATURE(listOf(MeasureUnit("°C", 1.0, 273.15), MeasureUnit("°F", 5.0 / 9, 459.67 * 5 / 9), MeasureUnit("K", 1.0))),
    SPEED(units("km/h" to 1 / 3.6, "m/s" to 1.0, "mph" to 0.44704, "kn" to 1852 / 3600.0, "ft/s" to 0.3048)),
    PRESSURE(units("bar" to 1e5, "hPa" to 100.0, "Pa" to 1.0, "kPa" to 1000.0, "psi" to 6894.757293168, "atm" to 101325.0, "mmHg" to 133.322387415)),
    ENERGY(units("kWh" to 3.6e6, "J" to 1.0, "kJ" to 1000.0, "Wh" to 3600.0, "kcal" to 4184.0, "BTU" to 1055.05585262, "eV" to 1.602176634e-19)),
    POWER(units("W" to 1.0, "kW" to 1000.0, "PS" to 735.49875, "hp" to 745.69987158227, "BTU/h" to 0.29307107017)),
    FORCE(units("N" to 1.0, "kN" to 1000.0, "kgf" to 9.80665, "lbf" to 4.4482216152605)),
    TIME(units("s" to 1.0, "ms" to 0.001, "min" to 60.0, "h" to 3600.0, "d" to 86400.0, "wk" to 604800.0, "a (365 d)" to 31536000.0)),
    ANGLE(units("°" to 1.0, "rad" to 180 / Math.PI, "gon" to 0.9, "′" to 1 / 60.0, "″" to 1 / 3600.0)),
    DATA(units("MB" to 1e6, "GB" to 1e9, "TB" to 1e12, "kB" to 1e3, "B" to 1.0, "bit" to 0.125, "Mbit" to 125000.0, "KiB" to 1024.0, "MiB" to 1048576.0, "GiB" to 1073741824.0, "TiB" to 1099511627776.0)),
    FUEL(listOf(MeasureUnit("l/100 km", 1.0), MeasureUnit("km/l", 100.0, inverse = true), MeasureUnit("mpg (US)", 235.214583333, inverse = true), MeasureUnit("mpg (UK)", 282.480936332, inverse = true)));
}

private fun units(vararg u: Pair<String, Double>) = u.map { MeasureUnit(it.first, it.second) }

/** Null where no result exists: consumption of 0 has no range per litre, temperatures below absolute zero do not exist. */
fun convert(value: Double, from: MeasureUnit, to: MeasureUnit): Double? {
    val base = if (from.inverse) from.factor / value else value * from.factor + from.offset
    if (from.offset != 0.0 && base < -1e-9) return null
    val result = if (to.inverse) to.factor / base else (base - to.offset) / to.factor
    return result.takeIf { it.isFinite() }
}
