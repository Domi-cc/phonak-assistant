package io.github.domicc.lara.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.core.bthome.ButtonEvent
import io.github.domicc.lara.core.screen.ScreenWords
import io.github.domicc.lara.core.shelly.RemoteWords
import io.github.domicc.lara.shelly.BleScans
import io.github.domicc.lara.shelly.ForegroundScan
import io.github.domicc.lara.shelly.HeardEvent
import io.github.domicc.lara.shelly.RawPacket
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.JournalLevel
import io.github.domicc.lara.ui.kit.JournalLine
import io.github.domicc.lara.ui.kit.KeyValueRow
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.StatusChip
import io.github.domicc.lara.ui.kit.StatusLine
import io.github.domicc.lara.ui.kit.TitleRow
import io.github.domicc.lara.ui.kit.ToggleRow
import io.github.domicc.lara.ui.kit.Tone
import java.util.Date

/** How many of the newest events and raw packets the tab lists. */
private const val SHOWN_EVENTS = 20
private const val SHOWN_PACKETS = 12

/**
 * What the scan heard since it was started: presses, gaps in the remote's numbering, and
 * advertisements. With a remote enrolled, of that remote only.
 */
data class LiveFigures(val events: Int, val missed: Int, val packets: Int)

/**
 * One line of the two lists of the live test.
 *
 * @param time with milliseconds
 * @param head the packet's number and what was pressed ("#17 Taste 1 kurz", "#17 1:kurz")
 * @param rest signal, the burst, what was lost before it; for a raw packet its bytes on a line of their own
 * @param bad an event before which the remote sent some that never arrived, or a packet that cannot be read
 */
data class LiveLine(val time: String, val head: String, val rest: String, val bad: Boolean)

/**
 * The switch "Passive Scan-Art".
 *
 * @param selectable false on an Android that always scans actively, whatever is asked for
 */
data class PassiveScan(val on: Boolean, val selectable: Boolean = true)

/** What the owner can do on the tab "Live-Test". Every callback has a default that does nothing, for the pictures. */
class LiveTestActions(
    val onTab: (DebugTab) -> Unit = {},
    /** "Scan starten" or "Scan stoppen", whichever the button shows. */
    val onScan: () -> Unit = {},
    val onPassive: (Boolean) -> Unit = {},
)

/**
 * The tab "Live-Test" as the app shows it. The scan it measures with is the place's
 * ([DebugPlace]): it runs only between "Scan starten" and "Scan stoppen" here, goes on while
 * another tab of "Debug" is shown, and ends when the place is left.
 *
 * @param scan the scan of the live test
 */
@Composable
internal fun DebugLiveTest(state: ScreenState, scan: ForegroundScan, onTab: (DebugTab) -> Unit) {
    val store = LaraApp.instance.shellyStore
    val scanState by scan.state.collectAsState()
    val devices by scan.devices.collectAsState()
    val events by scan.events.collectAsState()
    val packets by scan.packets.collectAsState()
    val enrolled = state.remote
    // With a remote enrolled the test is about that remote only.
    val watched = enrolled?.let { remote -> devices.filter { it.address.equals(remote.address, ignoreCase = true) } } ?: devices
    val listener = state.einstellungen.listener

    val actions = remember(scan, onTab) {
        LiveTestActions(
            onTab = onTab,
            onScan = { if (scan.state.value == ForegroundScan.State.RUNNING) scan.stop() else scan.start() },
            onPassive = { passive ->
                store.setScan(store.scan.value.copy(passive = passive))
                // a running scan keeps the type it was started with
                if (scan.state.value == ForegroundScan.State.RUNNING) {
                    scan.stop("scan_type")
                    scan.start()
                }
            },
        )
    }
    DebugLiveTestContent(
        scan = ScanLine(scanState == ForegroundScan.State.RUNNING, scanStateText(scanState), scanStateTone(scanState)),
        passive = PassiveScan(state.scan.passive, BleScans.scanTypeSelectable),
        enrolled = enrolled != null,
        figures = LiveFigures(watched.sumOf { it.events }, watched.sumOf { it.missed }, watched.sumOf { it.packets }),
        devices = devices.map { device ->
            HeardDevice(
                key = device.address,
                name = ScreenWords.shortAddress(device.address),
                detail = deviceDetail(device),
                enrolled = device.address.equals(enrolled?.address, ignoreCase = true),
                readable = !device.encrypted,
            )
        },
        events = events.filter { event -> watched.any { it.address == event.address } }.asReversed().take(SHOWN_EVENTS).map(::eventLine),
        packets = packets.filter { packet -> watched.any { it.address == packet.address } }.asReversed().take(SHOWN_PACKETS).map(::packetLine),
        // the checklist's row, in its words and its colour
        listener = listener.detail,
        listenerTone = listener.level.tone(),
        actions = actions,
    )
}

/** One event in the words the hearing aid would say, and what arrived of its burst. */
private fun eventLine(event: HeardEvent): LiveLine {
    val what = if (event.presses.isEmpty()) "Bake (kein Tastendruck)"
    else event.presses.joinToString(" + ") { RemoteWords.press(it.button, it.gesture) }
    return LiveLine(
        time = scanClock.format(Date(wallTime(event.elapsedMs))),
        head = "#${event.packetId ?: "?"} $what",
        rest = listOfNotNull(
            "${event.rssi} dBm",
            event.packets?.let { "$it Pakete in ${event.spanMs} ms" },
            if (event.missedBefore > 0) "davor ${event.missedBefore} verpasst" else null,
        ).joinToString(" · "),
        bad = event.missedBefore > 0,
    )
}

