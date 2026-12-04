package io.github.domicc.lara.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.domicc.lara.core.screen.ChannelWords
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.announce.HourlyAnnouncement
import io.github.domicc.lara.audio.SessionPrograms
import io.github.domicc.lara.core.input.InputSource
import io.github.domicc.lara.core.journal.JournalNames
import io.github.domicc.lara.core.screen.Answer
import io.github.domicc.lara.core.screen.Answers
import io.github.domicc.lara.core.screen.JournalLines
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.ZaehlerScreen
import io.github.domicc.lara.journal.JournalShare
import io.github.domicc.lara.shelly.ForegroundScan
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.ButtonPair
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.LaraTextField
import io.github.domicc.lara.ui.kit.SegmentedChoice
import io.github.domicc.lara.ui.kit.StatusLine
import io.github.domicc.lara.ui.kit.Tone
import java.time.ZoneId

/** Long enough to listen for a change in the room, short enough to hold still for. */
private const val SILENCE_TEST_MS = 5_000

/**
 * Place 04, "Debug", as the app shows it: the measuring instrument, in four tabs. Only the
 * tab that is shown is part of the screen.
 *
 * The place owns the scan of the live test: the scan runs only between "Scan starten" and
 * "Scan stoppen" on the tab "Live-Test", and it goes on while the owner looks at another
 * tab, so that he can start a count session or watch the journal next to the control scan,
 * as he could with the old screen's sections side by side. It ends when the place is left
 * (the menu, back, the app leaving the screen), and nothing starts it again: a scan that
 * runs unnoticed spoils the measurements that follow. While it runs, the other tabs say so.
 *
 * The same scan class feeds the search on the page "Shelly", with an instance of its own
 * there. The two are never on the screen together.
 *
 * @param presses the moments of the presses that are answered by a line; the root's, because
 * "Ansage jetzt" stands in "Ansagen" as well and has one answer
 * @param marker the text typed into "Marker fürs Protokoll"; the root's, so that it is still
 * there after a look at another tab or place
 */
@Composable
fun DebugPlace(state: ScreenState, where: Where, presses: Presses, marker: TextFieldState) {
    val app = LaraApp.instance
    val context = LocalContext.current
    val onTab = remember(where) { { tab: DebugTab -> where.debugTab = tab } }
    val zone = state.zone
    val scan = remember { ForegroundScan(context.applicationContext as Application, app.journal, app.shellyStore) }
    DisposableEffect(scan) { onDispose { scan.stop("view_closed") } }
    val scanState by scan.state.collectAsState()
    val scanning = scanState == ForegroundScan.State.RUNNING
    val share = remember(context) {
        JournalActions(
            onShareToday = { JournalShare.share(context, app.journal, listOf(app.journal.fileOf(System.currentTimeMillis()))) },
            onShareAll = { JournalShare.share(context, app.journal, app.journal.files()) },
        )
    }
    when (where.debugTab) {
        DebugTab.STARTEN -> {
            val origin = InputSource.SCREEN.word
            val journal = state.journal
            val answers = StartenAnswers(
                started = Answers.later(
                    presses.since(Press.SESSION), { Answers.session(it, journal, origin) },
                    presses.since(Press.ANNOUNCE_NOW), { Answers.announcement(origin, it, journal) },
                ),
                earTest = Answers.later(
                    presses.since(Press.SILENCE), { Answers.announcement(JournalNames.REASON_SILENCE, it, journal) },
                    presses.since(Press.NORMAL), { Answers.marker(it, journal, surroundings = true) },
                ),
                marker = presses.since(Press.MARKER)?.let { Answers.marker(it, journal, surroundings = false) },
            )
            val actions = remember(presses, marker, share, onTab) {
                // the session buttons go through the same router as the hearing-aid tap and the remote
                fun session(program: String) {
                    presses.note(Press.SESSION)
                    app.router.request(InputSource.SCREEN, program)
                }
                StartenActions(
                    onTab = onTab,
                    onEcho = { session(SessionPrograms.ECHO) },
                    onRemote = { session(SessionPrograms.REMOTE) },
                    onCount = { session(SessionPrograms.COUNT) },
                    onAnnounceNow = {
                        presses.note(Press.ANNOUNCE_NOW)
                        app.announcer.announce(HourlyAnnouncement.timeText(System.currentTimeMillis()), origin)
                    },
                    onSilence = {
                        presses.note(Press.SILENCE)
                        app.announcer.playSilence(SILENCE_TEST_MS, JournalNames.REASON_SILENCE)
                    },
                    onNormal = {
                        presses.note(Press.NORMAL)
                        app.journal.log(JournalNames.MARKER, mapOf("text" to Answers.SURROUNDINGS_NORMAL, "origin" to origin))
                    },
                    onMarker = {
                        val text = marker.text.toString().trim()
                        if (text.isNotEmpty()) {
                            presses.note(Press.MARKER)
                            app.journal.log(JournalNames.MARKER, mapOf("text" to text, "origin" to origin))
                            marker.clearText()
                        }
                    },
                    journal = share,
                )
            }
            DebugStartenContent(
                // without a remote a remote session would only wait for its end
                remoteEnrolled = state.remote != null,
                marker = marker,
                answers = answers,
                journal = remember(journal, zone) { JournalLines.newestFirst(journal, zone) },
                zone = zone,
                actions = actions,
                liveScan = scanning,
            )
        }
        DebugTab.ZAEHLER -> {
            // what the app answered to "Ich höre gerade nichts"; gone when the tab is left
            var answer by remember { mutableStateOf<String?>(null) }
            DebugZaehlerContent(
                ZaehlerScreen.of(state.today, state.channels),
                onTab,
                liveScan = scanning,
                onReport = {
                    val now = app.channels.report(InputSource.SCREEN.word)
                    val clock = LocalTime.now(zone).truncatedTo(ChronoUnit.SECONDS)
                    answer = "$clock · " + ChannelWords.verdict(now)
                },
                answer = answer,
            )
        }
        DebugTab.LIVE_TEST -> DebugLiveTest(state, scan, onTab)
        DebugTab.PROTOKOLL -> {
            val journal = state.journal
            DebugProtokollContent(remember(journal, zone) { JournalLines.newestFirst(journal, zone) }, onTab, share, liveScan = scanning)
        }
    }
}

