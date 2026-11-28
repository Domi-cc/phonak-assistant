package io.github.domicc.lara.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.ScreenWords
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.shelly.ForegroundScan
import io.github.domicc.lara.ui.kit.BackRow
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.StatusChip
import io.github.domicc.lara.ui.kit.StatusLine
import io.github.domicc.lara.ui.kit.TitleRow
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.theme.LaraGrid

/**
 * The scan of the page in a line.
 *
 * @param running the button stops it
 * @param text its state in a few words ("Scan läuft (schnellster Modus)")
 */
data class ScanLine(val running: Boolean, val text: String, val tone: Tone)

/**
 * One sender the scan heard.
 *
 * @param key what [ShellyActions.onEnrol] is called with; the app passes the address, which
 * the page itself never shows in full
 * @param name the end of the address, as the screen shows every address
 * @param detail signal, packets, battery, the last press
 * @param enrolled this is the remote the app listens to
 * @param readable false for a sender that encrypts: it cannot be enrolled
 */
data class HeardDevice(val key: String, val name: String, val detail: String, val enrolled: Boolean, val readable: Boolean)

/** What the owner can do on the page "Shelly". Every callback has a default that does nothing, for the pictures. */
class ShellyActions(
    val onBack: () -> Unit = {},
    val onForget: () -> Unit = {},
    /** "Scan starten" or "Scan stoppen", whichever the button shows. */
    val onScan: () -> Unit = {},
    val onEnrol: (String) -> Unit = {},
)

/**
 * The page "Shelly" as the app shows it. It owns the scan it searches with: the scan runs
 * only between "Scan starten" and "Scan stoppen", it ends when this page is left (back, the
 * menu, the app leaving the screen), and nothing here starts it again, because a scan that
 * runs unnoticed spoils the measurements that follow.
 *
 * The same scan class feeds the live test under Debug, with an instance of its own there.
 * The two are never on the screen together.
 */
@Composable
fun ShellyPage(state: ScreenState, onBack: () -> Unit) {
    val app = LaraApp.instance
    val context = LocalContext.current
    val scan = remember { ForegroundScan(context.applicationContext as Application, app.journal, app.shellyStore) }
    DisposableEffect(scan) { onDispose { scan.stop("view_closed") } }

    val scanState by scan.state.collectAsState()
    val devices by scan.devices.collectAsState()
    val enrolled = state.remote
    val running = scanState == ForegroundScan.State.RUNNING
    val actions = remember(scan, onBack) {
        ShellyActions(
            onBack = onBack,
            onForget = app.shellyStore::forget,
            onScan = { if (scan.state.value == ForegroundScan.State.RUNNING) scan.stop() else scan.start() },
            onEnrol = { app.shellyStore.enrol(it) },
        )
    }
    ShellyContent(
        remote = state.enrolled,
        scan = ScanLine(running, scanStateText(scanState), scanStateTone(scanState)),
        devices = devices.map { device ->
            HeardDevice(
                key = device.address,
                name = ScreenWords.shortAddress(device.address),
                detail = deviceDetail(device),
                enrolled = device.address.equals(enrolled?.address, ignoreCase = true),
                readable = !device.encrypted,
            )
        },
        actions = actions,
    )
}

/**
 * The page "Shelly", opened from place 03: the remote that is enrolled, with the button that
 * forgets it, and the search. The scan of the screen hears every BTHome sender in range in
 * the fastest mode; a sender is enrolled with the button in its row, and replaces the one
 * that was enrolled before.
 *
 * What the same scan measures (events, gaps, packets, the raw packets, "Passive Scan-Art") is
 * the live test under Debug.
 *
 * Addresses are shown shortened; the journal has them in full.
 *
 * @param remote the remote that is enrolled; null if none is
 * @param devices the senders heard since the scan was started, in the order of their first advertisement
 */
@Composable
fun ShellyContent(remote: StartFacts.Remote?, scan: ScanLine, devices: List<HeardDevice>, actions: ShellyActions) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyMedium
    BackRow(Place.EINSTELLUNGEN.label, actions.onBack, onClickLabel = "zurück")
    BracketFrame(
        // the back row above already keeps the distance to the top bar
        Modifier.padding(start = LaraGrid.margin, top = 4.dp, end = LaraGrid.margin),
        eyebrow = Place.EINSTELLUNGEN.number + " / " + Place.EINSTELLUNGEN.label,
        heading = "Shelly",
    ) {
        Hairline()
        Group("Angelernt", rule = false) {
            if (remote == null) {
                TitleRow("Kein Shelly angelernt", detail = "Lara hört dann nur auf den Tap am Hörgerät.")
            } else {
                TitleRow(
                    remote.address,
                    detail = Checklist.lastPress(remote),
                    trailing = { LaraButton("Vergessen", actions.onForget, size = ButtonSize.Small) },
                )
            }
        }

        Group("Suchen und anlernen") {
            BesideOrUnder(
                // the one filled button of the page starts something; stopping is outlined
                first = { LaraButton(if (scan.running) "Scan stoppen" else "Scan starten", actions.onScan, filled = !scan.running) },
                second = { StatusLine(scan.text, tone = scan.tone) },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Zum Anlernen: Scan starten, eine Taste am Shelly drücken, das Gerät mit diesem Tastendruck wählen.",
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
                TitleRow(
                    device.name,
                    detail = device.detail,
                    trailing = when {
                        device.enrolled -> { { StatusChip("Angelernt") } }
                        device.readable -> { { LaraButton("Anlernen", { actions.onEnrol(device.key) }, size = ButtonSize.Small) } }
                        else -> null
                    },
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("Ereignisse, Lücken und Rohpakete zeigt der Live-Test unter Debug.", color = muted, style = body)
        }
    }
}

/**
 * A button and the line that says how the thing it starts stands: side by side while the
 * line fits beside the button without wrapping, otherwise the line under the button over
 * the full width. So the line is never squeezed into a column of single words.
 */
@Composable
internal fun BesideOrUnder(first: @Composable () -> Unit, second: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Layout(content = { Box { first() }; Box { second() } }, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 14.dp.roundToPx()
        val button = measurables[0].measure(Constraints(maxWidth = width))
        val natural = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        if (button.width + gap + natural <= width) {
            val line = measurables[1].measure(Constraints.fixedWidth(width - button.width - gap))
            val height = maxOf(button.height, line.height)
            layout(width, height) {
                button.place(0, (height - button.height) / 2)
                line.place(button.width + gap, (height - line.height) / 2)
            }
        } else {
            val line = measurables[1].measure(Constraints.fixedWidth(width))
            val between = 4.dp.roundToPx()
            layout(width, button.height + between + line.height) {
                button.place(0, 0)
                line.place(0, button.height + between)
            }
        }
    }
}
