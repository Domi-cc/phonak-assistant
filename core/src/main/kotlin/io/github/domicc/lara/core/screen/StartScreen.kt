package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.journal.JournalNames
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.scan.ScanStatus
import io.github.domicc.lara.core.shelly.RemoteWords
import java.time.ZoneId

/** The names of the eight rows of the setup checklist ("Einrichtung"). */
object SetupIds {
    const val PERMISSIONS = "permissions"
    const val ROLE = "role"
    const val VOICE_BUTTON = "voice_button"
    const val HEARING_AID = "hearing_aid"
    const val BATTERY = "battery"
    const val SHELLY = "shelly"
    const val LISTENER = "listener"
    const val PROMPTS = "prompts"
}

/**
 * Everything the start screen is made from, as the app holds it at one moment. Nothing here
 * is new state: the setup checklist the screen reads every second, the stores' values, the
 * journal's newest records and the state of the calendar's last plan.
 *
 * Not a data class: [calendar] carries the titles of an appointment.
 *
 * @param nowElapsedMs the clock the journal's `elapsedMs` is on
 * @param checks the rows of the setup checklist by their [SetupIds]: true in order, false not
 * in order, null neither
 * @param roleHeld the app is Android's digital assistant, whether or not its service is bound
 * @param aid the hearing aid the owner chose; null if he has not
 * @param remote the remote that is enrolled; null if none is
 * @param sessionBusy a session with the hearing aid is running or closing
 * @param sessionIdleMs how long a remote session waits for the next press before it ends
 * @param hourly the hourly announcement is switched on
 * @param journal the journal's newest records, oldest first
 */
class StartFacts(
    val nowMs: Long,
    val nowElapsedMs: Long,
    val zone: ZoneId,
    val checks: Map<String, Boolean?>,
    val roleHeld: Boolean,
    val aid: Aid?,
    val remote: Remote?,
    val listener: Listener,
    val phrases: Phrases,
    val sessionBusy: Boolean,
    val sessionIdleMs: Long,
    val hourly: Boolean,
    val calendar: CalendarFacts,
    val journal: List<JournalRecord>,
) {
    data class Aid(val name: String, val connected: Boolean)

    /**
     * @param address shortened, as the screen shows every address
     * @param lastPressAgoMs null if no press has arrived since the app started
     */
    data class Remote(val address: String, val lastPressAgoMs: Long?)

    /**
     * @param running the listener service runs
     * @param sessionOpen its scan is in the mode of a session
     */
    data class Listener(val running: Boolean, val scan: ScanStatus, val sessionOpen: Boolean)

    /**
     * The spoken phrases for sessions: how many of them are made.
     *
     * @param problem why making them failed, in the phrase cache's own short words; null if it did not
     */
    data class Phrases(val ready: Int, val total: Int, val state: State, val problem: String? = null) {
        enum class State { IDLE, WARMING, FAILED }
    }
}

/**
 * What the stage of the start screen shows; the screen's own stage has the same four states.
 * [caption] and [detail] stand at the top left, [source] and [note] at the foot.
 */
sealed interface StageView {
    val caption: String?
    val detail: String?
    val source: String?
    val note: String?

    /**
     * The next thing Lara says by herself.
     *
     * @param sentence without quotation marks; it can name an appointment and is kept out of [toString]
     * @param time "14:20"
     */
    data class Next(
        val sentence: String,
        val time: String,
        override val caption: String?,
        override val detail: String?,
        override val source: String?,
        override val note: String?,
    ) : StageView {
        override fun toString(): String = "Next(time=$time, caption=$caption, detail=$detail, source=$source, note=$note)"
    }

    /**
     * Something goes into the ear: a session, or an announcement.
     *
     * @param clock how long the session has run; null for an announcement
     * @param said the last thing said, if the journal has its words
     * @param waiting what stands there otherwise
     */
    data class Session(
        val clock: String?,
        val said: String?,
        val waiting: String,
        override val caption: String?,
        override val detail: String?,
        override val source: String?,
        override val note: String?,
    ) : StageView

