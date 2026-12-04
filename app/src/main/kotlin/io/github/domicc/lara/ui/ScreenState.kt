package io.github.domicc.lara.ui

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.announce.HourlyAnnouncement
import io.github.domicc.lara.audio.SessionService
import io.github.domicc.lara.calendar.CalendarStatus
import io.github.domicc.lara.core.audio.ChannelNow
import io.github.domicc.lara.core.announce.AnnounceSettings
import io.github.domicc.lara.core.announce.VolumeLive
import io.github.domicc.lara.core.announce.VolumeReport
import io.github.domicc.lara.core.calendar.CalendarChoice
import io.github.domicc.lara.core.input.TapProgram
import io.github.domicc.lara.core.journal.JournalRecord
import io.github.domicc.lara.core.scan.ScanConfig
import io.github.domicc.lara.core.screen.AnsagenFacts
import io.github.domicc.lara.core.screen.AnsagenScreen
import io.github.domicc.lara.core.screen.AnsagenView
import io.github.domicc.lara.core.screen.CalendarFacts
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.EinstellungenFacts
import io.github.domicc.lara.core.screen.EinstellungenScreen
import io.github.domicc.lara.core.screen.EinstellungenView
import io.github.domicc.lara.core.screen.SetupFacts
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.core.screen.StartScreen
import io.github.domicc.lara.core.screen.StartView
import io.github.domicc.lara.core.stats.DayStats
import io.github.domicc.lara.shelly.EnrolledRemote
import io.github.domicc.lara.shelly.RemoteProgram
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId

/**
 * What the screens show, gathered in one place from [LaraApp.instance]: the values of the
 * stores and of the journal as they change, and what has no flow and is read every second
 * while the app is on the screen. The places take what they show from here, so that their
 * content can be drawn from invented state as well (the pictures in `app/src/test` do that).
 *
 * Nothing here is state of its own. Every value is a copy of something the app holds
 * anyway, and the app works the same with no screen at all.
 *
 * Made by [rememberScreenState]; only the main thread touches it.
 */
@Stable
class ScreenState internal constructor(private val app: LaraApp, private val context: Context) {

    /** What the setup checklist is made of. Read every second: Android has no notice for most of it. */
    private var setupFacts: SetupFacts = SetupStatus.read(context)

    /** Android's volumes. Read every second: nothing tells an app when they change. */
    private var volumes: VolumeLive = app.volume.live()

    /** The journal's newest records, oldest first. */
    var journal: List<JournalRecord> by mutableStateOf(app.journal.recent.value)
        private set

    /** The state of the calendar's last plan. The one thing here that carries titles of appointments. */
    var calendar: CalendarStatus by mutableStateOf(app.calendar.status.value)
        private set

    /** The remote that is enrolled, or null. */
    var remote: EnrolledRemote? by mutableStateOf(app.shellyStore.remote.value)
        private set

    /** How announcements are played, as the owner set it. */
    var announce: AnnounceSettings by mutableStateOf(app.volume.store.settings.value)
        private set

    /** What became of the last announcement and of its volume. */
    var report: VolumeReport? by mutableStateOf(app.volume.report.value)
        private set

    /** The two sound channels to the hearing aid as the phone sees them right now. */
    var channels: ChannelNow by mutableStateOf(app.channels.now())
        private set

    /** Today's counters. */
    var today: DayStats by mutableStateOf(app.counters.today.value)
        private set

    /** The switch "Termine ansagen". The calendar's plan follows it a moment later. */
    var remindersOn: Boolean by mutableStateOf(app.calendarStore.enabled.value)
        private set

    /** The switch "Zusätzlich 1 Minute vorher". */
    var lastMinuteOn: Boolean by mutableStateOf(app.calendarStore.lastMinute.value)
    var atBeginOn: Boolean by mutableStateOf(app.calendarStore.atBegin.value)
        private set

    /** Which calendars the owner ticked or unticked by hand. */
    var calendarChoice: CalendarChoice by mutableStateOf(app.calendarStore.choice.value)
        private set

    /** What a tap on the hearing aid starts. */
    var tap: TapProgram by mutableStateOf(app.tapStore.program.value)
        private set

    /** "Shelly weckt auf". */
    var wakes: Boolean by mutableStateOf(app.shellyStore.wakes.value)
        private set

    /** The scan settings a measurement varies. */
    var scan: ScanConfig by mutableStateOf(app.shellyStore.scan.value)
        private set

    /** The time zone the screen shows its times in. */
    var zone: ZoneId by mutableStateOf(ZoneId.systemDefault())
        private set

    /**
     * What the places are made of, as the models in `core` take it: the hearing aid, the
     * remote, the listener, the clocks. Read anew whenever something changes and once a
     * second. A new object every time, so no place reads it: the places read the views below,
     * which change only when something on the screen does.
     */
    private var facts: StartFacts = readFacts()

