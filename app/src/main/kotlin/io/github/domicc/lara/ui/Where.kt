package io.github.domicc.lara.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.domicc.lara.core.screen.Place

/**
 * The four tabs of the place "Debug".
 *
 * @param sharesHeight the tab gets exactly the room between the bars and shares it out
 * itself, because the journal in it scrolls on its own; the others are pages that scroll
 */
enum class DebugTab(val label: String, val sharesHeight: Boolean) {
    /** Starting by hand, the ear test and the marker, above the newest lines of the journal. */
    STARTEN("Starten", sharesHeight = true),

    /** Today's numbers. */
    ZAEHLER("Zähler", sharesHeight = false),

    /** The scan of the screen as the positive control for the background. */
    LIVE_TEST("Live-Test", sharesHeight = false),

    /** The journal at its full height. */
    PROTOKOLL("Protokoll", sharesHeight = true),
}

/**
 * Where the owner is in the app: one of the four places of the menu, and what is open inside
 * it. This is all the navigation there is: no library, one value that is saved with the
 * activity ([Saver]) and the system's back gesture ([back]).
 *
 * Only what this value names is on the screen. A place, a page or a tab that is left is
 * taken out of the composition, and whatever it owned while it was shown is given up with
 * it: the place "Debug" the scan of its live test, the page "Shelly" the scan it searches with.
 */
@Stable
class Where(place: Place = Place.LARA, shellyPage: Boolean = false, debugTab: DebugTab = DebugTab.STARTEN) {

    var place: Place by mutableStateOf(place)
        private set

    /** The page "Shelly" is open on top of [Place.EINSTELLUNGEN]. */
    var shellyPage: Boolean by mutableStateOf(shellyPage)
        private set

    /** The tab that is shown under [Place.DEBUG]; kept while the owner is somewhere else. */
    var debugTab: DebugTab by mutableStateOf(debugTab)

    /** A tap in the menu. Leads to the place itself, also from a page that was open on top of it. */
    fun go(to: Place) {
        place = to
        shellyPage = false
    }

    fun openShellyPage() {
        place = Place.EINSTELLUNGEN
        shellyPage = true
    }

    /** False on the start screen: from there the back gesture leaves the app. */
    val canGoBack: Boolean get() = place != Place.LARA

    /** The back gesture: from a page to the place it was opened from, from a place to the start screen. */
    fun back() {
        if (shellyPage) shellyPage = false else place = Place.LARA
    }

    companion object {
        val Saver: Saver<Where, Any> = listSaver(
            save = { listOf(it.place.name, it.shellyPage, it.debugTab.name) },
            restore = { Where(Place.valueOf(it[0] as String), it[1] as Boolean, DebugTab.valueOf(it[2] as String)) },
        )
    }
}