    /** Nothing is planned, or what is planned could not be found out ([level] is then [Level.ATTENTION]). */
    data class Empty(
        val text: String,
        val level: Level,
        override val caption: String?,
        override val detail: String?,
        override val source: String?,
        override val note: String?,
    ) : StageView

    /**
     * The hearing aid is chosen and not connected: calm, no fault.
     *
     * @param sentence without its full stop
     * @param time of the announcement that will not be heard, if one is ahead
     */
    data class Calm(
        val sentence: String,
        val line: String,
        val time: String?,
        override val caption: String?,
        override val detail: String?,
        override val source: String?,
        override val note: String?,
    ) : StageView
}

/**
 * The model of the start screen, and of what every place shows around its page: the word in
 * the top bar and the marks in the menu.
 *
 * @param hero the one large sentence, without its full stop; null while [alert] stands in its place
 * @param heroLevel colours that full stop
 * @param stage null while [alert] stands in its place
 * @param alert a real fault; then the red block is shown instead of sentence and stage
 * @param rows the five rows of "Zustand"
 * @param marks the places of the menu where something has to be put right
 */
data class StartView(
    val bar: Bar,
    val marks: Map<Place, Level>,
    val hero: String?,
    val heroLevel: Level,
    val stage: StageView?,
    val alert: Alert?,
    val rows: List<Row>,
    val recent: List<RecentLine>,
) {
    /**
     * The answer to "is everything in order" in one word, on every screen.
     *
     * @param live something is going into the ear right now
     */
    data class Bar(val word: String, val level: Level, val live: Boolean)

    /**
     * @param state the word that must be readable ("verbunden")
     * @param name what the state is said about, shown before it ("R-Phonak Hörgerät")
     * @param leadsTo the place where what this row complains about is put right
     */
    data class Row(val label: String, val state: String, val level: Level, val name: String? = null, val leadsTo: Place? = null)

    /**
     * @param heading two or three words, without the exclamation mark
     * @param lead what is wrong, in one sentence
     * @param body what to do about it
     * @param kicker what it means for the owner right now
     * @param fact the upper strip's right end
     * @param footStart the two ends of the lower strip
     * @param action the remedy
     * @param second another way on, if there is one
     */
    data class Alert(
        val heading: String,
        val lead: String,
        val body: String,
        val kicker: String,
        val fact: String,
        val footStart: String,
        val footEnd: String,
        val action: Action,
        val second: Action? = null,
    )

    data class Action(val label: String, val remedy: Remedy)

    /** What a button of the alert does; the app has the calls. */
    enum class Remedy {
        /** Ask Android for the permissions. */
        PERMISSIONS,

        /** Open the choice of the hearing aid. */
        HEARING_AID,

        /** Open Android's settings for the digital assistant. */
        ASSISTANT,

        /** Go to the checklist under Einstellungen. */
        SETUP,
    }
}

/**
 * Makes the start screen from the facts: the sentence, the stage, the rows, the word of the
 * top bar and the marks of the menu.
 *
 * What counts as what:
 * - A REAL FAULT (red, the alert in place of sentence and stage): a permission is missing, no
 *   hearing aid is chosen, the assistant role is missing or its service is not bound, the
 *   hearing aid's voice key does not open Lara, or the listener does not run although a
 *   remote is enrolled. The first of these, in that order, is the one shown.
 * - CALM (amber): the hearing aid is chosen and not connected. It lies in its charger every night.
 * - WORTH A LOOK (amber word "Achtung" and a mark in the menu, the stage as usual): anything
 *   else of the checklist that is not in order, phrases that could not be made, a listener
 *   that runs without its scan, a calendar that may not or cannot be read.
 * - A missing remote is none of these.
 */
object StartScreen {

    const val LISTENING = "Lara hört zu"
    const val SESSION = "Sitzung läuft"
    const val SPEAKING = "Lara spricht"
    const val SILENCE_TEST = "Stille-Test läuft"

