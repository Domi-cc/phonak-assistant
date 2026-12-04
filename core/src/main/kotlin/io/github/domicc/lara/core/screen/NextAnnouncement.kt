package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.calendar.CalendarTexts
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.calendar.ReminderPlanner
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * What the app holds about the calendar reminders for its screen: the state of the last plan.
 * Not a data class, like everything that carries the title of an appointment: a title must
 * not get into a log by way of a `toString`.
 *
 * @param enabled the switch "Termine ansagen"
 * @param permission the app may read the calendar
 * @param planned false only from the start of the process to its first plan
 * @param readable false if the calendar storage could not be read at the last plan
 * @param next the next reminder that plan had ahead of it
 * @param nextAtMs when [next] will be said, if the plan knows: ten minutes before its begin,
 * or one minute before it for the second reminder of an appointment; null if it waits
 */
class CalendarFacts(
    val enabled: Boolean,
    val permission: Boolean,
    val planned: Boolean,
    val readable: Boolean,
    val next: Reminder?,
    val nextAtMs: Long? = null,
)

/**
 * The next thing Lara says by herself: the earlier of the next reminder for an appointment
 * and the next full hour, and the later one as what comes after it.
 *
 * Read from what the app holds anyway. The reminder is the one of the last plan of the
 * calendar; after a change in the calendar it is as old as that plan until the next one has
 * run, which is a matter of seconds.
 */
object NextAnnouncement {

    enum class Kind {
        /** A reminder ten minutes before an appointment. */
        REMINDER,

        /** The time at the full hour. */
        HOUR,
    }

    /** What the calendar contributes, or why it contributes nothing. */
    enum class CalendarState {
        /** "Termine ansagen" is switched off. */
        OFF,

        /** Switched on, and the permission to read the calendar is missing. */
        NO_PERMISSION,

        /** Switched on, and the first plan of this process has not run yet. */
        PLANNING,

        /** The calendar storage could not be read. */
        UNREADABLE,

        /** Read; [Outlook.first] or [Outlook.then] is its reminder if it has one ahead. */
        ON,
    }

    /**
     * One announcement that is ahead.
     *
     * @param atMs when it is spoken
     * @param sentence what is spoken, without quotation marks; for a reminder it names the
     * appointment, so it is for the screen only
     * @param beginMs for a reminder: when the appointment begins
     */
    data class Coming(val kind: Kind, val atMs: Long, val sentence: String, val beginMs: Long? = null) {
        override fun toString(): String = "Coming(kind=$kind, atMs=$atMs, beginMs=$beginMs)"
    }

    /**
     * @param first the next announcement; null if nothing is ahead
     * @param then the one after it, of the other kind
     * @param hourly the hourly announcement is switched on
     */
    data class Outlook(val first: Coming?, val then: Coming?, val calendar: CalendarState, val hourly: Boolean)

    fun of(nowMs: Long, zone: ZoneId, hourly: Boolean, calendar: CalendarFacts): Outlook {
        val state = when {
            !calendar.enabled -> CalendarState.OFF
            !calendar.permission -> CalendarState.NO_PERMISSION
            !calendar.planned -> CalendarState.PLANNING
            !calendar.readable -> CalendarState.UNREADABLE
            else -> CalendarState.ON
        }
        val reminder = calendar.next?.takeIf { state == CalendarState.ON && it.beginMs > nowMs }?.let { next ->
            // a reminder that is due and still waits (a session, a phone call) is spoken as
            // soon as it may be, with the minutes that are left then
            val at = maxOf(calendar.nextAtMs ?: (next.beginMs - ReminderPlanner.LEAD_MS), nowMs)
            Coming(Kind.REMINDER, at, CalendarTexts.reminder(next.beginMs - at, next.titles), next.beginMs)
        }
        val hour = if (hourly) fullHourAfter(nowMs, zone).let { Coming(Kind.HOUR, it, timeSentence(it, zone)) } else null
        val inOrder = listOfNotNull(reminder, hour).sortedBy { it.atMs }
        return Outlook(inOrder.getOrNull(0), inOrder.getOrNull(1), state, hourly)
    }

    /** The next full hour after [nowMs] on the clocks of [zone]; on a full hour, the one after it. */
    fun fullHourAfter(nowMs: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(nowMs).atZone(zone).truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant().toEpochMilli()

    /**
     * The time of day as Lara says it: "15 Uhr" on the hour, "15 Uhr 23" otherwise. The one
     * wording of the hourly announcement and of "Ansage jetzt": the announcer speaks this
     * (`HourlyAnnouncement.timeText`), and the stage shows it beforehand.
     */
    fun timeSentence(atMs: Long, zone: ZoneId): String {
        val at = Instant.ofEpochMilli(atMs).atZone(zone)
        return if (at.minute == 0) "${at.hour} Uhr" else "${at.hour} Uhr ${at.minute}"
    }
}
