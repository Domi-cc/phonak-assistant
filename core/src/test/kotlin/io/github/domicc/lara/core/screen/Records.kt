package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.journal.JournalRecord
import java.time.ZoneId
import java.time.ZonedDateTime

/** Journal lines for the tests of the screen's texts: a day in Berlin, and one clock for all three times. */
internal object Records {

    val zone: ZoneId = ZoneId.of("Europe/Berlin")

    /** A moment on 28 November 2026 ([day] 28) or a day near it. */
    fun at(hour: Int, minute: Int = 0, second: Int = 0, day: Int = 28): Long =
        ZonedDateTime.of(2026, 11, day, hour, minute, second, 0, zone).toInstant().toEpochMilli()

    /** The elapsed-realtime clock of the invented phone: it was started at midnight of the 27th. */
    fun elapsed(wallMs: Long): Long = wallMs - at(0, day = 27)

    fun record(wallMs: Long, type: String, vararg fields: Pair<String, Any?>): JournalRecord =
        JournalRecord(wallMs, elapsed(wallMs), elapsed(wallMs), type, fields.toMap())
}
