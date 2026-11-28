package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.announce.AnnounceChannel
import io.github.domicc.lara.core.announce.AnnounceSettings
import io.github.domicc.lara.core.announce.AnnounceTexts
import io.github.domicc.lara.core.announce.StoredStep
import io.github.domicc.lara.core.announce.VolumeLive
import io.github.domicc.lara.core.calendar.InstanceKey
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.screen.Records.at
import io.github.domicc.lara.core.screen.Records.zone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnsagenScreenTest {

    private val now = at(14, 2)
    private val aid = StartFacts.Aid("R-Phonak Hörgerät", connected = true)

    /** The hearing aid is the output, media at step 15 of 25, the assistant volume at 5 of 15. */
    private val live = VolumeLive(
        aidSelected = true,
        mediaToAid = true,
        assistantToAid = true,
        mediaStep = 15,
        mediaMax = 25,
        mediaMuted = false,
        mediaFixed = false,
        assistantStep = 5,
        assistantMax = 15,
        doNotDisturb = false,
    )
    private val away = live.copy(mediaToAid = false, assistantToAid = false)
    private val dentist = Reminder(at(14, 30), listOf(InstanceKey(1, at(14, 30))), listOf("Zahnarzt"))

    private fun calendar(next: Reminder? = dentist, enabled: Boolean = true, permission: Boolean = true, planned: Boolean = true, readable: Boolean = true) =
        CalendarFacts(enabled, permission, planned, readable, next)

    private fun view(
        settings: AnnounceSettings = AnnounceSettings(),
        live: VolumeLive = this.live,
        aid: StartFacts.Aid? = this.aid,
        hourly: Boolean = true,
        remindersOn: Boolean = true,
        calendar: CalendarFacts = calendar(),
        nowMs: Long = now,
    ) = AnsagenScreen.of(AnsagenFacts(nowMs, zone, aid, settings, live, hourly, remindersOn, calendar))

    // ---- how loud

    @Test
    fun `announcements follow the phone - the slider is the phone's step for the hearing aid`() {
        val loudness = view().loudness
        assertEquals("Medienlautstärke fürs Hörgerät: Stufe 15 von 25", loudness.status)
        assertEquals(Level.OK, loudness.level)
        assertEquals("wie Telefon", loudness.mode)
        assertEquals(LoudnessView.Slider(step = 15, first = 1, last = 25, canSet = true), loudness.slider)
        assertEquals(AnnounceTexts.PHONE_SLIDER_DETAIL, loudness.detail)
        assertEquals(false, loudness.ownLevel)
    }

    @Test
    fun `a step of the app's own - the slider shows it whatever the phone stands at`() {
        val loudness = view(AnnounceSettings(ownLevel = true, step = StoredStep(20, 25))).loudness
        assertEquals("eigene Stufe", loudness.mode)
        assertEquals(LoudnessView.Slider(step = 20, first = 1, last = 25, canSet = true), loudness.slider)
        assertEquals(AnnounceTexts.OWN_SLIDER_DETAIL, loudness.detail)
        assertEquals(true, loudness.ownLevel)
        // the status line stays the truth about the phone
        assertEquals("Medienlautstärke fürs Hörgerät: Stufe 15 von 25", loudness.status)
    }

    @Test
    fun `the hearing aid is not the output - amber, no step to show, nothing to set`() {
        val loudness = view(live = away, aid = aid.copy(connected = false)).loudness
        assertEquals("Das Hörgerät ist gerade nicht der Tonausgang", loudness.status)
        assertEquals(Level.ATTENTION, loudness.level)
        assertEquals(LoudnessView.Slider(step = null, first = 1, last = 25, canSet = false), loudness.slider)
    }

    @Test
    fun `not the output, with a step of the app's own - the step can still be set`() {
        val loudness = view(AnnounceSettings(ownLevel = true, step = StoredStep(20, 25)), live = away).loudness
        assertEquals(Level.ATTENTION, loudness.level)
        assertEquals(LoudnessView.Slider(step = 20, first = 1, last = 25, canSet = true), loudness.slider)
    }

    @Test
    fun `the status line is shown only when it says more than what stands beside it`() {
        // all is well: the large figure says the step
        assertFalse(view().loudness.showsStatus)
        assertFalse(view(AnnounceSettings(channel = AnnounceChannel.ASSISTANT)).loudness.showsStatus)
        // a step of the app's own: the figure is that step, the line is the phone's, which the app puts back
        assertTrue(view(AnnounceSettings(ownLevel = true, step = StoredStep(20, 25))).loudness.showsStatus)
        // something is the matter: the line says what
        assertTrue(view(live = live.copy(mediaMuted = true)).loudness.showsStatus)
        assertTrue(view(live = away.copy(aidSelected = false), aid = null).loudness.showsStatus)
        // another device took the sound over while the hearing aid is connected
        assertTrue(view(live = away).loudness.showsStatus)
        // the hearing aid is not connected: the block above the group says so already
        assertFalse(view(live = away, aid = aid.copy(connected = false)).loudness.showsStatus)
        assertFalse(view(AnnounceSettings(channel = AnnounceChannel.ASSISTANT), live = away, aid = aid.copy(connected = false)).loudness.showsStatus)
    }

    @Test
    fun `no hearing aid chosen is a fault`() {
        val loudness = view(live = away.copy(aidSelected = false), aid = null).loudness
        assertEquals("Kein Hörgerät gewählt", loudness.status)
        assertEquals(Level.FAULT, loudness.level)
    }

    @Test
    fun `muted media, a volume Android does not govern and a fixed volume are worth a look`() {
        assertEquals(Level.ATTENTION, view(live = live.copy(mediaMuted = true)).loudness.level)
        assertEquals(Level.ATTENTION, view(live = live.copy(mediaStep = 0)).loudness.level)
        assertEquals(Level.ATTENTION, view(live = live.copy(mediaGoverned = false)).loudness.level)
        // muted: the phone's step cannot be set from here
        assertFalse(view(live = live.copy(mediaMuted = true)).loudness.slider!!.canSet)
        assertFalse(view(live = live.copy(mediaFixed = true)).loudness.slider!!.canSet)
    }

    @Test
    fun `a phone without steps has no slider`() {
        assertNull(view(live = live.copy(mediaMax = 1, mediaStep = 1)).loudness.slider)
    }

    @Test
    fun `the assistant channel - Android's own volume, shown and not to be set, no switch`() {
        val loudness = view(AnnounceSettings(channel = AnnounceChannel.ASSISTANT)).loudness
        assertEquals("Android spielt Ansagen mit Stufe 5 von 15; die App kann das nicht stellen", loudness.status)
        assertEquals(Level.OK, loudness.level)
        assertEquals("Assistent-Kanal", loudness.mode)
        assertEquals(LoudnessView.Slider(step = 5, first = 0, last = 15, canSet = false), loudness.slider)
        assertEquals(AnnounceTexts.ASSISTANT_DETAIL, loudness.detail)
        assertNull(loudness.ownLevel)
    }

    @Test
    fun `the assistant channel - nothing to show when Android does not tell or the aid is away`() {
        val assistant = AnnounceSettings(channel = AnnounceChannel.ASSISTANT)
        assertNull(view(assistant, live = live.copy(assistantStep = null, assistantMax = null)).loudness.slider)
        val gone = view(assistant, live = away).loudness
        assertNull(gone.slider)
        assertEquals(Level.ATTENTION, gone.level)
        assertEquals(Level.ATTENTION, view(assistant, live = live.copy(doNotDisturb = true)).loudness.level)
    }

    // ---- the calm state

    @Test
    fun `a hearing aid that is chosen and not connected is the calm state, and only that`() {
        assertTrue(view(aid = aid.copy(connected = false)).calm)
        assertFalse(view().calm)
        assertFalse(view(aid = null).calm)
    }

    // ---- the full hour

    @Test
    fun `the next full hour while the hourly announcement is on`() {
        val view = view()
        assertTrue(view.hourly)
        assertEquals(SpokenLine("15:00", "15 Uhr", null), view.hour)
        assertEquals(SpokenLine("00:00", "0 Uhr", null), view(nowMs = at(23, 40)).hour)
    }

    @Test
    fun `no line for the full hour while it is off`() {
        val view = view(hourly = false)
        assertFalse(view.hourly)
        assertNull(view.hour)
    }

    // ---- before appointments

    @Test
    fun `the next reminder as it will be spoken, with the begin of the appointment`() {
        val reminders = view().reminders
        assertEquals(RemindersView.State.AHEAD, reminders.state)
        assertEquals(SpokenLine("14:20", "In 10 Minuten: Zahnarzt", "Beginn 14:30"), reminders.next)
        assertNull(reminders.line)
        assertTrue(reminders.listsCalendars)
        assertTrue(reminders.canSayNext)
    }

    @Test
    fun `a reminder on the next day says so`() {
        val tomorrow = Reminder(at(8, 0, day = 29), listOf(InstanceKey(2, at(8, 0, day = 29))), listOf("Frühstück"))
        assertEquals(
            SpokenLine("morgen 07:50", "In 10 Minuten: Frühstück", "Beginn morgen 08:00"),
            view(calendar = calendar(next = tomorrow)).reminders.next,
        )
    }

    @Test
    fun `a reminder that is due and still waits is spoken with the minutes that are left`() {
        val soon = Reminder(at(14, 6), listOf(InstanceKey(3, at(14, 6))), listOf("Bus"))
        assertEquals(SpokenLine("14:02", "In 4 Minuten: Bus", "Beginn 14:06"), view(calendar = calendar(next = soon)).reminders.next)
    }

    @Test
    fun `nothing ahead in the next day`() {
        val reminders = view(calendar = calendar(next = null)).reminders
        assertEquals(RemindersView.State.NOTHING_AHEAD, reminders.state)
        assertEquals("Kein Termin in den nächsten 24 Stunden.", reminders.line)
        assertEquals(Level.OFF, reminders.level)
        assertTrue(reminders.listsCalendars)
        assertTrue(reminders.canSayNext)
    }

    @Test
    fun `switched off - nothing but the switch and the rehearsal`() {
        val reminders = view(remindersOn = false, calendar = calendar(next = null, enabled = false)).reminders
        assertEquals(RemindersView.State.OFF, reminders.state)
        assertNull(reminders.line)
        assertFalse(reminders.listsCalendars)
        assertFalse(reminders.canSayNext)
    }

    @Test
    fun `just switched on - the plan is on its way`() {
        // the switch is on, the last plan still says off
        val switched = view(remindersOn = true, calendar = calendar(next = null, enabled = false)).reminders
        assertEquals(RemindersView.State.PLANNING, switched.state)
        assertEquals("Der Kalender wird gelesen.", switched.line)
        assertFalse(switched.listsCalendars)
        assertFalse(switched.canSayNext)
        // the first plan of the process has not run
        assertEquals(RemindersView.State.PLANNING, view(calendar = calendar(next = null, planned = false)).reminders.state)
        // just switched off: the last plan still says on
        assertEquals(RemindersView.State.OFF, view(remindersOn = false).reminders.state)
    }

    @Test
    fun `the permission is missing - worth a look, no calendars, no next appointment to say`() {
        val reminders = view(calendar = calendar(next = null, permission = false)).reminders
        assertEquals(RemindersView.State.NO_PERMISSION, reminders.state)
        assertEquals(Level.ATTENTION, reminders.level)
        assertFalse(reminders.listsCalendars)
        assertFalse(reminders.canSayNext)
    }

    @Test
    fun `a calendar that could not be read - worth a look, and where to read more`() {
        val reminders = view(calendar = calendar(next = null, readable = false)).reminders
        assertEquals(RemindersView.State.UNREADABLE, reminders.state)
        assertEquals("Der Kalender des Telefons ließ sich nicht lesen. Mehr im Protokoll unter Debug.", reminders.line)
        assertEquals(Level.ATTENTION, reminders.level)
        assertTrue(reminders.canSayNext)
    }

    @Test
    fun `the title of an appointment is not in the text of the view`() {
        assertFalse("Zahnarzt" in view().toString())
    }

    // ---- which calendars

    @Test
    fun `how many calendars are announced`() {
        assertEquals("2 von 3", AnsagenScreen.chosen(2, 3))
        assertEquals("0 von 3", AnsagenScreen.chosen(0, 3))
        assertNull(AnsagenScreen.chosen(0, 0))
    }
}