    /** While the hearing aid is not connected. An agent's choice of words, not the owner's. */
    const val WAITING = "Lara wartet"

    const val NOT_CONNECTED = "Hörgerät nicht verbunden"
    const val IN_THE_CHARGER = "Liegt es im Ladegerät, ist das in Ordnung."

    /** An announcement that began longer ago than this and has no end in the journal is not playing any more. */
    internal const val SPEAKING_AT_MOST_MS = 40_000L

    fun of(facts: StartFacts): StartView {
        val outlook = NextAnnouncement.of(facts.nowMs, facts.zone, facts.hourly, facts.calendar)
        val open = facts.checks.values.count { it == false }
        val alert = alert(facts, outlook, open)
        val rows = rows(facts, open, alert != null)
        val speaking = if (facts.sessionBusy) null else speaking(facts)
        val calm = facts.aid?.connected == false
        val calendarTrouble = outlook.calendar == NextAnnouncement.CalendarState.NO_PERMISSION ||
            outlook.calendar == NextAnnouncement.CalendarState.UNREADABLE
        val toFix = open > 0 || rows.any { it.level == Level.ATTENTION && it.leadsTo != null }

        val marks = buildMap {
            if (calendarTrouble) put(Place.ANSAGEN, Level.ATTENTION)
            if (alert != null) put(Place.EINSTELLUNGEN, Level.FAULT) else if (toFix) put(Place.EINSTELLUNGEN, Level.ATTENTION)
        }
        val bar = when {
            alert != null -> StartView.Bar(if (facts.aid == null && facts.checks[SetupIds.PERMISSIONS] != false) "Stumm" else "Störung", Level.FAULT, live = false)
            facts.sessionBusy -> StartView.Bar("Sitzung", Level.OK, live = true)
            speaking != null -> StartView.Bar(if (speaking.silence) "Stille" else "Spricht", Level.OK, live = true)
            calm || toFix || calendarTrouble -> StartView.Bar("Achtung", Level.ATTENTION, live = false)
            else -> StartView.Bar("Bereit", Level.OK, live = false)
        }
        val recent = Recent.lines(facts.journal, facts.nowMs, facts.zone)
        if (alert != null) return StartView(bar, marks, null, Level.FAULT, null, alert, rows, recent)

        return when {
            facts.sessionBusy -> StartView(bar, marks, SESSION, Level.OK, session(facts), null, rows, recent)
            speaking != null ->
                StartView(bar, marks, if (speaking.silence) SILENCE_TEST else SPEAKING, Level.OK, speaking.stage, null, rows, recent)
            calm -> StartView(bar, marks, WAITING, Level.ATTENTION, calm(facts, outlook), null, rows, recent)
            else -> StartView(bar, marks, LISTENING, Level.OK, ahead(facts, outlook), null, rows, recent)
        }
    }

    // ---- the alert

