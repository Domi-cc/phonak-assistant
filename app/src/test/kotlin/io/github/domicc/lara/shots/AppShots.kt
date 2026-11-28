package io.github.domicc.lara.shots

import android.os.PowerManager
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.MainActivity
import io.github.domicc.lara.ui.SetupStatus
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/**
 * The app itself, started on the invented phone: the real [LaraApp] with its real stores and
 * journal, and the real [MainActivity]. Nothing of it leaves the test: the phone has no
 * Bluetooth device, no speech engine and no calendar, and its files are thrown away afterwards.
 */
class AppShots : AppShotTest() {

    /**
     * Today's one screen, as a picture to look at while the screens are rebuilt. NOT a picture
     * to compare run against run: the journal writes the computer's clock into its lines (it
     * asks `System.currentTimeMillis()` itself, and its first lines are written before a test
     * can do anything), so no two runs give the same pixels.
     *
     * Set up as far as a test can reach from outside: permissions and the battery exemption
     * through Robolectric, the hearing aid, the remote and some journal lines through the app's
     * own stores. What stays as on a new phone needs a running service or a connected device:
     * "Lausch-Dienst", "Hörgerät … verbunden", the spoken phrases. The activity is shown with
     * the window it sets up itself, so the veil Android lays behind a three-button bar is in
     * the picture until MainActivity switches it off.
     */
    @Test
    fun today() {
        val app = LaraApp.instance
        shadowOf(app).grantPermissions(*SetupStatus.runtimePermissions)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIgnoringBatteryOptimizations(app.packageName, true)
        app.hearingAid.select(invented("EE:01"), "R-Phonak Hörgerät")
        app.shellyStore.enrol(invented("3A:7F"))
        app.journal.log("shelly_press", mapOf("button" to 1, "kind" to "short"))
        app.journal.log("announce_start", mapOf("text" to "Taste 1 kurz"))
        app.journal.log("announce_skipped", mapOf("reason" to "no_hearing_aid"))
        activityShot<MainActivity>("app-today", screens = Screens.reference)
    }

    /**
     * A Bluetooth address for the invented phone. Only its end is chosen, because the screen
     * shows the last five characters; the rest is the placeholder the core tests use. Put
     * together here so that no file holds anything that could be taken for a real address.
     */
    private fun invented(end: String) = "AA:BB:CC:DD:$end"
}
