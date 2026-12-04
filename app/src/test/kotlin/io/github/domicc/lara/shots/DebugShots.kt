package io.github.domicc.lara.shots

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import io.github.domicc.lara.core.audio.ChannelNow
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.screen.Answer
import io.github.domicc.lara.core.screen.Answers
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.JournalLines
import io.github.domicc.lara.core.screen.Level
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.Pressed
import io.github.domicc.lara.core.screen.SetupFacts
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.core.screen.StartScreen
import io.github.domicc.lara.core.screen.ZaehlerScreen
import io.github.domicc.lara.core.stats.DayStats
import io.github.domicc.lara.shots.Invented.at
import io.github.domicc.lara.shots.Invented.elapsed
import io.github.domicc.lara.shots.Invented.facts
import io.github.domicc.lara.shots.Invented.record
import io.github.domicc.lara.ui.DebugLiveTestContent
import io.github.domicc.lara.ui.DebugProtokollContent
import io.github.domicc.lara.ui.DebugStartenContent
import io.github.domicc.lara.ui.DebugTab
import io.github.domicc.lara.ui.DebugZaehlerContent
import io.github.domicc.lara.ui.HeardDevice
import io.github.domicc.lara.ui.JournalActions
import io.github.domicc.lara.ui.LaraFrame
import io.github.domicc.lara.ui.LiveFigures
import io.github.domicc.lara.ui.LiveLine
import io.github.domicc.lara.ui.LiveTestActions
import io.github.domicc.lara.ui.PassiveScan
import io.github.domicc.lara.ui.ScanLine
import io.github.domicc.lara.ui.StartenActions
import io.github.domicc.lara.ui.StartenAnswers
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.tone
import org.junit.Test

/**
 * Place 04, "Debug", tab by tab and in each of their states. The state is invented
 * ([Invented]) and goes the way the app's own does: journal records through the models in
 * `core` (the lines of the journal, the answer lines, the counters), then the content
 * composables inside the frame every place stands in.
 *
 * `debug-…` is a tab as a phone shows it when it is opened; `…-full` is a page that scrolls,
 * in one piece. "Starten" and "Protokoll" do not scroll as pages: they share out the height
 * they get, and the journal scrolls inside them.
 */
class DebugShots : ShotTest() {

    // ---- Starten

    /** All is well, and nothing was pressed yet: the tools as they are found. */
    @Test
    fun starten() = starten("debug")

    /**
     * After an ear test: the silence was played, "Klingt wieder normal" was pressed, a note
     * was written. Each has its answer under it.
     */
    @Test
    fun startenAfterAnEarTest() {
        val journal = Invented.journalOfATest + record(at(14, 2, 30) + 5, "marker", "text" to "Fenster offen, Radio aus", "origin" to "screen")
        starten(
            "debug-ear-test",
            journal = journal,
            answers = StartenAnswers(
                started = Answers.announcement("screen", since, journal + record(at(14, 1, 12), "announce_end", "reason" to "screen", "result" to "ok")),
                earTest = Answers.marker(since, journal, surroundings = true),
                marker = Answers.marker(since, journal, surroundings = false),
            ),
        )
    }

    /** A session started from the screen is running; the marker field holds a note that is not written yet. */
    @Test
    fun startenInASession() {
        val journal = Invented.journalOfATest + listOf(
            record(at(14, 1, 48), "input_routed", "origin" to "screen", "route" to "start_remote", "program" to "remote"),
            record(at(14, 1, 48) + 40, "session_start", "trigger" to "screen", "program" to "remote"),
            record(at(14, 1, 49) + 2, "session_link_up", "ms" to 702L, "trigger" to "screen"),
            record(at(14, 1, 58) + 610, "shelly_press", "button" to 1L, "gesture" to "press", "missedBefore" to 0L),
        )
        starten(
            "debug-session",
            facts = facts(sessionBusy = true, listener = Invented.inSession, journal = Invented.earlier + Invented.sessionRunning),
            journal = journal,
            answers = StartenAnswers(started = Answers.session(Pressed(elapsed(at(14, 1, 47)), at(14, 1, 47)), journal)),
            marker = "50 Drücke, Taste 1",
        )
    }