    private fun alert(facts: StartFacts, outlook: NextAnnouncement.Outlook, open: Int): StartView.Alert? {
        val toSetup = StartView.Action("Zur Einrichtung", StartView.Remedy.SETUP)
        val setupFoot = "Einrichtung" to "$open offen"
        fun alert(heading: String, lead: String, body: String, kicker: String, fact: String, action: StartView.Action, second: StartView.Action?) =
            StartView.Alert(heading, lead, body, kicker, fact, setupFoot.first, setupFoot.second, action, second)
        return when {
            facts.checks[SetupIds.PERMISSIONS] == false -> alert(
                heading = "Einrichtung fehlt",
                lead = "Berechtigungen fehlen.",
                body = "Ohne Mikrofon, Geräte in der Nähe und Mitteilungen kann Lara weder zuhören noch ins Hörgerät sprechen.",
                kicker = "Keine Ansage · keine Sitzung",
                fact = "Berechtigungen fehlen",
                action = StartView.Action("Berechtigungen erteilen", StartView.Remedy.PERMISSIONS),
                second = toSetup,
            )
            facts.aid == null -> {
                val first = outlook.first
                StartView.Alert(
                    heading = "Lara ist stumm",
                    lead = "Kein Hörgerät gewählt.",
                    body = "Nur an das gewählte Gerät gehen Töne, Ansagen und Sitzungen. Ohne Auswahl bleibt Lara stumm.",
                    kicker = "Keine Ansage · keine Sitzung",
                    fact = "Hörgerät fehlt",
                    footStart = if (first == null) setupFoot.first else "Nächste Ansage " + ScreenWords.time(first.atMs, facts.zone),
                    footEnd = if (first == null) setupFoot.second else "fällt aus",
                    action = StartView.Action("Hörgerät wählen", StartView.Remedy.HEARING_AID),
                    second = toSetup,
                )
            }
            facts.checks[SetupIds.ROLE] == false && !facts.roleHeld -> alert(
                heading = "Einrichtung fehlt",
                lead = "Lara ist nicht der digitale Assistent.",
                body = "In Android als digitalen Assistenten Lara wählen. Ohne die Rolle darf die App aus dem Hintergrund keine Sitzung öffnen.",
                kicker = "Keine Sitzung aus der Tasche",
                fact = "Assistentenrolle fehlt",
                action = StartView.Action("Assistenten wählen", StartView.Remedy.ASSISTANT),
                second = toSetup,
            )
            facts.checks[SetupIds.ROLE] == false -> alert(
                heading = "Einrichtung fehlt",
                lead = "Android hat Laras Assistenten-Dienst nicht gebunden.",
                body = "Lara ist als digitaler Assistent gewählt, aber ihr Dienst läuft nicht. Ohne ihn darf die App aus dem Hintergrund keine Sitzung öffnen.",
                kicker = "Keine Sitzung aus der Tasche",
                fact = "Dienst nicht gebunden",
                action = toSetup,
                second = null,
            )
            facts.checks[SetupIds.VOICE_BUTTON] == false -> alert(
                heading = "Einrichtung fehlt",
                lead = "Die Hörgeräte-Sprachtaste öffnet nicht Lara.",
                body = "Entsperrt einmal ans Hörgerät tippen und Lara mit „Immer“ wählen.",
                kicker = "Kein Tap am Hörgerät",
                fact = "Sprachtaste",
                action = toSetup,
                second = null,
            )
            facts.remote != null && !facts.listener.running -> alert(
                heading = "Lara hört nicht zu",
                lead = "Der Lausch-Dienst läuft nicht.",
                body = "Ohne ihn hört Lara den Shelly nicht. Der Tap am Hörgerät geht weiter.",
                kicker = "Kein Shelly",
                fact = "Lausch-Dienst",
                action = toSetup,
                second = null,
            )
            else -> null
        }
    }

    // ---- the rows of "Zustand"

    /**
     * The words and colours are the checklist's ([Checklist]): one fact reads the same here
     * and under "Einstellungen". A row leads somewhere when there is something to do about it.
     */
    private fun rows(facts: StartFacts, open: Int, fault: Boolean): List<StartView.Row> {
        val listener = Checklist.listener(facts.listener, enrolled = facts.remote != null)
        val phrases = Checklist.phrases(facts.phrases)
        return listOf(
            // not connected is calm: nothing to put right, so that row leads nowhere
            row("Hörgerät", Checklist.aid(facts.aid), leads = facts.aid == null),
            row("Shelly", Checklist.remote(facts.remote), leads = facts.remote == null),
            // a scan that waits for Android's budget comes by itself: nowhere to go
            row("Lausch-Dienst", listener, leads = listener.ok == false && facts.listener.scan.off != ScanStatus.WAITING),
            row(Checklist.PHRASES, phrases, leads = phrases.ok != true && facts.phrases.state != StartFacts.Phrases.State.WARMING),
            when {
                open == 0 -> StartView.Row("Einrichtung", "alles in Ordnung", Level.OK)
                else -> StartView.Row("Einrichtung", "$open offen", if (fault) Level.FAULT else Level.ATTENTION, leadsTo = Place.EINSTELLUNGEN)
            },
        )
    }

