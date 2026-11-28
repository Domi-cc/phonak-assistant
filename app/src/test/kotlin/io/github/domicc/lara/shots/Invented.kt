package io.github.domicc.lara.shots

import io.github.domicc.lara.core.announce.VolumeLive
import io.github.domicc.lara.core.calendar.InstanceKey
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.scan.ScanStatus
import io.github.domicc.lara.core.screen.CalendarFacts
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.SetupFacts
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.ui.CalendarLine
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The state the pictures of the places are drawn from: invented, and the same in every run. A
 * Saturday afternoon on a phone on which everything is set up, with a hearing aid, a remote
 * and an appointment that exist nowhere. No address, name or title here is a real one.
 */
object Invented {

    val zone: ZoneId = ZoneId.of("Europe/Berlin")

    /** What the pictures show as the app's build line. */
    const val BUILD = "Build 24 · 0.1.0-dev · 9ff1cad"

    const val AID = "R-Phonak Hörgerät"

    /** The end of the remote's address, as the screen shows every address. */
    const val REMOTE = "…3A:7F"

    /** A moment on the invented day. */
    fun at(hour: Int, minute: Int = 0, second: Int = 0): Long =
        ZonedDateTime.of(2026, 11, 28, hour, minute, second, 0, zone).toInstant().toEpochMilli()

