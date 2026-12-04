package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.audio.ChannelNow
import io.github.domicc.lara.core.stats.ChannelTexts
import io.github.domicc.lara.core.stats.DayStats

/**
 * The tab "Zähler" of the place "Debug": today's numbers, counted from the journal.
 *
 * @param figures the four numbers a glance is for
 * @param received what arrived today: presses of the remote, taps on the hearing aid, sessions
 * @param channels how often and how long a sound channel to the hearing aid was really open
 * @param now the two channels at this moment; empty if nobody asked the phone
 */
data class ZaehlerView(
    val figures: List<Figure>,
    val received: List<Line>,
    val channels: List<Line>,
    val now: List<Line> = emptyList(),
) {

    /** A number and what it counts ("41", "Shelly"). */
    data class Figure(val figure: String, val label: String)

    /**
     * A label and its value, which may be a sentence.
     *
     * @param level how the value is coloured
     */
    data class Line(val label: String, val value: String, val level: Level = Level.OK)
}

/** Makes the tab "Zähler" from the day's statistics. Simulated presses are not in them. */
object ZaehlerScreen {

    fun of(stats: DayStats, now: ChannelNow? = null): ZaehlerView {
        // presses heard while the scan of the screen ran say nothing about the background
        val withControl =
            if (stats.shellyWithControlScan > 0) " · ${stats.shellyWithControlScan} der ${stats.shellyEvents} bei laufendem Live-Test" else ""
        val sessions = stats.sessionsOk + stats.sessionsCancelled + stats.sessionsFailed
        return ZaehlerView(
            figures = listOf(
                ZaehlerView.Figure(stats.shellyEvents.toString(), "Shelly"),
                ZaehlerView.Figure(stats.shellyMissed.toString(), "Lücken"),
                ZaehlerView.Figure(stats.taps.toString(), "Taps"),
                ZaehlerView.Figure(sessions.toString(), "Sitzungen"),
            ),
            received = listOf(
                ZaehlerView.Line("Shelly-Ereignisse", "${stats.shellyEvents} empfangen · ${stats.shellyMissed} Lücken$withControl"),
                ZaehlerView.Line("Hörgeräte-Taps", stats.taps.toString()),
                ZaehlerView.Line(
                    "Sitzungen",
                    "${stats.sessionsOk} ok · ${stats.sessionsCancelled} abgebrochen · ${stats.sessionsFailed} fehlgeschlagen",
                ),
            ),
            channels = listOf(
                ZaehlerView.Line("Musik-Kanal zum Hörgerät", ChannelTexts.media(stats)),
                ZaehlerView.Line("Sprach-Kanal", ChannelTexts.voice(stats)),
                ZaehlerView.Line("Beide zusammen", ChannelTexts.both(stats)),
            ),
            now = if (now == null) emptyList() else listOf(
                ZaehlerView.Line("Musik-Kanal jetzt", ChannelWords.media(now), ChannelWords.mediaLevel(now)),
                ZaehlerView.Line("Sprach-Kanal jetzt", ChannelWords.voice(now), ChannelWords.voiceLevel(now)),
            ),
        )
    }
}