    private fun row(label: String, reading: Checklist.Reading, leads: Boolean) =
        StartView.Row(label, reading.state, reading.level, reading.name, if (leads) Place.EINSTELLUNGEN else null)

    // ---- the stage

    private const val NEXT = "Nächste Ansage"

    /** Nothing is going into the ear and the hearing aid is there: what Lara says next. */
    private fun ahead(facts: StartFacts, outlook: NextAnnouncement.Outlook): StageView {
        val first = outlook.first
        val calendar = when (outlook.calendar) {
            NextAnnouncement.CalendarState.OFF -> "Termine aus"
            NextAnnouncement.CalendarState.NO_PERMISSION -> "Kalender-Berechtigung fehlt"
            NextAnnouncement.CalendarState.PLANNING -> "Kalender wird gelesen"
            NextAnnouncement.CalendarState.UNREADABLE -> "Kalender nicht lesbar"
            NextAnnouncement.CalendarState.ON -> "Termine an"
        }
        val hourly = if (outlook.hourly) "Stundenansage an" else "Stundenansage aus"
        if (first != null) {
            val then = outlook.then?.let { "Danach " + ScreenWords.time(it.atMs, facts.zone) }
            return StageView.Next(
                sentence = first.sentence,
                time = ScreenWords.time(first.atMs, facts.zone),
                caption = NEXT,
                detail = ScreenWords.ahead(first.atMs - facts.nowMs),
                source = when (first.kind) {
                    NextAnnouncement.Kind.REMINDER -> "Termin · Beginn " + ScreenWords.time(first.beginMs ?: first.atMs, facts.zone)
                    NextAnnouncement.Kind.HOUR -> "Stundenansage"
                },
                // what else could come, when nothing does: the switch that is off, or what is the matter
                note = then ?: if (first.kind == NextAnnouncement.Kind.HOUR) calendar else hourly,
            )
        }
        // one short sentence on the stage; where to go about it stands in the line above
        return when (outlook.calendar) {
            NextAnnouncement.CalendarState.NO_PERMISSION ->
                StageView.Empty("Die Berechtigung für den Kalender fehlt.", Level.ATTENTION, NEXT, "unter Ansagen erlauben", hourly, null)
            NextAnnouncement.CalendarState.UNREADABLE -> StageView.Empty(
                "Der Kalender des Telefons ließ sich nicht lesen.", Level.ATTENTION, NEXT, "mehr im Protokoll unter Debug", hourly, null,
            )
            NextAnnouncement.CalendarState.PLANNING -> StageView.Empty("Der Kalender wird gelesen.", Level.OFF, NEXT, "noch unbekannt", hourly, calendar)
            NextAnnouncement.CalendarState.ON ->
                StageView.Empty("Keine Ansage in den nächsten 24 Stunden.", Level.OFF, NEXT, "keine geplant", hourly, calendar)
            NextAnnouncement.CalendarState.OFF ->
                StageView.Empty("Lara sagt von sich aus nichts an.", Level.OFF, NEXT, "unter Ansagen einschalten", hourly, calendar)
        }
    }

    private fun calm(facts: StartFacts, outlook: NextAnnouncement.Outlook): StageView {
        val first = outlook.first
        return StageView.Calm(
            sentence = NOT_CONNECTED,
            line = IN_THE_CHARGER,
            time = first?.let { ScreenWords.time(it.atMs, facts.zone) },
            caption = NEXT,
            detail = if (first == null) "keine geplant" else "fällt ohne Hörgerät aus",
            source = facts.aid?.name,
            note = "Verbindet sich von selbst",
        )
    }