    /** A moment on the day after the invented one. */
    fun tomorrow(hour: Int, minute: Int = 0): Long =
        ZonedDateTime.of(2026, 11, 29, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    /** The moment of the pictures. */
    val now: Long = at(14, 2)

    /** The invented phone was started at six in the morning; its other clocks count from there. */
    fun elapsed(wallMs: Long): Long = wallMs - at(6)

    /** A line of the journal. */
    fun record(wallMs: Long, type: String, vararg fields: Pair<String, Any?>): JournalRecord =
        JournalRecord(wallMs, elapsed(wallMs), elapsed(wallMs), type, fields.toMap())

    /** The dentist at half past two: the reminder comes at 14:20. */
    val dentist = Reminder(at(14, 30), listOf(InstanceKey(1, at(14, 30))), listOf("Zahnarzt"))

    fun calendar(next: Reminder? = dentist, enabled: Boolean = true, permission: Boolean = true, readable: Boolean = true) =
        CalendarFacts(enabled, permission, planned = true, readable = readable, next = next)

    val calendarOff = calendar(next = null, enabled = false)

    /**
     * The calendars of the invented phone. Real accounts are named by their e-mail address;
     * these are not, so that no file holds anything that looks like one.
     */
    val calendars: List<CalendarLine> = listOf(
        CalendarLine(1, "Privat", "Beispielkonto", checked = true),
        CalendarLine(2, "Familie", "Beispielkonto", checked = true),
        CalendarLine(3, "Feiertage in Deutschland", "Beispielkonto", checked = false),
    )

    /** What happened earlier on the invented day: a session with three presses, and the announcement at two. */
    val earlier: List<JournalRecord> = listOf(
        record(at(13, 41, 2), "tap_intent"),
        record(at(13, 41, 2), "input_routed", "origin" to "tap", "route" to "start_remote"),
        record(at(13, 41, 2), "session_start", "trigger" to "tap"),
        record(at(13, 41, 3), "session_link_up", "ms" to 700L, "trigger" to "tap"),
        record(at(13, 41, 9), "shelly_press", "button" to 1L, "gesture" to "press"),
        record(at(13, 41, 19), "session_remote_end", "presses" to 3L, "reason" to "button"),
        record(at(13, 41, 20), "session_end", "result" to "ok", "trigger" to "tap"),
        record(at(14, 0, 0), "announce_start", "reason" to "hourly", "text" to "14 Uhr"),
        record(at(14, 0, 2), "announce_end", "reason" to "hourly", "result" to "ok"),
    )

    /** A session a tap opened twelve seconds before [now], and the one press it has announced so far. */
    val sessionRunning: List<JournalRecord> = listOf(
        record(at(14, 1, 48), "tap_intent"),
        record(at(14, 1, 48), "input_routed", "origin" to "tap", "route" to "start_remote"),
        record(at(14, 1, 48), "session_start", "trigger" to "tap"),
        record(at(14, 1, 49), "session_link_up", "ms" to 700L, "trigger" to "tap"),
        record(at(14, 1, 58), "shelly_press", "button" to 1L, "gesture" to "press"),
        record(at(14, 1, 58), "session_remote_press", "button" to 1L, "gesture" to "press"),
    )

    /** The phone in a pocket: display off, locked, asleep. */
    private val pocket = mapOf("screenOn" to false, "locked" to true, "doze" to true)

    /**
     * The journal after an ear test on the invented day, as the tabs of "Debug" list it: a
     * session and the hourly announcement out of the pocket, a rehearsal that was held back,
     * the silence test and the marker "Klingt wieder normal".
     */
    val journalOfATest: List<JournalRecord> = listOf(
        record(at(13, 41, 2) + 311, "tap_intent").copy(ctx = pocket),
        record(at(13, 41, 3) + 55, "session_link_up", "ms" to 744L, "method" to "voice_recognition", "trigger" to "tap").copy(ctx = pocket),
        record(at(13, 41, 9) + 905, "shelly_press", "button" to 1L, "gesture" to "press", "missedBefore" to 0L).copy(ctx = pocket),
        record(at(13, 41, 20) + 18, "session_end", "result" to "ok", "trigger" to "tap").copy(ctx = pocket),
        record(at(14, 0, 2) + 48, "announce_start", "reason" to "hourly").copy(ctx = pocket),
        record(at(14, 0, 5) + 731, "announce_end", "reason" to "hourly", "result" to "ok").copy(ctx = pocket),
        record(at(14, 1, 40) + 7, "calendar_test_skipped", "kind" to "rehearsal", "why" to "session_busy"),
        record(at(14, 1, 56) + 12, "announce_start", "reason" to "screen_silence", "silence" to true),
        record(at(14, 2, 4) + 120, "announce_end", "reason" to "screen_silence", "silence" to true, "result" to "ok"),
        record(at(14, 2, 11) + 482, "marker", "text" to "surroundings_normal", "origin" to "screen"),
    )

    val listening = StartFacts.Listener(running = true, scan = ScanStatus(ScanMode.LOW_POWER, off = null), sessionOpen = false)
    val inSession = StartFacts.Listener(running = true, scan = ScanStatus(ScanMode.BALANCED, off = null), sessionOpen = true)
    val notRunning = StartFacts.Listener(running = false, scan = ScanStatus(), sessionOpen = false)

    /** Android's volumes: the hearing aid is the output, media at step 18 of 25, the assistant volume at 5 of 15. */
    val volumes = VolumeLive(
        aidSelected = true,
        mediaToAid = true,
        assistantToAid = true,
        mediaStep = 18,
        mediaMax = 25,
        mediaMuted = false,
        mediaFixed = false,
        assistantStep = 5,
        assistantMax = 15,
        doNotDisturb = false,
    )

    /** The same with the hearing aid in its charger: sound would go to the phone's speaker. */
    val volumesWithoutAid = volumes.copy(mediaToAid = false, assistantToAid = false, mediaStep = 9)

    /**
     * What the app reads from Android for the setup checklist; everything set up and in
     * order unless said otherwise. The rows are then worded and coloured as the app's are
     * ([Checklist.rows]).
     */
    fun setupFacts(
        missing: List<String> = emptyList(),
        roleHeld: Boolean = true,
        serviceBound: Boolean = roleHeld,
        voiceKey: SetupFacts.VoiceKey = SetupFacts.VoiceKey.LARA,
        voiceKeyApp: String? = null,
        aid: StartFacts.Aid? = StartFacts.Aid(AID, connected = true),
        batteryExempt: Boolean = true,
        remote: StartFacts.Remote? = StartFacts.Remote(REMOTE, 21 * 60_000L),
        listener: StartFacts.Listener = listening,
        phrases: StartFacts.Phrases = StartFacts.Phrases(14, 14, StartFacts.Phrases.State.IDLE),
    ) = SetupFacts(PERMISSIONS, missing, roleHeld, serviceBound, voiceKey, voiceKeyApp, aid, batteryExempt, remote, listener, phrases)

    /** The runtime permissions the app asks for, as Android names them. */
    val PERMISSIONS = listOf(
        "android.permission.RECORD_AUDIO",
        "android.permission.BLUETOOTH_CONNECT",
        "android.permission.BLUETOOTH_SCAN",
        "android.permission.POST_NOTIFICATIONS",
    )

    /** A phone on which nothing is set up yet, while the phrases are being made. */
    fun freshSetup(phrases: StartFacts.Phrases = StartFacts.Phrases(3, 14, StartFacts.Phrases.State.WARMING)) = setupFacts(
        missing = PERMISSIONS,
        roleHeld = false,
        voiceKey = SetupFacts.VoiceKey.NO_DEFAULT,
        aid = null,
        batteryExempt = false,
        remote = null,
        listener = notRunning,
        phrases = phrases,
    )

    /**
     * The facts of the places that go with a checklist, the way the app makes them: which
     * rows are in order, the two devices, the listener and the phrases all come from [setup].
     */
    fun facts(
        setup: SetupFacts,
        sessionBusy: Boolean = false,
        hourly: Boolean = true,
        calendar: CalendarFacts = calendar(),
        journal: List<JournalRecord> = earlier,
    ) = facts(
        checks = Checklist.checks(Checklist.rows(setup)),
        roleHeld = setup.roleHeld,
        aid = setup.aid,
        remote = setup.remote,
        listener = setup.listener,
        phrases = setup.phrases,
        sessionBusy = sessionBusy,
        hourly = hourly,
        calendar = calendar,
        journal = journal,
    )

    /** Everything set up and in order, the hourly announcement on, an appointment at half past two. */
    fun facts(
        nowMs: Long = now,
        checks: Map<String, Boolean?> = Checklist.checks(Checklist.rows(setupFacts())),
        roleHeld: Boolean = true,
        aid: StartFacts.Aid? = StartFacts.Aid(AID, connected = true),
        remote: StartFacts.Remote? = StartFacts.Remote(REMOTE, 21 * 60_000L),
        listener: StartFacts.Listener = listening,
        phrases: StartFacts.Phrases = StartFacts.Phrases(14, 14, StartFacts.Phrases.State.IDLE),
        sessionBusy: Boolean = false,
        hourly: Boolean = true,
        calendar: CalendarFacts = calendar(),
        journal: List<JournalRecord> = earlier,
    ) = StartFacts(
        nowMs = nowMs,
        nowElapsedMs = elapsed(nowMs),
        zone = zone,
        checks = checks,
        roleHeld = roleHeld,
        aid = aid,
        remote = remote,
        listener = listener,
        phrases = phrases,
        sessionBusy = sessionBusy,
        sessionIdleMs = 30_000,
        hourly = hourly,
        calendar = calendar,
        journal = journal,
    )
}
