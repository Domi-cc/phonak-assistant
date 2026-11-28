package io.github.domicc.lara.shots

import io.github.domicc.lara.core.calendar.InstanceKey
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.scan.ScanStatus
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.SetupFacts
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.core.screen.StartScreen
import io.github.domicc.lara.shots.Invented.at
import io.github.domicc.lara.shots.Invented.facts
import io.github.domicc.lara.shots.Invented.setupFacts
import io.github.domicc.lara.shots.Invented.record
import io.github.domicc.lara.ui.LaraFrame
import io.github.domicc.lara.ui.StartContent
import io.github.domicc.lara.ui.theme.LaraTheme
import org.junit.Test

/**
 * The start screen, place 01, in each of its states and on every screen of [Screens]. The
 * state is invented ([Invented]) and goes the way the app's own does: facts, then the model
 * in `core`, then [StartContent] inside the frame every place stands in.
 *
 * This is how a picture of a place with invented state is written: `LaraTheme { LaraFrame(bar,
 * marks, place, {}) { TheContent(state, callbacks) } }` inside [shot].
 */
class StartShots : ShotTest() {

    /** All is well: Lara listens, the stage shows the reminder that comes next. */
    @Test
    fun allWell() = start("start", facts())

    /** The same in one piece on the screens where the page is longer than the screen. */
    @Test
    fun allWellFullLength() = start("start-full", facts(), pageHeightDp = 1040)

    /** A session a tap opened: the clock, what was said last, rings leaving the plate. */
    @Test
    fun session() = start(
        "start-session",
        facts(sessionBusy = true, journal = Invented.earlier + Invented.sessionRunning, listener = Invented.inSession, remote = StartFacts.Remote(Invented.REMOTE, 2_000)),
    )

    /** The hourly announcement while it is spoken; with animations off, so the rings stand. */
    @Test
    fun speaking() = start(
        "start-speaking",
        facts(nowMs = at(15, 0, 2), journal = Invented.earlier + record(at(15, 0, 1), "announce_start", "reason" to "hourly", "text" to "15 Uhr")),
        screens = Screens.reference,
        moving = false,
    )

    /** The hearing aid in its charger: calm and amber, no alarm. */
    @Test
    fun calm() = start("start-calm", facts(aid = StartFacts.Aid(Invented.AID, connected = false)))

    /** A real fault: no hearing aid chosen. The red block stands where sentence and stage would. */
    @Test
    fun alert() = start("start-alert", facts(setupFacts(aid = null)))

    @Test
    fun alertFullLength() = start("start-alert-full", facts(setupFacts(aid = null)), pageHeightDp = 1120)

    /**
     * The other real faults, each on every screen: their strips and kickers are of different
     * lengths, and the narrow screen with large type is where a long one would not fit.
     */
    @Test
    fun alertVoiceKey() =
        start("start-alert-voice-key", facts(setupFacts(voiceKey = SetupFacts.VoiceKey.OTHER, voiceKeyApp = "com.example.assistant")))

    /** The app is not Android's digital assistant. */
    @Test
    fun alertRole() = start("start-alert-role", facts(setupFacts(roleHeld = false)))

    /** The role is held and Android has not bound the assistant service. */
    @Test
    fun alertService() = start("start-alert-service", facts(setupFacts(roleHeld = true, serviceBound = false)))

    /** A remote is enrolled and the listener does not run. */
    @Test
    fun alertListener() = start("start-alert-listener", facts(setupFacts(listener = Invented.notRunning)))

    /** Nothing planned and nothing in the journal: both kinds of announcement switched off. */
    @Test
    fun nothingPlanned() = start("start-nothing", facts(hourly = false, calendar = Invented.calendarOff, journal = emptyList()))

    /** A phone on which nothing is set up yet: the first thing to do, and five rows that say what is missing. */
    @Test
    fun freshPhone() = start("start-fresh", freshPhone)

    @Test
    fun freshPhoneFullLength() = start("start-fresh-full", freshPhone, pageHeightDp = 1180)

    /**
     * Worth a look, no fault: the battery exemption is missing, the calendar may not be read
     * and no remote is enrolled. Amber word, marks at two places of the menu, rows that lead
     * to Einstellungen.
     */
    @Test
    fun worthALook() = start(
        "start-attention",
        facts(
            setupFacts(
                batteryExempt = false,
                remote = null,
                listener = StartFacts.Listener(running = true, scan = ScanStatus(off = ScanStatus.NOT_ENROLLED), sessionOpen = false),
            ),
            hourly = false,
            calendar = Invented.calendar(next = null, permission = false),
        ),
    )

    /** A long title, a second appointment and a time on the next day: what the stage and its labels grow by. */
    @Test
    fun longTitles() = start(
        "start-long-title",
        facts(
            nowMs = at(23, 40),
            hourly = false,
            calendar = Invented.calendar(
                next = Reminder(
                    at(23, 55),
                    listOf(InstanceKey(1, at(23, 55)), InstanceKey(2, at(23, 55))),
                    listOf("Jahreshauptversammlung des Kleingartenvereins", "Nachtzug nach Wien"),
                ),
            ),
        ),
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
    )

    private val freshPhone = facts(
        Invented.freshSetup(StartFacts.Phrases(0, 14, StartFacts.Phrases.State.WARMING)),
        hourly = false,
        calendar = Invented.calendarOff,
        journal = listOf(record(at(14, 1, 40), "process_start", "versionCode" to 24L)),
    )

    private fun start(name: String, facts: StartFacts, screens: List<Screen> = Screens.all, pageHeightDp: Int? = null, moving: Boolean = true) =
        shot(name, screens, pageHeightDp) {
            val view = StartScreen.of(facts)
            LaraTheme {
                LaraFrame(view.bar, view.marks, Place.LARA, onPlace = {}, moving = moving) {
                    StartContent(view, Invented.BUILD, onPlace = {}, onRemedy = {}, moving = moving)
                }
            }
        }
}
