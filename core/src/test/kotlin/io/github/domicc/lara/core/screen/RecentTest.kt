package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.screen.Records.at
import io.github.domicc.lara.core.screen.Records.record
import io.github.domicc.lara.core.screen.Records.zone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecentTest {

    private val now = at(14, 5)

    private fun lines(vararg records: JournalRecord, max: Int = 10): List<String> =
        Recent.lines(records.toList(), now, zone, max).map { it.time + " " + it.text }

    private fun one(type: String, vararg fields: Pair<String, Any?>): String? =
        Recent.lines(listOf(record(at(14), type, *fields)), now, zone).singleOrNull()?.text

    @Test
    fun `the newest comes first, with its time to the second`() {
        assertEquals(
            listOf("13:41:20 Tap am Hörgerät", "13:41:09 Shelly · Taste 1 kurz"),
            lines(
                record(at(13, 41, 9), "shelly_press", "button" to 1L, "gesture" to "press"),
                record(at(13, 41, 20), "tap_intent"),
            ),
        )
    }

    @Test
    fun `only as many lines as asked for`() {
        val presses = (1..5).map { record(at(13, it), "shelly_press", "button" to 1L, "gesture" to "press") }
        assertEquals(3, Recent.lines(presses, now, zone).size)
        assertEquals(listOf("13:05:00", "13:04:00"), Recent.lines(presses, now, zone, max = 2).map { it.time })
    }

    @Test
    fun `lines the screen has no words for are skipped`() {
        assertEquals(
            listOf("13:00:00 Tap am Hörgerät"),
            lines(
                record(at(13), "tap_intent"),
                record(at(13, 1), "scan_started", "mode" to "low_power"),
                record(at(13, 2), "volume_state", "mIndex" to 15L),
                record(at(13, 3), "a_type_of_a_later_build"),
            ),
        )
    }

    @Test
    fun `yesterday's lines are not what happened today`() {
        assertEquals(
            listOf("00:00:01 Tap am Hörgerät"),
            lines(
                record(at(23, 59, 59, day = 27), "tap_intent"),
                record(at(0, 0, 1), "tap_intent"),
            ),
        )
        assertTrue(Recent.lines(listOf(record(at(9, day = 27), "tap_intent")), now, zone).isEmpty())
        assertEquals("Heute ist noch nichts passiert.", Recent.NOTHING)
    }

    @Test
    fun `an announcement is shown with what was said`() {
        assertEquals(
            listOf("14:00:02 Ansage · „14 Uhr“"),
            lines(
                record(at(14), "announce_start", "reason" to "hourly", "text" to "14 Uhr"),
                record(at(14, 0, 1), "announce_speaking", "reason" to "hourly"),
                record(at(14, 0, 2), "announce_end", "reason" to "hourly", "result" to "ok"),
            ),
        )
    }

    @Test
    fun `the words belong to the announcement with the same reason`() {
        assertEquals(
            listOf("14:00:09 Ansage · „Beende“", "14:00:02 Ansage · „14 Uhr“"),
            lines(
                record(at(14), "announce_start", "reason" to "hourly", "text" to "14 Uhr"),
                record(at(14, 0, 2), "announce_end", "reason" to "hourly", "result" to "ok"),
                record(at(14, 0, 7), "announce_start", "reason" to "session_end", "text" to "Beende"),
                record(at(14, 0, 9), "announce_end", "reason" to "session_end", "result" to "ok"),
            ),
        )
    }

    @Test
    fun `a reminder never shows a title, because the journal has none`() {
        assertEquals(
            listOf("14:02:03 Erinnerung an einen Termin"),
            lines(
                record(at(14, 2), "announce_start", "reason" to "calendar", "textLength" to 23L),
                record(at(14, 2, 3), "announce_end", "reason" to "calendar", "result" to "ok"),
            ),
        )
    }

    @Test
    fun `the tests of the calendar and the loudness are named as tests`() {
        assertEquals("Erinnerung zur Probe", one("announce_end", "reason" to "calendar_rehearsal", "result" to "ok"))
        assertEquals("Nächster Termin zur Probe", one("announce_end", "reason" to "calendar_test", "result" to "ok"))
        assertEquals("Lautstärke-Probe", one("announce_end", "reason" to "volume_sample", "result" to "ok"))
        assertEquals("Stille-Test", one("announce_end", "reason" to "screen_silence", "silence" to true, "result" to "ok"))
    }

    @Test
    fun `an announcement that was cut off or skipped says why`() {
        assertEquals(
            "Ansage · abgebrochen · Hörgerät ist nicht mehr der Tonausgang",
            one("announce_end", "reason" to "hourly", "result" to "output_lost"),
        )
        assertEquals(
            "Erinnerung an einen Termin · übersprungen · Hörgerät nicht verbunden",
            one("announce_skipped", "reason" to "calendar", "why" to "hearing_aid_not_connected"),
        )
        assertEquals("Ansage · übersprungen · Sitzung läuft", one("announce_skipped", "reason" to "session_end", "why" to "next_session_started"))
    }

    @Test
    fun `a loudness sample that gave way to a newer one leaves no line`() {
        assertEquals(null, one("announce_skipped", "reason" to "volume_sample", "why" to "superseded"))
        assertEquals(null, one("announce_end", "reason" to "volume_sample", "result" to "superseded"))
    }

    @Test
    fun `a session shows when its link was up and how it ended`() {
        assertEquals(
            listOf(
                "13:41:50 Sitzung beendet · 3 Tasten",
                "13:41:31 Sitzung offen · Verbindung nach 0,7 s",
                "13:41:30 Tap am Hörgerät",
            ),
            lines(
                record(at(13, 41, 30), "tap_intent"),
                record(at(13, 41, 30), "session_start", "trigger" to "tap"),
                record(at(13, 41, 31), "session_link_up", "ms" to 712L, "trigger" to "tap"),
                record(at(13, 41, 49), "session_remote_end", "presses" to 3L, "reason" to "idle"),
                record(at(13, 41, 50), "session_end", "result" to "ok"),
            ),
        )
    }

    @Test
    fun `one press is one Taste, and the presses of an earlier session do not count`() {
        assertEquals(
            listOf("13:50:00 Sitzung beendet", "13:41:50 Sitzung beendet · 1 Taste"),
            lines(
                record(at(13, 41, 30), "session_start"),
                record(at(13, 41, 49), "session_remote_end", "presses" to 1L),
                record(at(13, 41, 50), "session_end", "result" to "ok"),
                record(at(13, 49, 50), "session_start"),
                record(at(13, 50), "session_end", "result" to "ok"),
            ),
        )
    }

    @Test
    fun `a session ended by a second tap is not a failure`() {
        assertEquals(
            listOf("13:41:50 Sitzung beendet · zweiter Tap"),
            lines(
                record(at(13, 41, 30), "session_start"),
                record(at(13, 41, 49), "tap_stop"),
                record(at(13, 41, 50), "session_end", "result" to "cancelled"),
            ),
        )
        assertEquals("Sitzung abgebrochen", one("session_end", "result" to "cancelled"))
    }

    @Test
    fun `a session that failed says why`() {
        assertEquals("Sitzung fehlgeschlagen · keine Verbindung zum Hörgerät", one("session_end", "result" to "link_timeout"))
        assertEquals("Sitzung · von Android abgelehnt", one("session_refused", "trigger" to "shelly"))
    }

    @Test
    fun `the rest of what the owner did or missed`() {
        assertEquals("Erinnerung verpasst", one("calendar_missed", "events" to 1L))
        assertEquals("Erinnerung aufgegeben · Sitzung läuft", one("calendar_gave_up", "why" to "session_busy"))
        assertEquals("Marker · 50 Drücke, Taste 1", one("marker", "text" to "50 Drücke, Taste 1", "origin" to "screen"))
        assertEquals("Marker · klingt wieder normal", one("marker", "text" to "surroundings_normal"))
        assertEquals("Hörgerät gewählt", one("hearing_aid_selected", "name" to "R-Phonak Hörgerät"))
        assertEquals("Shelly angelernt", one("shelly_enrolled"))
        assertEquals("Shelly vergessen", one("shelly_forgotten"))
        assertEquals("App gestartet · Build 24", one("process_start", "versionCode" to 24L))
        assertEquals("App gestartet", one("process_start"))
    }

    @Test
    fun `the list of types the screen understands is written down`() {
        assertEquals(
            setOf(
                "tap_intent", "shelly_press", "session_link_up", "session_end", "session_refused", "announce_end",
                "announce_skipped", "calendar_missed", "calendar_gave_up", "marker", "hearing_aid_selected",
                "shelly_enrolled", "shelly_forgotten", "process_start",
            ),
            Recent.TYPES,
        )
        // every type on the list gives a line, also with no fields at all
        Recent.TYPES.forEach { type -> assertTrue(one(type) != null, type) }
    }
}
