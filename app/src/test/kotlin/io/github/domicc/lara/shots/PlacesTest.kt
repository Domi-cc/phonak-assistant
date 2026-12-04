package io.github.domicc.lara.shots

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import io.github.domicc.lara.core.announce.AnnounceChannel
import io.github.domicc.lara.core.announce.AnnounceSettings
import io.github.domicc.lara.core.announce.LeadIn
import io.github.domicc.lara.core.input.TapProgram
import io.github.domicc.lara.core.scan.ScanConfig
import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.screen.AnsagenFacts
import io.github.domicc.lara.core.screen.AnsagenScreen
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.EinstellungenFacts
import io.github.domicc.lara.core.screen.EinstellungenScreen
import io.github.domicc.lara.core.screen.JournalLines
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.SetupIds
import io.github.domicc.lara.core.screen.StartScreen
import io.github.domicc.lara.core.screen.StartView
import io.github.domicc.lara.shots.Invented.facts
import io.github.domicc.lara.ui.AidOption
import io.github.domicc.lara.ui.AnsagenActions
import io.github.domicc.lara.ui.AnsagenAnswers
import io.github.domicc.lara.ui.AnsagenContent
import io.github.domicc.lara.ui.DebugLiveTestContent
import io.github.domicc.lara.ui.DebugStartenContent
import io.github.domicc.lara.ui.DebugTab
import io.github.domicc.lara.ui.EinstellungenActions
import io.github.domicc.lara.ui.EinstellungenContent
import io.github.domicc.lara.ui.EinstellungenSettings
import io.github.domicc.lara.ui.HeardDevice
import io.github.domicc.lara.ui.HearingAidChoice
import io.github.domicc.lara.ui.JournalActions
import io.github.domicc.lara.ui.LaraFrame
import io.github.domicc.lara.ui.LiveFigures
import io.github.domicc.lara.ui.LiveTestActions
import io.github.domicc.lara.ui.PassiveScan
import io.github.domicc.lara.ui.ScanLine
import io.github.domicc.lara.ui.ShellyActions
import io.github.domicc.lara.ui.ShellyContent
import io.github.domicc.lara.ui.StartContent
import io.github.domicc.lara.ui.StartenActions
import io.github.domicc.lara.ui.StartenAnswers
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.theme.LaraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What no picture of the places shows: that each control reaches the callback it is meant
 * for, with the value the owner chose. Covered: the start screen's alert buttons and the
 * rows that lead somewhere, every control of "Ansagen" (the row for the calendar permission
 * in both of its forms), of "Einstellungen", of the page "Shelly", of the choice of the
 * hearing aid, and of the tabs "Starten" and "Live-Test" of "Debug".
 */
@OptIn(ExperimentalTestApi::class)
class PlacesTest : ShotTest() {

