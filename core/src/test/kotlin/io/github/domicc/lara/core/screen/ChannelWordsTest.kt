package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.audio.ChannelNow
import kotlin.test.Test
import kotlin.test.assertEquals

class ChannelWordsTest {

    private val quiet = ChannelNow(watching = true, aidConnected = true, mediaClosedMs = 12 * 60_000L, voiceClosedMs = null)

    @Test
    fun `closed channels say since when`() {
        assertEquals("zu seit 12 min 0 s", ChannelWords.media(quiet))
        assertEquals("zu", ChannelWords.voice(quiet))
        assertEquals(Level.OK, ChannelWords.mediaLevel(quiet))
        assertEquals(Level.OK, ChannelWords.voiceLevel(quiet))
    }

    @Test
    fun `an open media stream says since when and who plays`() {
        val own = quiet.copy(mediaOpenMs = 4_200, mediaOwn = "hourly", players = listOf("media"))
        assertEquals("offen seit 4 s · Ansage dieser App", ChannelWords.media(own))
        assertEquals(Level.ATTENTION, ChannelWords.mediaLevel(own))
        val other = quiet.copy(mediaOpenMs = 250_000, players = listOf("media", "sonification", "media"))
        assertEquals("offen seit 4 min 10 s · anderes: Medien, Bedienton", ChannelWords.media(other))
        val nobody = quiet.copy(mediaOpenMs = 34_000)
        assertEquals("offen seit 34 s · niemand spielt", ChannelWords.media(nobody))
    }

    @Test
    fun `an open voice link says whose it is`() {
        assertEquals("offen seit 20 s · Sitzung", ChannelWords.voice(quiet.copy(voiceOpenMs = 20_000, voiceOwner = ChannelNow.VoiceOwner.SESSION)))
        assertEquals("offen seit 1 min 5 s · Telefonat", ChannelWords.voice(quiet.copy(voiceOpenMs = 65_000, voiceOwner = ChannelNow.VoiceOwner.CALL)))
        assertEquals("offen seit 2 s · anderes", ChannelWords.voice(quiet.copy(voiceOpenMs = 2_000)))
    }

    @Test
    fun `without the reports nothing is claimed`() {
        val blind = ChannelNow(watching = false, aidConnected = null)
        assertEquals("unbekannt: die Meldungen kommen nicht an", ChannelWords.media(blind))
        assertEquals(Level.ATTENTION, ChannelWords.voiceLevel(blind))
        assertEquals(true, ChannelWords.verdict(blind).startsWith("Die App bekommt die Meldungen über die Kanäle nicht"))
    }

    @Test
    fun `the answer names the open channel, the voice link first`() {
        val both = quiet.copy(mediaOpenMs = 9_000, voiceOpenMs = 70_000, voiceOwner = ChannelNow.VoiceOwner.SESSION)
        assertEquals(
            "Der Sprach-Kanal ist offen, seit 1 min 10 s (Sitzung). Solange bleibt das Hörgerät in seinem Telefon-Programm.",
            ChannelWords.verdict(both),
        )
        assertEquals(
            "Der Musik-Kanal ist offen, seit 34 s (niemand spielt). Solange bleibt das Hörgerät in seinem Streaming-Programm.",
            ChannelWords.verdict(quiet.copy(mediaOpenMs = 34_000)),
        )
    }

    @Test
    fun `with both channels closed the answer says so and claims nothing about the hearing aid`() {
        assertEquals(
            "Das Telefon hält keinen Kanal offen (Musik-Kanal zu seit 12 min 0 s, Sprach-Kanal zu). " +
                "Hörst du trotzdem nichts, liegt es nicht an einem offenen Kanal des Telefons.",
            ChannelWords.verdict(quiet),
        )
    }

    @Test
    fun `a hearing aid that is not connected is said first`() {
        assertEquals(
            "Das Hörgerät ist gerade nicht mit dem Telefon verbunden. Vom Telefon kommt nichts bei ihm an.",
            ChannelWords.verdict(quiet.copy(aidConnected = false, mediaOpenMs = 5_000)),
        )
    }

    @Test
    fun `usages are worded, unknown ones kept`() {
        assertEquals("Navigation", ChannelWords.player("navigation"))
        assertEquals("usage_27", ChannelWords.player("usage_27"))
    }

    @Test
    fun `the counters tab shows both channels as they are now`() {
        val view = ZaehlerScreen.of(io.github.domicc.lara.core.stats.DayStats(), quiet.copy(mediaOpenMs = 34_000))
        assertEquals(
            listOf(
                ZaehlerView.Line("Musik-Kanal jetzt", "offen seit 34 s · niemand spielt", Level.ATTENTION),
                ZaehlerView.Line("Sprach-Kanal jetzt", "zu"),
            ),
            view.now,
        )
        assertEquals(emptyList(), ZaehlerScreen.of(io.github.domicc.lara.core.stats.DayStats()).now)
    }
}