    /**
     * The start screen, and with it the word of the top bar and the marks of the menu, which
     * every place shows. Made anew whenever something it is made from changes, and once a
     * second for its clocks; equal results change nothing on the screen. The same holds for
     * the two views that follow.
     */
    var start: StartView by mutableStateOf(StartScreen.of(facts))
        private set

    /** Place 02, "Ansagen". */
    var ansagen: AnsagenView by mutableStateOf(readAnsagen())
        private set

    /** Place 03, "Einstellungen", with the eight rows of the setup checklist. */
    var einstellungen: EinstellungenView by mutableStateOf(readEinstellungen())
        private set

    /** The remote that is enrolled, as the screen shows it; null if none is. */
    var enrolled: StartFacts.Remote? by mutableStateOf(facts.remote)
        private set

    /** How many of the spoken phrases of the sessions are made. */
    var phrases: StartFacts.Phrases by mutableStateOf(facts.phrases)
        private set

    /**
     * Reads at once what is otherwise read every second. For the moment after the owner did
     * something that changes it: answered a permission, chose the hearing aid, moved a volume.
     */
    fun refresh() {
        setupFacts = SetupStatus.read(context)
        volumes = app.volume.live()
        // also what has a flow: a control that changed it shows the new value in the same frame
        announce = app.volume.store.settings.value
        look()
    }

    private fun look() {
        channels = app.channels.now()
        facts = readFacts()
        zone = facts.zone
        start = StartScreen.of(facts)
        ansagen = readAnsagen()
        einstellungen = readEinstellungen()
        enrolled = facts.remote
        phrases = facts.phrases
    }

    private fun readAnsagen(): AnsagenView =
        AnsagenScreen.of(AnsagenFacts(facts.nowMs, facts.zone, facts.aid, announce, volumes, facts.hourly, remindersOn, facts.calendar))

    private fun readEinstellungen(): EinstellungenView =
        EinstellungenScreen.of(EinstellungenFacts(facts.aid, facts.remote, Checklist.rows(setupFacts)))

    /**
     * Keeps everything up to date for as long as the activity is visible, and not longer:
     * what the screen reads every second it does not read with the display off.
     */
    internal suspend fun follow(lifecycle: Lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                while (true) {
                    refresh()
                    delay(1_000)
                }
            }
            // on its own, because the first pass reads the whole journal of the day
            launch {
                while (true) {
                    app.counters.refresh()
                    delay(1_000)
                }
            }
            fun <T> watch(flow: StateFlow<T>, take: (T) -> Unit) = launch {
                flow.collect {
                    take(it)
                    look()
                }
            }
            watch(app.journal.recent) { journal = it }
            watch(app.calendar.status) { calendar = it }
            watch(app.shellyStore.remote) { remote = it }
            watch(app.volume.store.settings) { announce = it }
            watch(app.volume.report) { report = it }
            watch(app.counters.today) { today = it }
            // read with the checklist, so that the count is there as soon as it changes
            watch(app.prompts.status) { setupFacts = SetupStatus.read(context) }
            watch(app.calendarStore.enabled) { remindersOn = it }
            watch(app.calendarStore.lastMinute) { lastMinuteOn = it }
            watch(app.calendarStore.atBegin) { atBeginOn = it }
            watch(app.calendarStore.choice) { calendarChoice = it }
            watch(app.tapStore.program) { tap = it }
            watch(app.shellyStore.wakes) { wakes = it }
            watch(app.shellyStore.scan) { scan = it }
        }
    }

    /** Nothing here asks Android: what has no flow was read by [SetupStatus] a moment ago. */
    private fun readFacts(): StartFacts {
        val setup = setupFacts
        val plan = app.calendar.status.value
        return StartFacts(
            nowMs = System.currentTimeMillis(),
            nowElapsedMs = SystemClock.elapsedRealtime(),
            zone = ZoneId.systemDefault(),
            checks = Checklist.checks(Checklist.rows(setup)),
            roleHeld = setup.roleHeld,
            aid = setup.aid,
            remote = setup.remote,
            listener = setup.listener,
            phrases = setup.phrases,
            sessionBusy = SessionService.busy,
            sessionIdleMs = RemoteProgram.IDLE_LIMIT_MS,
            hourly = HourlyAnnouncement.isEnabled(context),
            calendar = CalendarFacts(plan.enabled, plan.permission, plan.planned, plan.readable, plan.next, plan.nextAtMs),
            journal = app.journal.recent.value,
        )
    }
}

/**
 * The screen's state for as long as the activity lives, kept up to date while it is visible.
 *
 * @param lifecycle of the activity
 */
@Composable
fun rememberScreenState(lifecycle: Lifecycle): ScreenState {
    val context = LocalContext.current.applicationContext
    val state = remember { ScreenState(LaraApp.instance, context) }
    LaunchedEffect(state, lifecycle) { state.follow(lifecycle) }
    return state
}
