package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.stats.DayStats
import kotlin.test.Test
import kotlin.test.assertEquals

class ZaehlerScreenTest {

    private val day = DayStats(
        shellyEvents = 41,
        shellyWithControlScan = 5,
        shellyMissed = 2,
        taps = 6,
        sessionsOk = 5,
        sessionsCancelled = 1,
        sessionsFailed = 0,
        mediaOpenings = 14,
        mediaAnnouncingMs = 41_000,
        mediaOtherMs = 51_000,
        voiceOpenings = 3,
        voiceSessionMs = 108_000,
    )

    @Test
    fun `the four numbers at a glance`() {
        assertEquals(
            listOf(
                ZaehlerView.Figure("41", "Shelly"),
                ZaehlerView.Figure("2", "Lücken"),
                ZaehlerView.Figure("6", "Taps"),
                ZaehlerView.Figure("6", "Sitzungen"),
            ),
            ZaehlerScreen.of(day).figures,
        )
    }

    @Test
    fun `what arrived, in the words of the old counter rows`() {
        assertEquals(
            listOf(
                ZaehlerView.Line("Shelly-Ereignisse", "41 empfangen · 2 Lücken · 5 der 41 bei laufendem Live-Test"),
                ZaehlerView.Line("Hörgeräte-Taps", "6"),
                ZaehlerView.Line("Sitzungen", "5 ok · 1 abgebrochen · 0 fehlgeschlagen"),
            ),
            ZaehlerScreen.of(day).received,
        )
        // presses heard while the live test ran are named only when there are any
        assertEquals("3 empfangen · 0 Lücken", ZaehlerScreen.of(DayStats(shellyEvents = 3)).received[0].value)
    }

    @Test
    fun `the two channels, and both together`() {
        assertEquals(
            listOf(
                ZaehlerView.Line("Musik-Kanal zum Hörgerät", "14 × · 1 min 32 s · davon App 41 s · anderes 51 s"),
                ZaehlerView.Line("Sprach-Kanal", "3 × · 1 min 48 s · davon Sitzungen 1 min 48 s · anderes 0 s"),
                ZaehlerView.Line("Beide zusammen", "3 min 20 s"),
            ),
            ZaehlerScreen.of(day).channels,
        )
    }

    @Test
    fun `a day on which nothing happened yet is a row of zeros`() {
        val view = ZaehlerScreen.of(DayStats())
        assertEquals(listOf("0", "0", "0", "0"), view.figures.map { it.figure })
        assertEquals("0 ok · 0 abgebrochen · 0 fehlgeschlagen", view.received[2].value)
    }
}
