package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.announce.AnnounceVolumeRules
import io.github.domicc.lara.core.announce.VolumeReport
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.screen.Records.at
import io.github.domicc.lara.core.screen.Records.elapsed
import io.github.domicc.lara.core.screen.Records.record
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AnswersTest {

    /** The moment of the press, on both clocks. */
    private val pressed = at(14, 2)
    private val since = Pressed(elapsed(pressed), pressed)

    private fun announcement(reason: String, vararg records: JournalRecord) = Answers.announcement(reason, since, records.toList())

    // ---- an announcement

    @Test
    fun `nothing in the journal yet - no answer yet`() {
        assertNull(announcement("screen"))
        // what was before the press is not its answer
        assertNull(announcement("screen", record(at(14, 1, 50), "announce_end", "reason" to "screen", "result" to "ok")))
    }

    @Test
    fun `an announcement that is being spoken`() {
        assertEquals(
            Answer("Lara spricht …", at(14, 2, 1), Level.OK),
            announcement("screen", record(at(14, 2, 1), "announce_start", "reason" to "screen", "text" to "14 Uhr 2")),
        )
    }

    @Test
    fun `an announcement that was spoken to its end`() {
        assertEquals(
            Answer("Gesprochen", at(14, 2, 4), Level.OK),
            announcement(
                "screen",
                record(at(14, 2, 1), "announce_start", "reason" to "screen", "text" to "14 Uhr 2"),
                record(at(14, 2, 2), "announce_speaking", "reason" to "screen"),
                record(at(14, 2, 4), "announce_end", "reason" to "screen", "result" to "ok"),
            ),
        )
    }

    @Test
    fun `a skipped announcement is amber and says why`() {
        assertEquals(
            Answer("Übersprungen · Hörgerät nicht verbunden", at(14, 2, 2), Level.ATTENTION),
            announcement("screen", record(at(14, 2, 2), "announce_skipped", "reason" to "screen", "why" to "hearing_aid_not_connected")),
        )
        assertEquals(
            "Übersprungen · Sitzung läuft",
            announcement("screen", record(at(14, 2, 2), "announce_skipped", "reason" to "screen", "why" to "session_busy"))?.text,
        )
    }

    @Test
    fun `an announcement that was cut off or failed is red`() {
        assertEquals(
            Answer("Abgebrochen · Hörgerät ist nicht mehr der Tonausgang", at(14, 2, 3), Level.FAULT),
            announcement(
                "screen",
                record(at(14, 2, 1), "announce_start", "reason" to "screen"),
                record(at(14, 2, 3), "announce_end", "reason" to "screen", "result" to "output_lost"),
            ),
        )
        assertEquals(
            Answer("Fehlgeschlagen · siehe Protokoll unter Debug", at(14, 2, 3), Level.FAULT),
            announcement("screen", record(at(14, 2, 3), "announce_error", "reason" to "screen", "exception" to "x")),
        )
    }

    @Test
    fun `only the lines of this button's reason count`() {
        assertNull(announcement("screen", record(at(14, 2, 3), "announce_end", "reason" to "hourly", "result" to "ok")))
        assertEquals(
            "Gesprochen",
            announcement(
                "screen",
                record(at(14, 2, 3), "announce_end", "reason" to "screen", "result" to "ok"),
                record(at(14, 2, 5), "announce_skipped", "reason" to "hourly", "why" to "session_busy"),
            )?.text,
        )
    }

    @Test
    fun `a second press is answered by its own lines`() {
        val lines = listOf(
            record(at(14, 2, 3), "announce_skipped", "reason" to "screen", "why" to "session_busy"),
            record(at(14, 3, 1), "announce_start", "reason" to "screen"),
        )
        assertEquals("Lara spricht …", Answers.announcement("screen", since, lines)?.text)
        assertEquals("Lara spricht …", Answers.announcement("screen", Pressed(elapsed(at(14, 3)), at(14, 3)), lines)?.text)
    }

    @Test
    fun `the silence test is played, not spoken`() {
        assertEquals(
            "Stille läuft …",
            announcement("screen_silence", record(at(14, 2, 1), "announce_start", "reason" to "screen_silence", "silence" to true))?.text,
        )
        assertEquals(
            Answer("Stille gespielt", at(14, 2, 6), Level.OK),
            announcement(
                "screen_silence",
                record(at(14, 2, 6), "announce_end", "reason" to "screen_silence", "silence" to true, "result" to "ok"),
            ),
        )
    }

    @Test
    fun `a sample that gave way to a newer one is neither skipped nor failed`() {
        assertEquals(
            Answer("Von einer neueren Probe abgelöst", at(14, 2, 2), Level.OFF),
            announcement("volume_sample", record(at(14, 2, 2), "announce_skipped", "reason" to "volume_sample", "why" to "superseded")),
        )
        assertEquals(
            Level.OFF,
            announcement("volume_sample", record(at(14, 2, 2), "announce_end", "reason" to "volume_sample", "result" to "superseded"))?.level,
        )
    }

    // ---- "Erinnerung testen"

    @Test
    fun `the rehearsal of a reminder - spoken with the next appointment`() {
        val lines = listOf(
            record(at(14, 2, 1), "calendar_test", "origin" to "screen", "kind" to "rehearsal", "events" to 1L, "sample" to false),
            record(at(14, 2, 2), "announce_start", "reason" to "calendar_rehearsal", "textLength" to 23L),
        )
        assertEquals(Answer("Lara spricht …", at(14, 2, 2), Level.OK), Answers.rehearsal(since, lines))
        val ended = lines + record(at(14, 2, 5), "announce_end", "reason" to "calendar_rehearsal", "result" to "ok")
        assertEquals(Answer("Gesprochen", at(14, 2, 5), Level.OK), Answers.rehearsal(since, ended))
    }

    @Test
    fun `the rehearsal says when it used the sample title, and why`() {
        fun spoken(why: String?) = Answers.rehearsal(
            since,
            listOf(
                record(at(14, 2, 1), "calendar_test", "kind" to "rehearsal", "events" to 0L, "sample" to true, "sampleWhy" to why),
                record(at(14, 2, 5), "announce_end", "reason" to "calendar_rehearsal", "result" to "ok"),
            ),
        )?.text
        assertEquals("Gesprochen · mit „Beispieltermin“ · kein Termin in den nächsten 24 Stunden", spoken("no_event"))
        assertEquals("Gesprochen · mit „Beispieltermin“ · Termine ansagen ist aus", spoken("switched_off"))
        assertEquals("Gesprochen · mit „Beispieltermin“ · Kalender-Berechtigung fehlt", spoken("no_permission"))
        assertEquals("Gesprochen · mit „Beispieltermin“ · Kalender nicht lesbar", spoken("unreadable"))
        assertEquals("Gesprochen · mit „Beispieltermin“", spoken(null))
    }

    @Test
    fun `the rehearsal is held back by a session or a call`() {
        assertEquals(
            Answer("Übersprungen · Sitzung läuft", at(14, 2, 1), Level.ATTENTION),
            Answers.rehearsal(since, listOf(record(at(14, 2, 1), "calendar_test_skipped", "kind" to "rehearsal", "why" to "session_busy"))),
        )
        assertEquals(
            "Übersprungen · Telefonat",
            Answers.rehearsal(since, listOf(record(at(14, 2, 1), "calendar_test_skipped", "kind" to "rehearsal", "why" to "phone_call")))?.text,
        )
        // the other test button's line is not this one's
        assertNull(Answers.rehearsal(since, listOf(record(at(14, 2, 1), "calendar_test_skipped", "why" to "switched_off"))))
    }

    @Test
    fun `the rehearsal that the announcer skipped`() {
        assertEquals(
            Answer("Übersprungen · Hörgerät nicht verbunden", at(14, 2, 2), Level.ATTENTION),
            Answers.rehearsal(
                since,
                listOf(
                    record(at(14, 2, 1), "calendar_test", "kind" to "rehearsal", "sample" to true, "sampleWhy" to "no_event"),
                    record(at(14, 2, 2), "announce_skipped", "reason" to "calendar_rehearsal", "why" to "hearing_aid_not_connected"),
                ),
            ),
        )
    }

    @Test
    fun `a rehearsal that could not get as far as speaking`() {
        assertEquals(
            Answer("Fehlgeschlagen · siehe Protokoll unter Debug", at(14, 2, 1), Level.FAULT),
            Answers.rehearsal(since, listOf(record(at(14, 2, 1), "calendar_plan_error", "reason" to "rehearsal", "exception" to "X"))),
        )
    }

    // ---- "Nächsten Termin jetzt ansagen"

    @Test
    fun `the next appointment - spoken, or that there is none`() {
        assertEquals(
            "Gesprochen",
            Answers.nextEvent(
                since,
                listOf(
                    record(at(14, 2, 1), "calendar_test", "origin" to "screen", "events" to 1L),
                    record(at(14, 2, 5), "announce_end", "reason" to "calendar_test", "result" to "ok"),
                ),
            )?.text,
        )
        assertEquals(
            "Gesprochen · kein Termin in den nächsten 24 Stunden",
            Answers.nextEvent(
                since,
                listOf(
                    record(at(14, 2, 1), "calendar_test", "origin" to "screen", "events" to 0L),
                    record(at(14, 2, 5), "announce_end", "reason" to "calendar_test", "result" to "ok"),
                ),
            )?.text,
        )
    }

    @Test
    fun `the next appointment - skipped before the calendar was read`() {
        assertEquals(
            Answer("Übersprungen · Kalender-Berechtigung fehlt", at(14, 2, 1), Level.ATTENTION),
            Answers.nextEvent(since, listOf(record(at(14, 2, 1), "calendar_test_skipped", "origin" to "screen", "why" to "no_permission"))),
        )
        // the rehearsal's line is not this button's
        assertNull(Answers.nextEvent(since, listOf(record(at(14, 2, 1), "calendar_test_skipped", "kind" to "rehearsal", "why" to "session_busy"))))
        assertEquals(
            Level.FAULT,
            Answers.nextEvent(since, listOf(record(at(14, 2, 1), "calendar_plan_error", "reason" to "test", "exception" to "X")))?.level,
        )
    }

    // ---- a session started from the screen

    @Test
    fun `a session - opening, open, over`() {
        val lines = listOf(
            record(at(14, 2, 0), "input_routed", "origin" to "screen", "route" to "start_echo"),
            record(at(14, 2, 0), "session_start", "trigger" to "screen"),
        )
        assertEquals(Answer("Sitzung wird geöffnet …", at(14, 2, 0), Level.OK), Answers.session(since, lines))
        val up = lines + record(at(14, 2, 1), "session_link_up", "trigger" to "screen", "ms" to 700L)
        assertEquals(Answer("Sitzung läuft", at(14, 2, 1), Level.OK), Answers.session(since, up))
        val over = up + record(at(14, 2, 14), "session_end", "trigger" to "screen", "result" to "ok")
        assertEquals(Answer("Sitzung beendet", at(14, 2, 14), Level.OK), Answers.session(since, over))
    }

    @Test
    fun `a session that was turned down`() {
        assertEquals(
            Answer("Übersprungen · Sitzung läuft", at(14, 2, 0), Level.ATTENTION),
            Answers.session(since, listOf(record(at(14, 2, 0), "session_busy", "trigger" to "screen"))),
        )
        assertEquals(
            Answer("Von Android abgelehnt", at(14, 2, 0), Level.FAULT),
            Answers.session(since, listOf(record(at(14, 2, 0), "session_refused", "trigger" to "screen", "where" to "startForeground"))),
        )
    }

    @Test
    fun `a session that failed, and one that was ended from outside`() {
        assertEquals(
            Answer("Fehlgeschlagen · keine Verbindung zum Hörgerät", at(14, 2, 6), Level.FAULT),
            Answers.session(since, listOf(record(at(14, 2, 6), "session_end", "trigger" to "screen", "result" to "link_timeout"))),
        )
        assertEquals(
            Answer("Sitzung abgebrochen", at(14, 2, 6), Level.ATTENTION),
            Answers.session(since, listOf(record(at(14, 2, 6), "session_end", "trigger" to "screen", "result" to "cancelled"))),
        )
    }

    @Test
    fun `an echo test asked for during a session runs inside it`() {
        val lines = listOf(record(at(14, 2, 0), "input_routed", "origin" to "screen", "route" to "to_session", "program" to "echo"))
        assertEquals(Answer("Läuft in der offenen Sitzung", at(14, 2, 0), Level.OK), Answers.session(since, lines))
        // a request that starts a session is answered by the session's own lines
        assertNull(Answers.session(since, listOf(record(at(14, 2, 0), "input_routed", "origin" to "screen", "route" to "start_echo"))))
        // and a press of the remote that went to the session is not the button's answer
        assertNull(Answers.session(since, listOf(record(at(14, 2, 0), "input_routed", "origin" to "shelly", "route" to "to_session"))))
    }

    @Test
    fun `a session of another trigger is not the button's answer`() {
        assertNull(Answers.session(since, listOf(record(at(14, 2, 6), "session_end", "trigger" to "tap", "result" to "ok"))))
        assertEquals(
            "Sitzung beendet",
            Answers.session(since, listOf(record(at(14, 2, 6), "session_end", "trigger" to "adb", "result" to "ok")), trigger = "adb")?.text,
        )
    }

    // ---- a marker

    @Test
    fun `a marker is answered when it is in the journal`() {
        assertNull(Answers.marker(since, emptyList()))
        assertEquals(
            Answer("Notiert", at(14, 2, 0), Level.OK),
            Answers.marker(since, listOf(record(at(14, 2, 0), "marker", "text" to "surroundings_normal", "origin" to "screen"))),
        )
        assertNull(Answers.marker(since, listOf(record(at(14, 2, 0), "marker", "text" to "x", "origin" to "adb"))))
    }

    @Test
    fun `the two markers of the screen are told apart`() {
        val normal = record(at(14, 2, 0), "marker", "text" to "surroundings_normal", "origin" to "screen")
        val written = record(at(14, 2, 30), "marker", "text" to "ab jetzt Ruhe", "origin" to "screen")
        // "Klingt wieder normal" is not answered by the note that was written after it
        assertEquals(Answer("Notiert", at(14, 2, 0), Level.OK), Answers.marker(since, listOf(normal, written), surroundings = true))
        assertNull(Answers.marker(since, listOf(written), surroundings = true))
        // and "Schreiben" not by the press on "Klingt wieder normal"
        assertEquals(Answer("Notiert", at(14, 2, 30), Level.OK), Answers.marker(since, listOf(written, normal.copy(elapsedMs = written.elapsedMs + 1)), surroundings = false))
        assertNull(Answers.marker(since, listOf(normal), surroundings = false))
    }

    // ---- the line under the loudness slider

    @Test
    fun `the slider - what the release itself said stands at once, in amber`() {
        assertEquals(
            Answer("Gerade läuft eine Ansage. Bitte danach noch einmal.", pressed, Level.ATTENTION),
            Answers.slider("Gerade läuft eine Ansage. Bitte danach noch einmal.", null, since, emptyList()),
        )
    }

    @Test
    fun `the slider - nothing until the journal has the sample, then that it runs, then what became of it`() {
        assertNull(Answers.slider(null, null, since, emptyList()))
        // an older sample is not this one's answer
        val before = record(at(14, 1, 50), "announce_start", "reason" to "volume_sample", "text" to "Lautstärke Stufe 12")
        assertNull(Answers.slider(null, null, since, listOf(before)))
        val started = listOf(before, record(at(14, 2, 1), "announce_start", "reason" to "volume_sample", "text" to "Lautstärke Stufe 18"))
        assertEquals(Answer("Probe läuft …", at(14, 2, 1), Level.OK), Answers.slider(null, null, since, started))
        val ended = started + record(at(14, 2, 4), "announce_end", "reason" to "volume_sample", "result" to "ok")
        val report = VolumeReport("volume_sample", action = AnnounceVolumeRules.Action.SET, step = 18)
        assertEquals(Answer("Gespielt mit Stufe 18", at(14, 2, 4), Level.OK), Answers.slider(null, report, since, ended))
    }

    @Test
    fun `the slider - a sample that was not played says why, without waiting for more`() {
        val skipped = listOf(record(at(14, 2, 1), "announce_skipped", "reason" to "volume_sample", "why" to "hearing_aid_not_connected"))
        val report = VolumeReport("volume_sample", notPlayed = "hearing_aid_not_connected")
        assertEquals(
            Answer("Nicht gespielt: Das Hörgerät ist gerade nicht der Tonausgang.", at(14, 2, 1), Level.ATTENTION),
            Answers.slider(null, report, since, skipped),
        )
        // the journal has the line a moment before the report: nothing is claimed in between
        assertNull(Answers.slider(null, null, since, skipped))
    }

    @Test
    fun `the slider - the report of an earlier visit is shown without a press`() {
        val report = VolumeReport("volume_sample", action = AnnounceVolumeRules.Action.SET, step = 18)
        val lines = listOf(record(at(13, 0, 4), "announce_end", "reason" to "volume_sample", "result" to "ok"))
        assertEquals(Answer("Gespielt mit Stufe 18", at(13, 0, 4), Level.OK), Answers.slider(null, report, null, lines))
        assertNull(Answers.slider(null, VolumeReport("hourly", step = 18), null, lines))
    }

    // ---- the loudness sample

    @Test
    fun `the sample - the line of the announce volume's report with its level`() {
        val played = VolumeReport("volume_sample", action = AnnounceVolumeRules.Action.SET, step = 18)
        assertEquals(Answer("Gespielt mit Stufe 18", null, Level.OK), Answers.sample(played, since, emptyList()))
        val notPlayed = VolumeReport("volume_sample", notPlayed = "hearing_aid_not_connected")
        assertEquals(
            Answer("Nicht gespielt: Das Hörgerät ist gerade nicht der Tonausgang.", null, Level.ATTENTION),
            Answers.sample(notPlayed, since, emptyList()),
        )
        val cutOff = VolumeReport("volume_sample", action = AnnounceVolumeRules.Action.SET, step = 18, ended = "output_lost")
        assertEquals(Level.FAULT, Answers.sample(cutOff, since, emptyList())?.level)
    }

    @Test
    fun `the sample - a step Android did not take is worth a look`() {
        val refused = VolumeReport("volume_sample", action = AnnounceVolumeRules.Action.REFUSED, why = AnnounceVolumeRules.Why.DND, step = 12)
        val answer = Answers.sample(refused, since, emptyList())
        assertEquals(Level.ATTENTION, answer?.level)
        assertEquals("Android hat die Änderung nicht übernommen (Bitte nicht stören). Gespielt mit Stufe 12.", answer?.text)
    }

    @Test
    fun `the sample - the time is the one of its last line in the journal`() {
        val played = VolumeReport("volume_sample", action = AnnounceVolumeRules.Action.SET, step = 18)
        val lines = listOf(
            record(at(14, 1, 0), "announce_end", "reason" to "volume_sample", "result" to "ok"),
            record(at(14, 2, 3), "announce_end", "reason" to "volume_sample", "result" to "ok"),
            record(at(14, 2, 4), "announce_end", "reason" to "hourly", "result" to "ok"),
        )
        assertEquals(at(14, 2, 3), Answers.sample(played, since, lines)?.atMs)
    }

    @Test
    fun `the sample - no report, a report of something else or a superseded one give no line`() {
        assertNull(Answers.sample(null, since, emptyList()))
        assertNull(Answers.sample(VolumeReport("hourly", step = 18), since, emptyList()))
        assertNull(Answers.sample(VolumeReport("volume_sample", notPlayed = "superseded"), since, emptyList()))
    }

    // ---- the calendar that cannot be read

    @Test
    fun `the next appointment - failed, because the calendar could not be read`() {
        // the app says nothing then and writes only the reader's line
        assertEquals(
            Answer("Fehlgeschlagen · Kalender nicht lesbar", at(14, 2, 5), Level.FAULT),
            Answers.nextEvent(since, listOf(record(at(14, 2, 5), "calendar_provider_error", "what" to "instances", "why" to "timeout"))),
        )
        // a rehearsal goes on with its sample title
        assertNull(Answers.rehearsal(since, listOf(record(at(14, 2, 5), "calendar_provider_error", "what" to "instances", "why" to "timeout"))))
    }

    // ---- records of before the phone was started

    /** A record of this morning, before a restart of the phone: older on the wall clock, with a larger elapsed time. */
    private fun earlierBoot(type: String, vararg fields: Pair<String, Any?>) =
        record(at(9, 30), type, *fields).copy(elapsedMs = since.elapsedMs + 900_000_000, uptimeMs = since.elapsedMs + 900_000_000)

    @Test
    fun `a record of before the last start of the phone answers no press`() {
        assertNull(Answers.announcement("screen_silence", since, listOf(earlierBoot("announce_end", "reason" to "screen_silence", "result" to "output_lost"))))
        assertNull(Answers.session(since, listOf(earlierBoot("session_end", "trigger" to "screen", "result" to "no_hfp_proxy"))))
        assertNull(Answers.marker(since, listOf(earlierBoot("marker", "text" to "x", "origin" to "screen"))))
        assertNull(Answers.rehearsal(since, listOf(earlierBoot("calendar_test_skipped", "kind" to "rehearsal", "why" to "session_busy"))))
        assertNull(Answers.nextEvent(since, listOf(earlierBoot("calendar_provider_error", "why" to "timeout"))))
        assertNull(Answers.slider(null, null, since, listOf(earlierBoot("announce_start", "reason" to "volume_sample"))))
    }

    @Test
    fun `a wall clock that was set back a little hides no answer`() {
        val line = record(pressed - 1_000, "marker", "text" to "x", "origin" to "screen").copy(elapsedMs = since.elapsedMs + 200)
        assertEquals("Notiert", Answers.marker(since, listOf(line))?.text)
    }

    // ---- one line for two buttons

    @Test
    fun `one line for two buttons answers the one pressed last`() {
        val early = Pressed(since.elapsedMs - 5_000, pressed - 5_000)
        val a = Answer("a", null, Level.OK)
        val b = Answer("b", null, Level.OK)
        assertEquals(a, Answers.later(since, { a }, early, { b }))
        assertEquals(b, Answers.later(early, { a }, since, { b }))
        assertEquals(a, Answers.later(since, { a }, null, { b }))
        assertEquals(b, Answers.later(null, { a }, since, { b }))
        assertNull(Answers.later(null, { a }, null, { b }))
        // nothing in the journal yet about the later press: no answer, not the older one's
        assertNull(Answers.later(since, { null }, early, { b }))
    }
}