/**
 * What a tab of "Debug" that scrolls as a page begins with: the frame of the place and the
 * four tabs. (The two tabs with the journal in them lay out their head themselves:
 * [DebugWithJournal].)
 *
 * @param tab the tab that is shown
 * @param liveScan the scan of the live test runs; a tab that does not show it says so
 */
@Composable
internal fun DebugFrame(tab: DebugTab, onTab: (DebugTab) -> Unit, liveScan: Boolean = false, content: @Composable () -> Unit) {
    BracketFrame(PageFrame, eyebrow = Place.DEBUG.eyebrow, heading = Place.DEBUG.label) {
        DebugTabs(tab, onTab, liveScan)
        content()
    }
}

/** The four tabs, and under them the note that the scan of the live test runs, on every tab but its own. */
@Composable
internal fun DebugTabs(tab: DebugTab, onTab: (DebugTab) -> Unit, liveScan: Boolean) {
    Column {
        SegmentedChoice(DebugTab.entries.map { it.label }, tab.ordinal, { onTab(DebugTab.entries[it]) }, tabs = true)
        if (liveScan && tab != DebugTab.LIVE_TEST) {
            Spacer(Modifier.height(4.dp))
            StatusLine("Der Scan des Live-Tests läuft.", tone = Tone.Ok)
        }
    }
}

/**
 * The answer lines of the tab "Starten": what became of the last use of the buttons each
 * stands under. Null where there is nothing to answer.
 *
 * @param started under the session buttons and "Ansage jetzt", for the one pressed last
 * @param earTest under "Stille-Test (5 s)" and "Klingt wieder normal", for the one pressed last
 * @param marker under the marker field
 */
@Immutable
data class StartenAnswers(val started: Answer? = null, val earTest: Answer? = null, val marker: Answer? = null)

/** What the owner can do on the tab "Starten". Every callback has a default that does nothing, for the pictures. */
class StartenActions(
    val onTab: (DebugTab) -> Unit = {},
    val onEcho: () -> Unit = {},
    val onRemote: () -> Unit = {},
    val onCount: () -> Unit = {},
    val onAnnounceNow: () -> Unit = {},
    val onSilence: () -> Unit = {},
    val onNormal: () -> Unit = {},
    /** "Schreiben", and the keyboard's "done" key: write what the marker field holds, and empty it. */
    val onMarker: () -> Unit = {},
    val journal: JournalActions = JournalActions(),
)

