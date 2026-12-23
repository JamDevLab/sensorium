package de.jamdevlab.sensorium.core

/**
 * Reads a position from typed or pasted text: "52.5163, 13.3777", "52,5163 13,3777", "geo:52.5,13.3?z=5"
 * or a map link that contains the coordinates.
 */
fun parseCoordinates(text: String): GeoPoint? {
    val number = """[-+−]?\d{1,3}"""
    val point = Regex("""(?<![\d.])($number(?:\.\d+)?)\s*[,;\s]\s*($number(?:\.\d+)?)(?![\d.])""")
    // Decimal commas need another separator between the two numbers.
    val comma = Regex("""(?<![\d,])($number,\d+)\s*(?:[;\s]|,\s)\s*($number,\d+)(?![\d,])""")
    // Map apps share "geo:0,0?q=lat,lon", the zeros are only a placeholder.
    val place = text.replace("geo:0,0?", "")
    val m = comma.find(place) ?: point.find(place) ?: return null
    val (lat, lon) = m.destructured.toList().map { it.replace(',', '.').replace('−', '-').toDouble() }
    return if (lat in -90.0..90.0 && lon in -180.0..180.0) GeoPoint(lat, lon) else null
}

/** Contact card in the vCard format that phones read from NFC tags. */
fun vCard(name: String, phone: String, email: String): String {
    fun clean(s: String) = s.trim().replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;").replace(Regex("""\R"""), "\\\\n")
    return listOfNotNull(
        "BEGIN:VCARD", "VERSION:3.0", "N:${clean(name)};;;;", "FN:${clean(name)}",
        phone.takeIf { it.isNotBlank() }?.let { "TEL:${clean(it)}" }, email.takeIf { it.isNotBlank() }?.let { "EMAIL:${clean(it)}" }, "END:VCARD",
    ).joinToString("\r\n", postfix = "\r\n")
}
