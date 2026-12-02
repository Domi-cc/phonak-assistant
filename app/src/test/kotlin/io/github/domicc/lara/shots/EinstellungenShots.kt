package io.github.domicc.lara.shots

import androidx.compose.runtime.Composable
import io.github.domicc.lara.core.input.TapProgram
import io.github.domicc.lara.core.scan.ScanConfig
import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.scan.ScanStatus
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.EinstellungenFacts
import io.github.domicc.lara.core.screen.EinstellungenScreen
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.SetupFacts
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.core.screen.StartScreen
import io.github.domicc.lara.shots.Invented.facts
import io.github.domicc.lara.shots.Invented.setupFacts
import io.github.domicc.lara.ui.AidOption
import io.github.domicc.lara.ui.EinstellungenActions
import io.github.domicc.lara.ui.EinstellungenContent
import io.github.domicc.lara.ui.EinstellungenSettings
import io.github.domicc.lara.ui.HeardDevice
import io.github.domicc.lara.ui.HearingAidChoice
import io.github.domicc.lara.ui.LaraFrame
import io.github.domicc.lara.ui.ScanLine
import io.github.domicc.lara.ui.ShellyActions
import io.github.domicc.lara.ui.ShellyContent
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.theme.LaraTheme
import org.junit.Test

/**
 * Place 03, "Einstellungen", with the page "Shelly" and the choice of the hearing aid, in
 * each of their states. The state is invented ([Invented]) and goes the way the app's own
 * does: the rows of the checklist as the app words them, then the model in `core`, then the
 * content composables inside the frame every place stands in.
 *
 * `einstellungen` is the place as a phone shows it when it is opened; `einstellungen-full`
 * is the whole page in one piece.
 */
class EinstellungenShots : ShotTest() {

    /** All is well. */
    @Test
    fun allWell() = einstellungen("einstellungen")

    @Test
    fun allWellFullLength() = einstellungen("einstellungen-full", pageHeightDp = FULL)

    /** A session is running: the listener's scan is in its session mode, the top bar says "Sitzung". */
    @Test
    fun sessionRunning() = einstellungen(
        "einstellungen-session",
        setup = setupFacts(listener = Invented.inSession),
        facts = { facts(it, sessionBusy = true, journal = Invented.earlier + Invented.sessionRunning) },
        screens = Screens.reference,
        pageHeightDp = FULL,
    )

    /** The hearing aid in its charger: an amber chip and an amber dot, nothing red, nothing open. */
    @Test
    fun calm() = einstellungen(
        "einstellungen-calm",
        setup = notConnected,
    )

    @Test
    fun calmFullLength() = einstellungen(
        "einstellungen-calm-full",
        setup = notConnected,
        screens = listOf(Screens.phoneDark, Screens.phoneLight),
        pageHeightDp = FULL,
    )

    /**
     * Real faults and things worth a look side by side: the voice key opens another app
     * (red, no button: only a tap on the hearing aid puts it right), the battery exemption is
     * missing (amber, with its button), the phrases could not be made (amber).
     */
    @Test
    fun faults() = einstellungen("einstellungen-alert", setup = faulty, pageHeightDp = FULL + 45)

    /** A phone on which nothing is set up. */
    @Test
    fun freshPhone() = einstellungen(
        "einstellungen-fresh",
        setup = Invented.freshSetup(),
        facts = { facts(it, hourly = false, calendar = Invented.calendarOff, journal = emptyList()) },
    )

    @Test
    fun freshPhoneFullLength() = einstellungen(
        "einstellungen-fresh-full",
        setup = Invented.freshSetup(),
        facts = { facts(it, hourly = false, calendar = Invented.calendarOff, journal = emptyList()) },
        pageHeightDp = FULL + 40,
    )

    /** Other values than the defaults: the tap starts the echo test, the remote wakes nothing, the rescue scan is on. */
    @Test
    fun otherSettings() = einstellungen(
        "einstellungen-other",
        setup = setupFacts(
            listener = StartFacts.Listener(running = true, scan = ScanStatus(ScanMode.BALANCED, passive = false, rescue = true, off = null), sessionOpen = false),
        ),
        settings = EinstellungenSettings(
            TapProgram.ECHO,
            wakes = false,
            scan = ScanConfig(idle = ScanMode.BALANCED, session = ScanMode.LOW_LATENCY, passive = false, rescue = true, refreshMinutes = 2),
        ),
        build = "Build 24 · 0.1.0-dev · 9ff1cad, geändert · targetSdk 37",
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
        pageHeightDp = FULL + 60,
    )

    // ---- the page "Shelly"

    /** The search is running and has heard three senders: the enrolled remote, another one, and one that encrypts. */
    @Test
    fun shellySearching() = shelly(
        "einstellungen-shelly",
        scan = ScanLine(running = true, "Scan läuft (schnellster Modus)", Tone.Ok),
        devices = listOf(
            HeardDevice("1", Invented.REMOTE, "-58 dBm · 42 Pakete · Akku 100 % · Taste 1 kurz um 14:01:12.345", enrolled = true, readable = true),
            HeardDevice("2", "…C4:19", "-74 dBm · 9 Pakete · Akku 87 %", enrolled = false, readable = true),
            HeardDevice("3", "…0B:E2", "-81 dBm · 3 Pakete · verschlüsselt, nicht lesbar", enrolled = false, readable = false),
        ),
    )

