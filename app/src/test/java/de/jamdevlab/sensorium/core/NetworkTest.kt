package de.jamdevlab.sensorium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkTest {
    private fun net(s: String) = parseNet(s)!!

    @Test fun ipv4() {
        val n = net("192.168.1.130/26")
        assertEquals("255.255.255.192", n.text(n.mask))
        assertEquals("0.0.0.63", n.text(n.wildcard))
        assertEquals("192.168.1.128", n.text(n.first))
        assertEquals("192.168.1.191", n.text(n.last))
        assertEquals("192.168.1.129", n.text(n.hostMin))
        assertEquals("192.168.1.190", n.text(n.hostMax))
        assertEquals(62, n.hosts.toInt())
        assertEquals("130.1.168.192.in-addr.arpa", n.reverseName)
        assertEquals(26, net("10.0.0.1 255.255.255.192").prefix)
        assertEquals(24, net("10.0.0.1").prefix)
    }

    @Test fun ipv4Edges() {
        assertEquals(2, net("10.0.0.0/31").hosts.toInt())
        assertEquals(1, net("10.0.0.5/32").hosts.toInt())
        assertEquals("255.255.255.255", net("1.2.3.4/0").let { it.text(it.last) })
        assertEquals(0, net("1.2.3.4 0.0.0.0").prefix)
        for (bad in listOf("", "1.2.3", "1.2.3.256", "1.2.3.04", "1.2.3.4/33", "1.2.3.4/", "1.2.3.4/-1", "1.2.3.4 255.0.255.0", "1.2.3.4/24/8", "router")) assertNull(bad, parseNet(bad))
    }

    @Test fun ipv6() {
        val n = net("2001:DB8:0:0:1::1/64")
        assertEquals("2001:db8::1:0:0:1", n.text(n.address))
        assertEquals("2001:0db8:0000:0000:0001:0000:0000:0001", expandIp(n.address))
        assertEquals("2001:db8::", n.text(n.first))
        assertEquals("2001:db8::ffff:ffff:ffff:ffff", n.text(n.last))
        assertEquals("::", net("::/0").let { it.text(it.first) })
        assertEquals("::1", net("::1").let { it.text(it.address) })
        assertEquals("1::", net("1::").let { it.text(it.address) })
        assertEquals("::ffff:192.0.2.1", net("::ffff:192.0.2.1").let { it.text(it.address) })
        // A single zero group is not shortened.
        assertEquals("1:0:2:3:4:5:6:7", net("1:0:2:3:4:5:6:7").let { it.text(it.address) })
        assertEquals("fe80::1", net("fe80::1%wlan0/64").let { it.text(it.address) })
        assertTrue(net("::1").reverseName.startsWith("1.0.0.") && net("::1").reverseName.endsWith(".0.ip6.arpa"))
        for (bad in listOf(":", ":::", "1::2::3", "1:2:3:4:5:6:7", "1:2:3:4:5:6:7:8:9", "1:2:3:4:5:6:7:8::", "g::", "12345::", "::1/129", "::1.2.3")) assertNull(bad, parseNet(bad))
    }

    @Test fun kinds() {
        val expected = mapOf(
            "8.8.8.8" to NetKind.PUBLIC, "172.31.0.1" to NetKind.PRIVATE, "172.32.0.1" to NetKind.PUBLIC, "100.64.0.1" to NetKind.CGNAT, "127.0.0.1" to NetKind.LOOPBACK, "255.255.255.255" to NetKind.RESERVED,
            "2606:4700::1" to NetKind.PUBLIC, "fd00::1" to NetKind.PRIVATE, "fe80::1" to NetKind.LINK_LOCAL, "ff02::1" to NetKind.MULTICAST, "::1" to NetKind.LOOPBACK, "::" to NetKind.RESERVED, "2001:db8::1" to NetKind.DOCUMENTATION,
        )
        for ((ip, kind) in expected) assertEquals(ip, kind, net(ip).kind)
    }

    @Test fun membersAndSubnets() {
        assertTrue(net("10.1.2.3") in net("10.0.0.0/8"))
        assertFalse(net("11.1.2.3") in net("10.0.0.0/8"))
        assertFalse(net("::1") in net("0.0.0.0/0"))
        assertEquals("192.168.0.192", net("192.168.0.7/24").subnet(26, 3).let { it.text(it.first) })
        assertEquals("2001:db8:0:2::", net("2001:db8::/48").subnet(64, 2).let { it.text(it.first) })
        assertEquals(24, prefixForHosts(254))
        assertEquals(23, prefixForHosts(255))
        assertEquals(30, prefixForHosts(1))
        assertNull(prefixForHosts(1L shl 32))
    }

    @Test fun integers() {
        assertEquals(255.toBigInteger(), parseInteger("0xFF", 16))
        assertEquals(10.toBigInteger(), parseInteger("0b10_10", 2))
        assertEquals((-8).toBigInteger(), parseInteger("-10", 8))
        // In hexadecimal "0b1" is the number 177, not a prefix.
        assertEquals(177.toBigInteger(), parseInteger("0b1", 16))
        for ((text, base) in listOf("" to 10, "-" to 10, "12" to 2, "9" to 8, "1.5" to 10, "0x" to 16)) assertNull(text, parseInteger(text, base))
        assertEquals("10 1101", grouped("101101"))
        assertEquals("FF", formatInteger(bitPattern((-1).toBigInteger(), 8)!!, 16))
        assertEquals((-1).toBigInteger(), signedValue(255.toBigInteger(), 8))
        assertEquals(127.toBigInteger(), signedValue(127.toBigInteger(), 8))
        assertNull(bitPattern(256.toBigInteger(), 8))
        assertNull(bitPattern((-129).toBigInteger(), 8))
    }

    @Test fun material() {
        assertEquals(54.0, wallArea(5.0, 4.0, 3.0), 1e-9)
        assertEquals(100, tiles(1.0, 10.0, 10.0, 0.0, 0.0))
        // 10 m² of 30 x 60 cm with 3 mm joints: 10 * 1.1 / (0.303 * 0.603) = 60.2
        assertEquals(61, tiles(10.0, 30.0, 60.0, 3.0, 10.0))
        assertEquals(400.0, slabLitres(2.0, 2.0, 10.0), 1e-9)
        assertEquals(56.55, roundLitres(30.0, 80.0), 0.01)
        assertEquals(3, pieces(0.1 * 30))
        assertEquals(60.0, screwLength(PLUGS.first { it.size == 8 }, 14.0), 1e-9)
    }
}