    /** The hearing aid in its charger: "Ansage jetzt" was skipped, and the line says so in amber. */
    @Test
    fun startenCalm() {
        val journal = Invented.journalOfATest + record(at(14, 2, 20) + 3, "announce_skipped", "reason" to "screen", "why" to "hearing_aid_not_connected")
        starten(
            "debug-calm",
            facts = facts(Invented.setupFacts(aid = StartFacts.Aid(Invented.AID, connected = false))),
            journal = journal,
            answers = StartenAnswers(started = Answers.announcement("screen", since, journal)),
        )
    }

    /** A real fault (the voice key opens another app), and a session that failed: the line is red. */
    @Test
    fun startenFailed() {
        val journal = Invented.journalOfATest + listOf(
            record(at(14, 2, 20) + 3, "session_start", "trigger" to "screen", "program" to "echo"),
            record(at(14, 2, 26) + 9, "session_end", "trigger" to "screen", "result" to "link_timeout"),
        )
        starten(
            "debug-alert",
            facts = facts(Invented.setupFacts(voiceKey = SetupFacts.VoiceKey.OTHER, voiceKeyApp = "com.example.assistant")),
            journal = journal,
            answers = StartenAnswers(
                started = Answers.session(since, journal),
                earTest = Answer("Übersprungen · Sitzung läuft", at(14, 2, 22), Level.ATTENTION),
            ),
        )
    }

    /** A phone on which nothing is set up: no remote, so no remote session; the journal has its first lines. */
    @Test
    fun startenOnAFreshPhone() = starten(
        "debug-fresh",
        facts = fresh,
        remoteEnrolled = false,
        journal = listOf(
            record(at(14, 1, 58) + 301, "process_start", "versionCode" to 24L, "commit" to "9ff1cad", "uncommitted" to false),
            record(at(14, 1, 58) + 377, "listener_refused", "why" to "no_permission", "reason" to "main_activity"),
        ),
    )

    @Test
    fun startenWithAnEmptyJournal() = starten("debug-empty", journal = emptyList(), screens = Screens.reference)

    /** The scan of the live test was started and the owner came back to "Starten": the tab says that it runs. */
    @Test
    fun startenWhileTheLiveScanRuns() = starten("debug-live-scan", liveScan = true, screens = listOf(Screens.phoneDark, Screens.narrow))

    // ---- Zähler

    @Test
    fun zaehler() = zaehler("debug-zaehler")

    @Test
    fun zaehlerFullLength() = zaehler("debug-zaehler-full", pageHeightDp = 1720)

    /** A day on which nothing happened yet, and openings whose length is not known. */
    @Test
    fun zaehlerAtTheStartOfADay() = zaehler(
        "debug-zaehler-zero",
        stats = DayStats(mediaOpenings = 2, mediaUnknown = 2),
        facts = fresh,
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
        pageHeightDp = 1260,
    )

    // ---- Live-Test

    /** The scan is running; the enrolled remote was pressed three times, and one event before the last was lost. */
    @Test
    fun liveTest() = liveTest("debug-live-test")

    @Test
    fun liveTestFullLength() = liveTest("debug-live-test-full", pageHeightDp = 1720)

    /** As the tab is found: nothing started, nothing heard. */
    @Test
    fun liveTestBeforeTheScan() = liveTest(
        "debug-live-test-idle",
        scan = ScanLine(running = false, "Scan läuft nicht", Tone.Off),
        figures = LiveFigures(0, 0, 0),
        devices = emptyList(),
        events = emptyList(),
        packets = emptyList(),
        pageHeightDp = 1000,
    )

