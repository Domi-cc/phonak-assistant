package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.announce.AnnounceTexts
import io.github.domicc.lara.core.journal.JournalNames
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.shelly.RemoteWords
import java.time.Instant
import java.time.ZoneId

/**
 * One thing that happened today, in plain German, for the group "Zuletzt" of the start screen.
 *
 * @param time "14:00:02"
 * @param text parts joined by " · "; the first names what it was
 */
data class RecentLine(val atMs: Long, val time: String, val text: String)

/**
 * "Zuletzt": the journal's records as the owner would tell them, not as the measurement
 * writes them. For the measurement there is the journal itself, under Debug.
 *
 * Only what the journal holds is told. The title of an appointment is not in the journal, so
 * a reminder reads "Erinnerung an einen Termin". Records of a type that is not in [TYPES]
 * are skipped, and so are those of other days.
 */
object Recent {

    /** What the group shows while [lines] is empty. */
    const val NOTHING = "Heute ist noch nichts passiert."

    /** The types of journal records that become a line. Everything else is skipped. */
    val TYPES: Set<String> = setOf(
        JournalNames.TAP,
        JournalNames.SHELLY_PRESS,
        LINK_UP,
        JournalNames.SESSION_END,
        JournalNames.SESSION_REFUSED,
        Spoken.END,
        Spoken.SKIPPED,
        "calendar_missed",
        "calendar_gave_up",
        "marker",
        "hearing_aid_selected",
        "shelly_enrolled",
        "shelly_forgotten",
        "process_start",
    )

    /**
     * @param records the journal's newest records, oldest first
     * @param nowMs decides which day is today
     * @return at most [max] lines, the newest first
     */
    fun lines(records: List<JournalRecord>, nowMs: Long, zone: ZoneId, max: Int = 3): List<RecentLine> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val found = ArrayList<RecentLine>()
        for (index in records.indices.reversed()) {
            if (found.size >= max) break
            val record = records[index]
            if (record.type !in TYPES) continue
            if (Instant.ofEpochMilli(record.wallMs).atZone(zone).toLocalDate() != today) continue
            val text = text(records, index) ?: continue
            found += RecentLine(record.wallMs, ScreenWords.timeWithSeconds(record.wallMs, zone), text)
        }
        return found
    }

    private fun text(records: List<JournalRecord>, index: Int): String? {
        val record = records[index]
        val fields = record.fields
        return when (record.type) {
            JournalNames.TAP -> "Tap am Hörgerät"
            JournalNames.SHELLY_PRESS -> join("Shelly", RemoteWords.press(fields["button"], fields["gesture"]))
            LINK_UP -> join("Sitzung offen", (fields["ms"] as? Number)?.let { "Verbindung nach " + ScreenWords.seconds(it.toLong()) })
            JournalNames.SESSION_END -> sessionEnd(records, index)
            JournalNames.SESSION_REFUSED -> "Sitzung · von Android abgelehnt"
            Spoken.END -> Spoken.ended(records, index)
            Spoken.SKIPPED -> Spoken.skipped(record)
            "calendar_missed" -> "Erinnerung verpasst"
            "calendar_gave_up" -> join("Erinnerung aufgegeben", (fields["why"] as? String)?.let(ScreenWords::why))
            "marker" -> join("Marker", marker(fields["text"] as? String))
            "hearing_aid_selected" -> "Hörgerät gewählt"
            "shelly_enrolled" -> "Shelly angelernt"
            "shelly_forgotten" -> "Shelly vergessen"
            "process_start" -> join("App gestartet", (fields["versionCode"] as? Number)?.let { "Build $it" })
            else -> null
        }
    }

    /** How a session ended, with what the lines of that session say about it. */
    private fun sessionEnd(records: List<JournalRecord>, index: Int): String {
        // the lines of this session: back to its first line, or to the end of the one before
        var presses: Int? = null
        var secondTap = false
        for (earlier in index - 1 downTo 0) {
            val record = records[earlier]
            if (record.type == JournalNames.SESSION_END) break
            if (record.type == "session_remote_end") presses = (record.fields["presses"] as? Number)?.toInt()
            if (record.type == "tap_stop") secondTap = true
            if (record.type == SESSION_START) break
        }
        return when (val result = records[index].fields[JournalNames.RESULT] as? String) {
            JournalNames.RESULT_OK -> join("Sitzung beendet", presses?.takeIf { it > 0 }?.let { if (it == 1) "1 Taste" else "$it Tasten" })
            JournalNames.RESULT_CANCELLED -> if (secondTap) "Sitzung beendet · zweiter Tap" else "Sitzung abgebrochen"
            else -> "Sitzung fehlgeschlagen · " + ScreenWords.why(result)
        }
    }

    /** The owner's own note; the one the button "Klingt wieder normal" writes, in words. */
    private fun marker(text: String?): String? = if (text == Answers.SURROUNDINGS_NORMAL) "klingt wieder normal" else text

    private fun join(first: String, second: String?): String = if (second.isNullOrBlank()) first else "$first · $second"

    /** The first line of a session. */
    internal const val SESSION_START = "session_start"

    /** The voice link of a session is up; `ms` counts from the trigger. */
    internal const val LINK_UP = "session_link_up"
}