    /** A session is running: what its lines in the journal say about it, as far as they are there. */
    private fun session(facts: StartFacts): StageView {
        val records = facts.journal
        // the first line of the session that runs: the newest one with no end after it
        var start = -1
        for (index in records.indices.reversed()) {
            val type = records[index].type
            if (type == JournalNames.SESSION_END) break
            if (type == Recent.SESSION_START) {
                start = index
                break
            }
        }
        val begun = records.getOrNull(start)?.takeIf { it.elapsedMs <= facts.nowElapsedMs }
        if (begun == null) return StageView.Session(null, null, "$SESSION.", "Sitzung", "wird geöffnet", "Sitzung", null)

        val program = program(records, start)
        val press = records.subList(start, records.size).lastOrNull { it.type == "session_remote_press" }
        val said = press?.let { RemoteWords.press(it.fields["button"], it.fields["gesture"]) }
        val linkUp = records.subList(start, records.size).any { it.type == Recent.LINK_UP }
        return StageView.Session(
            clock = ScreenWords.running(facts.nowElapsedMs - begun.elapsedMs),
            said = said,
            waiting = when (program) {
                Program.ECHO -> "Echo-Test läuft."
                Program.COUNT -> "Zählsitzung läuft."
                else -> "$SESSION."
            },
            caption = if (said != null) "Zuletzt gesagt" else "Sitzung",
            detail = when {
                said != null -> ScreenWords.agoSentence(facts.nowElapsedMs - press.elapsedMs)
                linkUp -> "noch nichts gesagt"
                else -> "wird geöffnet"
            },
            source = when (program) {
                Program.REMOTE -> "Shelly-Sitzung"
                Program.ECHO -> "Echo-Test"
                Program.COUNT -> "Zählsitzung"
                null -> "Sitzung"
            },
            note = if (program == Program.REMOTE) "Endet nach ${facts.sessionIdleMs / 1000} s Ruhe" else null,
        )
    }

    private enum class Program { REMOTE, ECHO, COUNT }

    /** Which program the session runs: what the router decided for the input that opened it. */
    private fun program(records: List<JournalRecord>, start: Int): Program? {
        for (index in start - 1 downTo 0) {
            val record = records[index]
            if (record.type == JournalNames.SESSION_END) return null
            if (record.type != "input_routed") continue
            return when (record.fields["route"]) {
                "start_remote", "wake_remote" -> Program.REMOTE
                "start_echo" -> Program.ECHO
                "start_count" -> Program.COUNT
                // an input that was only held or handed on: the one that opened the session is further back
                else -> continue
            }
        }
        return null
    }

    private class Speaking(val silence: Boolean, val stage: StageView)

    /**
     * An announcement is playing: the journal has its start and not yet its end. A start
     * without an end that is older than an announcement can last is left over from a process
     * that ended, and is not playing.
     */
    private fun speaking(facts: StartFacts): Speaking? {
        val records = facts.journal
        for (index in records.indices.reversed()) {
            val record = records[index]
            val age = facts.nowElapsedMs - record.elapsedMs
            if (age > SPEAKING_AT_MOST_MS) return null
            when (record.type) {
                // announcements play one at a time: the newest line about any of them decides
                Spoken.END, Spoken.SKIPPED, Spoken.ERROR -> return null
                Spoken.START -> {
                    if (age < 0) return null
                    val name = Spoken.name(record)
                    val silence = name == "Stille-Test"
                    val said = record.fields["text"] as? String
                    val stage = StageView.Session(
                        clock = null,
                        said = said,
                        waiting = when {
                            silence -> "Stille im Musik-Kanal."
                            name == "Ansage" || name == "Lautstärke-Probe" -> "$SPEAKING."
                            // a reminder: the journal does not have its words
                            else -> "$name."
                        },
                        caption = "Jetzt im Ohr",
                        detail = null,
                        source = if (record.fields["reason"] == Spoken.HOURLY) "Stundenansage" else name,
                        note = null,
                    )
                    return Speaking(silence, stage)
                }
            }
        }
        return null
    }
}
