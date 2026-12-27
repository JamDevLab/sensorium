package de.jamdevlab.sensorium.core

import java.math.BigInteger

enum class NetKind { PUBLIC, PRIVATE, LOOPBACK, LINK_LOCAL, CGNAT, MULTICAST, DOCUMENTATION, MAPPED, RESERVED }

private val ONE = BigInteger.ONE

/** An address with its network. [bits] is 32 for IPv4 and 128 for IPv6. */
class Net(val address: BigInteger, val bits: Int, val prefix: Int) {
    val v4 get() = bits == 32
    val size: BigInteger = ONE shl (bits - prefix)
    val mask: BigInteger = (ONE shl bits) - size
    val first: BigInteger = address and mask
    val last: BigInteger = first + size - ONE

    /** IPv4 loses the network and broadcast address, except in /31 (RFC 3021) and /32. IPv6 has no broadcast. */
    private val reserved = v4 && prefix < 31
    val hostMin: BigInteger get() = if (reserved) first + ONE else first
    val hostMax: BigInteger get() = if (reserved) last - ONE else last
    val hosts: BigInteger get() = if (reserved) size - ONE - ONE else size
    val wildcard: BigInteger get() = size - ONE

    fun text(v: BigInteger) = formatIp(v, bits)
    operator fun contains(o: Net) = o.bits == bits && o.address in first..last

    fun subnet(newPrefix: Int, index: Int) = Net(first + (BigInteger.valueOf(index.toLong()) shl (bits - newPrefix)), bits, newPrefix)

    val kind: NetKind get() = (if (v4) KINDS4 else KINDS6).firstOrNull { this in it.first }?.second ?: if (v4) NetKind.PUBLIC else NetKind.RESERVED

    val reverseName: String get() =
        if (v4) formatIp(address, 32).split('.').reversed().joinToString(".") + ".in-addr.arpa"
        else expandIp(address).replace(":", "").reversed().toList().joinToString(".") + ".ip6.arpa"
}

private fun kinds(vararg k: Pair<String, NetKind>) = k.map { (text, kind) -> parseNet(text)!! to kind }

private val KINDS4 by lazy {
    kinds(
        "10.0.0.0/8" to NetKind.PRIVATE, "172.16.0.0/12" to NetKind.PRIVATE, "192.168.0.0/16" to NetKind.PRIVATE, "100.64.0.0/10" to NetKind.CGNAT,
        "127.0.0.0/8" to NetKind.LOOPBACK, "169.254.0.0/16" to NetKind.LINK_LOCAL, "192.0.2.0/24" to NetKind.DOCUMENTATION, "198.51.100.0/24" to NetKind.DOCUMENTATION,
        "203.0.113.0/24" to NetKind.DOCUMENTATION, "224.0.0.0/4" to NetKind.MULTICAST, "240.0.0.0/4" to NetKind.RESERVED, "0.0.0.0/8" to NetKind.RESERVED, "198.18.0.0/15" to NetKind.RESERVED,
    )
}
private val KINDS6 by lazy {
    kinds(
        "::1/128" to NetKind.LOOPBACK, "::ffff:0:0/96" to NetKind.MAPPED, "fe80::/10" to NetKind.LINK_LOCAL, "fc00::/7" to NetKind.PRIVATE, "ff00::/8" to NetKind.MULTICAST,
        "2001:db8::/32" to NetKind.DOCUMENTATION, "3fff::/20" to NetKind.DOCUMENTATION, "2000::/3" to NetKind.PUBLIC,
    )
}

private fun parse4(s: String): BigInteger? {
    val parts = s.split('.')
    // Leading zeros mean octal to some programs, so they are refused.
    if (parts.size != 4 || parts.any { p -> p.length !in 1..3 || p.any { it !in '0'..'9' } || p.toInt() > 255 || (p.length > 1 && p[0] == '0') }) return null
    return parts.fold(BigInteger.ZERO) { a, p -> (a shl 8) + p.toBigInteger() }
}

private fun parse6(s: String): BigInteger? {
    if (s.contains('.')) {
        val tail = parse4(s.substringAfterLast(':')) ?: return null
        return parse6(s.substringBeforeLast(':') + ":" + (tail shr 16).toString(16) + ":" + (tail and 0xFFFF.toBigInteger()).toString(16))
    }
    val halves = s.split("::")
    if (halves.size > 2) return null
    val groups = halves.map { if (it.isEmpty()) emptyList() else it.split(':') }
    val given = groups.sumOf { it.size }
    if (if (halves.size == 1) given != 8 else given > 7) return null
    val all = if (halves.size == 1) groups[0] else groups[0] + List(8 - given) { "0" } + groups[1]
    if (all.any { g -> g.length !in 1..4 || g.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' } }) return null
    return all.fold(BigInteger.ZERO) { a, g -> (a shl 16) + g.toBigInteger(16) }
}

/** Reads "192.168.1.10/24", "192.168.1.10 255.255.255.0" or "fe80::1%wlan0/64". Without a prefix /24 or /64 is assumed. */
fun parseNet(text: String): Net? {
    val parts = text.trim().split(Regex("\\s*/\\s*|\\s+"))
    if (parts.size > 2) return null
    val v4 = ':' !in parts[0]
    val bits = if (v4) 32 else 128
    val address = (if (v4) parse4(parts[0]) else parse6(parts[0].substringBefore('%'))) ?: return null
    val end = parts.getOrNull(1) ?: return Net(address, bits, if (v4) 24 else 64)
    if (v4 && '.' in end) {
        val hostBits = (parse4(end) ?: return null).xor((ONE shl 32) - ONE)
        // A valid mask has ones only at the front.
        return if ((hostBits and (hostBits + ONE)).signum() == 0) Net(address, 32, 32 - hostBits.bitLength()) else null
    }
    val prefix = end.takeIf { e -> e.all { it in '0'..'9' } }?.toIntOrNull() ?: return null
    return if (prefix <= bits) Net(address, bits, prefix) else null
}

private fun groups(v: BigInteger) = List(8) { (v shr (112 - 16 * it)).toInt() and 0xFFFF }

fun expandIp(v: BigInteger): String = groups(v).joinToString(":") { it.toString(16).padStart(4, '0') }

/** IPv6 in the short form of RFC 5952. */
fun formatIp(v: BigInteger, bits: Int): String {
    if (bits == 32) return List(4) { (v shr (24 - 8 * it)).toInt() and 0xFF }.joinToString(".")
    if ((v shr 32) == 0xFFFF.toBigInteger()) return "::ffff:" + formatIp(v and ((ONE shl 32) - ONE), 32)
    val g = groups(v)
    val runs = g.indices.map { i -> g.drop(i).takeWhile { it == 0 }.size }
    val best = runs.max()
    val hex = g.map { it.toString(16) }
    if (best < 2) return hex.joinToString(":")
    val at = runs.indexOf(best)
    return hex.take(at).joinToString(":") + "::" + hex.drop(at + best).joinToString(":")
}

/** Longest IPv4 prefix with room for [hosts] devices, null when IPv4 is too small for them. */
fun prefixForHosts(hosts: Long): Int? = (30 downTo 0).firstOrNull { (1L shl (32 - it)) - 2 >= hosts }