/**
 * The journal's lines about one announcement, and the words the screen has for it. An
 * announcement is told apart by its `reason`: who asked for it.
 */
internal object Spoken {
    const val START = "announce_start"
    const val END = "announce_end"
    const val SKIPPED = "announce_skipped"
    const val ERROR = "announce_error"

    /** The reasons of the announcer's callers, as they stand in the journal. */
    const val HOURLY = JournalNames.REASON_HOURLY
    const val REMINDER = JournalNames.REASON_REMINDER
    const val NEXT_EVENT = JournalNames.REASON_NEXT_EVENT
    const val REHEARSAL = JournalNames.REASON_REHEARSAL
    const val SAMPLE = AnnounceTexts.SAMPLE_REASON
    const val SILENCE = JournalNames.REASON_SILENCE

    /** An announcement that gave way to a newer one: nothing went wrong, nothing to tell. */
    const val SUPERSEDED = "superseded"

    /** What kind of announcement it was. */
    fun name(record: JournalRecord): String = when {
        record.fields["silence"] == true || record.fields["reason"] == SILENCE -> "Stille-Test"
        else -> when (record.fields["reason"]) {
            REMINDER -> "Erinnerung an einen Termin"
            REHEARSAL -> "Erinnerung zur Probe"
            NEXT_EVENT -> "Nächster Termin zur Probe"
            SAMPLE -> "Lautstärke-Probe"
            else -> "Ansage"
        }
    }

    /**
     * What an announcement said, if the journal has it: the text of the nearest
     * `announce_start` with the same reason before [index]. The journal has no text for
     * anything that names an appointment.
     */
    fun text(records: List<JournalRecord>, index: Int): String? {
        val reason = records[index].fields["reason"]
        for (earlier in index - 1 downTo 0) {
            val record = records[earlier]
            if (record.fields["reason"] != reason) continue
            if (record.type == START) return record.fields["text"] as? String
            // the end of an earlier announcement with this reason: the start in between is missing
            if (record.type == END || record.type == SKIPPED) return null
        }
        return null
    }

    /** The line for an `announce_end`; null for one that only gave way to a newer one. */
    fun ended(records: List<JournalRecord>, index: Int): String? {
        val record = records[index]
        val name = name(record)
        return when (val result = record.fields[JournalNames.RESULT] as? String) {
            // a record without a result is of a build that wrote none: it was spoken
            null, JournalNames.RESULT_OK -> {
                // only "Ansage" is followed by its words: the tests are named by what they are
                val said = if (name == "Ansage") text(records, index) else null
                if (said == null) name else "$name · „$said“"
            }
            SUPERSEDED -> null
            else -> "$name · abgebrochen · " + ScreenWords.why(result)
        }
    }

    /** The line for an `announce_skipped`; null for one that only gave way to a newer one. */
    fun skipped(record: JournalRecord): String? {
        val why = record.fields["why"] as? String
        return if (why == SUPERSEDED) null else name(record) + " · übersprungen · " + ScreenWords.why(why)
    }
}
