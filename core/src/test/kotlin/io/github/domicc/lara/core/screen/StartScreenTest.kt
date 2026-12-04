package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.calendar.InstanceKey
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.scan.ScanStatus
import io.github.domicc.lara.core.screen.Records.at
import io.github.domicc.lara.core.screen.Records.elapsed
import io.github.domicc.lara.core.screen.Records.record
import io.github.domicc.lara.core.screen.Records.zone
import io.github.domicc.lara.core.screen.StartFacts.Phrases.State
import io.github.domicc.lara.core.screen.StartView.Remedy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StartScreenTest {

    private val now = at(14, 2)

    private val allInOrder = mapOf(
        SetupIds.PERMISSIONS to true,
        SetupIds.ROLE to true,
        SetupIds.VOICE_BUTTON to true,
        SetupIds.HEARING_AID to true,
        SetupIds.BATTERY to true,
        SetupIds.SHELLY to true,
        SetupIds.LISTENER to true,
        SetupIds.PROMPTS to true,
    )

    private val connected = StartFacts.Aid("R-Phonak Hörgerät", connected = true)
    private val inCharger = StartFacts.Aid("R-Phonak Hörgerät", connected = false)
    private val scanning = StartFacts.Listener(running = true, scan = ScanStatus(ScanMode.LOW_POWER, off = null), sessionOpen = false)
    private val dentist = Reminder(at(14, 30), listOf(InstanceKey(1, at(14, 30))), listOf("Zahnarzt"))

    /** Everything set up and in order, the hourly announcement on, an appointment at 14:30. */
    private fun facts(
        nowMs: Long = now,
        checks: Map<String, Boolean?> = allInOrder,
        roleHeld: Boolean = true,
        aid: StartFacts.Aid? = connected,
        remote: StartFacts.Remote? = StartFacts.Remote("…3A:7F", 21 * 60_000L),
        listener: StartFacts.Listener = scanning,
        phrases: StartFacts.Phrases = StartFacts.Phrases(14, 14, State.IDLE),
        sessionBusy: Boolean = false,
        hourly: Boolean = true,
        calendar: CalendarFacts = CalendarFacts(enabled = true, permission = true, planned = true, readable = true, next = dentist),
        journal: List<JournalRecord> = emptyList(),
    ) = StartFacts(
        nowMs, elapsed(nowMs), zone, checks, roleHeld, aid, remote, listener, phrases, sessionBusy, 30_000, hourly, calendar, journal,
    )

    private fun view(facts: StartFacts) = StartScreen.of(facts)

    private val calendarOff = CalendarFacts(enabled = false, permission = true, planned = true, readable = true, next = null)

    private fun without(vararg ids: String) = allInOrder + ids.associateWith { false }

    // ---- all is well

    @Test
    fun `all is well - Lara listens and the stage shows her next sentence`() {
        val view = view(facts())
        assertEquals(StartView.Bar("Bereit", Level.OK, live = false), view.bar)
        assertEquals("Lara hört zu", view.hero)
        assertEquals(Level.OK, view.heroLevel)
        assertNull(view.alert)
        assertTrue(view.marks.isEmpty())
        val stage = assertIs<StageView.Next>(view.stage)
        assertEquals("In 10 Minuten: Zahnarzt", stage.sentence)
        assertEquals("14:20", stage.time)
        assertEquals("Nächste Ansage", stage.caption)
        assertEquals("in 18 Minuten", stage.detail)
        assertEquals("Termin · Beginn 14:30", stage.source)
        assertEquals("Danach 15:00", stage.note)
    }

    @Test
    fun `all is well - five rows, none of them leads anywhere`() {
        assertEquals(
            listOf(
                StartView.Row("Hörgerät", "verbunden", Level.OK, name = "R-Phonak Hörgerät"),
                StartView.Row("Shelly", "Druck vor 21 min", Level.OK, name = "…3A:7F"),
                StartView.Row("Lausch-Dienst", "läuft · Scan spar", Level.OK),
                StartView.Row("Stimme", "14 von 14 Sätze bereit", Level.OK),
                StartView.Row("Einrichtung", "alles in Ordnung", Level.OK),
            ),
            view(facts()).rows,
        )
    }

    @Test
    fun `the full hour is the next sentence when it comes first`() {
        val stage = assertIs<StageView.Next>(view(facts(nowMs = at(14, 40), calendar = calendarOff)).stage)
        assertEquals("15 Uhr", stage.sentence)
        assertEquals("15:00", stage.time)
        assertEquals("in 20 Minuten", stage.detail)
        assertEquals("Stundenansage", stage.source)
        assertEquals("Termine aus", stage.note)
    }

    @Test
    fun `a reminder with the hourly announcement off says so at the foot`() {
        val stage = assertIs<StageView.Next>(view(facts(hourly = false)).stage)
        assertEquals("Stundenansage aus", stage.note)
    }

    @Test
    fun `the last lines of the journal are told in plain words`() {
        val view = view(facts(journal = listOf(record(at(13, 41, 9), "shelly_press", "button" to 1L, "gesture" to "press"))))
        assertEquals(listOf("Shelly · Taste 1 kurz"), view.recent.map { it.text })
    }

    // ---- nothing planned

    @Test
    fun `nothing planned - both switched off`() {
        val view = view(facts(hourly = false, calendar = calendarOff))
        assertEquals("Lara hört zu", view.hero)
        assertEquals("Bereit", view.bar.word)
        assertEquals(
            StageView.Empty(
                "Lara sagt von sich aus nichts an.", Level.OFF, "Nächste Ansage", "unter Ansagen einschalten", "Stundenansage aus", "Termine aus",
            ),
            view.stage,
        )
    }

    @Test
    fun `nothing planned - the calendar holds nothing for the next day`() {
        val empty = CalendarFacts(enabled = true, permission = true, planned = true, readable = true, next = null)
        assertEquals(
            StageView.Empty("Keine Ansage in den nächsten 24 Stunden.", Level.OFF, "Nächste Ansage", "keine geplant", "Stundenansage aus", "Termine an"),
            view(facts(hourly = false, calendar = empty)).stage,
        )
    }

    @Test
    fun `before the first plan the stage says that the calendar is being read`() {
        val planning = CalendarFacts(enabled = true, permission = true, planned = false, readable = true, next = null)
        val stage = assertIs<StageView.Empty>(view(facts(hourly = false, calendar = planning)).stage)
        assertEquals("Der Kalender wird gelesen.", stage.text)
        assertEquals(Level.OFF, stage.level)
    }

    @Test
    fun `a calendar that may not be read is worth a look and marks Ansagen`() {
        val noPermission = CalendarFacts(enabled = true, permission = false, planned = true, readable = true, next = null)
        val view = view(facts(hourly = false, calendar = noPermission))
        assertEquals(StartView.Bar("Achtung", Level.ATTENTION, live = false), view.bar)
        assertEquals(mapOf(Place.ANSAGEN to Level.ATTENTION), view.marks)
        val stage = assertIs<StageView.Empty>(view.stage)
        assertEquals("Die Berechtigung für den Kalender fehlt.", stage.text)
        assertEquals("unter Ansagen erlauben", stage.detail)
        assertEquals(Level.ATTENTION, stage.level)
        // Lara still listens: this is no fault
        assertEquals("Lara hört zu", view.hero)
        assertNull(view.alert)
    }

    @Test
    fun `a calendar that cannot be read points to the journal`() {
        val unreadable = CalendarFacts(enabled = true, permission = true, planned = true, readable = false, next = null)
        val stage = assertIs<StageView.Empty>(view(facts(hourly = false, calendar = unreadable)).stage)
        assertEquals("Der Kalender des Telefons ließ sich nicht lesen.", stage.text)
        assertEquals("mehr im Protokoll unter Debug", stage.detail)
        assertEquals(Level.ATTENTION, stage.level)
    }

    @Test
    fun `with the hourly announcement on, the trouble of the calendar stands at the foot`() {
        val unreadable = CalendarFacts(enabled = true, permission = true, planned = true, readable = false, next = null)
        val view = view(facts(calendar = unreadable))
        val stage = assertIs<StageView.Next>(view.stage)
        assertEquals("15 Uhr", stage.sentence)
        assertEquals("Kalender nicht lesbar", stage.note)
        assertEquals(Level.ATTENTION, view.marks[Place.ANSAGEN])
    }

    // ---- a session

    private val sessionLines = listOf(
        record(at(14, 1, 48), "tap_intent"),
        record(at(14, 1, 48), "input_routed", "origin" to "tap", "route" to "start_remote"),
        record(at(14, 1, 48), "session_start", "trigger" to "tap"),
        record(at(14, 1, 49), "session_link_up", "ms" to 700L),
        record(at(14, 1, 58), "shelly_press", "button" to 1L, "gesture" to "press"),
        record(at(14, 1, 58), "input_routed", "origin" to "shelly", "route" to "to_session"),
        record(at(14, 1, 58), "session_remote_press", "button" to 1L, "gesture" to "press"),
    )

    @Test
    fun `a session runs - the stage shows its clock and what was said last`() {
        val view = view(
            facts(
                sessionBusy = true,
                journal = sessionLines,
                listener = StartFacts.Listener(true, ScanStatus(ScanMode.BALANCED, off = null), sessionOpen = true),
                remote = StartFacts.Remote("…3A:7F", 2_000),
            ),
        )
        assertEquals(StartView.Bar("Sitzung", Level.OK, live = true), view.bar)
        assertEquals("Sitzung läuft", view.hero)
        assertEquals(
            StageView.Session(
                clock = "0:12", said = "Taste 1 kurz", waiting = "Sitzung läuft.", caption = "Zuletzt gesagt", detail = "vor 2 Sekunden",
                source = "Shelly-Sitzung", note = "Endet nach 30 s Ruhe",
            ),
            view.stage,
        )
        assertEquals(StartView.Row("Shelly", "Druck vor 2 s", Level.OK, name = "…3A:7F"), view.rows[1])
        assertEquals(StartView.Row("Lausch-Dienst", "Scan mittel · Sitzung offen", Level.OK), view.rows[2])
    }

    @Test
    fun `a session that has said nothing yet waits in plain words`() {
        val opening = assertIs<StageView.Session>(view(facts(sessionBusy = true, journal = sessionLines.take(3))).stage)
        assertNull(opening.said)
        assertEquals("Sitzung", opening.caption)
        assertEquals("wird geöffnet", opening.detail)
        assertEquals("0:12", opening.clock)
        val open = assertIs<StageView.Session>(view(facts(sessionBusy = true, journal = sessionLines.take(4))).stage)
        assertEquals("noch nichts gesagt", open.detail)
    }

    @Test
    fun `a session the journal has no line of yet still counts`() {
        val view = view(facts(sessionBusy = true))
        assertEquals("Sitzung läuft", view.hero)
        val stage = assertIs<StageView.Session>(view.stage)
        assertNull(stage.clock)
        assertEquals("Sitzung läuft.", stage.waiting)
        // the lines of a session that is over are not this session's
        val over = sessionLines + record(at(14, 1, 59), "session_end", "result" to "ok")
        assertNull(assertIs<StageView.Session>(view(facts(sessionBusy = true, journal = over)).stage).clock)
    }

    @Test
    fun `the echo test and the count session are named`() {
        fun stage(route: String) = assertIs<StageView.Session>(
            view(
                facts(
                    sessionBusy = true,
                    journal = listOf(
                        record(at(14, 1, 50), "input_routed", "origin" to "screen", "route" to route),
                        record(at(14, 1, 50), "session_start", "trigger" to "screen"),
                    ),
                ),
            ).stage,
        )
        assertEquals("Echo-Test", stage("start_echo").source)
        assertEquals("Echo-Test läuft.", stage("start_echo").waiting)
        assertNull(stage("start_echo").note)
        assertEquals("Zählsitzung", stage("start_count").source)
        assertEquals("Zählsitzung läuft.", stage("start_count").waiting)
        assertEquals("Shelly-Sitzung", stage("wake_remote").source)
        assertEquals("Sitzung", stage("something_new").source)
    }

    @Test
    fun `lines of a session without the flag are a session of a process that died`() {
        val view = view(facts(sessionBusy = false, journal = sessionLines))
        assertEquals("Lara hört zu", view.hero)
        assertIs<StageView.Next>(view.stage)
    }

    // ---- an announcement

    @Test
    fun `Lara speaks - the stage shows the words the journal has`() {
        val view = view(facts(nowMs = at(15, 0, 2), journal = listOf(record(at(15, 0, 1), "announce_start", "reason" to "hourly", "text" to "15 Uhr"))))
        assertEquals(StartView.Bar("Spricht", Level.OK, live = true), view.bar)
        assertEquals("Lara spricht", view.hero)
        assertEquals(
            StageView.Session(null, "15 Uhr", "Lara spricht.", "Jetzt im Ohr", null, "Stundenansage", null),
            view.stage,
        )
    }

    @Test
    fun `a reminder that is being spoken shows no words, because the journal has none`() {
        val view = view(facts(nowMs = at(14, 20, 2), journal = listOf(record(at(14, 20, 1), "announce_start", "reason" to "calendar", "textLength" to 23L))))
        val stage = assertIs<StageView.Session>(view.stage)
        assertNull(stage.said)
        assertEquals("Erinnerung an einen Termin.", stage.waiting)
        assertEquals("Erinnerung an einen Termin", stage.source)
        assertFalse("Zahnarzt" in view.toString())
    }

    @Test
    fun `an announcement that is over is not being spoken`() {
        val lines = listOf(
            record(at(15, 0, 1), "announce_start", "reason" to "hourly", "text" to "15 Uhr"),
            record(at(15, 0, 3), "announce_end", "reason" to "hourly", "result" to "ok"),
        )
        assertEquals("Lara hört zu", view(facts(nowMs = at(15, 0, 4), journal = lines)).hero)
        // a start without an end, from a process that died
        assertEquals("Lara hört zu", view(facts(nowMs = at(15, 0, 42), journal = lines.take(1))).hero)
        assertEquals("Lara spricht", view(facts(nowMs = at(15, 0, 40), journal = lines.take(1))).hero)
    }

    @Test
    fun `the silence test is not called speaking`() {
        val view = view(
            facts(nowMs = at(14, 2, 2), journal = listOf(record(at(14, 2), "announce_start", "reason" to "screen_silence", "silence" to true))),
        )
        assertEquals("Stille-Test läuft", view.hero)
        assertEquals(StartView.Bar("Stille", Level.OK, live = true), view.bar)
        assertEquals("Stille im Musik-Kanal.", assertIs<StageView.Session>(view.stage).waiting)
    }

    @Test
    fun `a session outranks an announcement`() {
        val view = view(
            facts(nowMs = at(14, 2, 2), sessionBusy = true, journal = listOf(record(at(14, 2), "announce_start", "reason" to "hourly", "text" to "x"))),
        )
        assertEquals("Sitzung", view.bar.word)
    }

    // ---- the hearing aid in its charger

    @Test
    fun `a hearing aid that is chosen but not connected is calm, not a fault`() {
        val view = view(facts(aid = inCharger))
        assertNull(view.alert)
        assertEquals(StartView.Bar("Achtung", Level.ATTENTION, live = false), view.bar)
        assertEquals("Lara wartet", view.hero)
        assertEquals(Level.ATTENTION, view.heroLevel)
        assertEquals(
            StageView.Calm(
                sentence = "Hörgerät nicht verbunden",
                line = "Liegt es im Ladegerät, ist das in Ordnung.",
                time = "14:20",
                caption = "Nächste Ansage",
                detail = "fällt ohne Hörgerät aus",
                source = "R-Phonak Hörgerät",
                note = "Verbindet sich von selbst",
            ),
            view.stage,
        )
        assertEquals(StartView.Row("Hörgerät", "nicht verbunden", Level.ATTENTION, name = "R-Phonak Hörgerät"), view.rows[0])
        // nothing to put right anywhere
        assertTrue(view.marks.isEmpty())
    }

    @Test
    fun `calm with nothing planned names no time`() {
        val stage = assertIs<StageView.Calm>(view(facts(aid = inCharger, hourly = false, calendar = calendarOff)).stage)
        assertNull(stage.time)
        assertEquals("keine geplant", stage.detail)
    }

    // ---- real faults

    @Test
    fun `no hearing aid chosen - Lara is mute`() {
        val view = view(facts(aid = null, checks = without(SetupIds.HEARING_AID)))
        assertEquals(StartView.Bar("Stumm", Level.FAULT, live = false), view.bar)
        assertNull(view.hero)
        assertNull(view.stage)
        assertEquals(
            StartView.Alert(
                heading = "Lara ist stumm",
                lead = "Kein Hörgerät gewählt.",
                body = "Nur an das gewählte Gerät gehen Töne, Ansagen und Sitzungen. Ohne Auswahl bleibt Lara stumm.",
                kicker = "Keine Ansage · keine Sitzung",
                fact = "Hörgerät fehlt",
                footStart = "Nächste Ansage 14:20",
                footEnd = "fällt aus",
                action = StartView.Action("Hörgerät wählen", Remedy.HEARING_AID),
                second = StartView.Action("Zur Einrichtung", Remedy.SETUP),
            ),
            view.alert,
        )
        assertEquals(StartView.Row("Hörgerät", "nicht gewählt", Level.FAULT, leadsTo = Place.EINSTELLUNGEN), view.rows[0])
        assertEquals(StartView.Row("Einrichtung", "1 offen", Level.FAULT, leadsTo = Place.EINSTELLUNGEN), view.rows[4])
        assertEquals(mapOf(Place.EINSTELLUNGEN to Level.FAULT), view.marks)
    }

    @Test
    fun `no hearing aid and nothing planned - the foot counts what is open`() {
        val alert = assertNotNull(view(facts(aid = null, checks = without(SetupIds.HEARING_AID), hourly = false, calendar = calendarOff)).alert)
        assertEquals("Einrichtung", alert.footStart)
        assertEquals("1 offen", alert.footEnd)
    }

    @Test
    fun `a missing permission comes before everything else`() {
        val view = view(
            facts(aid = null, roleHeld = false, checks = without(SetupIds.PERMISSIONS, SetupIds.HEARING_AID, SetupIds.ROLE, SetupIds.VOICE_BUTTON)),
        )
        assertEquals("Störung", view.bar.word)
        val alert = assertNotNull(view.alert)
        assertEquals("Einrichtung fehlt", alert.heading)
        assertEquals("Berechtigungen fehlen.", alert.lead)
        assertEquals("Berechtigungen fehlen", alert.fact)
        assertEquals(StartView.Action("Berechtigungen erteilen", Remedy.PERMISSIONS), alert.action)
        assertEquals(Remedy.SETUP, alert.second?.remedy)
        assertEquals("4 offen", alert.footEnd)
    }

    @Test
    fun `the assistant role missing, or held with its service not bound`() {
        val missing = assertNotNull(view(facts(roleHeld = false, checks = without(SetupIds.ROLE))).alert)
        assertEquals("Lara ist nicht der digitale Assistent.", missing.lead)
        assertEquals(StartView.Action("Assistenten wählen", Remedy.ASSISTANT), missing.action)
        val unbound = assertNotNull(view(facts(roleHeld = true, checks = without(SetupIds.ROLE))).alert)
        assertEquals("Android hat Laras Assistenten-Dienst nicht gebunden.", unbound.lead)
        assertEquals("Dienst nicht gebunden", unbound.fact)
        assertEquals(StartView.Action("Zur Einrichtung", Remedy.SETUP), unbound.action)
        assertNull(unbound.second)
    }

    @Test
    fun `the voice key of the hearing aid not opening Lara`() {
        val view = view(facts(checks = without(SetupIds.VOICE_BUTTON)))
        val alert = assertNotNull(view.alert)
        assertEquals("Die Hörgeräte-Sprachtaste öffnet nicht Lara.", alert.lead)
        assertEquals("Entsperrt einmal ans Hörgerät tippen und Lara mit „Immer“ wählen.", alert.body)
        assertEquals("Störung", view.bar.word)
    }

    @Test
    fun `the listener not running although a remote is enrolled`() {
        val stopped = StartFacts.Listener(running = false, scan = ScanStatus(), sessionOpen = false)
        val view = view(facts(listener = stopped, checks = without(SetupIds.LISTENER)))
        val alert = assertNotNull(view.alert)
        assertEquals("Lara hört nicht zu", alert.heading)
        assertEquals("Der Lausch-Dienst läuft nicht.", alert.lead)
        assertEquals(StartView.Row("Lausch-Dienst", "läuft nicht", Level.FAULT, leadsTo = Place.EINSTELLUNGEN), view.rows[2])
    }

    @Test
    fun `without a remote a listener that does not run is no fault`() {
        val stopped = StartFacts.Listener(running = false, scan = ScanStatus(), sessionOpen = false)
        // the checklist counts it as open all the same
        val view = view(facts(remote = null, listener = stopped, checks = without(SetupIds.LISTENER) + (SetupIds.SHELLY to null)))
        assertNull(view.alert)
        assertEquals(StartView.Row("Lausch-Dienst", "läuft nicht", Level.OFF), view.rows[2])
        assertEquals("Achtung", view.bar.word)
        assertEquals(StartView.Row("Einrichtung", "1 offen", Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN), view.rows[4])
    }

    @Test
    fun `a fault stays on the screen while a session runs`() {
        val view = view(facts(sessionBusy = true, checks = without(SetupIds.VOICE_BUTTON)))
        assertNotNull(view.alert)
        assertEquals(Level.FAULT, view.bar.level)
    }

    @Test
    fun `a fresh phone - the first thing to do, and everything that is open`() {
        val view = view(
            facts(
                checks = mapOf(
                    SetupIds.PERMISSIONS to false, SetupIds.ROLE to false, SetupIds.VOICE_BUTTON to false, SetupIds.HEARING_AID to false,
                    SetupIds.BATTERY to false, SetupIds.SHELLY to null, SetupIds.LISTENER to false, SetupIds.PROMPTS to null,
                ),
                roleHeld = false,
                aid = null,
                remote = null,
                listener = StartFacts.Listener(running = false, scan = ScanStatus(), sessionOpen = false),
                phrases = StartFacts.Phrases(0, 14, State.WARMING),
                hourly = false,
                calendar = calendarOff,
            ),
        )
        assertEquals("Berechtigungen fehlen.", view.alert?.lead)
        assertEquals("6 offen", view.alert?.footEnd)
        assertEquals(
            listOf(
                StartView.Row("Hörgerät", "nicht gewählt", Level.FAULT, leadsTo = Place.EINSTELLUNGEN),
                StartView.Row("Shelly", "nicht angelernt", Level.OFF, leadsTo = Place.EINSTELLUNGEN),
                StartView.Row("Lausch-Dienst", "läuft nicht", Level.OFF),
                StartView.Row("Stimme", "Sätze werden erzeugt · 0 von 14", Level.OFF),
                StartView.Row("Einrichtung", "6 offen", Level.FAULT, leadsTo = Place.EINSTELLUNGEN),
            ),
            view.rows,
        )
        assertEquals(mapOf(Place.EINSTELLUNGEN to Level.FAULT), view.marks)
        assertTrue(view.recent.isEmpty())
    }

    // ---- worth a look

    @Test
    fun `a missing battery exemption is worth a look and marks Einstellungen`() {
        val view = view(facts(checks = without(SetupIds.BATTERY)))
        assertNull(view.alert)
        assertEquals(StartView.Bar("Achtung", Level.ATTENTION, live = false), view.bar)
        assertEquals("Lara hört zu", view.hero)
        assertEquals(Level.OK, view.heroLevel)
        assertIs<StageView.Next>(view.stage)
        assertEquals(StartView.Row("Einrichtung", "1 offen", Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN), view.rows[4])
        assertEquals(mapOf(Place.EINSTELLUNGEN to Level.ATTENTION), view.marks)
    }

    @Test
    fun `the remote - not enrolled, silent since the start, or just pressed`() {
        assertEquals(
            StartView.Row("Shelly", "nicht angelernt", Level.OFF, leadsTo = Place.EINSTELLUNGEN),
            view(facts(remote = null, listener = StartFacts.Listener(true, ScanStatus(off = ScanStatus.NOT_ENROLLED), false))).rows[1],
        )
        assertEquals(
            StartView.Row("Shelly", "seit App-Start kein Druck", Level.OK, name = "…3A:7F"),
            view(facts(remote = StartFacts.Remote("…3A:7F", null))).rows[1],
        )
    }

    @Test
    fun `a missing remote is neither a fault nor worth a look`() {
        val view = view(
            facts(
                remote = null,
                listener = StartFacts.Listener(true, ScanStatus(off = ScanStatus.NOT_ENROLLED), false),
                checks = allInOrder + (SetupIds.SHELLY to null) + (SetupIds.LISTENER to null),
            ),
        )
        assertEquals("Bereit", view.bar.word)
        assertTrue(view.marks.isEmpty())
        assertEquals(StartView.Row("Lausch-Dienst", "läuft · kein Scan", Level.OFF), view.rows[2])
    }

    @Test
    fun `a listener that runs without its scan says why`() {
        fun row(off: String) = view(facts(listener = StartFacts.Listener(true, ScanStatus(off = off), false))).rows[2]
        assertEquals(StartView.Row("Lausch-Dienst", "kein Scan · Bluetooth ist aus", Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN), row(ScanStatus.BLUETOOTH_OFF))
        assertEquals(
            StartView.Row("Lausch-Dienst", "kein Scan · Berechtigung fehlt", Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN),
            row(ScanStatus.NO_SCAN_PERMISSION),
        )
        assertEquals(StartView.Row("Lausch-Dienst", "kein Scan · Start fehlgeschlagen", Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN), row(ScanStatus.SCAN_FAILED))
        // comes by itself: nowhere to go
        assertEquals(StartView.Row("Lausch-Dienst", "Scan startet in bis zu 30 s", Level.ATTENTION), row(ScanStatus.WAITING))
        assertEquals("Achtung", view(facts(listener = StartFacts.Listener(true, ScanStatus(off = ScanStatus.BLUETOOTH_OFF), false))).bar.word)
    }

    @Test
    fun `the phrases - being made, or missing`() {
        assertEquals(
            StartView.Row("Stimme", "Sätze werden erzeugt · 9 von 14", Level.OFF),
            view(facts(phrases = StartFacts.Phrases(9, 14, State.WARMING))).rows[3],
        )
        val failed = view(facts(phrases = StartFacts.Phrases(9, 14, State.FAILED)))
        assertEquals(StartView.Row("Stimme", "9 von 14 Sätze bereit · sonst Töne", Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN), failed.rows[3])
        assertEquals(Level.ATTENTION, failed.marks[Place.EINSTELLUNGEN])
        assertEquals("Achtung", failed.bar.word)
    }

    // ---- privacy

    @Test
    fun `the title of an appointment is in the sentence and in no log`() {
        val view = view(facts())
        assertEquals("In 10 Minuten: Zahnarzt", assertIs<StageView.Next>(view.stage).sentence)
        assertFalse("Zahnarzt" in view.toString())
        assertFalse("Zahnarzt" in view.stage.toString())
    }
}
