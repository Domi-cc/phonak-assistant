package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.announce.AnnounceTexts
import io.github.domicc.lara.core.announce.AnnounceVolumeRules
import io.github.domicc.lara.core.announce.VolumeReport
import io.github.domicc.lara.core.input.Route
import io.github.domicc.lara.core.journal.JournalNames
import io.github.domicc.lara.core.journal.JournalRecord

/**
 * What became of a press on a button, for the line under that button.
 *
 * @param text what happened ("Gesprochen", "Übersprungen · Sitzung läuft")
 * @param atMs when, on the wall clock; null if the journal has no line for it
 * @param level [Level.ATTENTION] for something that was skipped, [Level.FAULT] for something
 * that failed or was cut off, [Level.OFF] for something that only gave way to a newer press
 */
data class Answer(val text: String, val atMs: Long?, val level: Level)

/**
 * The moment the owner used a control that is answered by a line, on both clocks. The screen
 * notes it at the press, before the call that carries the press out.
 *
 * Both clocks, because the journal's newest records can be older than the last start of the
 * phone: `elapsedMs` begins anew at every start, so a record of yesterday evening can carry a
 * larger one than a press of this morning. Such a record is older on the wall clock.
 *
 * @param elapsedMs on the clock of the journal's `elapsedMs`
 * @param wallMs on the wall clock
 */
data class Pressed(val elapsedMs: Long, val wallMs: Long) {

    /** [record] was written after this press, so it can be its answer. */
    fun before(record: JournalRecord): Boolean = record.elapsedMs >= elapsedMs && record.wallMs >= wallMs - CLOCK_SLACK_MS

    private companion object {
        /** What the wall clock may be set back between a press and its record without hiding the answer. */
        const val CLOCK_SLACK_MS = 2_000L
    }
}

/**
 * The answer lines: what a button that makes Lara speak or opens a session led to, read
 * from the journal's records that are newer than the press. A press is never answered by
 * sound alone, and never by a line of an earlier press.
 *
 * Every function takes the moment of the press ([Pressed]) and the journal's newest records,
 * oldest first, and returns null as long as the journal has nothing about that press.
 *
 * The names of the records and of their fields are written out here and where the app writes
 * them (`audio`, `input`, `calendar`, `announce`); only the reasons of the announcements are
 * shared constants ([JournalNames]). A record that is renamed there makes its answer go quiet
 * with every test green: the tests feed these functions with records of their own.
 */
object Answers {

    private const val SPEAKING = "Lara spricht …"
    private const val SPOKEN = "Gesprochen"
    private const val FAILED = "Fehlgeschlagen · " + ScreenWords.IN_THE_JOURNAL

    /**
     * An announcement asked for with [reason]: "Ansage jetzt" (`screen`), the silence test
     * (`screen_silence`), or any other caller of the announcer.
     */
    fun announcement(reason: String, since: Pressed, records: List<JournalRecord>): Answer? {
        val last = records.lastOrNull { since.before(it) && it.fields["reason"] == reason && it.type in ANNOUNCEMENT }
            ?: return null
        val silence = last.fields["silence"] == true || reason == Spoken.SILENCE
        return when (last.type) {
            Spoken.START -> Answer(if (silence) "Stille läuft …" else SPEAKING, last.wallMs, Level.OK)
            Spoken.SKIPPED -> when (val why = last.fields["why"] as? String) {
                Spoken.SUPERSEDED -> Answer(GAVE_WAY, last.wallMs, Level.OFF)
                else -> Answer("Übersprungen · " + ScreenWords.why(why), last.wallMs, Level.ATTENTION)
            }
            Spoken.END -> when (val result = last.fields[JournalNames.RESULT] as? String) {
                null, JournalNames.RESULT_OK -> Answer(if (silence) "Stille gespielt" else SPOKEN, last.wallMs, Level.OK)
                Spoken.SUPERSEDED -> Answer(GAVE_WAY, last.wallMs, Level.OFF)
                else -> Answer("Abgebrochen · " + ScreenWords.why(result), last.wallMs, Level.FAULT)
            }
            else -> Answer(FAILED, last.wallMs, Level.FAULT)
        }
    }

