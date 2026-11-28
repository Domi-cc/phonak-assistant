package io.github.domicc.lara.shots

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.phoneBars
import kotlin.math.roundToInt

/**
 * Pictures of the app's screens, made on the computer: no phone, no emulator.
 *
 *     ./gradlew :app:recordRoborazziDebug
 *
 * writes one PNG per shot and screen to `app/build/outputs/roborazzi/`. Robolectric runs
 * Android's own drawing code (`GraphicsMode.NATIVE`) on the computer; Roborazzi saves what it drew.
 */

/**
 * One screen a shot is drawn on: its size, how large the owner has set the type, dark or
 * light, and how much room the system's bars take.
 *
 * @param tag ends the file name: `<shot>-<tag>.png`
 * @param density an Android density qualifier; decides how many pixels the picture has
 * @param navigationBarDp 24 for the gesture bar, 48 for the bar with three buttons
 * @param statusBarDp a GUESS for every screen here, not measured: Android's usual height is
 * 24 dp, and a bar with the camera in it is taller. The phone says it in the status bar's
 * frame in `adb shell dumpsys window`.
 * @param stretch how much higher than on the reference screen a page that is shown in one
 * piece has to be here, because its texts are larger or its lines shorter
 */
data class Screen(
    val tag: String,
    val widthDp: Int,
    val heightDp: Int,
    val density: String,
    val fontScale: Float,
    val dark: Boolean,
    val navigationBarDp: Int,
    val statusBarDp: Int = 48,
    val stretch: Float = 1f,
)

/** The screens the redesign has to hold on. */
object Screens {
    /** The reference: a Pixel 10 Pro XL at its full resolution, 448 x 998 dp at 3 px per dp. */
    val phoneDark = Screen("448-dark", 448, 998, "xxhdpi", 1f, dark = true, navigationBarDp = 24)

    val phoneLight = phoneDark.copy(tag = "448-light", dark = false)

    /** The same phone with the type set large. */
    val largeType = phoneDark.copy(tag = "448-fs130-dark", fontScale = 1.3f, stretch = 1.3f)

    /**
     * What the owner's phone most likely is, going by the screenshots he sent: 1080 px wide at
     * 2.0625 px per dp, the type set a little small, and the bar with three buttons.
     */
    val owner = Screen("524-fs085-dark", 524, 1166, "330dpi", 0.85f, dark = true, navigationBarDp = 48)

    /** The narrowest phone the layout has to hold on. */
    val narrow = Screen("360-dark", 360, 780, "xxhdpi", 1f, dark = true, navigationBarDp = 24, stretch = 1.3f)

    /** The corner of what the layout has to hold: the narrowest phone with the type set large. */
    val narrowLargeType = narrow.copy(tag = "360-fs130-dark", fontScale = 1.3f, stretch = 1.75f)

    val all = listOf(phoneDark, phoneLight, largeType, owner, narrow, narrowLargeType)

    /** Dark and light on the reference phone: enough for a picture that only guards against surprises. */
    val reference = listOf(phoneDark, phoneLight)
}

/**
 * What a class of shots of single composables extends: Android 16 with real drawing and a
 * plain `Application` in place of [io.github.domicc.lara.LaraApp]. Such shots get everything
 * they show as parameters. The screen in the annotation only holds until [shot] sets its own.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w448dp-h998dp-xxhdpi")
abstract class ShotTest

/**
 * What a class of shots of the app's own screens extends: the same, with the real
 * [io.github.domicc.lara.LaraApp] started on a phone that Robolectric invents. That phone is
 * new out of the box: no permission granted, no hearing aid, no remote, an empty journal.
 * A test changes that before its shot, through Robolectric (`shadowOf(app).grantPermissions`)
 * and through the app's own stores (`LaraApp.instance.shellyStore.enrol(...)`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w448dp-h998dp-xxhdpi")
abstract class AppShotTest

/**
 * Renders [content] once on each of [screens], to `<name>-<tag of the screen>.png`.
 * `isSystemInDarkTheme()` and the font scale answer as on that screen, so content that takes
 * its look from the phone the way the app does needs nothing else. Dialogs and sheets that
 * [content] opens are in the picture.
 *
 * Compose's clock stands still except for the [atMs] this function lets pass before the
 * picture: long enough for effects, a sheet sliding in and a switch settling, and the moment at
 * which something that moves for ever (a pulse, a spinner) is caught. With a running clock such
 * content never comes to rest, and the test runs until memory is used up.
 *
 * @param pageHeightDp for a page that is longer than a screen and shall be seen in one piece:
 * the height it needs on the reference phone. Each screen stretches that by its own factor.
 * Left out, every screen has its real height.
 */
fun shot(
    name: String,
    screens: List<Screen> = Screens.all,
    pageHeightDp: Int? = null,
    atMs: Long = 1_000,
    content: @Composable () -> Unit,
) {
    registerHost()
    shots(ComponentActivity::class.java, name, screens, pageHeightDp, atMs, plainNavigationBar = true) { setContent(content) }
}

/**
 * Makes the empty activity known that a composable is put into for a picture or a test. It is
 * not in the app's manifest, and shall not be.
 */
internal fun registerHost() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
}

/**
 * Like [shot], of a whole activity of the app as it starts and as it sets up its own window.
 * For classes that extend [AppShotTest].
 *
 * @param first what a finger does before the picture, in the words of Compose's test library:
 * `onNodeWithText("Einstellungen").performClick()`. After each tap but the last,
 * `mainClock.advanceTimeBy(200)` lets the screen follow before the next one is aimed.
 */
@OptIn(ExperimentalTestApi::class)
inline fun <reified A : ComponentActivity> activityShot(
    name: String,
    screens: List<Screen> = Screens.all,
    pageHeightDp: Int? = null,
    atMs: Long = 1_000,
    noinline first: AndroidComposeUiTest<A>.() -> Unit = {},
) = shots(A::class.java, name, screens, pageHeightDp, atMs, plainNavigationBar = false, first)

@PublishedApi
@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
internal fun <A : ComponentActivity> shots(
    activity: Class<A>,
    name: String,
    screens: List<Screen>,
    pageHeightDp: Int?,
    atMs: Long,
    plainNavigationBar: Boolean,
    fill: AndroidComposeUiTest<A>.() -> Unit,
) {
    for (screen in screens) {
        val heightDp = pageHeightDp?.let { (it * screen.stretch).roundToInt() } ?: screen.heightDp
        val mode = if (screen.dark) "night" else "notnight"
        RuntimeEnvironment.setQualifiers("w${screen.widthDp}dp-h${heightDp}dp-$mode-${screen.density}")
        RuntimeEnvironment.setFontScale(screen.fontScale)
        // after the qualifiers: the bars are given in dp and turned into pixels of this screen
        phoneBars(screen.statusBarDp, screen.navigationBarDp)
        runAndroidComposeUiTest(activity) {
            mainClock.autoAdvance = false
            // Android lays a veil over the bottom edge behind a navigation bar with three buttons
            // unless the window asks it not to. The empty activity of a composable's picture
            // asks. An activity of the app is shown as it is: whether it has the veil is up to
            // the activity (MainActivity is to switch it off when the new screens are built).
            if (plainNavigationBar) runOnUiThread { this.activity!!.window.isNavigationBarContrastEnforced = false }
            fill()
            mainClock.advanceTimeBy(atMs)
            captureScreenRoboImage("build/outputs/roborazzi/$name-${screen.tag}.png")
        }
    }
}
