package io.github.domicc.lara.ui

import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.domicc.lara.core.screen.Pressed

/** A control of the screen whose use is answered by a line under it. */
enum class Press {
    /** The loudness slider was let go. */
    SAMPLE,

    /** "Ansage jetzt", in "Ansagen" and in "Debug": one call, one answer. */
    ANNOUNCE_NOW,

    /** "Erinnerung testen". */
    REHEARSAL,

    /** "Nächsten Termin jetzt ansagen". */
    NEXT_EVENT,

    /** "Echo-Test jetzt", "Shelly-Sitzung", "Zählsitzung starten": one session at a time, one answer. */
    SESSION,

    /** "Stille-Test (5 s)". */
    SILENCE,

    /** "Klingt wieder normal". */
    NORMAL,

    /** "Schreiben" beside the marker field. */
    MARKER,
}

/**
 * When the owner last used the controls that are answered by a line: the moment of each
 * press, on the journal's clock and on the wall clock ([Pressed]). The answer is then read from the
 * journal's records that are newer than the press ([io.github.domicc.lara.core.screen.Answers]),
 * so a press is never answered by the line of an earlier one.
 *
 * Kept by the root of the screen and not by a place, so that an answer is still there when
 * the owner comes back from another place, and a button that exists in two places has one
 * answer. Not saved with the activity: after a restart there is nothing to answer.
 */
@Stable
class Presses {

    private val moments = mutableStateMapOf<Press, Pressed>()

    /**
     * What the last release of the slider itself said in place of a sample ("Gerade läuft eine
     * Ansage. Bitte danach noch einmal."); null if a sample followed or nothing was released.
     */
    var sliderSaid: String? by mutableStateOf(null)
        private set

    /** Call at the press, before the call that carries it out. */
    fun note(press: Press) {
        moments[press] = Pressed(SystemClock.elapsedRealtime(), System.currentTimeMillis())
    }

    /** The moment of the last press, on both clocks; null if the control was not used. */
    fun since(press: Press): Pressed? = moments[press]

    /** The slider's release answered with [said], or with a sample if that is null. */
    fun sliderAnswered(said: String?) {
        sliderSaid = said
    }
}