    /**
     * "Erinnerung testen": held back by a session or a call before anything was read, or
     * handed to the announcer, and then with the note that the sample title was used and why.
     */
    fun rehearsal(since: Pressed, records: List<JournalRecord>): Answer? {
        val mine = records.filter(since::before)
        val spoken = announcement(Spoken.REHEARSAL, since, records)
        val asked = mine.lastOrNull { it.type == CALENDAR_TEST && it.fields["kind"] == REHEARSAL }
        if (spoken != null) {
            if (spoken.text != SPOKEN || asked?.fields?.get("sample") != true) return spoken
            val why = when (asked.fields["sampleWhy"]) {
                "no_event" -> NO_EVENT
                "unreadable" -> "Kalender nicht lesbar"
                null -> null
                else -> ScreenWords.why(asked.fields["sampleWhy"] as? String)
            }
            return spoken.copy(text = listOfNotNull(SPOKEN, "mit „Beispieltermin“", why).joinToString(" · "))
        }
        return beforeSpeaking(mine, rehearsal = true)
    }

    /**
     * "Nächsten Termin jetzt ansagen": skipped, or spoken (and then also when it said that
     * there is none), or failed because the calendar could not be read: then the app says
     * nothing and writes only the reader's line.
     */
    fun nextEvent(since: Pressed, records: List<JournalRecord>): Answer? {
        val mine = records.filter(since::before)
        val spoken = announcement(Spoken.NEXT_EVENT, since, records)
        if (spoken != null) {
            val asked = mine.lastOrNull { it.type == CALENDAR_TEST && it.fields["kind"] == null }
            val none = (asked?.fields?.get("events") as? Number)?.toInt() == 0
            return if (spoken.text == SPOKEN && none) spoken.copy(text = "$SPOKEN · $NO_EVENT") else spoken
        }
        return beforeSpeaking(mine, rehearsal = false)
    }

    /** What the calendar's two test buttons journal when they do not get as far as the announcer. */
    private fun beforeSpeaking(mine: List<JournalRecord>, rehearsal: Boolean): Answer? {
        val last = mine.lastOrNull {
            when (it.type) {
                "calendar_test_skipped" -> (it.fields["kind"] == REHEARSAL) == rehearsal
                "calendar_plan_error" -> it.fields["reason"] == if (rehearsal) REHEARSAL else "test"
                // a rehearsal goes on with its sample title when the calendar cannot be read
                PROVIDER_ERROR -> !rehearsal
                else -> false
            }
        } ?: return null
        return when (last.type) {
            "calendar_plan_error" -> Answer(FAILED, last.wallMs, Level.FAULT)
            PROVIDER_ERROR -> Answer("Fehlgeschlagen · Kalender nicht lesbar", last.wallMs, Level.FAULT)
            else -> Answer("Übersprungen · " + ScreenWords.why(last.fields["why"] as? String), last.wallMs, Level.ATTENTION)
        }
    }

    /**
     * A session asked for from the screen: on its way, open, over, or turned down. An echo
     * test asked for while a session is open is run inside it.
     *
     * @param trigger what the journal's session lines carry as `trigger` for this button
     */
    fun session(since: Pressed, records: List<JournalRecord>, trigger: String = "screen"): Answer? {
        val last = records.lastOrNull {
            since.before(it) && when (it.type) {
                // an echo test asked for while a session is open runs inside that session
                ROUTED -> it.fields["origin"] == trigger && it.fields["route"] == Route.TO_SESSION.word
                else -> it.fields["trigger"] == trigger && it.type in SESSION
            }
        } ?: return null
        return when (last.type) {
            ROUTED -> Answer("Läuft in der offenen Sitzung", last.wallMs, Level.OK)
            Recent.SESSION_START -> Answer("Sitzung wird geöffnet …", last.wallMs, Level.OK)
            Recent.LINK_UP -> Answer("Sitzung läuft", last.wallMs, Level.OK)
            "session_busy" -> Answer("Übersprungen · " + ScreenWords.why("session_busy"), last.wallMs, Level.ATTENTION)
            JournalNames.SESSION_REFUSED -> Answer("Von Android abgelehnt", last.wallMs, Level.FAULT)
            else -> when (val result = last.fields[JournalNames.RESULT] as? String) {
                JournalNames.RESULT_OK -> Answer("Sitzung beendet", last.wallMs, Level.OK)
                // a second tap, a lost link, another app's sound
                JournalNames.RESULT_CANCELLED -> Answer("Sitzung abgebrochen", last.wallMs, Level.ATTENTION)
                else -> Answer("Fehlgeschlagen · " + ScreenWords.why(result), last.wallMs, Level.FAULT)
            }
        }
    }