    @Test
    fun shellySearchingFullLength() = shelly(
        "einstellungen-shelly-full",
        scan = ScanLine(running = true, "Scan läuft (schnellster Modus)", Tone.Ok),
        devices = listOf(
            HeardDevice("1", Invented.REMOTE, "-58 dBm · 42 Pakete · Akku 100 % · Taste 1 kurz um 14:01:12.345", enrolled = true, readable = true),
            HeardDevice("2", "…C4:19", "-74 dBm · 9 Pakete · Akku 87 %", enrolled = false, readable = true),
            HeardDevice("3", "…0B:E2", "-81 dBm · 3 Pakete · verschlüsselt, nicht lesbar", enrolled = false, readable = false),
        ),
        screens = listOf(Screens.largeType, Screens.narrow, Screens.narrowLargeType),
        pageHeightDp = 960,
    )

    /** Nothing enrolled, nothing heard, the scan not started: where a new phone begins. */
    @Test
    fun shellyEmpty() = shelly(
        "einstellungen-shelly-empty",
        facts = facts(
            setupFacts(
                remote = null,
                listener = StartFacts.Listener(running = true, scan = ScanStatus(off = ScanStatus.NOT_ENROLLED), sessionOpen = false),
            ),
        ),
        scan = ScanLine(running = false, "Scan läuft nicht", Tone.Off),
        devices = emptyList(),
    )

    /** The scan did not start: the line beside the button says why. */
    @Test
    fun shellyNoScan() = shelly(
        "einstellungen-shelly-no-scan",
        scan = ScanLine(running = false, "zu viele Scan-Starts, in einer halben Minute noch einmal", Tone.Attention),
        devices = emptyList(),
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
    )

    // ---- the choice of the hearing aid

    /** Two hands-free devices are connected; one of them is the hearing aid today. */
    @Test
    fun hearingAidChoice() = shot("einstellungen-hearing-aid") {
        Behind {
            HearingAidChoice(
                listOf(AidOption("1", Invented.AID, chosen = true), AidOption("2", "Freisprechanlage Auto", chosen = false)),
                onChoose = {},
                onClose = {},
            )
        }
    }

    /** Nothing is connected: the dialog says so and can only be closed. */
    @Test
    fun hearingAidChoiceEmpty() = shot("einstellungen-hearing-aid-none", screens = listOf(Screens.phoneDark, Screens.phoneLight, Screens.narrowLargeType)) {
        Behind { HearingAidChoice(emptyList(), onChoose = {}, onClose = {}) }
    }

    /** The place the dialog is opened from, behind it. */
    @Composable
    private fun Behind(dialog: @Composable () -> Unit) {
        val start = StartScreen.of(facts())
        val view = EinstellungenScreen.of(EinstellungenFacts(facts().aid, facts().remote, Checklist.rows(setupFacts())))
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.EINSTELLUNGEN, onPlace = {}) {
                EinstellungenContent(view, defaults, facts().phrases, Invented.BUILD, EinstellungenActions())
            }
            dialog()
        }
    }

    private val defaults = EinstellungenSettings(TapProgram.REMOTE, wakes = true, scan = ScanConfig())

    private val notConnected = setupFacts(aid = StartFacts.Aid(Invented.AID, connected = false))

    private val faulty = setupFacts(
        voiceKey = SetupFacts.VoiceKey.OTHER,
        voiceKeyApp = "com.example.assistant",
        batteryExempt = false,
        phrases = StartFacts.Phrases(9, 14, StartFacts.Phrases.State.FAILED, problem = "no_german_voice"),
    )

    /**
     * @param setup what the app would read from Android: the checklist is worded and coloured from it
     * @param facts the facts of the start screen that go with [setup]: they give the top bar
     * and the marks of the menu
     */
    private fun einstellungen(
        name: String,
        setup: SetupFacts = setupFacts(),
        facts: (SetupFacts) -> StartFacts = { Invented.facts(it) },
        settings: EinstellungenSettings = defaults,
        build: String = Invented.BUILD,
        screens: List<Screen> = Screens.all,
        pageHeightDp: Int? = null,
    ) = shot(name, screens, pageHeightDp) {
        val all = facts(setup)
        val start = StartScreen.of(all)
        val view = EinstellungenScreen.of(EinstellungenFacts(all.aid, all.remote, Checklist.rows(setup)))
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.EINSTELLUNGEN, onPlace = {}) {
                EinstellungenContent(view, settings, all.phrases, build, EinstellungenActions())
            }
        }
    }

    private fun shelly(
        name: String,
        facts: StartFacts = facts(),
        scan: ScanLine,
        devices: List<HeardDevice>,
        screens: List<Screen> = Screens.all,
        pageHeightDp: Int? = null,
    ) = shot(name, screens, pageHeightDp) {
        val start = StartScreen.of(facts)
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.EINSTELLUNGEN, onPlace = {}, page = "shelly") {
                ShellyContent(facts.remote, scan, devices, ShellyActions())
            }
        }
    }

    private companion object {
        /** What the whole page needs on the reference phone. */
        const val FULL = 2800
    }
}
