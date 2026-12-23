package de.jamdevlab.sensorium.core

const val WSC_TYPE = "application/vnd.wfa.wsc"

/** Wi-Fi access data in the Wi-Fi Simple Configuration format that Android reads from NFC tags. */
fun wifiConfig(ssid: String, password: String): ByteArray {
    fun field(id: Int, data: ByteArray) = byteArrayOf((id shr 8).toByte(), id.toByte(), (data.size shr 8).toByte(), data.size.toByte()) + data
    val open = password.isEmpty()
    val credential = field(0x1026, byteArrayOf(1)) + // network index
        field(0x1045, ssid.toByteArray()) +
        field(0x1003, byteArrayOf(0, if (open) 0x01 else 0x20)) + // open or WPA2-Personal
        field(0x100F, byteArrayOf(0, if (open) 0x01 else 0x08)) + // none or AES
        field(0x1027, password.toByteArray()) +
        field(0x1020, ByteArray(6) { -1 }) // any access point
    return field(0x100E, credential)
}

/** Network name and password from such data, null when it is damaged. */
fun parseWifiConfig(data: ByteArray): Pair<String, String>? {
    fun fields(d: ByteArray): Map<Int, ByteArray>? {
        val out = mutableMapOf<Int, ByteArray>()
        var i = 0
        fun word(at: Int) = (d[at].toInt() and 0xFF shl 8) or (d[at + 1].toInt() and 0xFF)
        while (i < d.size) {
            if (i + 4 > d.size) return null
            val end = i + 4 + word(i + 2)
            if (end > d.size) return null
            out[word(i)] = d.copyOfRange(i + 4, end)
            i = end
        }
        return out
    }
    val credential = fields(data)?.get(0x100E)?.let { fields(it) } ?: return null
    return Pair(String(credential[0x1045] ?: return null), String(credential[0x1027] ?: ByteArray(0)))
}
