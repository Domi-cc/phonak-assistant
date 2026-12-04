package io.github.domicc.lara.ui

import android.os.SystemClock
import io.github.domicc.lara.core.screen.ScreenWords
import io.github.domicc.lara.core.shelly.RemoteWords
import io.github.domicc.lara.shelly.ForegroundScan
import io.github.domicc.lara.shelly.SeenDevice
import io.github.domicc.lara.ui.kit.Tone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * The words for the scan of the screen (shelly.ForegroundScan), shared by the two pages that
 * run one: "Shelly" under Einstellungen, where the remote is searched and enrolled, and the
 * tab "Live-Test" under Debug.
 */

/** The state of the screen's scan in a few words. */
internal fun scanStateText(state: ForegroundScan.State): String = when (state) {
    ForegroundScan.State.STOPPED -> "Scan läuft nicht"
    ForegroundScan.State.RUNNING -> "Scan läuft (schnellster Modus)"
    ForegroundScan.State.NO_PERMISSION -> "Berechtigung „Geräte in der Nähe“ fehlt"
    ForegroundScan.State.BLUETOOTH_OFF -> "Bluetooth ist aus"
    ForegroundScan.State.TOO_MANY_STARTS -> "zu viele Scan-Starts, in einer halben Minute noch einmal"
    ForegroundScan.State.FAILED -> "Start fehlgeschlagen, " + ScreenWords.IN_THE_JOURNAL
}

/** Mint while it runs, grey while it does not, amber for a start that did not happen, red for one that failed. */
internal fun scanStateTone(state: ForegroundScan.State): Tone = when (state) {
    ForegroundScan.State.RUNNING -> Tone.Ok
    ForegroundScan.State.STOPPED -> Tone.Off
    ForegroundScan.State.FAILED -> Tone.Fault
    else -> Tone.Attention
}

/** What the scan knows about one sender, in parts joined by " · ". */
internal fun deviceDetail(device: SeenDevice): String = buildString {
    append("${device.rssi} dBm · ${device.packets} Pakete")
    device.battery?.let { append(" · Akku $it %") }
    val button = device.lastButton
    val at = device.lastEventMs
    if (button != null && at != null) {
        append(" · Taste $button ${device.lastEvent?.let(RemoteWords::word)} um ${scanClock.format(Date(wallTime(at)))}")
    }
    if (device.encrypted) append(" · verschlüsselt, nicht lesbar")
}

/** The time of a packet as the scan's lists show it, with milliseconds. */
internal val scanClock = SimpleDateFormat("HH:mm:ss.SSS", Locale.GERMANY)

/** The wall-clock time of a moment given on the clock the Bluetooth stack stamps packets with. */
internal fun wallTime(elapsedMs: Long): Long = System.currentTimeMillis() - (SystemClock.elapsedRealtime() - elapsedMs)