    /**
     * The loudness slider hands over the step at which it was let go: after a tap on the
     * track, which moves and lets go within one frame, and after a screen reader's step.
     */
    @Test
    fun theSliderIsReleasedAtTheStepItWasMovedTo() {
        registerHost()
        val released = mutableListOf<Int>()
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent { Ansagen(AnsagenActions(onRelease = { released += it })) }
            val slider = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))

            slider.performTouchInput { down(Offset(30f, centerY)); up() }
            waitForIdle()
            assertTrue("a tap near the start lets go at a low step, not at the 18 that was shown: $released", released.lastOrNull()?.let { it < 5 } == true)

            slider.performSemanticsAction(SemanticsActions.SetProgress) { it(22f) }
            waitForIdle()
            assertEquals("a screen reader's step", 22, released.last())
        }
    }

    @Test
    fun theControlsOfAnsagenReachTheirCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        val actions = AnsagenActions(
            onOwnLevel = { called += "own=$it" },
            onHourly = { called += "hourly=$it" },
            onAnnounceNow = { called += "now" },
            onReminders = { called += "reminders=$it" },
            onRehearse = { called += "rehearse" },
            onSayNext = { called += "next" },
            onCalendar = { id, on -> called += "calendar $id=$on" },
            onLeadIn = { called += "leadIn=$it" },
            onChannel = { called += "channel=$it" },
        )
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent { Ansagen(actions) }
            // a switch is one node with its title and its explanation; a button is its label alone
            fun tap(text: String, whole: Boolean = false) = onNode(hasText(text, substring = !whole)).performScrollTo().performClick()
            tap("Eigene Lautstärke nur für Ansagen")
            tap("Stundenansage")
            tap("Ansage jetzt", whole = true)
            tap("Termine ansagen")
            tap("Erinnerung testen", whole = true)
            tap("Nächsten Termin jetzt ansagen", whole = true)
            tap("Feiertage in Deutschland")
            tap("1,5 s", whole = true)
            tap("Assistent", whole = true)
            waitForIdle()
        }
        assertEquals(
            listOf(
                "own=true", "hourly=false", "now", "reminders=false", "rehearse", "next", "calendar 3=true",
                "leadIn=${LeadIn.MEDIUM}", "channel=${AnnounceChannel.ASSISTANT}",
            ),
            called,
        )
    }

    @Test
    fun theControlsOfEinstellungenReachTheirCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        val actions = EinstellungenActions(
            onChooseAid = { called += "aid" },
            onTap = { called += "tap=$it" },
            onShelly = { called += "shelly" },
            onWakes = { called += "wakes=$it" },
            onFix = { called += "fix=$it" },
            onIdleScan = { called += "idle=$it" },
            onRefresh = { called += "refresh=$it" },
            onSessionScan = { called += "session=$it" },
            onRescue = { called += "rescue=$it" },
            onRebuildPhrases = { called += "rebuild" },
        )
        val setup = Invented.setupFacts(batteryExempt = false)
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                val all = facts(setup)
                val start = StartScreen.of(all)
                LaraTheme {
                    LaraFrame(start.bar, start.marks, Place.EINSTELLUNGEN, onPlace = {}) {
                        EinstellungenContent(
                            EinstellungenScreen.of(EinstellungenFacts(all.aid, all.remote, Checklist.rows(setup))),
                            EinstellungenSettings(TapProgram.REMOTE, wakes = true, scan = ScanConfig()),
                            all.phrases,
                            Invented.BUILD,
                            actions,
                        )
                    }
                }
            }
            fun tap(text: String) = onNode(hasText(text)).performScrollTo().performClick()
            tap(Invented.AID)
            tap("Echo-Test")
            tap("Shelly " + Invented.REMOTE)
            onNode(hasText("Shelly weckt auf", substring = true)).performScrollTo().performClick()
            // the first "schnell" is "Scan ohne Sitzung", the second "Scan in der Sitzung"
            onAllNodes(hasText("schnell"))[0].performScrollTo().performClick()
            tap("2 min")
            tap("Beheben")
            tap("Wählen")
            tap("Ansagen neu erzeugen")
            onAllNodes(hasText("spar"))[1].performScrollTo().performClick()
            onNode(hasText("Rettungs-Scan", substring = true)).performScrollTo().performClick()
            waitForIdle()
        }
        assertEquals(
            listOf(
                "aid", "tap=${TapProgram.ECHO}", "shelly", "wakes=false", "idle=${ScanMode.LOW_LATENCY}", "refresh=2",
                "fix=${SetupIds.BATTERY}", "fix=${SetupIds.HEARING_AID}", "rebuild", "session=${ScanMode.LOW_POWER}", "rescue=true",
            ),
            called,
        )
    }

    @Test
    fun theControlsOfDebugReachTheirCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        val marker = TextFieldState()
        val actions = StartenActions(
            onTab = { called += "tab=$it" },
            onEcho = { called += "echo" },
            onRemote = { called += "remote" },
            onCount = { called += "count" },
            onAnnounceNow = { called += "now" },
            onSilence = { called += "silence" },
            onNormal = { called += "normal" },
            onMarker = { called += "marker=${marker.text}" },
            journal = JournalActions(onShareToday = { called += "today" }, onShareAll = { called += "all" }),
        )
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                Debug(DebugTab.STARTEN) {
                    DebugStartenContent(
                        remoteEnrolled = true,
                        marker,
                        StartenAnswers(),
                        JournalLines.newestFirst(Invented.journalOfATest, Invented.zone),
                        Invented.zone,
                        actions,
                    )
                }
            }
            // the tools scroll above the journal where the screen is too short for all of them
            fun tool(text: String) = onNode(hasText(text)).performScrollTo().performClick()
            tool("Echo-Test jetzt")
            tool("Shelly-Sitzung")
            tool("Zählsitzung starten")
            tool("Ansage jetzt")
            tool("Stille-Test (5 s)")
            tool("Klingt wieder normal")
            // grey while there is nothing to write
            tool("Schreiben")
            onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText)).performScrollTo().performTextInput("ab jetzt Ruhe")
            waitForIdle()
            tool("Schreiben")
            onNode(hasText("Heute teilen")).performClick()
            onNode(hasText("Alle teilen")).performClick()
            onNode(hasText("Zähler")).performClick()
            waitForIdle()
        }
        assertEquals(
            listOf(
                "echo", "remote", "count", "now", "silence", "normal", "marker=ab jetzt Ruhe", "today", "all",
                "tab=${DebugTab.ZAEHLER}",
            ),
            called,
        )
    }

    @Test
    fun theControlsOfTheLiveTestReachTheirCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        val actions = LiveTestActions(onTab = { called += "tab=$it" }, onScan = { called += "scan" }, onPassive = { called += "passive=$it" })
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                Debug(DebugTab.LIVE_TEST) {
                    DebugLiveTestContent(
                        ScanLine(running = false, "Scan läuft nicht", Tone.Off),
                        PassiveScan(on = true),
                        enrolled = true,
                        LiveFigures(0, 0, 0),
                        devices = emptyList(),
                        events = emptyList(),
                        packets = emptyList(),
                        listener = "läuft · Scan spar · passiv",
                        listenerTone = Tone.Ok,
                        actions,
                    )
                }
            }
            onNode(hasText("Scan starten")).performClick()
            onNode(hasText("Passive Scan-Art", substring = true)).performClick()
            onNode(hasText("Starten")).performClick()
            waitForIdle()
        }
        assertEquals(listOf("scan", "passive=false", "tab=${DebugTab.STARTEN}"), called)
    }

    // ---- the start screen

    @Test
    fun theAlertsButtonsAndTheRowsOfTheStartScreenReachTheirCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                // no hearing aid chosen: the red block with its two buttons, and rows that lead to the place where that is put right
                val view = StartScreen.of(facts(Invented.setupFacts(aid = null, remote = null)))
                LaraTheme {
                    LaraFrame(view.bar, view.marks, Place.LARA, onPlace = {}) {
                        StartContent(view, Invented.BUILD, onPlace = { called += "place=$it" }, onRemedy = { called += "remedy=$it" }, moving = false)
                    }
                }
            }
            onNode(hasText("Hörgerät wählen")).performScrollTo().performClick()
            onNode(hasText("Zur Einrichtung")).performScrollTo().performClick()
            onNode(hasText("Shelly", substring = true) and hasClickAction()).performScrollTo().performClick()
            waitForIdle()
        }
        assertEquals(
            listOf("remedy=${StartView.Remedy.HEARING_AID}", "remedy=${StartView.Remedy.SETUP}", "place=${Place.EINSTELLUNGEN}"),
            called,
        )
    }

    // ---- the calendar permission on "Ansagen"

    @Test
    fun theRowOfTheCalendarPermissionReachesItsCallbackInBothForms() {
        registerHost()
        for ((refused, label) in listOf(false to "Erlauben", true to "Android-Einstellungen")) {
            val called = mutableListOf<String>()
            runAndroidComposeUiTest(ComponentActivity::class.java) {
                setContent {
                    val all = facts(calendar = Invented.calendar(next = null, permission = false))
                    val start = StartScreen.of(all)
                    val settings = AnnounceSettings()
                    val view = AnsagenScreen.of(AnsagenFacts(all.nowMs, all.zone, all.aid, settings, Invented.volumes, all.hourly, true, all.calendar))
                    LaraTheme {
                        LaraFrame(start.bar, start.marks, Place.ANSAGEN, onPlace = {}) {
                            AnsagenContent(view, settings, emptyList(), AnsagenAnswers(), refused, all.zone, AnsagenActions(onAllowCalendar = { called += "allow" }))
                        }
                    }
                }
                onNode(hasText(label)).performScrollTo().performClick()
                waitForIdle()
            }
            assertEquals("the button \"$label\"", listOf("allow"), called)
        }
    }

    // ---- the page "Shelly"

    @Test
    fun theControlsOfThePageShellyReachTheirCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        val actions = ShellyActions(
            onBack = { called += "back" },
            onForget = { called += "forget" },
            onScan = { called += "scan" },
            onEnrol = { called += "enrol=$it" },
        )
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                val all = facts()
                val start = StartScreen.of(all)
                LaraTheme {
                    LaraFrame(start.bar, start.marks, Place.EINSTELLUNGEN, onPlace = {}, page = "shelly") {
                        ShellyContent(
                            all.remote,
                            ScanLine(running = true, "Scan läuft (schnellster Modus)", Tone.Ok),
                            listOf(
                                HeardDevice("key-of-the-enrolled", Invented.REMOTE, "-58 dBm · 42 Pakete", enrolled = true, readable = true),
                                HeardDevice("key-of-another", "…C4:19", "-74 dBm · 9 Pakete", enrolled = false, readable = true),
                            ),
                            actions,
                        )
                    }
                }
            }
            fun tap(text: String) = onNode(hasText(text)).performScrollTo().performClick()
            tap("Vergessen")
            tap("Scan stoppen")
            // the sender is enrolled by its key, which the page never shows
            tap("Anlernen")
            // the row that leads back, not the place of the same name in the menu
            onNode(hasText("Einstellungen") and hasClickAction() and !SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performScrollTo().performClick()
            waitForIdle()
        }
        assertEquals(listOf("forget", "scan", "enrol=key-of-another", "back"), called)
    }

    // ---- the choice of the hearing aid

    @Test
    fun theChoiceOfTheHearingAidReachesItsCallbacks() {
        registerHost()
        val called = mutableListOf<String>()
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                LaraTheme {
                    HearingAidChoice(
                        listOf(AidOption("key-1", Invented.AID, chosen = true), AidOption("key-2", "Freisprechanlage Auto", chosen = false)),
                        onChoose = { called += "choose=$it" },
                        onClose = { called += "close" },
                    )
                }
            }
            onNode(hasText("Freisprechanlage Auto")).performClick()
            onNode(hasText("Abbrechen")).performClick()
            waitForIdle()
        }
        assertEquals(listOf("choose=key-2", "close"), called)
    }

    @Composable
    private fun Debug(tab: DebugTab, content: @Composable () -> Unit) {
        val start = StartScreen.of(facts())
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.DEBUG, onPlace = {}, page = tab, pageScrolls = !tab.sharesHeight, content = content)
        }
    }

    @Composable
    private fun Ansagen(actions: AnsagenActions) {
        val all = facts()
        val start = StartScreen.of(all)
        val settings = AnnounceSettings()
        val view = AnsagenScreen.of(AnsagenFacts(all.nowMs, all.zone, all.aid, settings, Invented.volumes, all.hourly, true, all.calendar))
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.ANSAGEN, onPlace = {}) {
                AnsagenContent(view, settings, Invented.calendars, AnsagenAnswers(), false, all.zone, actions)
            }
        }
    }
}