/** One advertisement as it arrived: which buttons it reports, and under that its bytes. */
private fun packetLine(packet: RawPacket): LiveLine {
    val pressed = packet.buttons
        .mapIndexedNotNull { index, event -> if (event == ButtonEvent.NONE) null else "${index + 1}:${RemoteWords.word(event)}" }
        .joinToString(",")
        .ifEmpty { "–" }
    return LiveLine(
        time = scanClock.format(Date(wallTime(packet.elapsedMs))),
        head = "#${packet.packetId ?: "?"} $pressed",
        rest = listOfNotNull("${packet.rssi} dBm", packet.problem).joinToString(" · ") + "\n" + packet.hex,
        bad = packet.problem != null,
    )
}

/**
 * The tab "Live-Test": the scan of the screen as a measurement. It hears every BTHome sender
 * in range in the fastest mode. With the app on the screen Android throttles nothing, so
 * this is the positive control for the background measurements: a press that shows up here
 * but not in the background was lost to Android, not to the remote.
 *
 * "Passive Scan-Art" stands directly under the scan button, because switching it restarts
 * the running scan. The other scan settings are the listener's and stand under
 * "Einstellungen"; the listener's state is repeated at the foot, because the switch here
 * changes it too. Searching for a remote and enrolling it is the page "Shelly" there.
 *
 * Addresses are shown shortened; the journal has them in full.
 *
 * @param enrolled a remote is enrolled: then figures, events and packets are that remote's only
 * @param devices the senders heard since the scan was started, in the order of their first advertisement
 * @param events the newest first; each event of the remote once, whatever was repeated
 * @param packets the newest first
 * @param listener the state of the listener's own scan, as the checklist words it
 * @param listenerTone and as the checklist colours it
 */
@Composable
fun DebugLiveTestContent(
    scan: ScanLine,
    passive: PassiveScan,
    enrolled: Boolean,
    figures: LiveFigures,
    devices: List<HeardDevice>,
    events: List<LiveLine>,
    packets: List<LiveLine>,
    listener: String,
    listenerTone: Tone,
    actions: LiveTestActions,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyMedium
    DebugFrame(DebugTab.LIVE_TEST, actions.onTab) {
        Spacer(Modifier.height(16.dp))
        BesideOrUnder(
            // the one filled button of the tab starts something; stopping is outlined
            first = { LaraButton(if (scan.running) "Scan stoppen" else "Scan starten", actions.onScan, filled = !scan.running) },
            second = { StatusLine(scan.text, tone = scan.tone) },
        )
        Spacer(Modifier.height(4.dp))
        ToggleRow(
            "Passive Scan-Art",
            passive.on,
            actions.onPassive,
            detail = if (passive.selectable) "Aus ist aktiv, Androids Standard. Gilt auch für den Lausch-Dienst und startet den laufenden Scan neu."
            else "Auf diesem Android nicht wählbar: Es wird immer aktiv gescannt.",
        )

        Group("Seit dem Start des Scans") {
            Figures(
                listOf(
                    figures.events.toString() to "Ereignisse",
                    figures.missed.toString() to "Lücken",
                    figures.packets.toString() to "Pakete",
                ),
                columns = 3,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (enrolled) "Gezählt wird der angelernte Shelly, seit der Scan läuft. Lücken zählt die App selbst: Der Shelly nummeriert seine Ereignisse durch."
                else "Kein Shelly angelernt: Gezählt wird jeder Sender, den der Scan hört. Anlernen unter Einstellungen, Shelly.",
                color = muted,
                style = body,
            )
        }

        Group("Gehört", note = if (devices.isEmpty()) null else devices.size.toString()) {
            if (devices.isEmpty()) {
                Text("Noch nichts gehört. Scan starten und eine Taste am Shelly drücken.", color = muted, style = body)
            }
            devices.forEachIndexed { index, device ->
                if (index > 0) Hairline()
                TitleRow(device.name, detail = device.detail, trailing = if (device.enrolled) { { StatusChip("Angelernt") } } else null)
            }
        }

        if (events.isNotEmpty()) {
            Group("Ereignisse", note = "neueste oben", noteTone = Tone.Off) { Lines(events) }
        }
        if (packets.isNotEmpty()) {
            Group("Rohpakete", note = "neueste oben", noteTone = Tone.Off) { Lines(packets) }
        }

        Group("Im Hintergrund") {
            KeyValueRow("Lausch-Dienst", listener, stacked = true, tone = listenerTone)
            Spacer(Modifier.height(6.dp))
            Text(
                "„Scan ohne Sitzung“ und „Scan erneuern“ stehen unter Einstellungen, Shelly; „Scan in der Sitzung“ und „Rettungs-Scan“ unter Für Messungen.",
                color = muted,
                style = body,
            )
        }
    }
}

@Composable
private fun Lines(lines: List<LiveLine>) {
    lines.forEach { line ->
        JournalLine(
            line.time,
            line.head,
            Modifier.padding(vertical = 1.dp),
            fields = line.rest,
            level = if (line.bad) JournalLevel.Error else JournalLevel.Plain,
        )
    }
}
