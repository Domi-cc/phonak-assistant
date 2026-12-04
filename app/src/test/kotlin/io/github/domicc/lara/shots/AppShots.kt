package io.github.domicc.lara.shots

import android.os.PowerManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.MainActivity
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.ui.DebugTab
import io.github.domicc.lara.ui.SetupStatus
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/**
 * The app itself, started on the invented phone: the real [LaraApp] with its real stores and
 * journal, and the real [MainActivity] with the window it sets up itself. Nothing of it
 * leaves the test: the phone has no Bluetooth device, no speech engine and no calendar, and
 * its files are thrown away afterwards.
 *
 * NOT pictures to compare run against run: the journal writes the computer's clock into its
 * lines (it asks `System.currentTimeMillis()` itself, and its first lines are written before
 * a test can do anything). They show that the app starts into its frame, that the menu leads
 * to each place, and what the real state of a phone without a hearing aid looks like. The
 * pictures of the places with invented state are the ones to judge the look by.
 */
@OptIn(ExperimentalTestApi::class)
class AppShots : AppShotTest() {

    /** A phone out of the box: no permission, no hearing aid, nothing enrolled. The start screen shows the alert. */
    @Test
    fun startOnANewPhone() = activityShot<MainActivity>("app-start-new-phone", screens = Screens.reference)

    /**
     * Set up as far as a test can reach from outside: permissions and the battery exemption
     * through Robolectric, the hearing aid, the remote and some journal lines through the
     * app's own stores. What stays as on a new phone needs a running service or a connected
     * device: the assistant role, "Lausch-Dienst", "Hörgerät … verbunden", the spoken phrases.
     */
    @Test
    fun start() {
        setUp()
        activityShot<MainActivity>("app-start", screens = listOf(Screens.phoneDark, Screens.owner))
    }

    /** The menu leads to each place, and each place draws itself from the app's real state. */
    @Test
    fun ansagen() = place(Place.ANSAGEN, "app-ansagen")

    @Test
    fun einstellungen() = place(Place.EINSTELLUNGEN, "app-einstellungen")

    /** "Debug" opens on its tab "Starten": the tools above the app's real journal. */
    @Test
    fun debug() = place(Place.DEBUG, "app-debug")

    /** The tabs of "Debug" lead to each other. */
    @Test
    fun debugZaehler() = place(Place.DEBUG, "app-debug-zaehler") { tab(DebugTab.ZAEHLER) }

    /** The live test with the app's real scan, which nothing has started. */
    @Test
    fun debugLiveTest() = place(Place.DEBUG, "app-debug-live-test") { tab(DebugTab.LIVE_TEST) }

    /** The journal at its full height. */
    @Test
    fun debugProtokoll() = place(Place.DEBUG, "app-debug-protokoll") { tab(DebugTab.PROTOKOLL) }

    private fun AndroidComposeUiTest<MainActivity>.tab(tab: DebugTab) {
        mainClock.advanceTimeBy(200)
        onNode(hasText(tab.label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
    }

    /** The row of the remote opens its page, on top of "Einstellungen". */
    @Test
    fun shellyPage() = place(Place.EINSTELLUNGEN, "app-shelly") {
        mainClock.advanceTimeBy(200)
        onNode(hasText("Shelly " + Invented.REMOTE)).performClick()
    }

    /** The row of the hearing aid opens the choice. On the invented phone no hands-free device is connected. */
    @Test
    fun hearingAidChoice() = place(Place.EINSTELLUNGEN, "app-hearing-aid") {
        mainClock.advanceTimeBy(200)
        onNode(hasText(Invented.AID)).performClick()
    }

    /** @param then what a finger does after the tap in the menu */
    private fun place(place: Place, name: String, then: AndroidComposeUiTest<MainActivity>.() -> Unit = {}) {
        setUp()
        activityShot<MainActivity>(name, screens = Screens.reference) {
            // the item of the menu, not a heading of the same name
            onNode(hasText(place.label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
            then()
        }
    }

    private fun setUp() {
        val app = LaraApp.instance
        shadowOf(app).grantPermissions(*SetupStatus.runtimePermissions)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIgnoringBatteryOptimizations(app.packageName, true)
        app.hearingAid.select(invented("EE:01"), Invented.AID)
        app.shellyStore.enrol(invented("3A:7F"))
        app.journal.log("shelly_press", mapOf("button" to 1, "gesture" to "press"))
        app.journal.log("announce_start", mapOf("reason" to "screen", "text" to "14 Uhr 2"))
        app.journal.log("announce_skipped", mapOf("reason" to "screen", "why" to "hearing_aid_not_connected"))
    }

    /**
     * A Bluetooth address for the invented phone. Only its end is chosen, because the screen
     * shows the last five characters; the rest is the placeholder the core tests use. Put
     * together here so that no file holds anything that could be taken for a real address.
     */
    private fun invented(end: String) = "AA:BB:CC:DD:$end"
}