    /**
     * A marker written from the screen: it is in the journal.
     *
     * @param surroundings true for the marker of "Klingt wieder normal", false for a note the
     * owner typed, null for either. The two have a button each, and each its own answer.
     */
    fun marker(since: Pressed, records: List<JournalRecord>, surroundings: Boolean? = null): Answer? =
        records.lastOrNull {
            since.before(it) && it.type == JournalLines.MARKER && it.fields["origin"] == "screen" &&
                (surroundings == null || (it.fields["text"] == SURROUNDINGS_NORMAL) == surroundings)
        }?.let { Answer("Notiert", it.wallMs, Level.OK) }

    /**
     * The loudness sample after the slider was let go: the line the announce volume's report
     * gives ([AnnounceTexts.afterSample]), with its level, and the time of the sample's last
     * line in the journal.
     *
     * @param report the announce volume's newest report; one about another announcement gives no line
     * @param since when the slider was let go; null for the report of an earlier visit, whose
     * time is then the one of the newest sample in the journal
     */
    fun sample(report: VolumeReport?, since: Pressed?, records: List<JournalRecord>): Answer? {
        if (report == null || report.reason != AnnounceTexts.SAMPLE_REASON) return null
        val text = AnnounceTexts.afterSample(report) ?: return null
        val level = when {
            report.notPlayed != null -> Level.ATTENTION
            report.ended != AnnounceVolumeRules.RESULT_OK -> Level.FAULT
            !report.governsMusic -> Level.ATTENTION
            report.action == AnnounceVolumeRules.Action.REFUSED || report.action == AnnounceVolumeRules.Action.SKIPPED -> Level.ATTENTION
            else -> Level.OK
        }
        val at = records.lastOrNull {
(since == null || since.before(it)) && it.fields["reason"] == AnnounceTexts.SAMPLE_REASON && (it.type == Spoken.END || it.type == Spoken.SKIPPED)
        }
        return Answer(text, at?.wallMs, level)
    }

    /**
     * The line under the loudness slider. A release of the slider either says at once why no
     * sample follows, or a sample follows: then the line says that it runs as soon as the
     * journal has its start, and what became of it once the announce volume has reported.
     *
     * @param said what the release itself answered in place of a sample; null if a sample follows
     * @param since when the slider was let go; null if it was not moved since the screen came
     * up: then the newest report still stands, as it did before
     */
    fun slider(said: String?, report: VolumeReport?, since: Pressed?, records: List<JournalRecord>): Answer? {
        if (said != null) return Answer(said, since?.wallMs, Level.ATTENTION)
        sample(report, since, records)?.let { return it }
        if (since == null) return null
        val last = records.lastOrNull { since.before(it) && it.fields["reason"] == AnnounceTexts.SAMPLE_REASON && it.type in ANNOUNCEMENT }
        return if (last?.type == Spoken.START) Answer("Probe läuft …", last.wallMs, Level.OK) else null
    }

    /**
     * One line that answers two buttons: the answer to the one pressed last. Null if neither
     * was pressed, or the journal has nothing yet about the later press.
     *
     * @param first when the first button was pressed, or null, and what answers it
     * @param second the same for the other button
     */
    fun later(first: Pressed?, toFirst: (Pressed) -> Answer?, second: Pressed?, toSecond: (Pressed) -> Answer?): Answer? = when {
        first != null && (second == null || first.elapsedMs >= second.elapsedMs) -> toFirst(first)
        second != null -> toSecond(second)
        else -> null
    }

    /** The text of the marker that "Klingt wieder normal" writes: the room sounds as before. */
    const val SURROUNDINGS_NORMAL = "surroundings_normal"

    private const val ROUTED = "input_routed"
    private const val GAVE_WAY = "Von einer neueren Probe abgelöst"
    private const val NO_EVENT = "kein Termin in den nächsten 24 Stunden"
    private const val CALENDAR_TEST = "calendar_test"
    private const val PROVIDER_ERROR = "calendar_provider_error"
    private const val REHEARSAL = JournalNames.KIND_REHEARSAL
    private val ANNOUNCEMENT = setOf(Spoken.START, Spoken.END, Spoken.SKIPPED, Spoken.ERROR)
    private val SESSION = setOf(Recent.SESSION_START, Recent.LINK_UP, "session_busy", JournalNames.SESSION_REFUSED, JournalNames.SESSION_END)
}