/**
 * The tab "Starten": starting something by hand, above the newest lines of the journal, so
 * that an ear test is one page from its first button to "Heute teilen".
 *
 * - The three session programs. They go through the same router as the hearing-aid tap and
 *   the remote, so the screen tests the real path. "Ansage jetzt" says the time of this
 *   moment as an unprompted announcement.
 * - The ear test, which answers what no journal can: what the hearing aid does to the
 *   surroundings while a sound channel is open (docs/measurements/hoerprobe.md).
 *   "Stille-Test" opens the media channel with nothing audible in it: five seconds of
 *   silence, and the three seconds for which Android keeps the stream open after any sound.
 *   "Klingt wieder normal" is pressed the moment the room sounds as before; next to the
 *   lines of the channels that gives the hearing aid's own way back as a time. It is the one
 *   filled button: the one that has to be found without looking for it.
 * - The marker, for whatever the journal cannot know: "ab jetzt 2 h Ruhe", "Telefon in der
 *   Hosentasche", "50 Drücke, Taste 1". It becomes a line of its own between the events.
 *
 * No press here clicks: the app plays no touch sounds at all (see [LaraScreen]). A click
 * would open, audibly, the very channel the ear test listens for.
 *
 * The journal keeps its head and a few lines whatever the tools need, and on a screen that
 * is too short for everything the heading "Debug" gives way first ([DebugWithJournal]). The
 * two buttons of the ear test stand side by side where both labels fit, and so do the two
 * above them.
 *
 * @param remoteEnrolled false greys "Shelly-Sitzung" out
 * @param marker the text of the marker field; the caller keeps it
 * @param journal the journal's newest lines, newest first
 * @param zone the answer lines show their time in it
 * @param liveScan the scan of the live test runs
 */
@Composable
fun DebugStartenContent(
    remoteEnrolled: Boolean,
    marker: TextFieldState,
    answers: StartenAnswers,
    journal: List<JournalLines.Line>,
    zone: ZoneId,
    actions: StartenActions,
    liveScan: Boolean = false,
) {
    DebugWithJournal(DebugTab.STARTEN, actions.onTab, journal, actions.journal, liveScan, leastLines = 3) {
        Spacer(Modifier.height(12.dp))
        ButtonPair {
            LaraButton("Echo-Test jetzt", actions.onEcho, size = ButtonSize.Compact)
            LaraButton("Shelly-Sitzung", actions.onRemote, enabled = remoteEnrolled, size = ButtonSize.Compact)
        }
        Spacer(Modifier.height(12.dp))
        ButtonPair {
            LaraButton("Zählsitzung starten", actions.onCount, size = ButtonSize.Compact)
            LaraButton("Ansage jetzt", actions.onAnnounceNow, size = ButtonSize.Compact)
        }
        Answered(answers.started, zone)

        Spacer(Modifier.height(16.dp))
        ButtonPair {
            LaraButton("Stille-Test (5 s)", actions.onSilence, size = ButtonSize.Compact)
            LaraButton("Klingt wieder normal", actions.onNormal, filled = true, size = ButtonSize.Compact)
        }
        Answered(answers.earTest, zone)

        Spacer(Modifier.height(12.dp))
        MarkerRow(marker, actions.onMarker)
        Answered(answers.marker, zone)

        Spacer(Modifier.height(10.dp))
        Text(
            "Hörprobe: Der Stille-Test spielt 5 s Stille über den Musik-Kanal; offen ist er etwa 8 s, weil Android ihn 3 s nachhält. " +
                "„Klingt wieder normal“ drücken, sobald die Umgebung wieder klingt wie vorher.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * The marker field with its button. The field takes the width the button leaves. The button
 * is grey while there is nothing to write.
 */
@Composable
private fun MarkerRow(marker: TextFieldState, onWrite: () -> Unit) {
    Layout(
        content = {
            LaraTextField(marker, placeholder = "Marker fürs Protokoll", onDone = onWrite)
            LaraButton("Schreiben", onWrite, enabled = marker.text.isNotBlank(), size = ButtonSize.Compact)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 12.dp.roundToPx()
        val button = measurables[1].measure(Constraints())
        val field = measurables[0].measure(Constraints.fixed((width - gap - button.width).coerceAtLeast(0), button.height))
        layout(width, button.height) {
            field.place(0, 0)
            button.place(width - button.width, 0)
        }
    }
}
