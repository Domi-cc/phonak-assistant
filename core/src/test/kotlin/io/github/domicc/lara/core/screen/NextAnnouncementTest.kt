package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.calendar.InstanceKey
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.screen.NextAnnouncement.CalendarState
import io.github.domicc.lara.core.screen.NextAnnouncement.Kind
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class NextAnnouncementTest {

    private val zone = ZoneId.of("Europe/Berlin")

    private fun at(hour: Int, minute: Int = 0, second: Int = 0, day: Int = 28): Long =
        ZonedDateTime.of(2026, 11, day, hour, minute, second, 0, zone).toInstant().toEpochMilli()

    private fun reminder(beginMs: Long, vararg titles: String) = Reminder(beginMs, listOf(InstanceKey(1, beginMs)), titles.toList())

    private fun calendar(
        enabled: Boolean = true,
        permission: Boolean = true,
        planned: Boolean = true,
        readable: Boolean = true,
        next: Reminder? = null,
    ) = CalendarFacts(enabled, permission, planned, readable, next)

    private val off = calendar(enabled = false)

    @Test
    fun `the next full hour is the next announcement while only the hourly one is on`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = true, calendar = off)
        assertEquals(Kind.HOUR, outlook.first?.kind)
        assertEquals(at(15), outlook.first?.atMs)
        assertEquals("15 Uhr", outlook.first?.sentence)
        assertNull(outlook.then)
        assertEquals(CalendarState.OFF, outlook.calendar)
    }

    @Test
    fun `on the full hour the next one is an hour away`() {
        assertEquals(at(15), NextAnnouncement.fullHourAfter(at(14), zone))
        assertEquals(at(15), NextAnnouncement.fullHourAfter(at(14, 59, 59), zone))
        assertEquals(at(0, day = 29), NextAnnouncement.fullHourAfter(at(23, 30), zone))
    }

    @Test
    fun `the time of day as Lara says it - the hour alone on the hour, with the minutes otherwise`() {
        // the announcer speaks this sentence and the stage shows it: one wording
        assertEquals("0 Uhr", NextAnnouncement.timeSentence(at(0, day = 29), zone))
        assertEquals("15 Uhr", NextAnnouncement.timeSentence(at(15), zone))
        assertEquals("15 Uhr", NextAnnouncement.timeSentence(at(15, 0, 59), zone))
        assertEquals("8 Uhr 23", NextAnnouncement.timeSentence(at(8, 23), zone))
        assertEquals("14 Uhr 2", NextAnnouncement.timeSentence(at(14, 2), zone))
    }

    @Test
    fun `the second reminder of an appointment is shown for one minute before its begin`() {
        // the first one was said at 14:20; the plan says when the next one comes
        val facts = CalendarFacts(
            enabled = true, permission = true, planned = true, readable = true,
            next = reminder(at(14, 30), "Zahnarzt"), nextAtMs = at(14, 29),
        )
        val outlook = NextAnnouncement.of(at(14, 22), zone, hourly = true, calendar = facts)
        assertEquals(Kind.REMINDER, outlook.first?.kind)
        assertEquals(at(14, 29), outlook.first?.atMs)
        assertEquals("In einer Minute: Zahnarzt", outlook.first?.sentence)
    }

    @Test
    fun `the reminder at the begin of an appointment is shown for its begin`() {
        val facts = CalendarFacts(
            enabled = true, permission = true, planned = true, readable = true,
            next = reminder(at(14, 30), "Zahnarzt"), nextAtMs = at(14, 30),
        )
        val outlook = NextAnnouncement.of(at(14, 22), zone, hourly = true, calendar = facts)
        assertEquals(at(14, 30), outlook.first?.atMs)
        assertEquals("Jetzt: Zahnarzt", outlook.first?.sentence)
    }

    @Test
    fun `a reminder ten minutes before its appointment comes before a later full hour`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = true, calendar = calendar(next = reminder(at(14, 30), "Zahnarzt")))
        val first = outlook.first!!
        assertEquals(Kind.REMINDER, first.kind)
        assertEquals(at(14, 20), first.atMs)
        assertEquals("In 10 Minuten: Zahnarzt", first.sentence)
        assertEquals(at(14, 30), first.beginMs)
        assertEquals(Kind.HOUR, outlook.then?.kind)
        assertEquals(at(15), outlook.then?.atMs)
        assertEquals(CalendarState.ON, outlook.calendar)
    }

    @Test
    fun `a full hour before the reminder comes first`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = true, calendar = calendar(next = reminder(at(15, 30), "Zahnarzt")))
        assertEquals(Kind.HOUR, outlook.first?.kind)
        assertEquals(Kind.REMINDER, outlook.then?.kind)
        assertEquals(at(15, 20), outlook.then?.atMs)
    }

    @Test
    fun `at the same moment the reminder is named first`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = true, calendar = calendar(next = reminder(at(15, 10), "Zahnarzt")))
        assertEquals(Kind.REMINDER, outlook.first?.kind)
        assertEquals(Kind.HOUR, outlook.then?.kind)
    }

    @Test
    fun `without the hourly announcement only the reminder is ahead`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = false, calendar = calendar(next = reminder(at(14, 30), "Zahnarzt", "Sport")))
        assertEquals("In 10 Minuten: Zahnarzt und Sport", outlook.first?.sentence)
        assertNull(outlook.then)
        assertFalse(outlook.hourly)
    }

    @Test
    fun `a reminder that is due and waits is spoken with the minutes that are left`() {
        // ten minutes before was 14:20; a session held it back
        val outlook = NextAnnouncement.of(at(14, 23), zone, hourly = false, calendar = calendar(next = reminder(at(14, 30), "Zahnarzt")))
        assertEquals(at(14, 23), outlook.first?.atMs)
        assertEquals("In 7 Minuten: Zahnarzt", outlook.first?.sentence)
    }

    @Test
    fun `an appointment that has begun is not ahead any more`() {
        val outlook = NextAnnouncement.of(at(14, 31), zone, hourly = false, calendar = calendar(next = reminder(at(14, 30), "Zahnarzt")))
        assertNull(outlook.first)
        assertEquals(CalendarState.ON, outlook.calendar)
    }

    @Test
    fun `nothing is ahead while both are off`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = false, calendar = off)
        assertNull(outlook.first)
        assertNull(outlook.then)
        assertEquals(CalendarState.OFF, outlook.calendar)
    }

    @Test
    fun `what the calendar cannot say is told apart`() {
        fun state(calendar: CalendarFacts) = NextAnnouncement.of(at(14, 2), zone, hourly = false, calendar = calendar).calendar
        assertEquals(CalendarState.NO_PERMISSION, state(calendar(permission = false)))
        assertEquals(CalendarState.PLANNING, state(calendar(planned = false)))
        assertEquals(CalendarState.UNREADABLE, state(calendar(readable = false)))
        assertEquals(CalendarState.ON, state(calendar()))
        // the switch is what counts first
        assertEquals(CalendarState.OFF, state(calendar(enabled = false, permission = false)))
    }

    @Test
    fun `a reminder of a plan that could not read the calendar is not shown`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = false, calendar = calendar(readable = false, next = reminder(at(14, 30), "Zahnarzt")))
        assertNull(outlook.first)
    }

    @Test
    fun `what is ahead keeps its title out of a log`() {
        val outlook = NextAnnouncement.of(at(14, 2), zone, hourly = false, calendar = calendar(next = reminder(at(14, 30), "Zahnarzt")))
        assertFalse("Zahnarzt" in outlook.toString())
        assertFalse("Zahnarzt" in outlook.first.toString())
    }
}
