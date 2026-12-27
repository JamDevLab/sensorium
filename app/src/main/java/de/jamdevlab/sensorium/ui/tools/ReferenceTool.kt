package de.jamdevlab.sensorium.ui.tools

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.THREADS
import de.jamdevlab.sensorium.core.formatNumber
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.Section

/** [head] and [rows] may hold numbers and names only; words come from the resources. */
private class RefList(val title: Int, val head: List<String>, val rows: List<List<String>>)

private fun rows(text: String) = text.trim().lines().map { line -> line.split(';').map { it.trim() } }

private val BATTERIES = rows("""
    AAA; LR03; 10.5 × 44.5; 1.5
    AA; LR6; 14.5 × 50.5; 1.5
    C; LR14; 26.2 × 50; 1.5
    D; LR20; 34.2 × 61.5; 1.5
    9V; 6LR61; 48.5 × 26.5 × 17.5; 9
    A23; 8LR932; 10.3 × 28.5; 12
    A27; 8LR732; 8 × 28.2; 12
    CR123A; CR17345; 17 × 34.5; 3
    CR1220; ; 12.5 × 2; 3
    CR1616; ; 16 × 1.6; 3
    CR1620; ; 16 × 2; 3
    CR1632; ; 16 × 3.2; 3
    CR2016; ; 20 × 1.6; 3
    CR2025; ; 20 × 2.5; 3
    CR2032; ; 20 × 3.2; 3
    CR2430; ; 24.5 × 3; 3
    CR2450; ; 24.5 × 5; 3
    LR41; AG3; 7.9 × 3.6; 1.5
    LR43; AG12; 11.6 × 4.2; 1.5
    LR44; AG13; 11.6 × 5.4; 1.5
    14500; Li-Ion; 14 × 50; 3.6
    18650; Li-Ion; 18 × 65; 3.6
    21700; Li-Ion; 21 × 70; 3.6
""")

private val PAPER = rows("""
    A0; 841 × 1189
    A1; 594 × 841
    A2; 420 × 594
    A3; 297 × 420
    A4; 210 × 297
    A5; 148 × 210
    A6; 105 × 148
    A7; 74 × 105
    A8; 52 × 74
    B4; 250 × 353
    B5; 176 × 250
    C4; 229 × 324
    C5; 162 × 229
    C6; 114 × 162
    DL; 110 × 220
    Letter; 216 × 279
    Legal; 216 × 356
    Tabloid; 279 × 432
""")

/** Socket heads: hex key to ISO 4762, Torx to ISO 14579. The hex head comes from the thread table. */
private val DRIVES = rows("""
    2; 1.5; T6
    2.5; 2; T8
    3; 2.5; T10
    4; 3; T20
    5; 4; T25
    6; 5; T30
    8; 6; T45
    10; 8; T50
    12; 10; T55
    16; 14;
    20; 17;
    24; 19;
""").map { (size, hex, torx) -> listOf("M$size", THREADS.first { it.size == size.toDouble() }.wrench.let { formatNumber(it) }, hex, torx.ifEmpty { "–" }) }

private val INCHES = rows("""
    1/4″; 6.35
    5/16″; 7.94
    3/8″; 9.53
    7/16″; 11.11
    1/2″; 12.70
    9/16″; 14.29
    5/8″; 15.88
    11/16″; 17.46
    3/4″; 19.05
    7/8″; 22.23
    1″; 25.40
""")

private val PORTS = rows("""
    20, 21; FTP
    22; SSH, SFTP
    23; Telnet
    25; SMTP
    53; DNS
    67, 68; DHCP
    69; TFTP
    80; HTTP
    110; POP3
    123; NTP
    143; IMAP
    161, 162; SNMP
    389; LDAP
    443; HTTPS, HTTP/3
    445; SMB
    465; SMTPS
    514; Syslog
    554; RTSP
    587; SMTP (Submission)
    631; IPP
    636; LDAPS
    853; DNS over TLS
    993; IMAPS
    995; POP3S
    1194; OpenVPN
    1433; Microsoft SQL Server
    1883; MQTT
    2049; NFS
    3306; MySQL, MariaDB
    3389; RDP
    5060, 5061; SIP
    5353; mDNS
    5432; PostgreSQL
    5900; VNC
    6379; Redis
    8080; HTTP (alternative)
    8443; HTTPS (alternative)
    8883; MQTT over TLS
    51820; WireGuard
""")

@Composable
private fun lists(): List<RefList> {
    val point = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
    fun List<List<String>>.local() = map { row -> row.map { it.replace(Regex("(?<=\\d)\\.(?=\\d)"), "$point") } }
    val size = stringResource(R.string.ref_size)
    val digit = stringResource(R.string.ref_digit)
    fun ip(texts: Array<String>, prefix: String, suffix: String) = texts.mapIndexed { i, t -> listOf("$prefix$i$suffix", t) }
    return listOf(
        RefList(R.string.ref_ip_solid, listOf(digit, stringResource(R.string.ref_protection)), ip(stringArrayResource(R.array.ip_solid), "IP", "X")),
        RefList(R.string.ref_ip_water, listOf(digit, stringResource(R.string.ref_protection)), ip(stringArrayResource(R.array.ip_water), "IPX", "")),
        RefList(R.string.ref_battery, listOf(stringResource(R.string.name), stringResource(R.string.ref_other), size, "V"), BATTERIES.local()),
        RefList(R.string.ref_paper, listOf(stringResource(R.string.name), size), PAPER),
        RefList(R.string.ref_wrench, listOf(stringResource(R.string.thread_name), stringResource(R.string.ref_hex_head), stringResource(R.string.ref_hex_key), "Torx"), DRIVES.local()),
        RefList(R.string.ref_inch, listOf(stringResource(R.string.ref_inch_head), "mm"), INCHES.local()),
        RefList(R.string.ref_ports, listOf("Port", stringResource(R.string.ref_service)), PORTS),
    )
}

@Composable
fun ReferenceTool() {
    val lists = lists()
    var open by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    val words = search.trim().split(' ').filter { it.isNotEmpty() }
    OutlinedTextField(search, { search = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.ref_search)) }, singleLine = true)
    if (words.isEmpty()) Section { Choice(lists.indices.toList(), open, { stringResource(lists[it].title) }) { open = it } }
    // A search looks through all lists and also finds the title of a list.
    val hits = if (words.isEmpty()) listOf(lists[open]) else lists.mapNotNull { l ->
        val title = stringResource(l.title)
        l.rows.filter { row -> val line = (row + title).joinToString(" "); words.all { line.contains(it, true) } }.takeIf { it.isNotEmpty() }?.let { RefList(l.title, l.head, it) }
    }
    if (hits.isEmpty()) Hint(R.string.nothing_found)
    hits.forEach { l ->
        Section(l.title) {
            Table(listOf(l.head) + l.rows, text = l.head.size == 2)
            when (l.title) { R.string.ref_ip_water -> Hint(R.string.ref_ip_hint); R.string.ref_battery -> Hint(R.string.ref_battery_hint); R.string.ref_paper -> Hint(R.string.ref_paper_hint); R.string.ref_wrench -> Hint(R.string.ref_wrench_hint) }
        }
    }
}
