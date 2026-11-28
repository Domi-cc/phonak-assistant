package io.github.domicc.lara.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.core.screen.Level
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.SetupIds
import io.github.domicc.lara.core.screen.StartView
import io.github.domicc.lara.shelly.ListenerService
import io.github.domicc.lara.ui.kit.BottomMenu
import io.github.domicc.lara.ui.kit.LaraScaffold
import io.github.domicc.lara.ui.kit.MenuItem
import io.github.domicc.lara.ui.kit.MenuMark
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.kit.TopBar
import io.github.domicc.lara.ui.kit.motionEnabled
import io.github.domicc.lara.ui.theme.LaraGrid

/** The line under the wordmark, on every screen. */
private const val SUBLINE = "Im Ohr · Messmodus"

/** The name of the app, as wordmark and line together spell it out; for "Einstellungen", "Über". */
internal val APP_NAME = "Lara " + SUBLINE.replaceFirstChar(Char::lowercaseChar)

/** What the scroll position of the page "Shelly" belongs to. */
private const val SHELLY_PAGE = "shelly"

/** Where the frame of a place stands on its page: on the grid's margin, 16 dp under the top bar. */
internal val PageFrame = Modifier.padding(start = LaraGrid.margin, top = 16.dp, end = LaraGrid.margin)

/** The colour of a level the screen's model in `core` gives. */
fun Level.tone(): Tone = when (this) {
    Level.OK -> Tone.Ok
    Level.ATTENTION -> Tone.Attention
    Level.FAULT -> Tone.Fault
    Level.OFF -> Tone.Off
}

/**
 * The app's screen: four places in a menu at the foot, the start screen first. Reads
 * [LaraApp.instance] through a [ScreenState] and owns what belongs to no single place: where
 * the owner is ([Where]), the back gesture, the request for the permissions and the choice of
 * the hearing aid.
 *
 * A place is one branch of the `when` below: a composable that takes the [ScreenState] and
 * draws its page with a stateless content composable. Only the place that is shown is part of
 * the screen.
 *
 * Nothing in the app clicks. Android plays its click sound for every touch on something that
 * can be pressed, and that sound goes to the hearing aid over the media channel like every
 * sound of the phone: it would open the very channel an ear test listens for, and switch the
 * hearing aid into its streaming program at every touch. The ripple shows the touch.
 *
 * @param lifecycle of the activity: what the screen reads every second, it reads only while it is visible
 */
@SuppressLint("BatteryLife")
@Composable
fun LaraScreen(lifecycle: Lifecycle) {
    val context = LocalContext.current
    val app = LaraApp.instance
    val state = rememberScreenState(lifecycle)
    val where = rememberSaveable(saver = Where.Saver) { Where() }
    var choosingHearingAid by rememberSaveable { mutableStateOf(false) }
    val presses = remember { Presses() }
    // kept here, so that a note is still in its field after a look at another tab or place
    val marker = rememberTextFieldState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        app.headset.connect()
        // the listener needs the permission for nearby devices, which may just have been granted
        ListenerService.start(context, "permissions_answered")
        state.refresh()
    }

    fun fix(id: String) {
        when (id) {
            SetupIds.PERMISSIONS -> permissionLauncher.launch(SetupStatus.runtimePermissions)
            SetupIds.ROLE -> context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
            SetupIds.HEARING_AID -> choosingHearingAid = true
            SetupIds.BATTERY -> context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + context.packageName)),
            )
        }
    }

    // the remedies of the start screen's alert are the checklist's own
    fun remedy(remedy: StartView.Remedy) {
        when (remedy) {
            StartView.Remedy.PERMISSIONS -> fix(SetupIds.PERMISSIONS)
            StartView.Remedy.HEARING_AID -> fix(SetupIds.HEARING_AID)
            StartView.Remedy.ASSISTANT -> fix(SetupIds.ROLE)
            StartView.Remedy.SETUP -> where.go(Place.EINSTELLUNGEN)
        }
    }

    BackHandler(enabled = where.canGoBack) { where.back() }

    SoundEffectOnInteraction(enabled = false) {
        if (choosingHearingAid) {
            HearingAidDialog(
                onClose = {
                    choosingHearingAid = false
                    state.refresh()
                },
            )
        }
        val shellyPage = where.place == Place.EINSTELLUNGEN && where.shellyPage
        LaraFrame(
            bar = state.start.bar,
            marks = state.start.marks,
            place = where.place,
            onPlace = where::go,
            // a page opened on top of a place and every tab of Debug scroll for themselves
            page = when {
                shellyPage -> SHELLY_PAGE
                where.place == Place.DEBUG -> where.debugTab
                else -> where.place
            },
            // a tab with the journal in it shares out its height itself
            pageScrolls = where.place != Place.DEBUG || !where.debugTab.sharesHeight,
        ) {
            when (where.place) {
                Place.LARA -> StartPlace(state, onPlace = where::go, onRemedy = ::remedy)
                Place.ANSAGEN -> AnsagenPlace(state, presses)
                Place.EINSTELLUNGEN ->
                    if (shellyPage) ShellyPage(state, onBack = where::back)
                    else EinstellungenPlace(state, onFix = ::fix, onShelly = where::openShellyPage)
                Place.DEBUG -> DebugPlace(state, where, presses, marker)
            }
        }
    }
}

/**
 * What every place stands in: the ground, the top bar with the one word that says whether
 * everything is in order, the page, and the menu with its marks. Stateless: a picture of a
 * place with invented state is `LaraTheme { LaraFrame(...) { ItsContent(...) } }`.
 *
 * @param bar the top bar's word; from [StartView.bar]
 * @param marks the places where something has to be put right; from [StartView.marks]
 * @param place the place that is shown, lit in the menu
 * @param page what the scroll position belongs to: a page opened on top of a place has its own
 * @param pageScrolls false for a page that shares out its height itself
 * @param moving whether the top bar's ring may breathe
 */
@Composable
fun LaraFrame(
    bar: StartView.Bar,
    marks: Map<Place, Level>,
    place: Place,
    onPlace: (Place) -> Unit,
    modifier: Modifier = Modifier,
    page: Any = place,
    pageScrolls: Boolean = true,
    moving: Boolean = motionEnabled(),
    content: @Composable () -> Unit,
) {
    val items = remember(marks) {
        Place.entries.map { item ->
            MenuItem(item.number, item.label, marks[item]?.let { MenuMark(it.tone(), if (it == Level.FAULT) "Fehler" else "Achtung") })
        }
    }
    LaraScaffold(
        topBar = { TopBar(bar.word, bar.level.tone(), live = bar.live, subline = SUBLINE, moving = moving) },
        menu = { BottomMenu(items, selected = place.ordinal, onSelect = { onPlace(Place.entries[it]) }) },
        modifier = modifier,
        scroll = key(page) { rememberScrollState() },
        pageScrolls = pageScrolls,
        content = content,
    )
}