    /**
     * No remote enrolled, the permission for nearby devices missing, on an Android that
     * cannot scan passively: the line beside the button says why nothing runs.
     */
    @Test
    fun liveTestOnAFreshPhone() = liveTest(
        "debug-live-test-fresh",
        facts = fresh,
        scan = ScanLine(running = false, "Berechtigung „Geräte in der Nähe“ fehlt", Tone.Attention),
        passive = PassiveScan(on = true, selectable = false),
        enrolled = false,
        figures = LiveFigures(0, 0, 0),
        devices = emptyList(),
        events = emptyList(),
        packets = emptyList(),
        setup = freshSetup,
        screens = listOf(Screens.phoneDark, Screens.phoneLight, Screens.narrowLargeType),
        pageHeightDp = 1000,
    )

    // ---- Protokoll

    @Test
    fun protokoll() = protokoll("debug-protokoll", Invented.journalOfATest + moreLines)

    @Test
    fun protokollEmpty() = protokoll("debug-protokoll-empty", emptyList(), screens = Screens.reference)

    // ---- what the pictures are made of

    /** The moment of the presses that are answered in the pictures, on the journal's clock. */
    private val since = Pressed(elapsed(at(14, 1, 10)), at(14, 1, 10))

    private val freshSetup = Invented.freshSetup()
    private val fresh = facts(freshSetup, hourly = false, calendar = Invented.calendarOff, journal = emptyList())

    /** Lines that fill the tab "Protokoll" beyond the ear test: settings, a reminder, a lost press. */
    private val moreLines: List<JournalRecord> = listOf(
        record(at(14, 2, 40) + 96, "scan_settings", "idle" to "low_power", "session" to "balanced", "passive" to true, "rescue" to false, "origin" to "screen"),
        record(at(14, 3, 2) + 410, "shelly_press", "button" to 2L, "gesture" to "long", "missedBefore" to 1L),
        record(at(14, 3, 30) + 8, "shelly_enrolled", "address" to "AA:BB:CC:DD:" + "3A:7F", "origin" to "screen"),
        record(at(14, 4, 0) + 62, "announce_volume", "action" to "set", "step" to 18L, "was" to 9L, "reason" to "calendar"),
        record(at(14, 4, 0) + 250, "announce_start", "reason" to "calendar", "textLength" to 23L),
        record(at(14, 4, 3) + 871, "announce_end", "reason" to "calendar", "result" to "output_lost"),
        record(at(14, 4, 3) + 902, "announce_volume_restore", "result" to "restored", "step" to 9L),
        record(at(14, 5, 12) + 7, "journal_shared", "files" to listOf("2026-11-28.jsonl"), "bytes" to 48_213L, "origin" to "screen"),
    )

    private val day = DayStats(
        shellyEvents = 41,
        shellyWithControlScan = 5,
        shellyMissed = 2,
        taps = 6,
        sessionsOk = 5,
        sessionsCancelled = 1,
        sessionsFailed = 0,
        mediaOpenings = 14,
        mediaAnnouncingMs = 41_000,
        mediaOtherMs = 51_000,
        voiceOpenings = 3,
        voiceSessionMs = 108_000,
    )

    private val heard = listOf(
        HeardDevice("1", Invented.REMOTE, "-58 dBm · 431 Pakete · Akku 100 % · Taste 1 kurz um 14:01:12.345", enrolled = true, readable = true),
        HeardDevice("2", "…C4:19", "-74 dBm · 9 Pakete · Akku 87 %", enrolled = false, readable = true),
    )

    private val heardEvents = listOf(
        LiveLine("14:01:12.345", "#17 Taste 1 kurz", "-58 dBm · 12 Pakete in 980 ms", bad = false),
        LiveLine("14:01:09.870", "#16 Taste 2 lang", "-61 dBm · 11 Pakete in 968 ms", bad = false),
        LiveLine("14:01:03.112", "#14 Taste 1 kurz", "-66 dBm · 4 Pakete in 310 ms · davor 1 verpasst", bad = true),
        LiveLine("14:00:41.006", "#13 Bake (kein Tastendruck)", "-60 dBm · 6 Pakete in 502 ms", bad = false),
    )

