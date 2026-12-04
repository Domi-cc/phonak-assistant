package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.journal.JournalNames
import io.github.domicc.lara.core.journal.JournalRecord
import java.time.ZoneId

/**
 * The journal as the screen shows it under "Debug": every record as it is written, one line
 * of time, type and fields. This is the measuring instrument, so nothing is translated or
 * left out here; the same records in plain German are [Recent]'s.
 */
object JournalLines {

    /** How a line is marked. */
    enum class Kind {
        PLAIN,

        /** A note the owner wrote himself; easy to find again. */
        MARKER,

        /**
         * Something Lara would have said and did not, for a reason that is no failure: the
         * hearing aid was not connected, a session was running. Amber, like the answer line
         * under the button that asked for it.
         */
        SKIPPED,

        /** A failure, or a loss: the two things a measurement looks for. */
        BAD,
    }

    /**
     * @param time with milliseconds ("14:02:11.482")
     * @param type the record's name as written in the file
     * @param fields the state of the phone if it was dark, locked or in Doze ("·dunkel
     * ·gesperrt ·Doze"), then the record's fields as `key=value`; empty if it has neither
     */
    data class Line(val time: String, val type: String, val fields: String, val kind: Kind)

    /** [records] as the journal has them, oldest first; the lines newest first, as the screen lists them. */
    fun newestFirst(records: List<JournalRecord>, zone: ZoneId): List<Line> = records.asReversed().map { of(it, zone) }

    fun of(record: JournalRecord, zone: ZoneId): Line {
        val state = buildList {
            if (record.ctx["screenOn"] == false) add("·dunkel")
            if (record.ctx["locked"] == true) add("·gesperrt")
            if (record.ctx["doze"] == true) add("·Doze")
        }.joinToString(" ")
        val fields = record.fields.entries.joinToString(BETWEEN) { (key, value) ->
            "$key=" + if (key in ADDRESS_FIELDS && value is String) ScreenWords.shortAddress(value) else value
        }
        return Line(
            time = ScreenWords.timeWithMillis(record.wallMs, zone),
            type = record.type,
            fields = listOf(state, fields).filter { it.isNotEmpty() }.joinToString(BETWEEN),
            kind = when {
                isBad(record) -> Kind.BAD
                // one that only gave way to a newer sample is neither
                record.type in SKIPPED_TYPES && record.fields["why"] != Spoken.SUPERSEDED -> Kind.SKIPPED
                record.type == MARKER -> Kind.MARKER
                else -> Kind.PLAIN
            },
        )
    }

    private fun isBad(record: JournalRecord): Boolean {
        val fields = record.fields
        // a loudness sample that gave way to a newer one is neither a failure nor a loss
        if (fields["why"] == Spoken.SUPERSEDED || fields[JournalNames.RESULT] == Spoken.SUPERSEDED) return false
        return BAD_WORDS.any { it in record.type } ||
            (record.type == JournalNames.SESSION_END && fields[JournalNames.RESULT] != JournalNames.RESULT_OK) ||
            // cut off, because the output changed or a session began, or the engine failed
            (record.type == Spoken.END && fields[JournalNames.RESULT] != JournalNames.RESULT_OK) ||
            // Android did not take the step for an announcement, or the phone's value is not back
            (record.type == "announce_volume" && fields["action"] == "refused") ||
            (record.type == "announce_volume_restore" && fields[JournalNames.RESULT] in VOLUME_NOT_BACK) ||
            (record.type == "volume_state" && fields["leftover"] == "restore_refused") ||
            (record.type == "volume_slider" && fields[JournalNames.RESULT] == "refused") ||
            fields["problem"] != null ||
            LOSS_FIELDS.any { key -> (fields[key] as? Number)?.let { it.toLong() > 0 } == true }
    }

    const val MARKER = JournalNames.MARKER

    /** Two spaces: a value may contain one. */
    private const val BETWEEN = "  "

    /**
     * Words in a record's name that mean something went wrong. A plain "skipped" is not among
     * them: a scan that is skipped because no remote is enrolled is routine, and an
     * announcement that was skipped has a mark of its own ([Kind.SKIPPED]).
     */
    private val BAD_WORDS = listOf(
        "error", "refused", "timeout", "lost", "unbound", "failed", "dropped", "rejected", "gave_up", "unreadable", "unhandled",
        "no_scan", "no_permission", "calendar_missed", "stuck",
    )

    /** The records of something that was to be said and was held back. */
    private val SKIPPED_TYPES = setOf(Spoken.SKIPPED, "calendar_test_skipped")

    /** Fields that hold a Bluetooth address. The screen shows them shortened; the journal files have them in full. */
    private val ADDRESS_FIELDS = setOf("address", "replaced")

    /** How a restore of the media volume ends when the phone's value is not back. */
    private val VOLUME_NOT_BACK = setOf("restore_refused", "deferred_route", "deferred_going_away", "left_muted", "error")

    /** Fields that count events of the remote that never arrived. */
    private val LOSS_FIELDS = listOf("missed", "missedBefore")
}
