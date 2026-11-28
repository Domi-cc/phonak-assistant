package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.screen.JournalLines.Kind
import io.github.domicc.lara.core.screen.Records.at
import io.github.domicc.lara.core.screen.Records.record
import io.github.domicc.lara.core.screen.Records.zone
import kotlin.test.Test
import kotlin.test.assertEquals

class JournalLinesTest {

    private fun line(type: String, vararg fields: Pair<String, Any?>) = JournalLines.of(record(at(14, 2, 11) + 482, type, *fields), zone)

    private fun kind(type: String, vararg fields: Pair<String, Any?>) = line(type, *fields).kind

    /** An address for the test: the placeholder the other tests use, with an end of its own. */
    private fun invented(end: String) = "AA:BB:CC:DD:$end"

    @Test
    fun `a record as it is written - time with milliseconds, type, fields`() {
        assertEquals(
            JournalLines.Line("14:02:11.482", "session_link_up", "ms=744  method=voice_recognition", Kind.PLAIN),
            line("session_link_up", "ms" to 744L, "method" to "voice_recognition"),
        )
        assertEquals(JournalLines.Line("14:02:11.482", "tap_intent", "", Kind.PLAIN), line("tap_intent"))
    }

    @Test
    fun `the state of the phone stands before the fields`() {
        val dark = JournalRecord(at(16, 15, 31), 1, 1, "session_link_up", mapOf("ms" to 744L), mapOf("screenOn" to false, "locked" to true, "doze" to true))
        assertEquals("·dunkel ·gesperrt ·Doze  ms=744", JournalLines.of(dark, zone).fields)
        val awake = dark.copy(fields = emptyMap(), ctx = mapOf("screenOn" to true, "locked" to true, "doze" to false))
        assertEquals("·gesperrt", JournalLines.of(awake, zone).fields)
    }

    @Test
    fun `addresses are shortened, like every address on the screen`() {
        assertEquals(
            "address=…3A:7F  replaced=…11:22  name=Shelly",
            line("shelly_enrolled", "address" to invented("3A:7F"), "replaced" to invented("11:22"), "name" to "Shelly").fields,
        )
        assertEquals("address=null", line("shelly_forgotten", "address" to null).fields)
    }

    @Test
    fun `the owner's own notes are marked`() {
        assertEquals(Kind.MARKER, kind("marker", "text" to "surroundings_normal", "origin" to "screen"))
    }

    @Test
    fun `a failure or a loss is marked by the name of the record`() {
        for (type in listOf(
            "session_refused", "announce_error", "link_timeout", "hfp_proxy_lost", "assistant_unbound", "journal_share_failed",
            "input_dropped", "scan_rejected", "calendar_gave_up", "calendar_unreadable", "key_unhandled",
            "listener_no_scan", "calendar_no_permission", "calendar_missed", "aid_voice_link_stuck",
        )) {
            assertEquals(Kind.BAD, kind(type), type)
        }
        // a scan that is skipped because no remote is enrolled is routine
        assertEquals(Kind.PLAIN, kind("scan_skipped", "why" to "no_remote"))
    }

    @Test
    fun `an announcement that was skipped is marked as skipped, not as a failure`() {
        // the hearing aid in its charger at the full hour: amber here, as in the answer line under a button
        assertEquals(Kind.SKIPPED, kind("announce_skipped", "reason" to "hourly", "why" to "hearing_aid_not_connected"))
        assertEquals(Kind.SKIPPED, kind("calendar_test_skipped", "origin" to "screen", "why" to "session_busy"))
        // one that names a problem is a failure all the same
        assertEquals(Kind.BAD, kind("announce_skipped", "why" to "x", "problem" to "y"))
    }

    @Test
    fun `a session or an announcement that did not end well is marked`() {
        assertEquals(Kind.PLAIN, kind("session_end", "result" to "ok"))
        assertEquals(Kind.BAD, kind("session_end", "result" to "cancelled"))
        assertEquals(Kind.PLAIN, kind("announce_end", "result" to "ok"))
        assertEquals(Kind.BAD, kind("announce_end", "result" to "output_lost"))
    }

    @Test
    fun `a loudness sample that gave way to a newer one is neither failure nor loss`() {
        assertEquals(Kind.PLAIN, kind("announce_skipped", "why" to "superseded"))
        assertEquals(Kind.PLAIN, kind("announce_end", "result" to "superseded"))
    }

    @Test
    fun `a volume that Android did not take or that is not back is marked`() {
        assertEquals(Kind.BAD, kind("announce_volume", "action" to "refused"))
        assertEquals(Kind.PLAIN, kind("announce_volume", "action" to "set"))
        for (result in listOf("restore_refused", "deferred_route", "deferred_going_away", "left_muted", "error")) {
            assertEquals(Kind.BAD, kind("announce_volume_restore", "result" to result), result)
        }
        assertEquals(Kind.PLAIN, kind("announce_volume_restore", "result" to "restored"))
        assertEquals(Kind.BAD, kind("volume_state", "leftover" to "restore_refused"))
        assertEquals(Kind.PLAIN, kind("volume_state", "leftover" to null))
        assertEquals(Kind.BAD, kind("volume_slider", "result" to "refused"))
    }

    @Test
    fun `a record that names a problem or a lost event is marked`() {
        assertEquals(Kind.BAD, kind("fg_event", "problem" to "short_packet"))
        assertEquals(Kind.BAD, kind("shelly_press", "button" to 1L, "missedBefore" to 2L))
        assertEquals(Kind.BAD, kind("shelly_burst", "missed" to 1))
        assertEquals(Kind.PLAIN, kind("shelly_press", "button" to 1L, "missedBefore" to 0L))
    }

    @Test
    fun `the newest record stands on top`() {
        val lines = JournalLines.newestFirst(listOf(record(at(14, 0), "announce_start"), record(at(14, 0, 2), "announce_end", "result" to "ok")), zone)
        assertEquals(listOf("announce_end", "announce_start"), lines.map { it.type })
    }
}
