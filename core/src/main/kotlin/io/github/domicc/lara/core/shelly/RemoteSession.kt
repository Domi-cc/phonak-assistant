package io.github.domicc.lara.core.shelly

import io.github.domicc.lara.core.input.Gesture
import io.github.domicc.lara.core.input.Input
import io.github.domicc.lara.core.input.InputSource

/** What a session by remote does with one input. */
sealed interface RemoteStep {

    /** The wearer tapped the hearing aid: the session ends. */
    data object End : RemoteStep

    /** The screen, adb or the assist gesture asked for the echo test. */
    data object Echo : RemoteStep

    /** Nothing to say: an event of the remote without a button or a gesture. */
    data object Ignore : RemoteStep

    /**
     * A button is held down, or was let go after holding. Nothing is said: the remote sends
     * the gesture that is said (a plain press, or long) when the button is released.
     */
    data object Held : RemoteStep

    /**
     * A press to say into the hearing aid.
     *
     * @param missed losses inside the session to say first; 0 for none
     * @param ends the session ends after this press was said
     */
    data class Say(val button: Int, val gesture: Gesture, val missed: Int, val ends: Boolean) : RemoteStep
}

/**
 * The rules of a session in which every press on the remote is said in words, without
 * Android: what is said, what is not, and what ends the session.
 *
 * One physical press is said once. This remote often sends two events for it: "hold" while
 * the button is down and then, under the next packet id, "press" or "long" when it is
 * released. On 30 November 2026 the owner pressed four buttons once each and heard six
 * announcements, because "hold" was said as well ("Taste 3 gehalten", then "Taste 3 kurz").
 * So "hold" and "hold release" say nothing here, as in the count session.
 *
 * Losses are counted from the packet ids of the remote ([Input.missedBefore]). The loss before
 * the first event of a session is not the session's: it lies between the last thing received,
 * maybe hours ago, and now. A loss seen at a "hold" is said with the press that follows it.
 * A single lost packet right before a press can be that press's own "hold", which the slow
 * scan outside a session often does not catch; the ids cannot tell that from a lost press.
 */
class RemoteSession {

    /** How many presses were said so far. */
    var presses = 0
        private set

    /** Losses the wearer has not been told about yet. */
    private var owedMissed = 0

    /** No event of the remote has arrived in this session yet. */
    private var first = true

    fun onInput(input: Input): RemoteStep {
        if (input.source == InputSource.HEARING_AID_TAP) return RemoteStep.End
        // the router hands on nothing from the other sources but a request for the echo test
        if (input.source != InputSource.SHELLY) return RemoteStep.Echo
        val button = input.button
        val gesture = input.gesture
        if (button == null || gesture == null) return RemoteStep.Ignore
        owedMissed += if (first) 0 else input.missedBefore
        first = false
        if (gesture in HELD) return RemoteStep.Held
        presses++
        val missed = owedMissed
        owedMissed = 0
        return RemoteStep.Say(button, gesture, missed, ends = button == END_BUTTON && gesture == Gesture.LONG)
    }

    companion object {
        /** A long press of this button ends the session. */
        const val END_BUTTON = 4
        private val HELD = setOf(Gesture.HOLD, Gesture.HOLD_RELEASE)
    }
}