    private val heardPackets = listOf(
        LiveLine("14:01:13.325", "#17 1:kurz", "-58 dBm\n4400113A01643A00003A00", bad = false),
        LiveLine("14:01:13.244", "#17 1:kurz", "-59 dBm\n4400113A01643A00003A00", bad = false),
        LiveLine("14:01:10.838", "#16 2:lang", "-61 dBm\n4400103A00643A04003A00", bad = false),
        LiveLine("14:00:58.411", "#? –", "-88 dBm · zu kurz\n44001", bad = true),
    )

    @Composable
    private fun Framed(all: StartFacts, tab: DebugTab, content: @Composable () -> Unit) {
        val start = StartScreen.of(all)
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.DEBUG, onPlace = {}, page = tab, pageScrolls = !tab.sharesHeight, content = content)
        }
    }

    private fun starten(
        name: String,
        facts: StartFacts = facts(),
        remoteEnrolled: Boolean = true,
        journal: List<JournalRecord> = Invented.journalOfATest,
        answers: StartenAnswers = StartenAnswers(),
        marker: String = "",
        liveScan: Boolean = false,
        screens: List<Screen> = Screens.all,
    ) = shot(name, screens) {
        Framed(facts, DebugTab.STARTEN) {
            DebugStartenContent(
                remoteEnrolled,
                TextFieldState(marker),
                answers,
                JournalLines.newestFirst(journal, Invented.zone),
                Invented.zone,
                StartenActions(),
                liveScan,
            )
        }
    }

    private fun zaehler(
        name: String,
        stats: DayStats = day,
        facts: StartFacts = facts(),
        screens: List<Screen> = Screens.all,
        pageHeightDp: Int? = null,
    ) = shot(name, screens, pageHeightDp) {
        Framed(facts, DebugTab.ZAEHLER) {
            DebugZaehlerContent(
                ZaehlerScreen.of(stats, ChannelNow(watching = true, aidConnected = true, mediaOpenMs = 34_000, voiceClosedMs = 41 * 60_000L)),
                onTab = {},
                answer = "14:52:07 · Der Musik-Kanal ist offen, seit 34 s (niemand spielt). Solange bleibt das Hörgerät in seinem Streaming-Programm.",
            )
        }
    }

    private fun liveTest(
        name: String,
        facts: StartFacts = facts(),
        scan: ScanLine = ScanLine(running = true, "Scan läuft (schnellster Modus)", Tone.Ok),
        passive: PassiveScan = PassiveScan(on = true),
        enrolled: Boolean = true,
        figures: LiveFigures = LiveFigures(12, 1, 431),
        devices: List<HeardDevice> = heard,
        events: List<LiveLine> = heardEvents,
        packets: List<LiveLine> = heardPackets,
        setup: SetupFacts = Invented.setupFacts(),
        screens: List<Screen> = Screens.all,
        pageHeightDp: Int? = null,
    ) = shot(name, screens, pageHeightDp) {
        // the listener's row in the words and the colour of the checklist, as the app passes it
        val listener = Checklist.listener(setup.listener, enrolled = setup.remote != null)
        Framed(facts, DebugTab.LIVE_TEST) {
            DebugLiveTestContent(scan, passive, enrolled, figures, devices, events, packets, listener.detail, listener.level.tone(), LiveTestActions())
        }
    }

    private fun protokoll(name: String, journal: List<JournalRecord>, screens: List<Screen> = Screens.all) = shot(name, screens) {
        Framed(facts(), DebugTab.PROTOKOLL) {
            DebugProtokollContent(JournalLines.newestFirst(journal, Invented.zone), onTab = {}, JournalActions())
        }
    }
}
