package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.scan.ScanMode

/**
 * What the two settings of the scan without a session mean for a single press of the remote
 * while the screen is dark, in the words the settings page shows.
 *
 * The times are Android's, read from the Android 17 source (`docs/research/verify-scan-modes.md`)
 * for an app with a foreground service: with the screen off `low_power` listens 512 ms in
 * 10.24 s, `balanced` 183 ms in 730 ms, `low_latency` all the time. A scan that is older than
 * the scan timeout is forced down to the first of these whatever it asked for; the owner's
 * phone showed that on 2 December 2026 (five minutes there, [TIMEOUT_MINUTES]). Registering
 * the scan anew before that keeps the mode it asked for. A press is on the air for about one
 * second, so the first schedule catches roughly one in six and the other two cannot miss one.
 *
 * The battery lines are ratios of listening time and counts of wake-ups. Nothing here is a
 * measured share of the battery, and the page says so.
 */
object IdleScanEffect {
    /** After this long Android forces a running scan down; the value of the owner's phone. */
    const val TIMEOUT_MINUTES = 5

    /** What "Scan erneuern" offers: never, or every so many minutes. All stay below the timeout. */
    val REFRESH_CHOICES = listOf(0, 2, 4)

    /**
     * @param listening how much of the time the phone listens with the screen dark
     * @param press what becomes of a single press
     * @param battery what it costs, compared with the most frugal setting
     * @param reliable whether a single press should always arrive
     */
    data class Lines(val listening: String, val press: String, val battery: String, val reliable: Boolean)

    fun refreshWord(minutes: Int): String = if (minutes <= 0) "nie" else "$minutes min"

    fun of(idle: ScanMode, refreshMinutes: Int): Lines {
        val wakes = if (refreshMinutes > 0) 60 / refreshMinutes else 0
        val wakeWords = when {
            refreshMinutes <= 0 -> null
            wakes >= 2 -> "$wakes kurze Weckrufe pro Stunde"
            else -> "ein kurzer Weckruf alle $refreshMinutes Minuten"
        }
        if (idle == ScanMode.LOW_POWER) {
            return Lines(
                listening = FRUGAL,
                press = "etwa jeder sechste kommt an",
                battery = if (wakeWords == null) "am wenigsten" else "am wenigsten fürs Lauschen, dazu $wakeWords, die in dieser Stufe nichts bringen",
                reliable = false,
            )
        }
        val share = if (idle == ScanMode.BALANCED) "0,18 s alle 0,73 s (25 %)" else "durchgehend (100 %)"
        val times = if (idle == ScanMode.BALANCED) "fünfmal" else "zwanzigmal"
        return when {
            refreshMinutes <= 0 -> Lines(
                listening = "nur die ersten $TIMEOUT_MINUTES Minuten $share, danach $FRUGAL",
                press = "nach $TIMEOUT_MINUTES Minuten etwa jeder sechste",
                battery = "kaum mehr als spar",
                reliable = false,
            )
            refreshMinutes < TIMEOUT_MINUTES -> Lines(
                listening = share,
                press = "sollte jedes Mal ankommen",
                battery = "$times so viel Lauschen wie spar, dazu $wakeWords",
                reliable = true,
            )
            else -> Lines(
                listening = "$TIMEOUT_MINUTES von $refreshMinutes Minuten $share, sonst $FRUGAL",
                press = "nur in $TIMEOUT_MINUTES von $refreshMinutes Minuten sicher",
                battery = "zwischen spar und $times so viel Lauschen, dazu $wakeWords",
                reliable = false,
            )
        }
    }

    private const val FRUGAL = "0,5 s alle 10 s (5 %)"
}
